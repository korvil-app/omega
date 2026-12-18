package com.korvil.controle;

import android.content.Context;
import android.hardware.ConsumerIrManager;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Envio real de comandos pelos caminhos abertos/conhecidos:
 * DLNA/UPnP (SOAP), comando web personalizado (GET), Wake-on-LAN e
 * infravermelho (se o celular/TV Box tiver emissor IR).
 * Nao inventa endpoint de aparelho desconhecido.
 */
public class RemoteControl {

    public interface Callback {
        void onResult(boolean ok, String message);
    }

    public static final String[] COMMAND_IDS = {
            "POWER", "VOL_UP", "VOL_DOWN", "MUTE", "CH_UP", "CH_DOWN",
            "UP", "DOWN", "LEFT", "RIGHT", "OK", "BACK", "HOME", "MENU",
            "PLAY_PAUSE", "STOP"
    };

    public static String commandLabel(String cmd) {
        switch (cmd) {
            case "POWER": return "Ligar/desligar";
            case "VOL_UP": return "Volume +";
            case "VOL_DOWN": return "Volume -";
            case "MUTE": return "Mudo";
            case "CH_UP": return "Canal +";
            case "CH_DOWN": return "Canal -";
            case "UP": return "Seta cima";
            case "DOWN": return "Seta baixo";
            case "LEFT": return "Seta esquerda";
            case "RIGHT": return "Seta direita";
            case "OK": return "OK";
            case "BACK": return "Voltar";
            case "HOME": return "Inicio/Home";
            case "MENU": return "Menu";
            case "PLAY_PAUSE": return "Play/Pausa";
            case "STOP": return "Parar";
            default: return cmd;
        }
    }

    // ---------- DLNA / UPnP ----------

    public static boolean dlnaSupports(DeviceItem d, String cmd) {
        if (d == null) return false;
        if (("PLAY_PAUSE".equals(cmd) || "STOP".equals(cmd)) && !d.dlnaAvTransportUrl.isEmpty()) return true;
        if (("VOL_UP".equals(cmd) || "VOL_DOWN".equals(cmd) || "MUTE".equals(cmd))
                && !d.dlnaRenderingUrl.isEmpty()) return true;
        return false;
    }

    public static void sendDlna(final DeviceItem d, final String cmd, final Callback cb) {
        new Thread(() -> {
            try {
                if ("PLAY_PAUSE".equals(cmd)) {
                    // Tenta Play; se o aparelho ja estiver tocando, muitos
                    // renderers respondem erro e ai tentamos Pause.
                    String r = soap(d.dlnaAvTransportUrl, "AVTransport", "Play",
                            "<InstanceID>0</InstanceID><Speed>1</Speed>");
                    if (r.contains("error") || r.contains("Error") || r.contains("fault")) {
                        r = soap(d.dlnaAvTransportUrl, "AVTransport", "Pause",
                                "<InstanceID>0</InstanceID>");
                    }
                    cb.onResult(true, "DLNA: Play/Pausa enviado para " + d.title() + ".");
                } else if ("STOP".equals(cmd)) {
                    soap(d.dlnaAvTransportUrl, "AVTransport", "Stop", "<InstanceID>0</InstanceID>");
                    cb.onResult(true, "DLNA: Parar enviado para " + d.title() + ".");
                } else if ("MUTE".equals(cmd)) {
                    soap(d.dlnaRenderingUrl, "RenderingControl", "SetMute",
                            "<InstanceID>0</InstanceID><Channel>Master</Channel><DesiredMute>1</DesiredMute>");
                    cb.onResult(true, "DLNA: Mudo enviado para " + d.title() + " (se ja estava mudo, use Volume +).");
                } else if ("VOL_UP".equals(cmd) || "VOL_DOWN".equals(cmd)) {
                    String cur = soap(d.dlnaRenderingUrl, "RenderingControl", "GetVolume",
                            "<InstanceID>0</InstanceID><Channel>Master</Channel>");
                    int vol = parseTagInt(cur, "CurrentVolume", 30);
                    vol = Math.max(0, Math.min(100, vol + ("VOL_UP".equals(cmd) ? 5 : -5)));
                    soap(d.dlnaRenderingUrl, "RenderingControl", "SetVolume",
                            "<InstanceID>0</InstanceID><Channel>Master</Channel><DesiredVolume>"
                                    + vol + "</DesiredVolume>");
                    cb.onResult(true, "DLNA: volume de " + d.title() + " ajustado para " + vol + ".");
                } else {
                    cb.onResult(false, "DLNA nao tem esse botao para este aparelho.");
                }
            } catch (Exception e) {
                cb.onResult(false, "DLNA falhou: " + e.getMessage());
            }
        }).start();
    }

    private static String soap(String url, String service, String action, String inner) throws Exception {
        String body = "<?xml version=\"1.0\" encoding=\"utf-8\"?>"
                + "<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" "
                + "s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">"
                + "<s:Body><u:" + action + " xmlns:u=\"urn:schemas-upnp-org:service:"
                + service + ":1\">" + inner + "</u:" + action + "></s:Body></s:Envelope>";
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(3000);
        c.setReadTimeout(3000);
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "text/xml; charset=\"utf-8\"");
        c.setRequestProperty("SOAPACTION", "\"urn:schemas-upnp-org:service:" + service + ":1#" + action + "\"");
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        c.setRequestProperty("Content-Length", String.valueOf(bytes.length));
        try (OutputStream os = c.getOutputStream()) {
            os.write(bytes);
        }
        int code = c.getResponseCode();
        InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
        String text = readAll(is);
        if (code >= 400 && !text.contains("CurrentVolume")) {
            // Devolve o corpo para quem chamou decidir (Play->Pause).
            return "error " + code + " " + text;
        }
        return text;
    }

    private static int parseTagInt(String xml, String tag, int fallback) {
        try {
            String open = "<" + tag + ">";
            String close = "</" + tag + ">";
            int a = xml.indexOf(open);
            int b = xml.indexOf(close);
            if (a >= 0 && b > a) {
                return Integer.parseInt(xml.substring(a + open.length(), b).trim());
            }
        } catch (Exception ignored) {
        }
        return fallback;
    }

    private static String readAll(InputStream is) throws Exception {
        if (is == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append('\n');
        }
        return sb.toString();
    }

    // ---------- Comando web personalizado ----------

    /** URL modelo com {cmd} e {device}; ex.: http://192.168.0.50/controle?acao={cmd} */
    public static void sendWebCommand(final String template, final DeviceItem d,
                                      final String cmd, final Callback cb) {
        new Thread(() -> {
            try {
                String url = template
                        .replace("{cmd}", cmd.toLowerCase())
                        .replace("{CMD}", cmd)
                        .replace("{device}", d == null ? "" : d.address);
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(3000);
                c.setReadTimeout(3000);
                c.setRequestMethod("GET");
                int code = c.getResponseCode();
                String text = readAll(code >= 400 ? c.getErrorStream() : c.getInputStream());
                if (text.length() > 160) text = text.substring(0, 160) + "...";
                cb.onResult(code < 400, "Comando web " + commandLabel(cmd) + " -> HTTP " + code
                        + (text.trim().isEmpty() ? "" : " | " + text.trim()));
            } catch (Exception e) {
                cb.onResult(false, "Comando web falhou: " + e.getMessage());
            }
        }).start();
    }

    // ---------- Wake-on-LAN ----------

    public static void wakeOnLan(final String mac, final Callback cb) {
        new Thread(() -> {
            try {
                byte[] macBytes = parseMac(mac);
                if (macBytes == null) {
                    cb.onResult(false, "MAC invalido para Wake-on-LAN: " + mac);
                    return;
                }
                byte[] packet = new byte[102];
                for (int i = 0; i < 6; i++) packet[i] = (byte) 0xFF;
                for (int i = 6; i < packet.length; i += 6) {
                    System.arraycopy(macBytes, 0, packet, i, 6);
                }
                try (DatagramSocket socket = new DatagramSocket()) {
                    socket.setBroadcast(true);
                    for (int port : new int[]{9, 7}) {
                        DatagramPacket p = new DatagramPacket(packet, packet.length,
                                InetAddress.getByName("255.255.255.255"), port);
                        socket.send(p);
                    }
                }
                cb.onResult(true, "Wake-on-LAN enviado para " + mac
                        + " (acorda/liga se o aparelho tiver isso ativado; nao desliga).");
            } catch (Exception e) {
                cb.onResult(false, "Wake-on-LAN falhou: " + e.getMessage());
            }
        }).start();
    }

    private static byte[] parseMac(String mac) {
        if (mac == null) return null;
        String[] parts = mac.trim().split("[:\\-]");
        if (parts.length != 6) return null;
        byte[] out = new byte[6];
        try {
            for (int i = 0; i < 6; i++) out[i] = (byte) Integer.parseInt(parts[i], 16);
        } catch (Exception e) {
            return null;
        }
        return out;
    }

    // ---------- Infravermelho ----------

    public static boolean hasIrEmitter(Context ctx) {
        try {
            ConsumerIrManager ir = (ConsumerIrManager) ctx.getSystemService(Context.CONSUMER_IR_SERVICE);
            return ir != null && ir.hasIrEmitter();
        } catch (Exception e) {
            return false;
        }
    }

    public static final String[] IR_BRANDS = {"Samsung TV", "LG TV", "Sony TV", "NEC generico (testar)"};

    private static Map<String, Long> irCodes(String brand) {
        Map<String, Long> m = new HashMap<>();
        if ("Samsung TV".equals(brand)) {
            m.put("POWER", 0xE0E040BFL);
            m.put("VOL_UP", 0xE0E0E01FL);
            m.put("VOL_DOWN", 0xE0E0D02FL);
            m.put("MUTE", 0xE0E0F00FL);
            m.put("CH_UP", 0xE0E048B7L);
            m.put("CH_DOWN", 0xE0E008F7L);
            m.put("MENU", 0xE0E058A7L);
            m.put("UP", 0xE0E006F9L);
            m.put("DOWN", 0xE0E08679L);
            m.put("LEFT", 0xE0E0A659L);
            m.put("RIGHT", 0xE0E046B9L);
            m.put("OK", 0xE0E016E9L);
            m.put("BACK", 0xE0E01AE5L);
            m.put("HOME", 0xE0E09E61L);
            m.put("PLAY_PAUSE", 0xE0E052ADL);
            m.put("STOP", 0xE0E0629DL);
        } else if ("LG TV".equals(brand)) {
            m.put("POWER", 0x20DF10EFL);
            m.put("VOL_UP", 0x20DF40BFL);
            m.put("VOL_DOWN", 0x20DFC03FL);
            m.put("MUTE", 0x20DF906FL);
            m.put("CH_UP", 0x20DF00FFL);
            m.put("CH_DOWN", 0x20DF807FL);
            m.put("MENU", 0x20DFC23DL);
            m.put("UP", 0x20DF02FDL);
            m.put("DOWN", 0x20DF827DL);
            m.put("LEFT", 0x20DFE01FL);
            m.put("RIGHT", 0x20DF609FL);
            m.put("OK", 0x20DF22DDL);
            m.put("BACK", 0x20DF14EBL);
            m.put("HOME", 0x20DF3EC1L);
            m.put("PLAY_PAUSE", 0x20DF0DF2L);
            m.put("STOP", 0x20DF8D72L);
        } else if ("NEC generico (testar)".equals(brand)) {
            // Codigos comuns de controles NEC genericos; testar um a um.
            m.put("POWER", 0x00FFA25DL);
            m.put("VOL_UP", 0x00FF02FDL);
            m.put("VOL_DOWN", 0x00FF9867L);
            m.put("MUTE", 0x00FFE21DL);
            m.put("CH_UP", 0x00FF629DL);
            m.put("CH_DOWN", 0x00FFA857L);
            m.put("UP", 0x00FF18E7L);
            m.put("DOWN", 0x00FF4AB5L);
            m.put("LEFT", 0x00FF10EFL);
            m.put("RIGHT", 0x00FF5AA5L);
            m.put("OK", 0x00FF38C7L);
            m.put("BACK", 0x00FFB04FL);
            m.put("MENU", 0x00FF22DDL);
            m.put("PLAY_PAUSE", 0x00FFC23DL);
            m.put("STOP", 0x00FF6897L);
        }
        return m;
    }

    /** Sony usa SIRC 12 bits (comando 7 bits + aparelho 5 bits, TV = 1). */
    private static Integer sonyCode(String cmd) {
        switch (cmd) {
            case "POWER": return 21;
            case "VOL_UP": return 18;
            case "VOL_DOWN": return 19;
            case "MUTE": return 20;
            case "CH_UP": return 16;
            case "CH_DOWN": return 17;
            case "MENU": return 96;
            default: return null;
        }
    }

    public static void sendIr(Context ctx, String brand, String cmd, Callback cb) {
        try {
            ConsumerIrManager ir = (ConsumerIrManager) ctx.getSystemService(Context.CONSUMER_IR_SERVICE);
            if (ir == null || !ir.hasIrEmitter()) {
                cb.onResult(false, "Este aparelho nao tem emissor infravermelho. "
                        + "Para TV/ar-condicionado antigos, precisa de um emissor IR no celular "
                        + "ou um blaster Wi-Fi (ex.: Broadlink) na rede.");
                return;
            }
            if ("Sony TV".equals(brand)) {
                Integer code = sonyCode(cmd);
                if (code == null) {
                    cb.onResult(false, "Perfil Sony aqui so tem ligar, volume, mudo, canal e menu.");
                    return;
                }
                ir.transmit(40000, sircPattern(code, 1));
                cb.onResult(true, "Infravermelho Sony: " + commandLabel(cmd) + " enviado. Aponte para a TV.");
                return;
            }
            Long code = irCodes(brand).get(cmd);
            if (code == null) {
                cb.onResult(false, "Perfil " + brand + " nao tem codigo para " + commandLabel(cmd) + ".");
                return;
            }
            boolean samsung = "Samsung TV".equals(brand);
            ir.transmit(38000, necPattern(code, samsung));
            cb.onResult(true, "Infravermelho " + brand + ": " + commandLabel(cmd)
                    + " enviado. Aponte o emissor para o aparelho.");
        } catch (Exception e) {
            cb.onResult(false, "Infravermelho falhou: " + e.getMessage());
        }
    }

    /** NEC/Samsung 32 bits, do bit mais significativo para o menos. */
    private static int[] necPattern(long code, boolean samsungHeader) {
        int[] pattern = new int[2 + 64 + 1];
        pattern[0] = samsungHeader ? 4500 : 9000;
        pattern[1] = 4500;
        int idx = 2;
        for (int i = 31; i >= 0; i--) {
            boolean bit = ((code >> i) & 1L) == 1L;
            pattern[idx++] = 560;
            pattern[idx++] = bit ? 1690 : 560;
        }
        pattern[idx] = 560;
        return pattern;
    }

    private static int[] sircPattern(int command, int device) {
        int value = (device << 7) | (command & 0x7F);
        int[] pattern = new int[2 + 24];
        pattern[0] = 2400;
        pattern[1] = 600;
        int idx = 2;
        for (int i = 0; i < 12; i++) {
            boolean bit = ((value >> i) & 1) == 1;
            pattern[idx++] = bit ? 1200 : 600;
            pattern[idx++] = 600;
        }
        return pattern;
    }
}
