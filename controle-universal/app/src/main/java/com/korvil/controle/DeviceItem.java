package com.korvil.controle;

import java.util.LinkedHashSet;
import java.util.Set;

/** Um aparelho ou rede encontrados na procura automatica. */
public class DeviceItem {
    public String id = "";
    public String name = "";
    public String kind = "Aparelho desconhecido";
    public String source = "";       // Wi-Fi, Bluetooth, Rede da casa, DLNA...
    public String address = "";      // IP, BSSID ou MAC Bluetooth
    public String mac = "";
    public String detail = "";
    public int rssi = Integer.MIN_VALUE;
    public final Set<Integer> ports = new LinkedHashSet<>();
    public final Set<String> services = new LinkedHashSet<>();
    public String dlnaAvTransportUrl = "";
    public String dlnaRenderingUrl = "";
    public String webUrl = "";
    public boolean paired = false;
    public boolean hidden = false;
    public long lastSeen = System.currentTimeMillis();

    public String title() {
        String n = (name == null || name.trim().isEmpty()) ? "(sem nome)" : name.trim();
        return n;
    }

    public String subtitle() {
        StringBuilder sb = new StringBuilder();
        sb.append(kind);
        if (!source.isEmpty()) sb.append("  •  ").append(source);
        if (!address.isEmpty()) sb.append("  •  ").append(address);
        if (rssi != Integer.MIN_VALUE) sb.append("  •  sinal ").append(rssi).append(" dBm");
        if (!ports.isEmpty()) sb.append("  •  portas ").append(ports);
        return sb.toString();
    }

    public String controlMethod() {
        if (!dlnaAvTransportUrl.isEmpty() || !dlnaRenderingUrl.isEmpty()) {
            return "DLNA/UPnP (play, pausa, parar e volume quando o aparelho aceita)";
        }
        if (source.contains("Bluetooth")) {
            return "Bluetooth: reconhecer, parear e listar servicos BLE; comando depende do protocolo do aparelho";
        }
        if (source.contains("Wi-Fi")) {
            return "Rede Wi-Fi: e um roteador/ponto de acesso, nao um aparelho para ligar/desligar por aqui";
        }
        String k = kind.toLowerCase();
        if (k.contains("tuya") || k.contains("steck")) {
            return "Provavel Tuya/Steck: precisa da chave local do aparelho ou de uma ponte (Home Assistant/Tuya) para controlar de verdade";
        }
        if (k.contains("chromecast") || k.contains("android tv") || k.contains("google tv")) {
            return "Chromecast/Android TV reconhecido; controle completo pede o protocolo Cast/Android TV Remote (proxima ponte)";
        }
        if (k.contains("airplay") || k.contains("apple")) {
            return "AirPlay/Apple reconhecido; controle pede protocolo Apple (proxima ponte)";
        }
        if (k.contains("alexa") || k.contains("echo")) {
            return "Alexa/Echo reconhecida; controlar por aqui pede rotina/webhook ou ponte na conta Amazon";
        }
        if (!webUrl.isEmpty()) {
            return "Painel web no aparelho + comando web personalizado (URL) se ele aceitar";
        }
        if (!mac.isEmpty()) {
            return "Wake-on-LAN para acordar/ligar (se ativado no aparelho) + comando web personalizado";
        }
        return "Reconhecido; controle depende do protocolo dele (web, DLNA, infravermelho ou ponte)";
    }

    public String fullDetail() {
        StringBuilder sb = new StringBuilder();
        sb.append(title()).append("\n");
        sb.append("Tipo provavel: ").append(kind).append("\n");
        if (!source.isEmpty()) sb.append("Encontrado por: ").append(source).append("\n");
        if (!address.isEmpty()) sb.append("Endereco: ").append(address).append("\n");
        if (!mac.isEmpty() && !mac.equals(address)) sb.append("MAC: ").append(mac).append("\n");
        if (rssi != Integer.MIN_VALUE) sb.append("Sinal: ").append(rssi).append(" dBm\n");
        if (hidden) sb.append("Nome oculto: o Android ve que a rede existe, mas nao revela o nome nem a senha.\n");
        if (paired) sb.append("Ja pareado neste aparelho.\n");
        if (!ports.isEmpty()) sb.append("Portas abertas: ").append(ports).append("\n");
        if (!services.isEmpty()) sb.append("Servicos: ").append(services).append("\n");
        if (!detail.isEmpty()) sb.append(detail).append("\n");
        sb.append("\nComo controla: ").append(controlMethod());
        return sb.toString();
    }
}
