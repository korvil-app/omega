package com.korvil.omega;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URL;
import java.net.URLDecoder;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Conexão nativa da Box: serviço sempre ativo (volta ao religar),
 * estado online/offline, fila persistente e servidor local na rede
 * de casa para o celular/computador abrirem estado, fila, configurações
 * e o espelho da tela. Online ou offline ela continua ligada; quando
 * a internet volta, confere e a fila anda pelo celular que publica.
 * A chave do aplicativo não fica aqui dentro: quem publica nos
 * repositórios é o celular/computador dele, já ativado.
 */
public class ConexaoBox extends Service {

    public static final int PORTA = 8090;
    private static final String CANAL = "conexao-box";

    public static volatile boolean online = false;
    public static volatile long ultimoOnline = 0;
    public static volatile byte[] quadroEspelho = null;
    public static volatile long quadroEspelhoEm = 0;

    private FilaBox fila;
    private ServerSocket server;
    private Thread threadServidor;
    private volatile boolean rodando;
    private PowerManager.WakeLock wakeLock;
    private WifiManager.WifiLock wifiLock;
    private ConnectivityManager.NetworkCallback callbackRede;
    private volatile boolean hotspotAtivo = false;
    private volatile String hotspotNome = null;
    private WifiManager.LocalOnlyHotspotReservation reservaHotspot;
    private NsdManager gerenteAnuncio;
    private NsdManager.RegistrationListener ouvinteAnuncio;

    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("omega", MODE_PRIVATE);
    }

    /** Código da ponte: nasce uma vez, fica salvo, mostrado na tela da Box. */
    public static String codigo(Context c) {
        SharedPreferences p = prefs(c);
        String codigo = p.getString("codigo_ponte", null);
        if (codigo == null) {
            codigo = String.format(Locale.US, "%06d",
                    new SecureRandom().nextInt(1000000));
            p.edit().putString("codigo_ponte", codigo).apply();
        }
        return codigo;
    }

    public static void ligar(Context c) {
        Intent i = new Intent(c, ConexaoBox.class);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
        else c.startService(i);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        fila = new FilaBox(this);
        codigo(this);
        criarCanal();
        startForeground(7, notificacao());
        segurarLigado();
        vigiarRede();
        iniciarServidor();
        anunciarNaRede();
        responderDescoberta();
        cuidarHotspotReserva();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        segurarLigado();
        if (!rodando) iniciarServidor();
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        rodando = false;
        try {
            if (server != null) server.close();
        } catch (Exception ignored) {
        }
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    getSystemService(CONNECTIVITY_SERVICE);
            if (cm != null && callbackRede != null) {
                cm.unregisterNetworkCallback(callbackRede);
            }
        } catch (Exception ignored) {
        }
        try {
            if (gerenteAnuncio != null && ouvinteAnuncio != null) {
                gerenteAnuncio.unregisterService(ouvinteAnuncio);
            }
        } catch (Exception ignored) {
        }
        soltarLigado();
        super.onDestroy();
    }

    private void criarCanal() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager)
                    getSystemService(NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(CANAL) == null) {
                nm.createNotificationChannel(new NotificationChannel(
                        CANAL, "Conexão da Box",
                        NotificationManager.IMPORTANCE_LOW));
            }
        }
    }

    private Notification notificacao() {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CANAL)
                : new Notification.Builder(this);
        String ip = ReceberArquivos.enderecoLocal();
        return b.setContentTitle("Ômega — Box conectada")
                .setContentText(ip == null ? "Ponte local ativa"
                        : "Celular: http://" + ip + ":" + PORTA)
                .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                .setOngoing(true)
                .build();
    }

    /** Sempre ligada: processador e Wi-Fi acordados enquanto ele quiser. */
    private void segurarLigado() {
        boolean manter = prefs(this).getBoolean("manter_ligado", true);
        try {
            if (manter && wakeLock == null) {
                PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
                wakeLock = pm.newWakeLock(
                        PowerManager.PARTIAL_WAKE_LOCK, "omega:conexao-box");
                wakeLock.setReferenceCounted(false);
                wakeLock.acquire();
            }
            if (manter && wifiLock == null) {
                WifiManager wm = (WifiManager) getApplicationContext()
                        .getSystemService(WIFI_SERVICE);
                if (wm != null) {
                    wifiLock = wm.createWifiLock(
                            WifiManager.WIFI_MODE_FULL_HIGH_PERF, "omega:box");
                    wifiLock.setReferenceCounted(false);
                    wifiLock.acquire();
                }
            }
            if (!manter) soltarLigado();
        } catch (Exception ignored) {
        }
    }

    private void soltarLigado() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        } catch (Exception ignored) {
        }
        try {
            if (wifiLock != null && wifiLock.isHeld()) wifiLock.release();
        } catch (Exception ignored) {
        }
        wakeLock = null;
        wifiLock = null;
    }

    private void vigiarRede() {
        atualizarOnline();
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    getSystemService(CONNECTIVITY_SERVICE);
            if (cm == null) return;
            callbackRede = new ConnectivityManager.NetworkCallback() {
                @Override
                public void onAvailable(Network network) {
                    atualizarOnline();
                    conferirInternet();
                    cuidarHotspotReserva();
                }

                @Override
                public void onLost(Network network) {
                    atualizarOnline();
                    cuidarHotspotReserva();
                }
            };
            cm.registerDefaultNetworkCallback(callbackRede);
        } catch (Exception ignored) {
        }
    }

    private void atualizarOnline() {
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    getSystemService(CONNECTIVITY_SERVICE);
            Network rede = cm == null ? null : cm.getActiveNetwork();
            NetworkCapabilities cap = rede == null ? null
                    : cm.getNetworkCapabilities(rede);
            online = cap != null && cap.hasCapability(
                    NetworkCapabilities.NET_CAPABILITY_INTERNET);
            if (online) ultimoOnline = System.currentTimeMillis();
        } catch (Exception ignored) {
            online = false;
        }
    }

    /** Internet voltou: confere de verdade no repositório, sem chave. */
    private void conferirInternet() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(
                            "https://raw.githubusercontent.com/korvil-app/omega"
                                    + "/main/apk/version.json").openConnection();
                    c.setConnectTimeout(6000);
                    c.setReadTimeout(6000);
                    if (c.getResponseCode() == 200) {
                        online = true;
                        ultimoOnline = System.currentTimeMillis();
                        prefs(ConexaoBox.this).edit()
                                .putLong("ultimo_online", ultimoOnline).apply();
                    }
                    c.disconnect();
                } catch (Exception ignored) {
                }
            }
        }).start();
    }

    private synchronized void iniciarServidor() {
        if (rodando) return;
        rodando = true;
        threadServidor = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    server = new ServerSocket(PORTA);
                    while (rodando) {
                        final Socket socket = server.accept();
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                atender(socket);
                            }
                        }).start();
                    }
                } catch (Exception ignored) {
                    rodando = false;
                }
            }
        });
        threadServidor.setDaemon(true);
        threadServidor.start();
    }


    /** A Box se anuncia na rede de casa para aparecer na seleção
     *  do celular/computador: serviço mDNS _korvil-box._tcp. */
    private void anunciarNaRede() {
        try {
            gerenteAnuncio = (NsdManager) getSystemService(NSD_SERVICE);
            if (gerenteAnuncio == null) return;
            NsdServiceInfo info = new NsdServiceInfo();
            info.setServiceName("KORVIL Box");
            info.setServiceType("_korvil-box._tcp.");
            info.setPort(PORTA);
            if (Build.VERSION.SDK_INT >= 21) {
                info.setAttribute("app", "omega");
                info.setAttribute("caminho", "/");
                info.setAttribute("espelho", "/espelho");
            }
            ouvinteAnuncio = new NsdManager.RegistrationListener() {
                @Override public void onServiceRegistered(NsdServiceInfo i) {}
                @Override public void onRegistrationFailed(NsdServiceInfo i, int e) {}
                @Override public void onServiceUnregistered(NsdServiceInfo i) {}
                @Override public void onUnregistrationFailed(NsdServiceInfo i, int e) {}
            };
            gerenteAnuncio.registerService(info,
                    NsdManager.PROTOCOL_DNS_SD, ouvinteAnuncio);
        } catch (Exception ignored) {
        }
    }

    /** Descoberta simples: quem gritar KORVIL-BOX? na rede local
     *  recebe de volta nome, endereço e porta para selecionar. */
    private void responderDescoberta() {
        Thread fio = new Thread(new Runnable() {
            @Override
            public void run() {
                java.net.DatagramSocket socket = null;
                try {
                    socket = new java.net.DatagramSocket(8091);
                    socket.setBroadcast(true);
                    byte[] buffer = new byte[256];
                    while (rodando) {
                        java.net.DatagramPacket pacote =
                                new java.net.DatagramPacket(buffer, buffer.length);
                        socket.receive(pacote);
                        String pedido = new String(pacote.getData(), 0,
                                pacote.getLength(), "UTF-8").trim();
                        if (!pedido.startsWith("KORVIL-BOX?")) continue;
                        JSONObject r = new JSONObject();
                        r.put("nome", "KORVIL Box");
                        r.put("app", "omega");
                        r.put("endereco", ReceberArquivos.enderecoLocal());
                        r.put("porta", PORTA);
                        r.put("online", online);
                        byte[] resposta = r.toString().getBytes("UTF-8");
                        socket.send(new java.net.DatagramPacket(resposta,
                                resposta.length, pacote.getAddress(),
                                pacote.getPort()));
                    }
                } catch (Exception ignored) {
                } finally {
                    if (socket != null) socket.close();
                }
            }
        });
        fio.setDaemon(true);
        fio.start();
    }


    /**
     * Hotspot reserva direta: só sobe quando o Wi-Fi de casa some,
     * para o celular continuar achando a Box; quando o Wi-Fi volta,
     * ele desce sozinho e a conexão principal manda de novo.
     * Nunca derruba a conexão principal para ligar a reserva.
     */
    private synchronized void cuidarHotspotReserva() {
        boolean quer = prefs(this).getBoolean("hotspot_reserva", false);
        boolean temWifiCasa = false;
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    getSystemService(CONNECTIVITY_SERVICE);
            Network rede = cm == null ? null : cm.getActiveNetwork();
            NetworkCapabilities cap = rede == null ? null
                    : cm.getNetworkCapabilities(rede);
            temWifiCasa = cap != null && cap.hasTransport(
                    NetworkCapabilities.TRANSPORT_WIFI);
        } catch (Exception ignored) {
        }
        if ((!quer || temWifiCasa) && reservaHotspot != null) {
            try {
                reservaHotspot.close();
            } catch (Exception ignored) {
            }
            reservaHotspot = null;
            hotspotAtivo = false;
            hotspotNome = null;
            return;
        }
        if (!quer || temWifiCasa || reservaHotspot != null
                || Build.VERSION.SDK_INT < 26) return;
        try {
            WifiManager wm = (WifiManager) getApplicationContext()
                    .getSystemService(WIFI_SERVICE);
            if (wm == null) return;
            wm.startLocalOnlyHotspot(
                    new WifiManager.LocalOnlyHotspotCallback() {
                        @Override
                        public void onStarted(
                                WifiManager.LocalOnlyHotspotReservation r) {
                            reservaHotspot = r;
                            hotspotAtivo = true;
                            try {
                                hotspotNome = r.getWifiConfiguration().SSID;
                            } catch (Exception ignored) {
                            }
                        }

                        @Override
                        public void onStopped() {
                            reservaHotspot = null;
                            hotspotAtivo = false;
                            hotspotNome = null;
                        }

                        @Override
                        public void onFailed(int reason) {
                            reservaHotspot = null;
                            hotspotAtivo = false;
                        }
                    }, null);
        } catch (Exception ignored) {
            // Sem permissão de localização o Android recusa; o painel
            // pede uma vez e o estado mostra hotspotAtivo=false.
        }
    }

    private void atender(Socket socket) {
        try {
            socket.setSoTimeout(15000);
            InputStream in = socket.getInputStream();
            BufferedReader leitor = new BufferedReader(
                    new InputStreamReader(in, "UTF-8"));
            String linha = leitor.readLine();
            if (linha == null) return;
            String[] partes = linha.split(" ");
            String metodo = partes.length > 0 ? partes[0] : "GET";
            String caminho = partes.length > 1 ? partes[1] : "/";
            int tamanho = 0;
            String cabecalho;
            while ((cabecalho = leitor.readLine()) != null
                    && cabecalho.length() > 0) {
                if (cabecalho.toLowerCase(Locale.US)
                        .startsWith("content-length:")) {
                    tamanho = Integer.parseInt(
                            cabecalho.substring(15).trim());
                }
            }
            byte[] corpo = new byte[Math.max(0, Math.min(tamanho, 20_000_000))];
            int lidos = 0;
            while (lidos < corpo.length) {
                int n = in.read(corpo, lidos, corpo.length - lidos);
                if (n < 0) break;
                lidos += n;
            }

            String rota = caminho;
            Map<String, String> query = new HashMap<String, String>();
            int interrogacao = caminho.indexOf('?');
            if (interrogacao >= 0) {
                rota = caminho.substring(0, interrogacao);
                for (String par : caminho.substring(interrogacao + 1)
                        .split("&")) {
                    String[] kv = par.split("=", 2);
                    if (kv.length == 2) {
                        query.put(URLDecoder.decode(kv[0], "UTF-8"),
                                URLDecoder.decode(kv[1], "UTF-8"));
                    }
                }
            }

            OutputStream out = socket.getOutputStream();
            if ("GET".equals(metodo) && "/".equals(rota)) {
                responder(out, "text/html; charset=utf-8",
                        pagina().getBytes("UTF-8"));
            } else if ("GET".equals(metodo) && "/estado.json".equals(rota)) {
                responder(out, "application/json; charset=utf-8",
                        estado().toString().getBytes("UTF-8"));
            } else if ("GET".equals(metodo) && "/espelho".equals(rota)) {
                responder(out, "text/html; charset=utf-8",
                        paginaEspelho().getBytes("UTF-8"));
            } else if ("GET".equals(metodo) && "/espelho.jpg".equals(rota)) {
                if (quadroEspelho == null) {
                    responderTexto(out, 404, "Espelho ainda não ativado na Box.");
                } else {
                    responder(out, "image/jpeg", quadroEspelho);
                }
            } else if ("GET".equals(metodo) && "/fila".equals(rota)) {
                responder(out, "application/json; charset=utf-8",
                        listaFila().toString().getBytes("UTF-8"));
            } else if ("GET".equals(metodo) && rota.startsWith("/fila/")) {
                byte[] dados = fila.ler(rota.substring(6));
                if (dados == null) responderTexto(out, 404, "Não achei na fila.");
                else responder(out, "application/octet-stream", dados);
            } else if ("POST".equals(metodo)) {
                if (!codigo(this).equals(query.get("codigo"))) {
                    responderTexto(out, 403,
                            "Código da ponte errado. Veja o código na tela da Box, em Conexão Box.");
                } else if ("/fila".equals(rota)) {
                    String id = fila.guardar(corpo);
                    JSONObject r = new JSONObject();
                    r.put("guardado", id);
                    r.put("fila", fila.quantidade());
                    responder(out, "application/json; charset=utf-8",
                            r.toString().getBytes("UTF-8"));
                } else if (rota.startsWith("/fila/")
                        && rota.endsWith("/confirmado")) {
                    String id = rota.substring(6, rota.length() - 11);
                    JSONObject r = new JSONObject();
                    r.put("confirmado", fila.confirmar(id));
                    r.put("fila", fila.quantidade());
                    responder(out, "application/json; charset=utf-8",
                            r.toString().getBytes("UTF-8"));
                } else if ("/toque".equals(rota)) {
                    MouseNativo mouse = MouseNativo.instancia;
                    boolean ok = mouse != null && mouse.tocarRemoto(
                            numero(query.get("x")), numero(query.get("y")));
                    responderTexto(out, ok ? 200 : 409, ok
                            ? "Toque feito na Box."
                            : "Mouse nativo desligado: ative uma vez em "
                                    + "Acessibilidade, Mouse nativo do Ômega.");
                } else if ("/arrastar".equals(rota)) {
                    MouseNativo mouse = MouseNativo.instancia;
                    boolean ok = mouse != null && mouse.arrastarRemoto(
                            numero(query.get("x1")), numero(query.get("y1")),
                            numero(query.get("x2")), numero(query.get("y2")));
                    responderTexto(out, ok ? 200 : 409, ok
                            ? "Arrasto feito na Box."
                            : "Mouse nativo desligado na Box.");
                } else if ("/tecla".equals(rota)) {
                    MouseNativo mouse = MouseNativo.instancia;
                    boolean ok = mouse != null
                            && mouse.acaoRemota(query.get("nome"));
                    responderTexto(out, ok ? 200 : 409, ok
                            ? "Feito na Box."
                            : "Mouse nativo desligado na Box.");
                } else if ("/config".equals(rota)) {
                    aplicarConfig(query);
                    responder(out, "application/json; charset=utf-8",
                            estado().toString().getBytes("UTF-8"));
                } else {
                    responderTexto(out, 404, "Rota não existe.");
                }
            } else {
                responderTexto(out, 404, "Rota não existe.");
            }
            out.flush();
        } catch (Exception ignored) {
        } finally {
            try {
                socket.close();
            } catch (Exception ignored) {
            }
        }
    }

    private void aplicarConfig(Map<String, String> query) {
        SharedPreferences.Editor e = prefs(this).edit();
        if (query.containsKey("manter_ligado")) {
            e.putBoolean("manter_ligado",
                    "1".equals(query.get("manter_ligado")));
        }
        if (query.containsKey("hotspot_reserva")) {
            e.putBoolean("hotspot_reserva",
                    "1".equals(query.get("hotspot_reserva")));
        }
        if (query.containsKey("tela_ligada")) {
            e.putBoolean("tela_ligada", "1".equals(query.get("tela_ligada")));
        }
        e.apply();
        segurarLigado();
        cuidarHotspotReserva();
    }

    private float numero(String valor) {
        try {
            float n = Float.parseFloat(valor);
            return Math.max(0f, Math.min(1f, n));
        } catch (Exception e) {
            return 0.5f;
        }
    }

    private JSONObject estado() throws Exception {
        atualizarOnline();
        SharedPreferences p = prefs(this);
        JSONObject j = new JSONObject();
        j.put("app", "Ômega");
        j.put("versao", getPackageManager()
                .getPackageInfo(getPackageName(), 0).versionName);
        j.put("online", online);
        j.put("ultimoOnline", Math.max(ultimoOnline,
                p.getLong("ultimo_online", 0)));
        j.put("filaItens", fila.quantidade());
        j.put("filaBytes", fila.bytes());
        j.put("manterLigado", p.getBoolean("manter_ligado", true));
        j.put("telaLigada", p.getBoolean("tela_ligada", false));
        j.put("espelhoAtivo", quadroEspelho != null
                && System.currentTimeMillis() - quadroEspelhoEm < 5000);
        j.put("mouseNativo", MouseNativo.instancia != null);
        j.put("hotspotReserva", p.getBoolean("hotspot_reserva", false));
        j.put("hotspotAtivo", hotspotAtivo);
        if (hotspotNome != null) j.put("hotspotNome", hotspotNome);
        j.put("endereco", ReceberArquivos.enderecoLocal());
        j.put("porta", PORTA);
        File dados = getFilesDir();
        j.put("livreBytes", dados.getFreeSpace());
        return j;
    }

    private JSONArray listaFila() throws Exception {
        JSONArray lista = new JSONArray();
        for (File f : fila.itens()) {
            JSONObject item = new JSONObject();
            String nome = f.getName();
            item.put("id", nome.substring(0, nome.length() - 5));
            item.put("bytes", f.length());
            item.put("quando", f.lastModified());
            lista.put(item);
        }
        return lista;
    }

    private String pagina() {
        return "<!doctype html><html lang='pt-BR'><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<title>Ômega — Box</title><style>"
                + "body{background:#050510;color:#fff;font-family:sans-serif;margin:16px}"
                + "button,input,textarea{font-size:18px;padding:12px;border-radius:10px;"
                + "border:1px solid #00e5ff;background:#101028;color:#fff;width:100%;"
                + "box-sizing:border-box;margin:6px 0}"
                + "a{color:#00e5ff;font-size:20px}.caixa{border:1px solid #333;"
                + "border-radius:14px;padding:14px;margin:12px 0}</style></head><body>"
                + "<h1>Ômega — Box</h1><div class='caixa' id='estado'>Carregando…</div>"
                + "<div class='caixa'><a href='/espelho'>Abrir espelho da tela da Box</a></div>"
                + "<div class='caixa'><h2>Publicar para dentro da Box</h2>"
                + "<input id='codigo' inputmode='numeric' placeholder='Código da ponte (na tela da Box)'>"
                + "<textarea id='texto' rows='4' placeholder='connect / binário / texto'></textarea>"
                + "<button onclick='enviar()'>Guardar na Box</button>"
                + "<button onclick='config(\"manter_ligado\")'>Ligar/desligar sempre ligada</button>"
                + "<button onclick='config(\"tela_ligada\")'>Ligar/desligar tela sempre ligada</button>"
                + "<p id='aviso'></p></div><script>"
                + "var c=document.getElementById('codigo');"
                + "c.value=localStorage.getItem('codigoPonte')||'';"
                + "function estado(){fetch('/estado.json').then(r=>r.json()).then(j=>{"
                + "document.getElementById('estado').innerHTML="
                + "'Versão '+j.versao+'<br>'+(j.online?'Online':'Offline — continua ligada')"
                + "+'<br>Fila na Box: '+j.filaItens+' item(ns), '+j.filaBytes+' bytes'"
                + "+'<br>Sempre ligada: '+(j.manterLigado?'sim':'não')"
                + "+'<br>Espelho: '+(j.espelhoAtivo?'ativo':'ativar na Box em Conexão Box');"
                + "window._j=j;});}estado();setInterval(estado,5000);"
                + "function enviar(){localStorage.setItem('codigoPonte',c.value);"
                + "fetch('/fila?codigo='+encodeURIComponent(c.value),{method:'POST',"
                + "body:document.getElementById('texto').value}).then(r=>r.text())"
                + ".then(t=>{document.getElementById('aviso').textContent=t;estado();});}"
                + "function config(k){localStorage.setItem('codigoPonte',c.value);"
                + "var atual=k=='manter_ligado'?window._j.manterLigado:window._j.telaLigada;"
                + "fetch('/config?codigo='+encodeURIComponent(c.value)+'&'+k+'='"
                + "+(atual?0:1),{method:'POST'}).then(()=>estado());}"
                + "</script></body></html>";
    }

    private String paginaEspelho() {
        return "<!doctype html><html lang='pt-BR'><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<title>Espelho da Box</title><style>body{background:#000;margin:0}"
                + "img{width:100vw;height:92vh;object-fit:contain;touch-action:none}"
                + "button{font-size:18px;padding:10px 18px;margin:4px;border-radius:10px;"
                + "border:1px solid #00e5ff;background:#101028;color:#fff}"
                + "p{color:#fff;font-family:sans-serif;padding:16px}</style></head><body>"
                + "<img id='tela' alt='Tela da Box'><div>"
                + "<button onclick='tecla(\"voltar\")'>Voltar</button>"
                + "<button onclick='tecla(\"inicio\")'>Início</button>"
                + "<button onclick='tecla(\"recentes\")'>Recentes</button></div>"
                + "<p id='aviso'></p><script>"
                + "var codigo=localStorage.getItem('codigoPonte')||'';"
                + "if(!codigo){codigo=prompt('Código da ponte (na tela da Box, Conexão Box)')||'';"
                + "localStorage.setItem('codigoPonte',codigo);}"
                + "function manda(rota){fetch(rota+(rota.indexOf('?')>=0?'&':'?')"
                + "+'codigo='+encodeURIComponent(codigo),{method:'POST'})"
                + ".then(r=>r.text()).then(t=>{if(t.indexOf('desligado')>=0)"
                + "document.getElementById('aviso').textContent=t;});}"
                + "function tecla(n){manda('/tecla?nome='+n);}"
                + "var img=document.getElementById('tela'),ini=null;"
                + "function pos(e){var r=img.getBoundingClientRect();"
                + "var t=e.touches?e.touches[0]:e;"
                + "return {x:(t.clientX-r.left)/r.width,y:(t.clientY-r.top)/r.height};}"
                + "img.addEventListener('touchstart',function(e){ini=pos(e);e.preventDefault();});"
                + "img.addEventListener('touchend',function(e){var f=pos(e.changedTouches[0]"
                + "?{touches:e.changedTouches}:e);"
                + "if(ini&&Math.abs(f.x-ini.x)+Math.abs(f.y-ini.y)>0.04)"
                + "manda('/arrastar?x1='+ini.x+'&y1='+ini.y+'&x2='+f.x+'&y2='+f.y);"
                + "else manda('/toque?x='+f.x+'&y='+f.y);ini=null;e.preventDefault();});"
                + "img.addEventListener('click',function(e){var f=pos(e);"
                + "manda('/toque?x='+f.x+'&y='+f.y);});"
                + "function atualiza(){var i=document.getElementById('tela');"
                + "i.onload=function(){document.getElementById('aviso').textContent='';};"
                + "i.onerror=function(){document.getElementById('aviso').textContent="
                + "'Espelho ainda não ativado: na Box, Conexão Box, Ativar espelho, e aceite uma vez.';};"
                + "i.src='/espelho.jpg?t='+Date.now();}"
                + "atualiza();setInterval(atualiza,700);</script></body></html>";
    }

    private void responder(OutputStream out, String tipo, byte[] dados)
            throws Exception {
        String cabecalho = "HTTP/1.1 200 OK\r\nContent-Type: " + tipo
                + "\r\nContent-Length: " + dados.length
                + "\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n";
        out.write(cabecalho.getBytes("UTF-8"));
        out.write(dados);
    }

    private void responderTexto(OutputStream out, int codigo, String texto)
            throws Exception {
        byte[] dados = texto.getBytes("UTF-8");
        String cabecalho = "HTTP/1.1 " + codigo + " Erro\r\n"
                + "Content-Type: text/plain; charset=utf-8\r\n"
                + "Content-Length: " + dados.length
                + "\r\nConnection: close\r\n\r\n";
        out.write(cabecalho.getBytes("UTF-8"));
        out.write(dados);
    }
}
