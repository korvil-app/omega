package com.korvil.audio;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * KORVIL Áudio Virtual: reconhece automaticamente os fones Bluetooth
 * (Redmi, H'Maston ou qualquer outro), separa um para microfone e outro
 * para saída de áudio, procura Wi-Fi (inclusive oculto, sem nome) e
 * Bluetooth próximo/oculto, e testa falar/ouvir sem configuração difícil.
 */
public class MainActivity extends Activity {

    private TextView status;
    private TextView lista;
    private AudioManager audio;
    private BluetoothAdapter bt;
    private WifiManager wifi;
    private SharedPreferences prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String, String> encontrados = new LinkedHashMap<>();
    private String micNome = "";
    private String saidaNome = "";
    private boolean procurando = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        bt = bm != null ? bm.getAdapter() : BluetoothAdapter.getDefaultAdapter();
        wifi = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        prefs = getSharedPreferences("audio_virtual", MODE_PRIVATE);
        micNome = prefs.getString("mic", "");
        saidaNome = prefs.getString("saida", "");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(36, 36, 36, 36);
        root.setBackgroundColor(Color.rgb(5, 5, 16));

        TextView titulo = texto("KORVIL Áudio Virtual", 30, Color.WHITE);
        root.addView(titulo);
        root.addView(texto("Um fone vira microfone, o outro vira saída de áudio. "
                + "Reconhecimento automático, tudo sem fio.", 17, Color.LTGRAY));

        status = texto("", 19, Color.rgb(192, 132, 252));
        root.addView(status);

        LinearLayout botoes = new LinearLayout(this);
        botoes.setOrientation(LinearLayout.HORIZONTAL);
        botoes.addView(botao("Procurar tudo", new View.OnClickListener() {
            @Override public void onClick(View v) { procurarTudo(); }
        }));
        botoes.addView(botao("Trocar funções", new View.OnClickListener() {
            @Override public void onClick(View v) {
                String t = micNome; micNome = saidaNome; saidaNome = t;
                salvar(); atualizarStatus("Funções trocadas.");
            }
        }));
        botoes.addView(botao("Conectar fones", new View.OnClickListener() {
            @Override public void onClick(View v) { conectarFones(); }
        }));
        root.addView(botoes);

        LinearLayout botoes2 = new LinearLayout(this);
        botoes2.setOrientation(LinearLayout.HORIZONTAL);
        botoes2.addView(botao("Testar falar e ouvir", new View.OnClickListener() {
            @Override public void onClick(View v) { testar(); }
        }));
        botoes2.addView(botao("Abrir Bluetooth", new View.OnClickListener() {
            @Override public void onClick(View v) {
                try { startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)); }
                catch (Exception e) { toast("Não consegui abrir o Bluetooth."); }
            }
        }));
        botoes2.addView(botao("Abrir Wi-Fi", new View.OnClickListener() {
            @Override public void onClick(View v) {
                try { startActivity(new Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)); }
                catch (Exception e) { toast("Não consegui abrir o Wi-Fi."); }
            }
        }));
        root.addView(botoes2);

        lista = texto("", 16, Color.WHITE);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(lista);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        pedirPermissoes();
        atualizarStatus("Pronto. Procurando automaticamente...");
        handler.postDelayed(new Runnable() {
            @Override public void run() { procurarTudo(); }
        }, 800);
    }

    private TextView texto(String s, int tamanho, int cor) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(tamanho); t.setTextColor(cor);
        t.setPadding(0, 10, 0, 10);
        return t;
    }

    private Button botao(String s, View.OnClickListener clique) {
        Button b = new Button(this);
        b.setText(s); b.setTextSize(16); b.setOnClickListener(clique);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        p.setMargins(6, 12, 6, 12);
        b.setLayoutParams(p);
        return b;
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    private void pedirPermissoes() {
        if (Build.VERSION.SDK_INT < 23) return;
        List<String> pedir = new ArrayList<>();
        String[] todas = {Manifest.permission.RECORD_AUDIO,
                Manifest.permission.ACCESS_FINE_LOCATION};
        for (String p : todas) {
            if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) pedir.add(p);
        }
        if (Build.VERSION.SDK_INT >= 31) {
            String[] btPerms = {Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN};
            for (String p : btPerms) {
                if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) pedir.add(p);
            }
        }
        if (!pedir.isEmpty()) requestPermissions(pedir.toArray(new String[0]), 10);
    }

    @Override
    public void onRequestPermissionsResult(int codigo, String[] perms, int[] res) {
        super.onRequestPermissionsResult(codigo, perms, res);
        // Com as permissões concedidas, procura de novo (a primeira procura
        // pode ter rodado antes da resposta e achado nada).
        handler.postDelayed(new Runnable() {
            @Override public void run() { procurarTudo(); }
        }, 500);
    }

    private boolean temPermissao(String p) {
        return Build.VERSION.SDK_INT < 23
                || checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED;
    }

    private void salvar() {
        prefs.edit().putString("mic", micNome).putString("saida", saidaNome).apply();
    }

    private void atualizarStatus(String extra) {
        status.setText("🎙 Microfone: " + (micNome.isEmpty() ? "procurando..." : micNome)
                + "\n🔊 Saída de áudio: " + (saidaNome.isEmpty() ? "procurando..." : saidaNome)
                + (extra == null || extra.isEmpty() ? "" : "\n" + extra));
    }

    private void mostrarLista() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : encontrados.entrySet()) {
            sb.append(e.getValue()).append("\n");
        }
        lista.setText(sb.length() == 0 ? "Nada encontrado ainda." : sb.toString());
    }

    private boolean ehFone(String nome) {
        if (nome == null) return false;
        String n = nome.toLowerCase();
        return n.contains("redmi") || n.contains("xiaomi") || n.contains("buds")
                || n.contains("maston") || n.contains("airpods") || n.contains("fone")
                || n.contains("headset") || n.contains("earbud") || n.contains("tws");
    }

    private void reconhecerFone(String nome) {
        if (!ehFone(nome)) return;
        if (micNome.isEmpty() && !nome.equals(saidaNome)) {
            micNome = nome; salvar();
        } else if (saidaNome.isEmpty() && !nome.equals(micNome)) {
            saidaNome = nome; salvar();
        }
        atualizarStatus("");
    }

    private void procurarTudo() {
        if (procurando) return;
        procurando = true;
        encontrados.clear();
        atualizarStatus("Procurando Bluetooth, Wi-Fi e áudio...");

        // Áudio: entradas e saídas que o aparelho enxerga
        try {
            for (AudioDeviceInfo d : audio.getDevices(AudioManager.GET_DEVICES_ALL)) {
                String nome = String.valueOf(d.getProductName());
                String tipo = d.isSource() ? "🎙 entrada" : "🔊 saída";
                encontrados.put("audio" + d.getId(),
                        tipo + " de áudio: " + nome + " (" + tipoAudio(d.getType()) + ")");
                if (d.isSource() && ehFone(nome)) reconhecerFone(nome);
                if (d.isSink() && ehFone(nome)) reconhecerFone(nome);
            }
        } catch (Exception ignored) {}

        // Bluetooth pareado
        try {
            if (bt != null && bt.isEnabled()
                    && (Build.VERSION.SDK_INT < 31
                        || temPermissao(Manifest.permission.BLUETOOTH_CONNECT))) {
                Set<BluetoothDevice> pareados = bt.getBondedDevices();
                if (pareados != null) {
                    for (BluetoothDevice d : pareados) {
                        String nome = d.getName() != null ? d.getName() : d.getAddress();
                        encontrados.put("bt" + d.getAddress(),
                                "📶 Bluetooth pareado: " + nome);
                        reconhecerFone(nome);
                    }
                }
            } else if (bt != null && !bt.isEnabled()) {
                encontrados.put("btoff", "📶 Bluetooth desligado — ligue para procurar fones.");
            }
        } catch (Exception ignored) {}

        procurarBle();
        procurarClassico();
        procurarWifi();
        mostrarLista();
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                procurando = false;
                mostrarLista();
                atualizarStatus("Procura terminada. "
                        + (micNome.isEmpty() || saidaNome.isEmpty()
                           ? "Abra as caixinhas dos fones e toque em Procurar tudo."
                           : "Os dois fones estão reconhecidos."));
            }
        }, 9000);
    }

    private String tipoAudio(int tipo) {
        switch (tipo) {
            case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP: return "Bluetooth mídia";
            case AudioDeviceInfo.TYPE_BLUETOOTH_SCO: return "Bluetooth chamadas/microfone";
            case AudioDeviceInfo.TYPE_BUILTIN_MIC: return "microfone do aparelho";
            case AudioDeviceInfo.TYPE_BUILTIN_SPEAKER: return "alto-falante do aparelho";
            case AudioDeviceInfo.TYPE_HDMI: return "HDMI";
            case AudioDeviceInfo.TYPE_USB_HEADSET: return "USB";
            case AudioDeviceInfo.TYPE_WIRED_HEADSET: return "com fio";
            default: return "tipo " + tipo;
        }
    }

    private void procurarBle() {
        try {
            if (bt == null || !bt.isEnabled()) return;
            BluetoothLeScanner scanner = bt.getBluetoothLeScanner();
            if (scanner == null) return;
            final ScanCallback cb = new ScanCallback() {
                @Override public void onScanResult(int tipo, ScanResult r) {
                    try {
                        BluetoothDevice d = r.getDevice();
                        String nome = d.getName();
                        String rotulo = nome != null ? nome : "(sem nome / oculto)";
                        encontrados.put("ble" + d.getAddress(),
                                "📶 Bluetooth próximo: " + rotulo + "  sinal " + r.getRssi());
                        if (nome != null) reconhecerFone(nome);
                        mostrarLista();
                    } catch (Exception ignored) {}
                }
            };
            scanner.startScan(cb);
            handler.postDelayed(new Runnable() {
                @Override public void run() {
                    try { scanner.stopScan(cb); } catch (Exception ignored) {}
                }
            }, 8000);
        } catch (Exception ignored) {}
    }

    private void procurarClassico() {
        try {
            if (bt == null || !bt.isEnabled()) return;
            if (Build.VERSION.SDK_INT >= 31
                    && !temPermissao(Manifest.permission.BLUETOOTH_SCAN)) return;
            final BroadcastReceiver receptor = new BroadcastReceiver() {
                @Override public void onReceive(Context c, Intent i) {
                    try {
                        BluetoothDevice d = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                        if (d == null) return;
                        String nome = d.getName();
                        String rotulo = nome != null ? nome : "(sem nome / oculto)";
                        encontrados.put("btc" + d.getAddress(),
                                "📶 Bluetooth próximo: " + rotulo);
                        if (nome != null) reconhecerFone(nome);
                        mostrarLista();
                    } catch (Exception ignored) {}
                }
            };
            registerReceiver(receptor,
                    new IntentFilter(BluetoothDevice.ACTION_FOUND));
            if (bt.isDiscovering()) bt.cancelDiscovery();
            bt.startDiscovery();
            handler.postDelayed(new Runnable() {
                @Override public void run() {
                    try { bt.cancelDiscovery(); } catch (Exception ignored) {}
                    try { unregisterReceiver(receptor); } catch (Exception ignored) {}
                }
            }, 9000);
        } catch (Exception ignored) {}
    }

    private void procurarWifi() {
        try {
            if (wifi == null) return;
            BroadcastReceiver receptor = new BroadcastReceiver() {
                @Override public void onReceive(Context c, Intent i) {
                    try {
                        unregisterReceiver(this);
                        List<android.net.wifi.ScanResult> redes = wifi.getScanResults();
                        if (redes != null) {
                            for (android.net.wifi.ScanResult r : redes) {
                                String nome = (r.SSID == null || r.SSID.isEmpty())
                                        ? "(rede oculta, sem nome)" : r.SSID;
                                encontrados.put("wifi" + r.BSSID,
                                        "📡 Wi-Fi: " + nome + "  sinal " + r.level);
                            }
                        }
                        mostrarLista();
                    } catch (Exception ignored) {}
                }
            };
            registerReceiver(receptor,
                    new IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION));
            wifi.startScan();
        } catch (Exception ignored) {}
    }

    private void conectarFones() {
        if (bt == null || !bt.isEnabled()) { toast("Ligue o Bluetooth primeiro."); return; }
        toast("Conectando os fones reconhecidos...");
        conectarPerfil(BluetoothProfile.HEADSET, micNome);
        conectarPerfil(BluetoothProfile.A2DP, saidaNome);
    }

    private void conectarPerfil(final int perfil, final String nomeAlvo) {
        try {
            bt.getProfileProxy(this, new BluetoothProfile.ServiceListener() {
                @Override public void onServiceConnected(int p, BluetoothProfile proxy) {
                    try {
                        Set<BluetoothDevice> pareados = bt.getBondedDevices();
                        if (pareados != null) {
                            for (BluetoothDevice d : pareados) {
                                String nome = d.getName() != null ? d.getName() : "";
                                if (ehFone(nome) && (nomeAlvo.isEmpty()
                                        || nome.equals(nomeAlvo))) {
                                    Method m = proxy.getClass()
                                            .getMethod("connect", BluetoothDevice.class);
                                    m.invoke(proxy, d);
                                }
                            }
                        }
                    } catch (Exception ignored) {}
                    handler.postDelayed(new Runnable() {
                        @Override public void run() {
                            try { bt.closeProfileProxy(p, proxy); }
                            catch (Exception ignored) {}
                        }
                    }, 4000);
                }
                @Override public void onServiceDisconnected(int p) {}
            }, perfil);
        } catch (Exception ignored) {}
    }

    private AudioDeviceInfo acharDispositivo(String nomeAlvo, boolean entrada) {
        try {
            for (AudioDeviceInfo d : audio.getDevices(
                    entrada ? AudioManager.GET_DEVICES_INPUTS
                            : AudioManager.GET_DEVICES_OUTPUTS)) {
                String nome = String.valueOf(d.getProductName());
                if (!nomeAlvo.isEmpty() && nome.equals(nomeAlvo)) return d;
            }
            // Sem nome exato: primeiro Bluetooth do tipo certo
            for (AudioDeviceInfo d : audio.getDevices(
                    entrada ? AudioManager.GET_DEVICES_INPUTS
                            : AudioManager.GET_DEVICES_OUTPUTS)) {
                if (d.getType() == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                        || d.getType() == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP) return d;
            }
        } catch (Exception ignored) {}
        return null;
    }

    private void testar() {
        if (!temPermissao(Manifest.permission.RECORD_AUDIO)) {
            pedirPermissoes();
            toast("Permita o microfone e toque de novo.");
            return;
        }
        atualizarStatus("Gravando 3 segundos... fale agora 🎙");
        new Thread(new Runnable() {
            @Override public void run() {
                final int taxa = 16000;
                int min = AudioRecord.getMinBufferSize(taxa,
                        AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
                AudioRecord rec = null;
                boolean scoLigado = false;
                int modoAntes = audio.getMode();
                try {
                    // Microfone de fone Bluetooth só capta com o canal SCO
                    // ligado; sem isso grava o microfone do aparelho ou nada.
                    try {
                        audio.setMode(AudioManager.MODE_IN_COMMUNICATION);
                        if (audio.isBluetoothScoAvailableOffCall()) {
                            audio.startBluetoothSco();
                            audio.setBluetoothScoOn(true);
                            scoLigado = true;
                            long limite = System.currentTimeMillis() + 5000;
                            while (!audio.isBluetoothScoOn()
                                    && System.currentTimeMillis() < limite) {
                                Thread.sleep(200);
                            }
                        }
                    } catch (Exception ignored) {}
                    rec = new AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                            taxa, AudioFormat.CHANNEL_IN_MONO,
                            AudioFormat.ENCODING_PCM_16BIT, Math.max(min, taxa * 2));
                    AudioDeviceInfo entrada = acharDispositivo(micNome, true);
                    if (entrada != null && Build.VERSION.SDK_INT >= 23) {
                        rec.setPreferredDevice(entrada);
                    }
                    byte[] dados = new byte[taxa * 2 * 3];
                    rec.startRecording();
                    int lidos = 0;
                    while (lidos < dados.length) {
                        int n = rec.read(dados, lidos, dados.length - lidos);
                        if (n <= 0) break;
                        lidos += n;
                    }
                    rec.stop();
                    // Desliga o SCO antes de tocar, para a saída (outro fone,
                    // mídia/A2DP) não ficar presa no canal de chamada.
                    if (scoLigado) {
                        try {
                            audio.setBluetoothScoOn(false);
                            audio.stopBluetoothSco();
                        } catch (Exception ignored) {}
                        Thread.sleep(800);
                    }
                    try { audio.setMode(AudioManager.MODE_NORMAL); }
                    catch (Exception ignored) {}
                    long soma = 0;
                    for (int i = 0; i + 1 < lidos; i += 2) {
                        int v = (dados[i] & 0xff) | (dados[i + 1] << 8);
                        soma += Math.abs(v);
                    }
                    final long nivel = lidos > 0 ? soma / (lidos / 2) : 0;

                    // Toca de volta na saída escolhida
                    AudioTrack track = new AudioTrack.Builder()
                            .setAudioAttributes(new AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                    .build())
                            .setAudioFormat(new AudioFormat.Builder()
                                    .setSampleRate(taxa)
                                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                    .build())
                            .setBufferSizeInBytes(Math.max(min, taxa * 2))
                            .build();
                    AudioDeviceInfo saida = acharDispositivo(saidaNome, false);
                    if (saida != null && Build.VERSION.SDK_INT >= 23) {
                        track.setPreferredDevice(saida);
                    }
                    track.play();
                    track.write(dados, 0, lidos);
                    Thread.sleep(3200);
                    track.stop(); track.release();

                    handler.post(new Runnable() {
                        @Override public void run() {
                            atualizarStatus(nivel > 300
                                    ? "✅ Funcionou! Sua voz foi captada (nível " + nivel
                                      + ") e tocada na saída."
                                    : "⚠️ Quase nada de som captado (nível " + nivel
                                      + "). Confira se o fone do microfone está conectado.");
                        }
                    });
                } catch (final Exception e) {
                    handler.post(new Runnable() {
                        @Override public void run() {
                            atualizarStatus("Erro no teste: " + e.getMessage());
                        }
                    });
                } finally {
                    if (rec != null) rec.release();
                    if (scoLigado) {
                        try {
                            audio.setBluetoothScoOn(false);
                            audio.stopBluetoothSco();
                        } catch (Exception ignored) {}
                    }
                    try { audio.setMode(modoAntes); } catch (Exception ignored) {}
                }
            }
        }).start();
    }
}
