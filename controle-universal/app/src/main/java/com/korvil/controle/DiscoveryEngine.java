package com.korvil.controle;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.DhcpInfo;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.InputStreamReader;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.HttpURLConnection;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.MulticastSocket;
import java.net.NetworkInterface;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Procura automatica, so na rede do proprio usuario:
 *  - Wi-Fi: redes visiveis e ocultas (sem nome) que o Android enxerga;
 *  - Bluetooth: pareados + BLE por perto (mesmo sem nome);
 *  - Rede da casa: mDNS/Bonjour, SSDP/UPnP/DLNA, varredura da sub-rede
 *    com portas comuns e escuta de anuncios Tuya (UDP 6666/6667).
 * Reconhecer nao e o mesmo que controlar: o tipo e o caminho de controle
 * sao classificados com o nivel de certeza que a rede permite.
 */
public class DiscoveryEngine {

    public interface Listener {
        void onDevice(DeviceItem device);

        void onStatus(String status);
    }

    private final Context ctx;
    private final Listener listener;
    private final Map<String, DeviceItem> devices = new ConcurrentHashMap<>();
    private volatile boolean scanning = false;
    private BluetoothLeScanner bleScanner;
    private ScanCallback bleCallback;
    private BroadcastReceiver wifiReceiver;
    private final List<NsdManager.DiscoveryListener> nsdListeners = new ArrayList<>();
    private final java.util.Queue<NsdServiceInfo> resolveQueue = new java.util.concurrent.ConcurrentLinkedQueue<>();
    private volatile boolean resolving = false;
    private WifiManager.MulticastLock multicastLock;

    private static final String[] NSD_TYPES = {
            "_googlecast._tcp", "_airplay._tcp", "_raop._tcp", "_spotify-connect._tcp",
            "_http._tcp", "_https._tcp", "_hap._tcp", "_mqtt._tcp", "_printer._tcp",
            "_ipp._tcp", "_smb._tcp", "_androidtvremote._tcp", "_androidtvremote2._tcp",
            "_sonos._tcp", "_hue._tcp", "_shelly._tcp", "_esphomelib._tcp",
            "_adb-tls-connect._tcp", "_workstation._tcp", "_device-info._tcp"
    };

    private static final int[] QUICK_PORTS = {80, 443, 8008, 8080, 6668, 554, 7000, 1883};
    private static final int[] ALL_PORTS = {
            21, 22, 23, 53, 80, 443, 554, 1883, 3000, 5000, 5555, 6668, 7000,
            8008, 8009, 8080, 8123, 8883, 9000, 9100, 32400, 37777, 49152
    };

    public DiscoveryEngine(Context ctx, Listener listener) {
        this.ctx = ctx.getApplicationContext();
        this.listener = listener;
    }

    public boolean isScanning() {
        return scanning;
    }

    public void scanAll() {
        if (scanning) {
            listener.onStatus("Ja estou procurando; espera terminar ou toca de novo em alguns segundos.");
            return;
        }
        scanning = true;
        listener.onStatus("Procurando tudo: Wi-Fi, Bluetooth e aparelhos da rede da casa...");
        scanWifi();
        scanBluetooth();
        scanNsd();
        new Thread(() -> {
            try {
                scanSsdp();
                listenTuya();
                scanLan();
            } finally {
                scanning = false;
                listener.onStatus("Procura terminada: " + devices.size()
                        + " item(ns) reconhecido(s). Toca num aparelho para ver como controla.");
            }
        }).start();
    }

    public void stop() {
        scanning = false;
        try {
            if (bleScanner != null && bleCallback != null) bleScanner.stopScan(bleCallback);
        } catch (Exception ignored) {
        }
        try {
            if (wifiReceiver != null) ctx.unregisterReceiver(wifiReceiver);
        } catch (Exception ignored) {
        }
        wifiReceiver = null;
        try {
            NsdManager nsd = (NsdManager) ctx.getSystemService(Context.NSD_SERVICE);
            if (nsd != null) {
                for (NsdManager.DiscoveryListener l : nsdListeners) {
                    try {
                        nsd.stopServiceDiscovery(l);
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
        nsdListeners.clear();
        if (multicastLock != null && multicastLock.isHeld()) {
            try {
                multicastLock.release();
            } catch (Exception ignored) {
            }
        }
    }

    private DeviceItem upsert(DeviceItem incoming) {
        DeviceItem existing = devices.get(incoming.id);
        if (existing == null) {
            devices.put(incoming.id, incoming);
            listener.onDevice(incoming);
            return incoming;
        }
        synchronized (existing) {
            if (isBetterName(incoming.name, existing.name)) existing.name = incoming.name;
            if (!incoming.kind.contains("desconhecido")) existing.kind = incoming.kind;
            if (!existing.source.contains(incoming.source) && !incoming.source.isEmpty()) {
                existing.source = existing.source.isEmpty() ? incoming.source
                        : existing.source + " + " + incoming.source;
            }
            if (existing.mac.isEmpty() && !incoming.mac.isEmpty()) existing.mac = incoming.mac;
            if (existing.webUrl.isEmpty() && !incoming.webUrl.isEmpty()) existing.webUrl = incoming.webUrl;
            if (!incoming.dlnaAvTransportUrl.isEmpty()) existing.dlnaAvTransportUrl = incoming.dlnaAvTransportUrl;
            if (!incoming.dlnaRenderingUrl.isEmpty()) existing.dlnaRenderingUrl = incoming.dlnaRenderingUrl;
            existing.ports.addAll(incoming.ports);
            existing.services.addAll(incoming.services);
            if (!incoming.detail.isEmpty() && !existing.detail.contains(incoming.detail)) {
                existing.detail = existing.detail.isEmpty() ? incoming.detail
                        : existing.detail + "\n" + incoming.detail;
            }
            if (incoming.rssi != Integer.MIN_VALUE) existing.rssi = incoming.rssi;
            existing.paired = existing.paired || incoming.paired;
            existing.lastSeen = System.currentTimeMillis();
        }
        listener.onDevice(existing);
        return existing;
    }

    private boolean isBetterName(String candidate, String current) {
        if (candidate == null || candidate.trim().isEmpty()) return false;
        if (current == null || current.trim().isEmpty()) return true;
        // Nome com letras vale mais que so IP/MAC.
        boolean candIsIp = candidate.matches("[0-9.]+");
        boolean curIsIp = current.matches("[0-9.]+");
        return curIsIp && !candIsIp;
    }

    // ---------------- Wi-Fi ----------------

    @SuppressLint("MissingPermission")
    private void scanWifi() {
        try {
            WifiManager wifi = (WifiManager) ctx.getSystemService(Context.WIFI_SERVICE);
            if (wifi == null) return;
            if (wifiReceiver != null) {
                try {
                    ctx.unregisterReceiver(wifiReceiver);
                } catch (Exception ignored) {
                }
            }
            wifiReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context c, Intent intent) {
                    try {
                        List<ScanResult> results = wifi.getScanResults();
                        int hiddenCount = 0;
                        for (ScanResult r : results) {
                            DeviceItem d = new DeviceItem();
                            boolean hidden = r.SSID == null || r.SSID.trim().isEmpty();
                            if (hidden) hiddenCount++;
                            d.id = "wifi:" + r.BSSID;
                            d.name = hidden ? "(rede Wi-Fi oculta)" : r.SSID;
                            d.kind = hidden ? "Rede Wi-Fi oculta" : "Rede Wi-Fi / roteador";
                            d.source = "Wi-Fi";
                            d.address = r.BSSID;
                            d.mac = r.BSSID;
                            d.rssi = r.level;
                            d.hidden = hidden;
                            int channel = frequencyToChannel(r.frequency);
                            d.detail = "Frequencia " + r.frequency + " MHz"
                                    + (channel > 0 ? " (canal " + channel + ")" : "")
                                    + "\nSeguranca: " + r.capabilities;
                            upsert(d);
                        }
                        listener.onStatus("Wi-Fi: " + results.size() + " rede(s) vista(s)"
                                + (hiddenCount > 0 ? ", " + hiddenCount + " oculta(s) sem nome" : "")
                                + ". Continuando Bluetooth e rede da casa...");
                    } catch (SecurityException e) {
                        listener.onStatus("Wi-Fi: sem permissao de localizacao/dispositivos proximos para listar redes.");
                    }
                }
            };
            ctx.registerReceiver(wifiReceiver,
                    new IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION));
            boolean started = wifi.startScan();
            if (!started) {
                // Android limita scans seguidos; usa o ultimo resultado guardado.
                listener.onStatus("Wi-Fi: o Android limitou a nova busca; mostrando o ultimo resultado guardado.");
                wifiReceiver.onReceive(ctx, new Intent());
            }
        } catch (Exception e) {
            listener.onStatus("Wi-Fi: nao consegui procurar (" + e.getMessage() + ").");
        }
    }

    private int frequencyToChannel(int freq) {
        if (freq >= 2412 && freq <= 2472) return (freq - 2407) / 5;
        if (freq == 2484) return 14;
        if (freq >= 5000 && freq <= 5900) return (freq - 5000) / 5;
        if (freq >= 5955 && freq <= 7115) return (freq - 5950) / 5;
        return -1;
    }

    // ---------------- Bluetooth ----------------

    @SuppressLint("MissingPermission")
    private void scanBluetooth() {
        try {
            BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
            if (adapter == null) {
                listener.onStatus("Bluetooth: este aparelho nao tem Bluetooth.");
                return;
            }
            if (!adapter.isEnabled()) {
                listener.onStatus("Bluetooth desligado: liga o Bluetooth para eu reconhecer fones, caixas, controles etc.");
                return;
            }
            try {
                Set<BluetoothDevice> bonded = adapter.getBondedDevices();
                if (bonded != null) {
                    for (BluetoothDevice dev : bonded) {
                        DeviceItem d = new DeviceItem();
                        d.id = "bt:" + dev.getAddress();
                        String name = safeBtName(dev);
                        d.name = name.isEmpty() ? "(Bluetooth pareado sem nome)" : name;
                        d.kind = classifyByName(name, "Aparelho Bluetooth pareado");
                        d.source = "Bluetooth";
                        d.address = dev.getAddress();
                        d.mac = dev.getAddress();
                        d.paired = true;
                        upsert(d);
                    }
                }
            } catch (SecurityException e) {
                listener.onStatus("Bluetooth: falta permissao de dispositivos proximos.");
            }

            bleScanner = adapter.getBluetoothLeScanner();
            if (bleScanner == null) return;
            if (bleCallback != null) {
                try {
                    bleScanner.stopScan(bleCallback);
                } catch (Exception ignored) {
                }
            }
            bleCallback = new ScanCallback() {
                @Override
                public void onScanResult(int callbackType, android.bluetooth.le.ScanResult result) {
                    BluetoothDevice dev = result.getDevice();
                    String name = "";
                    try {
                        if (result.getScanRecord() != null
                                && result.getScanRecord().getDeviceName() != null) {
                            name = result.getScanRecord().getDeviceName();
                        }
                        if (name.isEmpty()) name = safeBtName(dev);
                    } catch (Exception ignored) {
                    }
                    DeviceItem d = new DeviceItem();
                    d.id = "bt:" + dev.getAddress();
                    d.name = name.isEmpty() ? "(Bluetooth sem nome)" : name;
                    d.kind = classifyByName(name, "Aparelho Bluetooth LE");
                    d.source = "Bluetooth";
                    d.address = dev.getAddress();
                    d.mac = dev.getAddress();
                    d.rssi = result.getRssi();
                    d.hidden = name.isEmpty();
                    if (name.isEmpty()) {
                        d.detail = "Anuncia sem nome. Alguns aparelhos trocam o endereco (MAC aleatorio) "
                                + "por privacidade; o sinal ajuda a saber se esta perto.";
                    }
                    upsert(d);
                }

                @Override
                public void onScanFailed(int errorCode) {
                    listener.onStatus("Bluetooth LE: busca falhou (codigo " + errorCode + ").");
                }
            };
            bleScanner.startScan(bleCallback);
            new Thread(() -> {
                try {
                    Thread.sleep(15000);
                    if (bleScanner != null && bleCallback != null) bleScanner.stopScan(bleCallback);
                } catch (Exception ignored) {
                }
            }).start();
        } catch (Exception e) {
            listener.onStatus("Bluetooth: nao consegui procurar (" + e.getMessage() + ").");
        }
    }

    @SuppressLint("MissingPermission")
    private String safeBtName(BluetoothDevice dev) {
        try {
            String n = dev.getName();
            return n == null ? "" : n;
        } catch (Exception e) {
            return "";
        }
    }

    // ---------------- mDNS / Bonjour ----------------

    private void scanNsd() {
        try {
            NsdManager nsd = (NsdManager) ctx.getSystemService(Context.NSD_SERVICE);
            if (nsd == null) return;
            for (String type : NSD_TYPES) {
                NsdManager.DiscoveryListener listenerNsd = new NsdManager.DiscoveryListener() {
                    @Override
                    public void onDiscoveryStarted(String serviceType) {
                    }

                    @Override
                    public void onServiceFound(NsdServiceInfo info) {
                        resolveQueue.add(info);
                        drainResolveQueue(nsd);
                    }

                    @Override
                    public void onServiceLost(NsdServiceInfo info) {
                    }

                    @Override
                    public void onDiscoveryStopped(String serviceType) {
                    }

                    @Override
                    public void onStartDiscoveryFailed(String serviceType, int errorCode) {
                    }

                    @Override
                    public void onStopDiscoveryFailed(String serviceType, int errorCode) {
                    }
                };
                nsdListeners.add(listenerNsd);
                try {
                    nsd.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listenerNsd);
                } catch (Exception ignored) {
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void drainResolveQueue(NsdManager nsd) {
        if (resolving) return;
        NsdServiceInfo next = resolveQueue.poll();
        if (next == null) return;
        resolving = true;
        try {
            nsd.resolveService(next, new NsdManager.ResolveListener() {
                @Override
                public void onResolveFailed(NsdServiceInfo info, int errorCode) {
                    resolving = false;
                    drainResolveQueue(nsd);
                }

                @Override
                public void onServiceResolved(NsdServiceInfo info) {
                    resolving = false;
                    try {
                        InetAddress host = info.getHost();
                        String ip = host == null ? "" : host.getHostAddress();
                        DeviceItem d = new DeviceItem();
                        d.id = ip.isEmpty() ? "mdns:" + info.getServiceName() + info.getServiceType()
                                : "lan:" + ip;
                        d.name = info.getServiceName();
                        d.address = ip;
                        d.source = "Rede da casa (mDNS)";
                        d.services.add(info.getServiceType() + ":" + info.getPort());
                        d.ports.add(info.getPort());
                        d.kind = classifyByService(info.getServiceType(), info.getServiceName());
                        if (info.getPort() == 80 || info.getPort() == 8080) {
                            d.webUrl = "http://" + ip + (info.getPort() == 80 ? "" : ":" + info.getPort());
                        }
                        upsert(d);
                    } catch (Exception ignored) {
                    }
                    drainResolveQueue(nsd);
                }
            });
        } catch (Exception e) {
            resolving = false;
        }
    }

    // ---------------- SSDP / UPnP / DLNA ----------------

    private void scanSsdp() {
        MulticastSocket socket = null;
        try {
            WifiManager wifi = (WifiManager) ctx.getSystemService(Context.WIFI_SERVICE);
            if (wifi != null) {
                multicastLock = wifi.createMulticastLock("korvil-controle");
                multicastLock.setReferenceCounted(true);
                multicastLock.acquire();
            }
            socket = new MulticastSocket();
            socket.setSoTimeout(1200);
            String[] searches = {
                    "ssdp:all",
                    "urn:schemas-upnp-org:device:MediaRenderer:1",
                    "urn:dial-multiscreen-org:service:dial:1",
                    "urn:schemas-upnp-org:device:InternetGatewayDevice:1"
            };
            InetAddress group = InetAddress.getByName("239.255.255.250");
            for (String st : searches) {
                String msg = "M-SEARCH * HTTP/1.1\r\n"
                        + "HOST: 239.255.255.250:1900\r\n"
                        + "MAN: \"ssdp:discover\"\r\n"
                        + "MX: 2\r\n"
                        + "ST: " + st + "\r\n\r\n";
                byte[] bytes = msg.getBytes(StandardCharsets.UTF_8);
                socket.send(new DatagramPacket(bytes, bytes.length, group, 1900));
            }
            long deadline = System.currentTimeMillis() + 4500;
            Set<String> seenLocations = new HashSet<>();
            byte[] buf = new byte[4096];
            while (System.currentTimeMillis() < deadline) {
                DatagramPacket packet = new DatagramPacket(buf, buf.length);
                try {
                    socket.receive(packet);
                } catch (Exception timeout) {
                    break;
                }
                String text = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8);
                String location = header(text, "LOCATION");
                String server = header(text, "SERVER");
                String st = header(text, "ST");
                String ip = packet.getAddress().getHostAddress();
                if (!location.isEmpty() && seenLocations.add(location)) {
                    describeUpnp(location, ip, server, st);
                } else {
                    DeviceItem d = new DeviceItem();
                    d.id = "lan:" + ip;
                    d.name = ip;
                    d.address = ip;
                    d.source = "Rede da casa (UPnP)";
                    d.kind = classifyByName(server + " " + st, "Aparelho UPnP/DLNA");
                    d.detail = (server.isEmpty() ? "" : "Servidor: " + server + "\n")
                            + (st.isEmpty() ? "" : "Tipo UPnP: " + st);
                    upsert(d);
                }
            }
        } catch (Exception e) {
            listener.onStatus("UPnP/DLNA: nao consegui procurar (" + e.getMessage() + ").");
        } finally {
            if (socket != null) socket.close();
        }
    }

    private String header(String text, String name) {
        for (String line : text.split("\r\n")) {
            int idx = line.indexOf(':');
            if (idx > 0 && line.substring(0, idx).trim().equalsIgnoreCase(name)) {
                return line.substring(idx + 1).trim();
            }
        }
        return "";
    }

    private void describeUpnp(String location, String ip, String server, String st) {
        DeviceItem d = new DeviceItem();
        d.id = "lan:" + ip;
        d.name = ip;
        d.address = ip;
        d.source = "Rede da casa (UPnP/DLNA)";
        d.kind = "Aparelho UPnP/DLNA";
        try {
            String xml = httpGet(location, 2500);
            String friendly = tag(xml, "friendlyName");
            String manufacturer = tag(xml, "manufacturer");
            String model = tag(xml, "modelName");
            String deviceType = tag(xml, "deviceType");
            if (!friendly.isEmpty()) d.name = friendly;
            d.kind = classifyByName(friendly + " " + manufacturer + " " + model + " " + deviceType + " " + st,
                    deviceType.contains("MediaRenderer") ? "TV/caixa DLNA (MediaRenderer)"
                            : deviceType.contains("InternetGatewayDevice") ? "Roteador da casa"
                            : "Aparelho UPnP/DLNA");
            StringBuilder detail = new StringBuilder();
            if (!manufacturer.isEmpty()) detail.append("Fabricante: ").append(manufacturer).append("\n");
            if (!model.isEmpty()) detail.append("Modelo: ").append(model).append("\n");
            if (!deviceType.isEmpty()) detail.append("Tipo UPnP: ").append(deviceType).append("\n");
            if (!server.isEmpty()) detail.append("Servidor: ").append(server);
            d.detail = detail.toString().trim();
            d.dlnaAvTransportUrl = controlUrl(location, xml, "AVTransport");
            d.dlnaRenderingUrl = controlUrl(location, xml, "RenderingControl");
            URL u = new URL(location);
            d.ports.add(u.getPort() == -1 ? 80 : u.getPort());
            d.webUrl = "http://" + ip + (u.getPort() == -1 || u.getPort() == 80 ? "" : ":" + u.getPort());
        } catch (Exception e) {
            d.detail = "Respondeu UPnP, mas nao abriu a descricao: " + e.getMessage();
        }
        upsert(d);
    }

    private String tag(String xml, String name) {
        Matcher m = Pattern.compile("<" + name + ">(.*?)</" + name + ">",
                Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(xml);
        return m.find() ? m.group(1).trim() : "";
    }

    private String controlUrl(String location, String xml, String service) {
        try {
            Matcher m = Pattern.compile(
                    "<service>.*?<serviceType>urn:schemas-upnp-org:service:" + service
                            + ":\\d+</serviceType>.*?<controlURL>(.*?)</controlURL>.*?</service>",
                    Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(xml);
            if (!m.find()) return "";
            String control = m.group(1).trim();
            return new URL(new URL(location), control).toString();
        } catch (Exception e) {
            return "";
        }
    }

    private String httpGet(String url, int timeoutMs) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(timeoutMs);
        c.setReadTimeout(timeoutMs);
        c.setRequestProperty("User-Agent", "KORVIL-Controle/1.0");
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
            char[] buf = new char[4096];
            int n;
            while ((n = br.read(buf)) > 0 && sb.length() < 200000) sb.append(buf, 0, n);
        }
        return sb.toString();
    }

    // ---------------- Tuya / Steck (anuncio UDP) ----------------

    private void listenTuya() {
        for (int port : new int[]{6666, 6667}) {
            DatagramSocket socket = null;
            try {
                socket = new DatagramSocket(port);
                socket.setSoTimeout(2500);
                byte[] buf = new byte[2048];
                long deadline = System.currentTimeMillis() + 2500;
                while (System.currentTimeMillis() < deadline) {
                    DatagramPacket packet = new DatagramPacket(buf, buf.length);
                    try {
                        socket.receive(packet);
                    } catch (Exception timeout) {
                        break;
                    }
                    String ip = packet.getAddress().getHostAddress();
                    DeviceItem d = new DeviceItem();
                    d.id = "lan:" + ip;
                    d.name = ip;
                    d.address = ip;
                    d.source = "Rede da casa (anuncio Tuya)";
                    d.kind = "Provavel aparelho Tuya/Steck (lampada, plugue, interruptor...)";
                    d.ports.add(6668);
                    d.detail = "Anunciou na porta UDP " + port + ", tipico de Tuya/Smart Life/Steck.";
                    upsert(d);
                }
            } catch (Exception ignored) {
                // Porta ocupada ou sem anuncio: a varredura de portas 6668 cobre.
            } finally {
                if (socket != null) socket.close();
            }
        }
    }

    // ---------------- Varredura da rede da casa ----------------

    private void scanLan() {
        String prefix = localSubnetPrefix();
        if (prefix == null) {
            listener.onStatus("Rede da casa: nao achei uma rede Wi-Fi/cabo ativa para varrer. "
                    + "Conecta no Wi-Fi da casa e procura de novo.");
            return;
        }
        listener.onStatus("Rede da casa: varrendo " + prefix + "0/24 (so a tua rede)...");
        Map<String, String> arp = readArp();
        ExecutorService pool = Executors.newFixedThreadPool(48);
        List<String> candidates = Collections.synchronizedList(new ArrayList<>());
        for (int i = 1; i <= 254; i++) {
            final String ip = prefix + i;
            pool.submit(() -> {
                boolean alive = false;
                Set<Integer> open = new HashSet<>();
                try {
                    if (InetAddress.getByName(ip).isReachable(220)) alive = true;
                } catch (Exception ignored) {
                }
                for (int port : QUICK_PORTS) {
                    if (portOpen(ip, port, 170)) {
                        open.add(port);
                        alive = true;
                    }
                }
                if (arp.containsKey(ip)) alive = true;
                if (alive) {
                    candidates.add(ip);
                    DeviceItem d = new DeviceItem();
                    d.id = "lan:" + ip;
                    d.name = ip;
                    d.address = ip;
                    d.source = "Rede da casa";
                    d.ports.addAll(open);
                    if (arp.containsKey(ip)) d.mac = arp.get(ip);
                    d.kind = classifyByPorts(open, "");
                    if (open.contains(80)) d.webUrl = "http://" + ip;
                    else if (open.contains(8080)) d.webUrl = "http://" + ip + ":8080";
                    upsert(d);
                }
            });
        }
        pool.shutdown();
        try {
            pool.awaitTermination(35, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
        }

        // Segunda passada: portas completas + nome/painel web dos que responderam.
        ExecutorService pool2 = Executors.newFixedThreadPool(24);
        for (String ip : new ArrayList<>(candidates)) {
            pool2.submit(() -> enrichLanDevice(ip));
        }
        pool2.shutdown();
        try {
            pool2.awaitTermination(35, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
        }
        listener.onStatus("Rede da casa: " + candidates.size() + " endereco(s) responderam em " + prefix + "0/24.");
    }

    private void enrichLanDevice(String ip) {
        DeviceItem d = new DeviceItem();
        d.id = "lan:" + ip;
        d.name = ip;
        d.address = ip;
        d.source = "Rede da casa";
        for (int port : ALL_PORTS) {
            if (portOpen(ip, port, 220)) d.ports.add(port);
        }
        String banner = "";
        if (d.ports.contains(80) || d.ports.contains(8080)) {
            int port = d.ports.contains(80) ? 80 : 8080;
            d.webUrl = "http://" + ip + (port == 80 ? "" : ":" + port);
            banner = httpBanner(d.webUrl);
            String title = tag(banner, "title");
            if (!title.isEmpty() && title.length() < 80) d.name = title;
        }
        d.kind = classifyByPorts(d.ports, banner);
        if (!banner.isEmpty()) {
            String server = "";
            for (String line : banner.split("\n")) {
                if (line.toLowerCase().startsWith("server:")) server = line.trim();
            }
            if (!server.isEmpty()) d.detail = server;
        }
        upsert(d);
    }

    private String httpBanner(String url) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(1500);
            c.setReadTimeout(1500);
            c.setInstanceFollowRedirects(false);
            c.setRequestProperty("User-Agent", "KORVIL-Controle/1.0");
            StringBuilder sb = new StringBuilder();
            String server = c.getHeaderField("Server");
            if (server != null) sb.append("Server: ").append(server).append("\n");
            try (BufferedReader br = new BufferedReader(new InputStreamReader(
                    c.getResponseCode() >= 400 ? c.getErrorStream() : c.getInputStream(),
                    StandardCharsets.UTF_8))) {
                char[] buf = new char[2048];
                int n;
                while ((n = br.read(buf)) > 0 && sb.length() < 12000) sb.append(buf, 0, n);
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private boolean portOpen(String ip, int port, int timeoutMs) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(ip, port), timeoutMs);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private String localSubnetPrefix() {
        try {
            WifiManager wifi = (WifiManager) ctx.getSystemService(Context.WIFI_SERVICE);
            if (wifi != null) {
                DhcpInfo dhcp = wifi.getDhcpInfo();
                if (dhcp != null && dhcp.ipAddress != 0) {
                    int ip = dhcp.ipAddress;
                    return (ip & 0xFF) + "." + ((ip >> 8) & 0xFF) + "." + ((ip >> 16) & 0xFF) + ".";
                }
            }
        } catch (Exception ignored) {
        }
        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            while (ifaces.hasMoreElements()) {
                NetworkInterface ni = ifaces.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && addr.isSiteLocalAddress()) {
                        String host = addr.getHostAddress();
                        int last = host.lastIndexOf('.');
                        if (last > 0) return host.substring(0, last + 1);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private Map<String, String> readArp() {
        Map<String, String> map = new HashMap<>();
        try (BufferedReader br = new BufferedReader(new FileReader("/proc/net/arp"))) {
            String line;
            boolean first = true;
            while ((line = br.readLine()) != null) {
                if (first) {
                    first = false;
                    continue;
                }
                String[] parts = line.trim().split("\\s+");
                if (parts.length >= 4 && parts[3].matches("([0-9a-fA-F]{2}:){5}[0-9a-fA-F]{2}")
                        && !parts[3].equals("00:00:00:00:00:00")) {
                    map.put(parts[0], parts[3].toUpperCase());
                }
            }
        } catch (Exception ignored) {
        }
        return map;
    }

    // ---------------- Classificacao ----------------

    static String classifyByName(String text, String fallback) {
        String t = text == null ? "" : text.toLowerCase();
        if (t.contains("echo") || t.contains("alexa")) return "Alexa / Echo";
        if (t.contains("chromecast")) return "Chromecast";
        if (t.contains("android tv") || t.contains("google tv") || t.contains("bravia")) return "Android TV / Google TV";
        if (t.contains("apple tv")) return "Apple TV";
        if (t.contains("homepod")) return "HomePod";
        if (t.contains("sonos")) return "Caixa de som Sonos";
        if (t.contains("hue")) return "Philips Hue";
        if (t.contains("shelly")) return "Shelly (rele/interruptor)";
        if (t.contains("tuya") || t.contains("steck") || t.contains("smart life")) return "Provavel Tuya/Steck";
        if (t.contains("lamp") || t.contains("bulb") || t.contains("luz")) return "Lampada inteligente";
        if (t.contains("plug") || t.contains("tomada") || t.contains("socket")) return "Plugue/tomada inteligente";
        if (t.contains("camera") || t.contains("ipcam") || t.contains("hikvision") || t.contains("dahua")) return "Camera IP";
        if (t.contains("printer") || t.contains("impressora") || t.contains("epson") || t.contains("canon")) return "Impressora";
        if (t.contains("tv") || t.contains("samsung") || t.contains("lg ") || t.contains("philips")) return "TV / aparelho de TV";
        if (t.contains("router") || t.contains("roteador") || t.contains("gateway")) return "Roteador da casa";
        if (t.contains("airpods") || t.contains("buds") || t.contains("headphone") || t.contains("fone")) return "Fone Bluetooth";
        if (t.contains("speaker") || t.contains("caixa") || t.contains("soundbar")) return "Caixa de som / soundbar";
        if (t.contains("watch") || t.contains("band") || t.contains("relogio")) return "Relogio/pulseira Bluetooth";
        if (t.contains("keyboard") || t.contains("teclado")) return "Teclado Bluetooth";
        if (t.contains("mouse")) return "Mouse Bluetooth";
        if (t.contains("gamepad") || t.contains("controller") || t.contains("controle")) return "Controle Bluetooth";
        return fallback;
    }

    private String classifyByService(String type, String name) {
        String byName = classifyByName(name, "");
        if (!byName.isEmpty()) return byName;
        switch (type) {
            case "_googlecast._tcp.": case "_googlecast._tcp": return "Chromecast / Android TV (Cast)";
            case "_airplay._tcp.": case "_airplay._tcp": return "AirPlay (Apple TV/TV compativel)";
            case "_raop._tcp.": case "_raop._tcp": return "AirPlay audio";
            case "_spotify-connect._tcp.": case "_spotify-connect._tcp": return "Caixa/TV com Spotify Connect";
            case "_hap._tcp.": case "_hap._tcp": return "HomeKit (Apple Casa)";
            case "_mqtt._tcp.": case "_mqtt._tcp": return "Servidor MQTT (automacao)";
            case "_printer._tcp.": case "_printer._tcp":
            case "_ipp._tcp.": case "_ipp._tcp": return "Impressora";
            case "_smb._tcp.": case "_smb._tcp": return "Computador/NAS (arquivos SMB)";
            case "_androidtvremote._tcp.": case "_androidtvremote._tcp":
            case "_androidtvremote2._tcp.": case "_androidtvremote2._tcp": return "Android TV (controle remoto)";
            case "_sonos._tcp.": case "_sonos._tcp": return "Caixa de som Sonos";
            case "_hue._tcp.": case "_hue._tcp": return "Philips Hue";
            case "_shelly._tcp.": case "_shelly._tcp": return "Shelly (rele/interruptor)";
            case "_esphomelib._tcp.": case "_esphomelib._tcp": return "ESPHome (automacao)";
            case "_adb-tls-connect._tcp.": case "_adb-tls-connect._tcp": return "Android com depuracao sem fio (ADB)";
            case "_http._tcp.": case "_http._tcp": return "Aparelho com painel web";
            case "_https._tcp.": case "_https._tcp": return "Aparelho com painel web seguro";
            default: return "Aparelho da rede da casa";
        }
    }

    private String classifyByPorts(Set<Integer> ports, String banner) {
        String byBanner = classifyByName(banner, "");
        if (!byBanner.isEmpty()) return byBanner;
        if (ports.contains(6668)) return "Provavel aparelho Tuya/Steck (lampada, plugue, interruptor...)";
        if (ports.contains(8008) || ports.contains(8009)) return "Chromecast / Android TV (Cast)";
        if (ports.contains(7000)) return "AirPlay (Apple TV/TV compativel)";
        if (ports.contains(554) || ports.contains(37777)) return "Camera IP (RTSP)";
        if (ports.contains(8123)) return "Home Assistant (central da casa)";
        if (ports.contains(1883) || ports.contains(8883)) return "Servidor MQTT (automacao)";
        if (ports.contains(32400)) return "Servidor Plex (filmes)";
        if (ports.contains(9100)) return "Impressora";
        if (ports.contains(5555)) return "Android/TV Box com ADB aberto";
        if (ports.contains(53) && ports.contains(80)) return "Provavel roteador da casa";
        if (ports.contains(80) || ports.contains(8080) || ports.contains(443)) return "Aparelho com painel web";
        if (ports.contains(22)) return "Computador/servidor (SSH)";
        return "Aparelho da rede da casa";
    }
}
