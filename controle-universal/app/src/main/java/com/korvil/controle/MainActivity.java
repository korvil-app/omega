package com.korvil.controle;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothProfile;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Vibrator;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.util.Size;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * KORVIL Controle Universal.
 * Procura automatica (Wi-Fi inclusive ocultas, Bluetooth inclusive sem
 * nome, rede da casa por mDNS/UPnP/DLNA/varredura/Tuya), controle por
 * toque (botoes + area de deslizar), gestos de mao na camera/webcam e voz.
 * Controla de verdade pelos caminhos abertos: DLNA, comando web
 * personalizado, Wake-on-LAN e infravermelho se houver emissor.
 * Aparelho de protocolo fechado e reconhecido e explicado, sem fingir.
 */
public class MainActivity extends Activity {

    private static final int COLOR_BG = Color.rgb(7, 17, 31);
    private static final int COLOR_PANEL = Color.rgb(13, 32, 54);
    private static final int COLOR_TEXT = Color.rgb(235, 245, 255);
    private static final int COLOR_MUTED = Color.rgb(160, 190, 215);
    private static final int COLOR_ACCENT = Color.rgb(0, 229, 255);
    private static final int COLOR_BUTTON = Color.rgb(11, 62, 105);
    private static final int REQ_PERMISSIONS = 10;
    private static final int REQ_CAMERA = 11;
    private static final int REQ_VOICE = 12;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Map<String, DeviceItem> devices = new ConcurrentHashMap<>();
    private final List<DeviceItem> deviceList = new ArrayList<>();
    private DiscoveryEngine discovery;
    private DeviceItem selected;
    private SharedPreferences prefs;
    private boolean refreshQueued = false;

    private LinearLayout panelSearch;
    private LinearLayout panelRemote;
    private LinearLayout panelGesture;
    private LinearLayout panelHelp;
    private TextView statusText;
    private TextView summaryText;
    private TextView detailText;
    private TextView selectedText;
    private TextView logText;
    private ListView deviceListView;
    private ArrayAdapter<String> deviceAdapter;
    private CheckBox repeatScan;
    private CheckBox useIr;
    private Spinner irBrand;
    private EditText customUrl;
    private CheckBox speakCommands;

    // Camera / gestos
    private GestureEngine gestures;
    private TextureView preview;
    private TextView gestureStatus;
    private Spinner cameraSpinner;
    private final List<String> cameraIds = new ArrayList<>();
    private final List<String> cameraLabels = new ArrayList<>();
    private CameraDevice cameraDevice;
    private CameraCaptureSession captureSession;
    private boolean sampling = false;
    private TextToSpeech tts;
    private BluetoothGatt gatt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("korvil_controle", MODE_PRIVATE);
        gestures = new GestureEngine();
        gestures.setListener(new GestureEngine.Listener() {
            @Override
            public void onMotion(double level, float cx, float cy) {
                ui.post(() -> {
                    if (gestureStatus != null) {
                        gestureStatus.setText("Camera ativa. Movimento: "
                                + Math.round(level * 100) + "%"
                                + (cx >= 0 ? "  •  mao em x=" + Math.round(cx * 100)
                                + "% y=" + Math.round(cy * 100) + "%" : "")
                                + "\nMao p/ sua direita = seta direita • esquerda = seta esquerda"
                                + "\ncima = volume + • baixo = volume - • acenar = voltar"
                                + " • mao bem perto/grande = play/pausa");
                    }
                });
            }

            @Override
            public void onGesture(String gestureId) {
                ui.post(() -> handleGesture(gestureId));
            }
        });
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("pt", "BR"));
        });

        discovery = new DiscoveryEngine(this, new DiscoveryEngine.Listener() {
            @Override
            public void onDevice(DeviceItem device) {
                devices.put(device.id, device);
                if (selected != null && selected.id.equals(device.id)) selected = device;
                queueRefresh();
            }

            @Override
            public void onStatus(String status) {
                ui.post(() -> setStatus(status));
            }
        });

        buildUi();
        loadFavorites();
        refreshDeviceList();
        String irInfo = RemoteControl.hasIrEmitter(this)
                ? "Este aparelho TEM emissor infravermelho: da para controlar TV/ar antigo direto."
                : "Este aparelho NAO tem emissor infravermelho: TV/ar antigo pede celular com IR ou blaster Wi-Fi.";
        setStatus("KORVIL Controle Universal pronto. " + irInfo);
        log(irInfo);

        Updater.check(this, false);
        if (requestNeededPermissions()) {
            // Ja tinha permissao: procura tudo sozinho ao abrir.
            ui.postDelayed(() -> discovery.scanAll(), 600);
        }
        scheduleRepeatScan();
    }

    // ---------------- UI ----------------

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(COLOR_BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14), dp(14), dp(14), dp(28));
        scroll.addView(root);

        TextView title = label("KORVIL Controle Universal", 27, COLOR_ACCENT);
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        TextView subtitle = label("Procura tudo sozinho: Wi-Fi (inclusive ocultas), Bluetooth "
                + "(inclusive sem nome) e aparelhos da rede da casa. Controla por toque, "
                + "gestos de mao na camera e voz.", 15, COLOR_MUTED);
        subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle);

        statusText = label("", 16, COLOR_TEXT);
        statusText.setBackgroundColor(COLOR_PANEL);
        statusText.setPadding(dp(10), dp(10), dp(10), dp(10));
        root.addView(statusText, margins());

        LinearLayout nav = row();
        nav.addView(navButton("Procurar", v -> showPanel(panelSearch)));
        nav.addView(navButton("Controle", v -> showPanel(panelRemote)));
        nav.addView(navButton("Gestos", v -> {
            showPanel(panelGesture);
            refreshCameraList();
            if (hasPermission(Manifest.permission.CAMERA)) openSelectedCamera();
            else requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
        }));
        nav.addView(navButton("Ajuda", v -> showPanel(panelHelp)));
        root.addView(nav, margins());

        panelSearch = buildSearchPanel();
        panelRemote = buildRemotePanel();
        panelGesture = buildGesturePanel();
        panelHelp = buildHelpPanel();
        root.addView(panelSearch);
        root.addView(panelRemote);
        root.addView(panelGesture);
        root.addView(panelHelp);
        showPanel(panelSearch);

        setContentView(scroll);
    }

    private LinearLayout buildSearchPanel() {
        LinearLayout panel = panel();
        panel.addView(sectionTitle("Procurar aparelhos e redes"));
        panel.addView(label("Ao abrir, ele ja procura sozinho. Toca de novo quando ligar "
                + "um aparelho novo. So varre a tua propria rede da casa.", 15, COLOR_MUTED));
        panel.addView(bigButton("PROCURAR TUDO AGORA", v -> {
            if (requestNeededPermissions()) discovery.scanAll();
        }), margins());
        repeatScan = check("Procurar de novo a cada 1 minuto (automatico)");
        panel.addView(repeatScan);
        summaryText = label("Nenhum aparelho ainda.", 16, COLOR_ACCENT);
        panel.addView(summaryText, margins());

        deviceListView = new ListView(this);
        deviceListView.setBackgroundColor(COLOR_PANEL);
        deviceAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1,
                new ArrayList<>()) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getView(position, convertView, parent);
                tv.setTextColor(COLOR_TEXT);
                tv.setTextSize(16);
                tv.setPadding(dp(12), dp(10), dp(12), dp(10));
                return tv;
            }
        };
        deviceListView.setAdapter(deviceAdapter);
        deviceListView.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < deviceList.size()) selectDevice(deviceList.get(position), true);
        });
        panel.addView(deviceListView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(460)));

        detailText = label("Toca num aparelho da lista para ver o que e e como controla.", 16, COLOR_TEXT);
        detailText.setBackgroundColor(COLOR_PANEL);
        detailText.setPadding(dp(10), dp(10), dp(10), dp(10));
        panel.addView(detailText, margins());

        LinearLayout actions1 = row();
        actions1.addView(bigButton("Usar no controle", v -> {
            if (selected == null) toast("Escolhe um aparelho na lista primeiro.");
            else showPanel(panelRemote);
        }));
        actions1.addView(bigButton("Salvar favorito", v -> saveFavorite()));
        panel.addView(actions1, margins());
        LinearLayout actions2 = row();
        actions2.addView(bigButton("Abrir painel/config", v -> openSelectedPanel()));
        actions2.addView(bigButton("Bluetooth: listar servicos", v -> connectBleAndList()));
        panel.addView(actions2, margins());
        return panel;
    }

    private LinearLayout buildRemotePanel() {
        LinearLayout panel = panel();
        panel.addView(sectionTitle("Controle por toque"));
        selectedText = label("Nenhum aparelho escolhido. Vai em Procurar e toca num aparelho, "
                + "ou liga o infravermelho abaixo para TV/ar antigo.", 17, COLOR_ACCENT);
        panel.addView(selectedText, margins());

        useIr = check("Usar infravermelho (TV/ar-condicionado antigo)");
        panel.addView(useIr);
        irBrand = spinner(RemoteControl.IR_BRANDS);
        panel.addView(irBrand, margins());

        panel.addView(label("Comando web personalizado (opcional): cola a URL que o aparelho, "
                + "Home Assistant ou ESP aceita, com {cmd}. Ex.: "
                + "http://192.168.0.50/controle?acao={cmd}", 14, COLOR_MUTED));
        customUrl = edit("URL com {cmd} (power, vol_up, play_pause...)", false);
        panel.addView(customUrl, margins());
        panel.addView(bigButton("Salvar URL deste aparelho", v -> {
            if (selected == null) {
                toast("Escolhe um aparelho primeiro.");
                return;
            }
            prefs.edit().putString("url_" + selected.id, customUrl.getText().toString().trim()).apply();
            log("URL de comando salva para " + selected.title() + ".");
            toast("URL salva.");
        }), margins());

        TextView pad = label("AREA DE TOQUE\nDesliza: esquerda/direita/cima/baixo\n"
                + "Toca: OK  •  Toque duplo: Play/Pausa", 18, COLOR_TEXT);
        pad.setGravity(Gravity.CENTER);
        pad.setBackgroundColor(COLOR_PANEL);
        pad.setPadding(dp(16), dp(34), dp(16), dp(34));
        final float[] down = new float[2];
        final long[] downAt = new long[1];
        final long[] lastTapAt = new long[1];
        pad.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                down[0] = event.getX();
                down[1] = event.getY();
                downAt[0] = System.currentTimeMillis();
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_UP) {
                float dx = event.getX() - down[0];
                float dy = event.getY() - down[1];
                long now = System.currentTimeMillis();
                if (Math.abs(dx) > dp(48) && Math.abs(dx) > Math.abs(dy)) {
                    sendCommand(dx > 0 ? "RIGHT" : "LEFT", "toque deslizar");
                } else if (Math.abs(dy) > dp(48)) {
                    sendCommand(dy > 0 ? "VOL_DOWN" : "VOL_UP", "toque deslizar");
                } else if (now - lastTapAt[0] < 380) {
                    sendCommand("PLAY_PAUSE", "toque duplo");
                    lastTapAt[0] = 0;
                } else {
                    lastTapAt[0] = now;
                    ui.postDelayed(() -> {
                        if (lastTapAt[0] == now) sendCommand("OK", "toque");
                    }, 400);
                }
                return true;
            }
            return false;
        });
        panel.addView(pad, margins());

        String[][] rows = {
                {"POWER", "MUTE", "MENU"},
                {"VOL_UP", "UP", "CH_UP"},
                {"LEFT", "OK", "RIGHT"},
                {"VOL_DOWN", "DOWN", "CH_DOWN"},
                {"BACK", "HOME", "PLAY_PAUSE"},
                {"STOP"}
        };
        for (String[] rowCmds : rows) {
            LinearLayout r = row();
            for (String cmd : rowCmds) {
                Button b = bigButton(remoteButtonLabel(cmd), v -> sendCommand(cmd, "toque"));
                r.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
            panel.addView(r, margins());
        }

        panel.addView(bigButton("Falar comando (voz)", v -> startVoice()), margins());
        speakCommands = check("Falar em voz alta o comando enviado");
        panel.addView(speakCommands);

        panel.addView(sectionTitle("Registro"));
        logText = label("", 14, COLOR_MUTED);
        logText.setBackgroundColor(COLOR_PANEL);
        logText.setPadding(dp(10), dp(10), dp(10), dp(10));
        panel.addView(logText, margins());
        return panel;
    }

    private String remoteButtonLabel(String cmd) {
        switch (cmd) {
            case "POWER": return "LIGAR/DESLIGAR";
            case "MUTE": return "MUDO";
            case "MENU": return "MENU";
            case "VOL_UP": return "VOL +";
            case "VOL_DOWN": return "VOL -";
            case "CH_UP": return "CANAL +";
            case "CH_DOWN": return "CANAL -";
            case "UP": return "▲";
            case "DOWN": return "▼";
            case "LEFT": return "◀";
            case "RIGHT": return "▶";
            case "OK": return "OK";
            case "BACK": return "VOLTAR";
            case "HOME": return "HOME";
            case "PLAY_PAUSE": return "PLAY/PAUSA";
            case "STOP": return "PARAR";
            default: return cmd;
        }
    }

    private LinearLayout buildGesturePanel() {
        LinearLayout panel = panel();
        panel.addView(sectionTitle("Gestos de mao na camera"));
        panel.addView(label("A camera liga quando entras nesta tela (webcam USB da TV Box ou "
                + "camera do celular). O comando vai para o aparelho escolhido no Controle. "
                + "Ele segue o movimento da mao; ainda nao reconhece dedos (sem modelo de visao).",
                15, COLOR_MUTED));
        cameraSpinner = spinner(new String[]{"(procurando cameras...)"});
        panel.addView(cameraSpinner, margins());
        LinearLayout actions = row();
        actions.addView(bigButton("Procurar cameras", v -> refreshCameraList()));
        actions.addView(bigButton("Ligar camera", v -> {
            if (hasPermission(Manifest.permission.CAMERA)) openSelectedCamera();
            else requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
        }));
        actions.addView(bigButton("Desligar", v -> closeCamera()));
        panel.addView(actions, margins());
        preview = new TextureView(this);
        preview.setBackgroundColor(Color.BLACK);
        panel.addView(preview, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(300)));
        gestureStatus = label("Camera desligada. Toca em Ligar camera e move a mao na frente dela.",
                16, COLOR_TEXT);
        panel.addView(gestureStatus, margins());
        panel.addView(label("Gestos: mao p/ sua direita = seta direita • esquerda = seta esquerda • "
                + "cima = volume + • baixo = volume - • acenar (vai-e-volta) = voltar • "
                + "mao bem perto da camera = play/pausa.", 15, COLOR_ACCENT));
        return panel;
    }

    private LinearLayout buildHelpPanel() {
        LinearLayout panel = panel();
        panel.addView(sectionTitle("O que ele reconhece e o que controla"));
        String ir = RemoteControl.hasIrEmitter(this)
                ? "Este aparelho tem emissor infravermelho."
                : "Este aparelho nao tem emissor infravermelho.";
        panel.addView(label(
                "RECONHECE SOZINHO:\n"
                        + "• Redes Wi-Fi visiveis e ocultas (a oculta aparece sem nome; o Android "
                        + "nao revela nome nem senha dela).\n"
                        + "• Bluetooth pareado e Bluetooth LE por perto, mesmo sem nome "
                        + "(alguns trocam o endereco por privacidade).\n"
                        + "• Aparelhos da rede da casa: TV, Chromecast, Android TV, Apple TV, "
                        + "Alexa/Echo, caixa de som, impressora, camera IP, roteador, "
                        + "Home Assistant, MQTT, Shelly, ESPHome e provavel Tuya/Steck "
                        + "(lampada, plugue, interruptor).\n\n"
                        + "CONTROLA DE VERDADE AGORA:\n"
                        + "• TV/caixa DLNA: play, pausa, parar, volume e mudo.\n"
                        + "• Aparelho com comando web: cola a URL com {cmd} no Controle.\n"
                        + "• Computador/TV com Wake-on-LAN: acorda/liga pelo MAC.\n"
                        + "• TV/ar antigo por infravermelho, se houver emissor. " + ir + "\n\n"
                        + "RECONHECE, MAS PEDE PONTE PARA CONTROLAR:\n"
                        + "• Lampada/plugue Steck/Tuya: precisa da chave local do aparelho ou "
                        + "de uma ponte (Home Assistant/Tuya) na rede.\n"
                        + "• Chromecast/Android TV e AirPlay: protocolo proprio (proxima ponte).\n"
                        + "• Alexa: rotina/webhook ou ponte na conta Amazon.\n"
                        + "• Bluetooth fechado (fone, caixa): parear e listar servicos; comando "
                        + "depende do protocolo de cada um.\n\n"
                        + "Proximo passo pratico: toca em PROCURAR TUDO na tua casa, escolhe o "
                        + "aparelho e me manda uma foto/print da lista. Com os nomes e IPs reais "
                        + "eu ligo a ponte certa de cada um, sem chute.",
                16, COLOR_TEXT));
        panel.addView(sectionTitle("Atualizacao pelo GitHub"));
        panel.addView(label("Este app se atualiza pelo repositorio "
                + "korvil-app/omega, pasta controle-universal. Ao abrir, ele consulta sozinho; "
                + "se tiver versao nova, aparece Atualizar agora, sem pendrive. "
                + "O Android pede tua confirmacao para instalar.", 15, COLOR_MUTED));
        panel.addView(bigButton("Procurar atualizacao agora", v -> Updater.check(this, true)), margins());
        return panel;
    }

    private void showPanel(LinearLayout panel) {
        panelSearch.setVisibility(panel == panelSearch ? View.VISIBLE : View.GONE);
        panelRemote.setVisibility(panel == panelRemote ? View.VISIBLE : View.GONE);
        panelGesture.setVisibility(panel == panelGesture ? View.VISIBLE : View.GONE);
        panelHelp.setVisibility(panel == panelHelp ? View.VISIBLE : View.GONE);
    }

    // ---------------- Lista / selecao ----------------

    private void queueRefresh() {
        if (refreshQueued) return;
        refreshQueued = true;
        ui.postDelayed(() -> {
            refreshQueued = false;
            refreshDeviceList();
        }, 350);
    }

    private void refreshDeviceList() {
        deviceList.clear();
        deviceList.addAll(devices.values());
        Collections.sort(deviceList, Comparator
                .comparingInt((DeviceItem d) -> sourceRank(d.source))
                .thenComparing(d -> d.title().toLowerCase(Locale.ROOT)));
        List<String> labels = new ArrayList<>();
        int wifi = 0, bt = 0, lan = 0;
        for (DeviceItem d : deviceList) {
            labels.add(d.title() + "\n" + d.subtitle());
            if (d.source.contains("Wi-Fi")) wifi++;
            else if (d.source.contains("Bluetooth")) bt++;
            else lan++;
        }
        deviceAdapter.clear();
        deviceAdapter.addAll(labels);
        deviceAdapter.notifyDataSetChanged();
        summaryText.setText(deviceList.size() + " item(ns): " + lan + " na rede da casa, "
                + bt + " Bluetooth, " + wifi + " rede(s) Wi-Fi.");
        if (selected == null) {
            String savedId = prefs.getString("selected_id", "");
            if (!savedId.isEmpty() && devices.containsKey(savedId)) {
                selectDevice(devices.get(savedId), false);
            }
        } else if (detailText != null) {
            detailText.setText(selected.fullDetail());
        }
    }

    private int sourceRank(String source) {
        if (source.contains("Rede da casa")) return 0;
        if (source.contains("Salvo")) return 1;
        if (source.contains("Bluetooth")) return 2;
        return 3;
    }

    private void selectDevice(DeviceItem device, boolean announce) {
        selected = device;
        prefs.edit().putString("selected_id", device.id).apply();
        detailText.setText(device.fullDetail());
        selectedText.setText("Controlando: " + device.title() + "\n" + device.subtitle()
                + "\n" + device.controlMethod());
        String savedUrl = prefs.getString("url_" + device.id, "");
        customUrl.setText(savedUrl);
        if (announce) toast("Escolhido: " + device.title());
    }

    private void loadFavorites() {
        Set<String> favs = prefs.getStringSet("favorites", new HashSet<>());
        for (String fav : favs) {
            String[] parts = fav.split("\\|", -1);
            if (parts.length < 4) continue;
            DeviceItem d = new DeviceItem();
            d.id = parts[0];
            d.name = parts[1];
            d.address = parts[2];
            d.kind = parts[3];
            d.source = "Salvo (favorito)";
            d.detail = "Favorito guardado. Procura de novo para atualizar IP, portas e servicos.";
            devices.put(d.id, d);
        }
    }

    private void saveFavorite() {
        if (selected == null) {
            toast("Escolhe um aparelho na lista primeiro.");
            return;
        }
        Set<String> favs = new HashSet<>(prefs.getStringSet("favorites", new HashSet<>()));
        favs.add(selected.id + "|" + selected.title().replace("|", " ")
                + "|" + selected.address + "|" + selected.kind.replace("|", " "));
        prefs.edit().putStringSet("favorites", favs).apply();
        toast("Favorito salvo: " + selected.title());
        log("Favorito salvo: " + selected.title());
    }

    private void openSelectedPanel() {
        if (selected == null) {
            toast("Escolhe um aparelho na lista primeiro.");
            return;
        }
        try {
            if (selected.source.contains("Wi-Fi")) {
                startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));
            } else if (selected.source.contains("Bluetooth")) {
                startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
            } else if (!selected.webUrl.isEmpty()) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(selected.webUrl)));
            } else if (!selected.address.isEmpty() && selected.address.matches("[0-9.]+")) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("http://" + selected.address)));
            } else {
                toast("Este aparelho nao mostrou painel web.");
            }
        } catch (Exception e) {
            toast("Nao consegui abrir: " + e.getMessage());
        }
    }

    @SuppressWarnings("MissingPermission")
    private void connectBleAndList() {
        if (selected == null || !selected.source.contains("Bluetooth")) {
            toast("Escolhe um aparelho Bluetooth na lista.");
            return;
        }
        try {
            BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
            if (adapter == null) return;
            BluetoothDevice dev = adapter.getRemoteDevice(selected.mac.isEmpty()
                    ? selected.address : selected.mac);
            if (gatt != null) {
                gatt.close();
                gatt = null;
            }
            setStatus("Conectando no Bluetooth " + selected.title() + " para listar servicos...");
            gatt = dev.connectGatt(this, false, new BluetoothGattCallback() {
                @Override
                public void onConnectionStateChange(BluetoothGatt g, int status, int newState) {
                    if (newState == BluetoothProfile.STATE_CONNECTED) {
                        ui.post(() -> setStatus("Bluetooth conectado. Lendo servicos de "
                                + selected.title() + "..."));
                        g.discoverServices();
                    } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                        ui.post(() -> log("Bluetooth desconectou de " + selected.title() + "."));
                    }
                }

                @Override
                public void onServicesDiscovered(BluetoothGatt g, int status) {
                    StringBuilder sb = new StringBuilder();
                    sb.append("Servicos Bluetooth de ").append(selected.title()).append(":\n");
                    for (BluetoothGattService service : g.getServices()) {
                        sb.append("• ").append(service.getUuid()).append("\n");
                        for (BluetoothGattCharacteristic ch : service.getCharacteristics()) {
                            boolean writable = (ch.getProperties()
                                    & (BluetoothGattCharacteristic.PROPERTY_WRITE
                                    | BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)) != 0;
                            sb.append("   - ").append(ch.getUuid())
                                    .append(writable ? " (aceita escrita)" : "").append("\n");
                        }
                    }
                    sb.append("Comando real depende de saber o que cada servico faz neste aparelho.");
                    ui.post(() -> {
                        detailText.setText(selected.fullDetail() + "\n\n" + sb);
                        log(sb.toString());
                        setStatus("Servicos Bluetooth listados para " + selected.title() + ".");
                    });
                }
            });
        } catch (Exception e) {
            toast("Bluetooth falhou: " + e.getMessage());
        }
    }

    // ---------------- Comandos ----------------

    private void sendCommand(String cmd, String origin) {
        vibrate();
        String label = RemoteControl.commandLabel(cmd);
        if (useIr != null && useIr.isChecked()) {
            String brand = String.valueOf(irBrand.getSelectedItem());
            RemoteControl.sendIr(this, brand, cmd, (ok, msg) -> ui.post(() -> {
                log("[" + origin + "] " + msg);
                setStatus(msg);
                maybeSpeak(label);
            }));
            return;
        }
        if (selected == null) {
            String msg = "Escolhe um aparelho em Procurar primeiro (ou liga o infravermelho no Controle).";
            toast(msg);
            log(msg);
            return;
        }
        if (RemoteControl.dlnaSupports(selected, cmd)) {
            RemoteControl.sendDlna(selected, cmd, (ok, msg) -> ui.post(() -> {
                log("[" + origin + "] " + msg);
                setStatus(msg);
                maybeSpeak(label);
            }));
            return;
        }
        String template = customUrl.getText().toString().trim();
        if (!template.isEmpty()) {
            RemoteControl.sendWebCommand(template, selected, cmd, (ok, msg) -> ui.post(() -> {
                log("[" + origin + "] " + msg);
                setStatus(msg);
                maybeSpeak(label);
            }));
            return;
        }
        if ("POWER".equals(cmd) && !selected.mac.isEmpty()
                && selected.source.contains("Rede da casa")) {
            RemoteControl.wakeOnLan(selected.mac, (ok, msg) -> ui.post(() -> {
                log("[" + origin + "] " + msg);
                setStatus(msg);
                maybeSpeak(label);
            }));
            return;
        }
        String msg = label + " para " + selected.title()
                + ": reconhecido, mas ainda sem caminho de controle ligado. "
                + selected.controlMethod()
                + (selected.webUrl.isEmpty() ? "" : " Toca em Abrir painel/config em Procurar.");
        log("[" + origin + "] " + msg);
        setStatus(msg);
        toast("Reconhecido, mas falta a ponte deste aparelho. Ve o registro.");
    }

    private void handleGesture(String gestureId) {
        String cmd;
        switch (gestureId) {
            // Camera de frente: movimento na imagem e o espelho do usuario.
            case "mover_esquerda": cmd = "RIGHT"; break;
            case "mover_direita": cmd = "LEFT"; break;
            case "mover_cima": cmd = "VOL_UP"; break;
            case "mover_baixo": cmd = "VOL_DOWN"; break;
            case "acenar": cmd = "BACK"; break;
            case "presenca": cmd = "PLAY_PAUSE"; break;
            default: return;
        }
        log("[gesto " + gestureId + "] " + RemoteControl.commandLabel(cmd));
        sendCommand(cmd, "gesto");
    }

    private void startVoice() {
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT,
                    "Fala: ligar, volume mais, volume menos, canal mais, play, pausa, voltar...");
            startActivityForResult(intent, REQ_VOICE);
        } catch (Exception e) {
            toast("Reconhecimento de voz nao disponivel neste aparelho.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_VOICE || resultCode != RESULT_OK || data == null) return;
        ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (results == null || results.isEmpty()) return;
        String heard = results.get(0).toLowerCase(Locale.ROOT);
        log("[voz] Ouvi: " + heard);
        String cmd = null;
        if (heard.contains("volume") && (heard.contains("mais") || heard.contains("aument"))) cmd = "VOL_UP";
        else if (heard.contains("volume") && (heard.contains("menos") || heard.contains("baix") || heard.contains("dimin"))) cmd = "VOL_DOWN";
        else if (heard.contains("mudo") || heard.contains("silencio")) cmd = "MUTE";
        else if (heard.contains("canal") && heard.contains("mais")) cmd = "CH_UP";
        else if (heard.contains("canal") && heard.contains("menos")) cmd = "CH_DOWN";
        else if (heard.contains("play") || heard.contains("pausa") || heard.contains("toca")) cmd = "PLAY_PAUSE";
        else if (heard.contains("para") || heard.contains("parar")) cmd = "STOP";
        else if (heard.contains("voltar") || heard.contains("volta")) cmd = "BACK";
        else if (heard.contains("inicio") || heard.contains("home")) cmd = "HOME";
        else if (heard.contains("menu")) cmd = "MENU";
        else if (heard.contains("cima")) cmd = "UP";
        else if (heard.contains("baixo")) cmd = "DOWN";
        else if (heard.contains("esquerda")) cmd = "LEFT";
        else if (heard.contains("direita")) cmd = "RIGHT";
        else if (heard.contains("ok") || heard.contains("confirma") || heard.contains("enter")) cmd = "OK";
        else if (heard.contains("ligar") || heard.contains("desligar") || heard.contains("liga") || heard.contains("desliga")) cmd = "POWER";
        if (cmd == null) {
            toast("Ouvi \"" + heard + "\", mas nao casei com um botao do controle.");
        } else {
            sendCommand(cmd, "voz");
        }
    }

    private void maybeSpeak(String text) {
        if (speakCommands != null && speakCommands.isChecked() && tts != null) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "korvil-cmd");
        }
    }

    // ---------------- Camera ----------------

    private void refreshCameraList() {
        cameraIds.clear();
        cameraLabels.clear();
        try {
            CameraManager manager = (CameraManager) getSystemService(CAMERA_SERVICE);
            List<String[]> found = new ArrayList<>();
            for (String id : manager.getCameraIdList()) {
                CameraCharacteristics chars = manager.getCameraCharacteristics(id);
                Integer facing = chars.get(CameraCharacteristics.LENS_FACING);
                String kind;
                int rank;
                if (facing != null && facing == CameraCharacteristics.LENS_FACING_EXTERNAL) {
                    kind = "webcam USB externa";
                    rank = 0;
                } else if (facing != null && facing == CameraCharacteristics.LENS_FACING_FRONT) {
                    kind = "frontal";
                    rank = 1;
                } else if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    kind = "traseira";
                    rank = 2;
                } else {
                    kind = "camera";
                    rank = 3;
                }
                found.add(new String[]{String.valueOf(rank), id, "Camera " + id + " - " + kind});
            }
            Collections.sort(found, Comparator.comparing(a -> a[0]));
            for (String[] f : found) {
                cameraIds.add(f[1]);
                cameraLabels.add(f[2]);
            }
        } catch (Exception e) {
            log("Cameras: " + e.getMessage());
        }
        if (cameraLabels.isEmpty()) {
            cameraSpinner.setAdapter(new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_dropdown_item,
                    new String[]{"(nenhuma camera encontrada)"}));
            gestureStatus.setText("Nenhuma camera encontrada. Liga a webcam USB na TV Box "
                    + "e toca em Procurar cameras.");
        } else {
            cameraSpinner.setAdapter(new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_dropdown_item, cameraLabels));
            gestureStatus.setText("Cameras encontradas: " + cameraLabels.size()
                    + ". A externa/USB vem primeiro. Toca em Ligar camera.");
        }
    }

    @SuppressWarnings("MissingPermission")
    private void openSelectedCamera() {
        if (cameraIds.isEmpty()) refreshCameraList();
        if (cameraIds.isEmpty()) return;
        int index = Math.max(0, Math.min(cameraSpinner.getSelectedItemPosition(), cameraIds.size() - 1));
        closeCamera();
        try {
            CameraManager manager = (CameraManager) getSystemService(CAMERA_SERVICE);
            manager.openCamera(cameraIds.get(index), new CameraDevice.StateCallback() {
                @Override
                public void onOpened(CameraDevice camera) {
                    cameraDevice = camera;
                    ui.post(() -> {
                        gestureStatus.setText("Camera aberta: " + cameraLabels.get(index)
                                + ". Move a mao na frente dela.");
                        startPreview();
                    });
                }

                @Override
                public void onDisconnected(CameraDevice camera) {
                    camera.close();
                    cameraDevice = null;
                    ui.post(() -> gestureStatus.setText("Camera desconectada. Confere o cabo USB da webcam."));
                }

                @Override
                public void onError(CameraDevice camera, int error) {
                    camera.close();
                    cameraDevice = null;
                    ui.post(() -> gestureStatus.setText("Erro ao abrir a camera (codigo " + error + ")."));
                }
            }, ui);
        } catch (CameraAccessException | SecurityException e) {
            gestureStatus.setText("Nao consegui abrir a camera: " + e.getMessage());
        }
    }

    private void startPreview() {
        if (cameraDevice == null) return;
        if (!preview.isAvailable()) {
            preview.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
                @Override
                public void onSurfaceTextureAvailable(SurfaceTexture surface, int w, int h) {
                    startPreview();
                }

                @Override
                public void onSurfaceTextureSizeChanged(SurfaceTexture surface, int w, int h) {
                }

                @Override
                public boolean onSurfaceTextureDestroyed(SurfaceTexture surface) {
                    return true;
                }

                @Override
                public void onSurfaceTextureUpdated(SurfaceTexture surface) {
                }
            });
            return;
        }
        try {
            SurfaceTexture texture = preview.getSurfaceTexture();
            Size size = choosePreviewSize();
            texture.setDefaultBufferSize(size.getWidth(), size.getHeight());
            Surface surface = new Surface(texture);
            cameraDevice.createCaptureSession(Collections.singletonList(surface),
                    new CameraCaptureSession.StateCallback() {
                        @Override
                        public void onConfigured(CameraCaptureSession session) {
                            captureSession = session;
                            try {
                                android.hardware.camera2.CaptureRequest.Builder builder =
                                        cameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                                builder.addTarget(surface);
                                session.setRepeatingRequest(builder.build(), null, ui);
                                startSampling();
                            } catch (CameraAccessException e) {
                                ui.post(() -> gestureStatus.setText("Preview falhou: " + e.getMessage()));
                            }
                        }

                        @Override
                        public void onConfigureFailed(CameraCaptureSession session) {
                            ui.post(() -> gestureStatus.setText("Nao consegui configurar o preview da camera."));
                        }
                    }, ui);
        } catch (Exception e) {
            gestureStatus.setText("Preview falhou: " + e.getMessage());
        }
    }

    private Size choosePreviewSize() {
        try {
            CameraManager manager = (CameraManager) getSystemService(CAMERA_SERVICE);
            StreamConfigurationMap map = manager.getCameraCharacteristics(cameraDevice.getId())
                    .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            if (map != null) {
                Size[] sizes = map.getOutputSizes(SurfaceTexture.class);
                if (sizes != null && sizes.length > 0) {
                    Size best = sizes[0];
                    for (Size s : sizes) {
                        if (s.getWidth() <= 1280 && s.getWidth() > best.getWidth()) best = s;
                        if (best.getWidth() > 1280 && s.getWidth() < best.getWidth()) best = s;
                    }
                    return best;
                }
            }
        } catch (Exception ignored) {
        }
        return new Size(640, 480);
    }

    private void startSampling() {
        if (sampling) return;
        sampling = true;
        new Thread(() -> {
            while (sampling && cameraDevice != null) {
                try {
                    Bitmap frame = preview.getBitmap(320, 240);
                    if (frame != null) {
                        gestures.analyze(frame);
                        frame.recycle();
                    }
                    Thread.sleep(130);
                } catch (Exception e) {
                    break;
                }
            }
            sampling = false;
        }).start();
    }

    private void closeCamera() {
        sampling = false;
        try {
            if (captureSession != null) captureSession.close();
        } catch (Exception ignored) {
        }
        captureSession = null;
        try {
            if (cameraDevice != null) cameraDevice.close();
        } catch (Exception ignored) {
        }
        cameraDevice = null;
        gestures.reset();
    }

    // ---------------- Permissoes / ciclo de vida ----------------

    private boolean hasPermission(String permission) {
        return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    /** Devolve true se ja pode procurar; senao pede permissao. */
    private boolean requestNeededPermissions() {
        List<String> needed = new ArrayList<>();
        if (!hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)) {
            needed.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }
        if (Build.VERSION.SDK_INT >= 33
                && !hasPermission(Manifest.permission.NEARBY_WIFI_DEVICES)) {
            needed.add(Manifest.permission.NEARBY_WIFI_DEVICES);
        }
        if (Build.VERSION.SDK_INT >= 31) {
            if (!hasPermission(Manifest.permission.BLUETOOTH_SCAN)) {
                needed.add(Manifest.permission.BLUETOOTH_SCAN);
            }
            if (!hasPermission(Manifest.permission.BLUETOOTH_CONNECT)) {
                needed.add(Manifest.permission.BLUETOOTH_CONNECT);
            }
        }
        if (needed.isEmpty()) return true;
        setStatus("Preciso das permissoes de localizacao/dispositivos proximos para enxergar "
                + "Wi-Fi oculto e Bluetooth sem nome. Sem isso o Android esconde a lista.");
        requestPermissions(needed.toArray(new String[0]), REQ_PERMISSIONS);
        return false;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERMISSIONS) {
            discovery.scanAll();
        } else if (requestCode == REQ_CAMERA
                && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            refreshCameraList();
            openSelectedCamera();
        }
    }

    private void scheduleRepeatScan() {
        ui.postDelayed(() -> {
            if (repeatScan != null && repeatScan.isChecked() && !discovery.isScanning()) {
                discovery.scanAll();
            }
            scheduleRepeatScan();
        }, 60000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        closeCamera();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        closeCamera();
        if (discovery != null) discovery.stop();
        if (gatt != null) gatt.close();
        if (tts != null) tts.shutdown();
    }

    // ---------------- Helpers de UI ----------------

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams margins() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        lp.bottomMargin = dp(8);
        return lp;
    }

    private LinearLayout panel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        return panel;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        return row;
    }

    private TextView label(String text, int sizeSp, int color) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(sizeSp);
        tv.setTextColor(color);
        return tv;
    }

    private TextView sectionTitle(String text) {
        TextView tv = label(text, 21, COLOR_ACCENT);
        tv.setPadding(0, dp(14), 0, dp(6));
        return tv;
    }

    private Button bigButton(String text, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(16);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(COLOR_BUTTON);
        b.setAllCaps(false);
        b.setPadding(dp(10), dp(12), dp(10), dp(12));
        b.setOnClickListener(listener);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(3), dp(3), dp(3), dp(3));
        b.setLayoutParams(lp);
        return b;
    }

    private Button navButton(String text, View.OnClickListener listener) {
        Button b = bigButton(text, listener);
        b.setTextSize(15);
        return b;
    }

    private CheckBox check(String text) {
        CheckBox cb = new CheckBox(this);
        cb.setText(text);
        cb.setTextColor(COLOR_TEXT);
        cb.setTextSize(16);
        return cb;
    }

    private EditText edit(String hint, boolean password) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setHintTextColor(COLOR_MUTED);
        et.setTextColor(COLOR_TEXT);
        et.setBackgroundColor(COLOR_PANEL);
        et.setPadding(dp(10), dp(10), dp(10), dp(10));
        et.setSingleLine(true);
        return et;
    }

    private Spinner spinner(String[] items) {
        Spinner spinner = new Spinner(this);
        spinner.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, Arrays.asList(items)));
        spinner.setBackgroundColor(COLOR_PANEL);
        return spinner;
    }

    private void setStatus(String status) {
        if (statusText != null) statusText.setText(status);
    }

    private void log(String message) {
        ui.post(() -> {
            if (logText == null) return;
            String current = logText.getText().toString();
            String next = message + (current.isEmpty() ? "" : "\n\n" + current);
            if (next.length() > 6000) next = next.substring(0, 6000);
            logText.setText(next);
        });
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void vibrate() {
        try {
            Vibrator vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (vibrator != null) vibrator.vibrate(35);
        } catch (Exception ignored) {
        }
    }
}
