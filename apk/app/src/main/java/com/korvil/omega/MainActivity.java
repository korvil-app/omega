package com.korvil.omega;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Casca do Ômega: abre a página "Apps das IAs" do repositório
 * korvil-app/omega (GitHub Pages). Cada IA abre dentro do próprio
 * aplicativo, com seu ícone e logo originais vindos do repositório dela.
 * Atualizações feitas nos repositórios aparecem aqui sem reinstalar.
 */
public class MainActivity extends Activity {

    private static final String HOME = "https://korvil-app.github.io/omega/apps-ias/";
    private static final String VERSION_URL =
            "https://raw.githubusercontent.com/korvil-app/omega/main/apk/version.json";
    private static final int REQ_PERMISSIONS = 10;
    private static final int REQ_FILE = 11;

    private WebView web;
    private Button botaoReceber;
    private ReceberArquivos recebedor;
    private ValueCallback<Uri[]> fileCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF050510);
        web = new WebView(this);
        root.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        botaoReceber = new Button(this);
        botaoReceber.setText("Receber arquivos");
        botaoReceber.setTextColor(0xFFFFFFFF);
        botaoReceber.setBackgroundColor(0xCC7C3AED);
        FrameLayout.LayoutParams botaoParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        botaoParams.gravity = Gravity.BOTTOM | Gravity.END;
        botaoParams.setMargins(16, 16, 16, 16);
        root.addView(botaoReceber, botaoParams);
        botaoReceber.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mostrarReceberArquivos();
            }
        });

        Button botaoMicrofone = new Button(this);
        botaoMicrofone.setText("Testar microfone");
        botaoMicrofone.setTextColor(0xFFFFFFFF);
        botaoMicrofone.setBackgroundColor(0xCC7C3AED);
        FrameLayout.LayoutParams micParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        micParams.gravity = Gravity.BOTTOM | Gravity.START;
        micParams.setMargins(16, 16, 16, 16);
        root.addView(botaoMicrofone, micParams);
        botaoMicrofone.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                testarMicrofone();
            }
        });

        pedirMouseNativoUmaVez();
        ConexaoBox.ligar(this);
        aplicarTelaLigada();

        Button botaoConexao = new Button(this);
        botaoConexao.setText("Conexão Box");
        botaoConexao.setTextColor(0xFFFFFFFF);
        botaoConexao.setBackgroundColor(0xCC0E7490);
        FrameLayout.LayoutParams conexaoParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        conexaoParams.gravity = Gravity.TOP | Gravity.END;
        conexaoParams.setMargins(16, 16, 16, 16);
        root.addView(botaoConexao, conexaoParams);
        botaoConexao.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mostrarConexaoBox();
            }
        });

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setUserAgentString(s.getUserAgentString() + " KORVIL-OMEGA/1.5");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleUrl(request.getUrl().toString());
            }

            @Override
            @SuppressWarnings("deprecation")
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleUrl(url);
            }

            private boolean handleUrl(String url) {
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    return false; // abre dentro do Ômega
                }
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception ignored) {
                }
                return true;
            }


            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                injectCompat(view);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                injectCompat(view);
            }

            /** O navegador interno da TV Box (Android 10) não conhece
             *  roundRect; sem isso as IAs que desenham em canvas quebram. */
            private void injectCompat(WebView view) {
                String js = "(function(){"
                        + "if(window.CanvasRenderingContext2D && "
                        + "!CanvasRenderingContext2D.prototype.roundRect){"
                        + "CanvasRenderingContext2D.prototype.roundRect="
                        + "function(x,y,w,h,r){"
                        + "if(typeof r==='number')r=[r,r,r,r];"
                        + "else if(!r)r=[0,0,0,0];"
                        + "var tl=r[0]||0,tr=r[1]||0,br=r[2]||0,bl=r[3]||0;"
                        + "this.moveTo(x+tl,y);"
                        + "this.lineTo(x+w-tr,y);this.quadraticCurveTo(x+w,y,x+w,y+tr);"
                        + "this.lineTo(x+w,y+h-br);this.quadraticCurveTo(x+w,y+h,x+w-br,y+h);"
                        + "this.lineTo(x+bl,y+h);this.quadraticCurveTo(x,y+h,x,y+h-bl);"
                        + "this.lineTo(x,y+tl);this.quadraticCurveTo(x,y,x+tl,y);"
                        + "this.closePath();return this;};}"
                        + "})();";
                view.evaluateJavascript(js, null);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request,
                                        WebResourceError error) {
                if (request.isForMainFrame()) {
                    String html = "<html><body style='background:#050510;color:#fff;"
                            + "font-family:sans-serif;text-align:center;padding-top:20%'>"
                            + "<h2>Ômega sem conexão</h2>"
                            + "<p>Confira se a TV Box está no Wi-Fi da casa.</p>"
                            + "<p><a style='color:#c084fc;font-size:22px' href='" + HOME
                            + "'>Tentar de novo</a></p></body></html>";
                    view.loadDataWithBaseURL(HOME, html, "text/html", "UTF-8", null);
                }
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        request.grant(request.getResources());
                    }
                });
            }

            @Override
            public boolean onShowFileChooser(WebView view,
                                             ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (fileCallback != null) {
                    fileCallback.onReceiveValue(null);
                }
                fileCallback = callback;
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                try {
                    startActivityForResult(
                            Intent.createChooser(intent, "Escolher arquivo"), REQ_FILE);
                    return true;
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
            }
        });

        requestMediaPermissions();
        checkForUpdate();

        if (savedInstanceState != null) {
            web.restoreState(savedInstanceState);
        } else {
            web.loadUrl(HOME);
        }
    }

    /** Procura versão nova do Ômega no repositório e oferece atualizar. */
    private void checkForUpdate() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    HttpURLConnection c = (HttpURLConnection)
                            new URL(VERSION_URL).openConnection();
                    c.setConnectTimeout(8000);
                    c.setReadTimeout(8000);
                    BufferedReader r = new BufferedReader(
                            new InputStreamReader(c.getInputStream(), "UTF-8"));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                    r.close();
                    JSONObject json = new JSONObject(sb.toString());
                    final int remoteCode = json.getInt("versionCode");
                    final String remoteName = json.optString("versionName", "");
                    final String apkUrl = json.getString("apkUrl");
                    int localCode = getPackageManager()
                            .getPackageInfo(getPackageName(), 0).versionCode;
                    if (remoteCode > localCode) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                new AlertDialog.Builder(MainActivity.this)
                                        .setTitle("Ômega " + remoteName)
                                        .setMessage("Tem uma versão nova do Ômega. "
                                                + "Baixar e atualizar agora?")
                                        .setPositiveButton("Atualizar agora",
                                                new DialogInterface.OnClickListener() {
                                                    @Override
                                                    public void onClick(DialogInterface d, int w) {
                                                        downloadUpdate(apkUrl);
                                                    }
                                                })
                                        .setNegativeButton("Depois", null)
                                        .show();
                            }
                        });
                    }
                } catch (Exception ignored) {
                    // Sem internet ou sem versão nova: segue normal.
                }
            }
        }).start();
    }

    private void downloadUpdate(final String apkUrl) {
        Toast.makeText(this, "Baixando a atualização do Ômega...",
                Toast.LENGTH_LONG).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    HttpURLConnection c = (HttpURLConnection)
                            new URL(apkUrl).openConnection();
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(60000);
                    java.io.InputStream in = c.getInputStream();
                    java.io.ByteArrayOutputStream buffer =
                            new java.io.ByteArrayOutputStream();
                    byte[] chunk = new byte[8192];
                    int n;
                    while ((n = in.read(chunk)) > 0) buffer.write(chunk, 0, n);
                    in.close();
                    byte[] apk = buffer.toByteArray();
                    if (apkUrl.endsWith(".b64")) {
                        apk = android.util.Base64.decode(
                                new String(apk, "UTF-8"),
                                android.util.Base64.DEFAULT);
                    }
                    java.io.File out = new java.io.File(getCacheDir(), "Omega.apk");
                    java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
                    fos.write(apk);
                    fos.close();
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Intent intent = new Intent(Intent.ACTION_VIEW);
                            intent.setDataAndType(
                                    Uri.parse("content://com.korvil.omega.files/Omega.apk"),
                                    "application/vnd.android.package-archive");
                            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                                    | Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(intent);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(MainActivity.this,
                                    "Não consegui baixar a atualização.",
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }


    /** Liga/desliga o recebimento de arquivos pelo Wi-Fi da casa. */
    private void mostrarReceberArquivos() {
        if (recebedor == null) {
            recebedor = new ReceberArquivos(this,
                    new ReceberArquivos.AoReceber() {
                        @Override
                        public void arquivoRecebido(final java.io.File arquivo) {
                            runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    avisarArquivoRecebido(arquivo);
                                }
                            });
                        }
                    });
        }
        try {
            if (!recebedor.estaRodando()) {
                if (Build.VERSION.SDK_INT >= 23
                        && Build.VERSION.SDK_INT <= 29
                        && checkSelfPermission(
                                Manifest.permission.WRITE_EXTERNAL_STORAGE)
                                != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{
                            Manifest.permission.WRITE_EXTERNAL_STORAGE},
                            REQ_PERMISSIONS);
                }
                recebedor.iniciar();
            }
            String ip = ReceberArquivos.enderecoLocal();
            String endereco = ip == null
                    ? "Confira o endereço nas configurações de Wi-Fi"
                    : "http://" + ip + ":" + ReceberArquivos.PORTA;
            botaoReceber.setText("Recebendo arquivos");
            new AlertDialog.Builder(this)
                    .setTitle("Receber arquivos pelo Wi-Fi")
                    .setMessage("No celular ou notebook, conectado no mesmo "
                            + "Wi-Fi da casa, abra:\n\n" + endereco
                            + "\n\nCódigo: " + recebedor.getCodigo()
                            + "\n\nEscolha o arquivo lá e ele cai aqui na "
                            + "TV Box, na pasta Downloads/Omega. "
                            + "Se for um programa (.apk), eu pergunto se "
                            + "quer instalar.")
                    .setPositiveButton("Fechar", null)
                    .setNegativeButton("Parar de receber",
                            new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface d, int w) {
                                    recebedor.parar();
                                    botaoReceber.setText("Receber arquivos");
                                    Toast.makeText(MainActivity.this,
                                            "Recebimento desligado.",
                                            Toast.LENGTH_SHORT).show();
                                }
                            })
                    .show();
        } catch (Exception e) {
            Toast.makeText(this,
                    "Não consegui ligar o recebimento. "
                            + "Confira o Wi-Fi da TV Box.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void avisarArquivoRecebido(final java.io.File arquivo) {
        boolean apk = arquivo.getName().toLowerCase(java.util.Locale.US)
                .endsWith(".apk");
        if (!apk) {
            Toast.makeText(this, "Recebido: " + arquivo.getName()
                    + " (pasta Downloads/Omega)", Toast.LENGTH_LONG).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Programa recebido")
                .setMessage(arquivo.getName()
                        + "\n\nQuer instalar esse programa agora?")
                .setPositiveButton("Instalar agora",
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                Intent intent = new Intent(Intent.ACTION_VIEW);
                                intent.setDataAndType(Uri.parse(
                                        "content://com.korvil.omega.files"
                                                + "/recebidos/"
                                                + Uri.encode(arquivo.getName())),
                                        "application/vnd.android.package-archive");
                                intent.addFlags(
                                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                                                | Intent.FLAG_ACTIVITY_NEW_TASK);
                                startActivity(intent);
                            }
                        })
                .setNegativeButton("Depois", null)
                .show();
    }

    /** Mostra se a TV Box enxerga algum microfone e ouve 3 segundos
     *  para medir o nível. Saída de áudio e tvAuto* não ligam microfone:
     *  microfone é entrada, normalmente USB ou webcam com microfone. */
    private void testarMicrofone() {
        if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                        != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},
                    REQ_PERMISSIONS);
            Toast.makeText(this, "Permita o microfone e toque de novo.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        final StringBuilder entradas = new StringBuilder();
        try {
            android.media.AudioManager am = (android.media.AudioManager)
                    getSystemService(Context.AUDIO_SERVICE);
            android.media.AudioDeviceInfo[] devices =
                    am.getDevices(android.media.AudioManager.GET_DEVICES_INPUTS);
            if (devices.length == 0) {
                entradas.append("Nenhuma entrada de áudio encontrada.");
            }
            for (android.media.AudioDeviceInfo d : devices) {
                if (entradas.length() > 0) entradas.append("\n");
                entradas.append("- ").append(d.getProductName())
                        .append(" (").append(tipoEntrada(d.getType())).append(")");
            }
        } catch (Exception e) {
            entradas.append("Não consegui listar as entradas de áudio.");
        }
        new AlertDialog.Builder(this)
                .setTitle("Testar microfone")
                .setMessage("Entradas que a TV Box enxerga:\n" + entradas
                        + "\n\nAo tocar em Começar, fale perto do microfone "
                        + "por uns 3 segundos.")
                .setPositiveButton("Começar",
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                ouvirMicrofone(entradas.toString());
                            }
                        })
                .setNegativeButton("Fechar", null)
                .show();
    }

    private String tipoEntrada(int tipo) {
        switch (tipo) {
            case android.media.AudioDeviceInfo.TYPE_BUILTIN_MIC:
                return "microfone embutido";
            case android.media.AudioDeviceInfo.TYPE_USB_DEVICE:
            case android.media.AudioDeviceInfo.TYPE_USB_HEADSET:
                return "USB";
            case android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO:
                return "Bluetooth";
            case android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET:
                return "fone com microfone";
            case android.media.AudioDeviceInfo.TYPE_HDMI:
            case android.media.AudioDeviceInfo.TYPE_HDMI_ARC:
                return "HDMI";
            default:
                return "tipo " + tipo;
        }
    }

    private void ouvirMicrofone(final String entradas) {
        Toast.makeText(this, "Ouvindo... fale agora.", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                int maximo = 0;
                String erro = null;
                android.media.AudioRecord gravador = null;
                try {
                    int taxa = 16000;
                    int minimo = android.media.AudioRecord.getMinBufferSize(
                            taxa, android.media.AudioFormat.CHANNEL_IN_MONO,
                            android.media.AudioFormat.ENCODING_PCM_16BIT);
                    gravador = new android.media.AudioRecord(
                            android.media.MediaRecorder.AudioSource.MIC, taxa,
                            android.media.AudioFormat.CHANNEL_IN_MONO,
                            android.media.AudioFormat.ENCODING_PCM_16BIT,
                            Math.max(minimo, taxa * 2));
                    if (gravador.getState()
                            != android.media.AudioRecord.STATE_INITIALIZED) {
                        erro = "O Android não conseguiu abrir o microfone.";
                    } else {
                        gravador.startRecording();
                        short[] buffer = new short[1600];
                        long fim = System.currentTimeMillis() + 3000;
                        while (System.currentTimeMillis() < fim) {
                            int lidos = gravador.read(buffer, 0, buffer.length);
                            for (int i = 0; i < lidos; i++) {
                                int v = Math.abs((int) buffer[i]);
                                if (v > maximo) maximo = v;
                            }
                        }
                        gravador.stop();
                    }
                } catch (Exception e) {
                    erro = "Erro ao testar: " + e.getMessage();
                } finally {
                    if (gravador != null) gravador.release();
                }
                final int nivel = maximo;
                final String erroFinal = erro;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        String resultado;
                        if (erroFinal != null) {
                            resultado = erroFinal;
                        } else if (nivel > 500) {
                            resultado = "Microfone funcionando! "
                                    + "Nível captado: " + nivel + " de 32767.";
                        } else {
                            resultado = "Quase nenhum som captado (nível "
                                    + nivel + "). Provavelmente não há "
                                    + "microfone ligado: conecte uma webcam "
                                    + "com microfone ou um microfone USB na "
                                    + "TV Box e teste de novo. As opções de "
                                    + "saída de áudio e tvAuto não ligam "
                                    + "microfone.";
                        }
                        new AlertDialog.Builder(MainActivity.this)
                                .setTitle("Resultado do microfone")
                                .setMessage(resultado + "\n\nEntradas:\n"
                                        + entradas)
                                .setPositiveButton("Fechar", null)
                                .show();
                    }
                });
            }
        }).start();
    }

    private void requestMediaPermissions() {
        if (Build.VERSION.SDK_INT >= 23) {
            boolean camera = checkSelfPermission(Manifest.permission.CAMERA)
                    == PackageManager.PERMISSION_GRANTED;
            boolean mic = checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED;
            if (!camera || !mic) {
                requestPermissions(new String[]{
                        Manifest.permission.CAMERA,
                        Manifest.permission.RECORD_AUDIO}, REQ_PERMISSIONS);
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FILE && fileCallback != null) {
            Uri[] result = null;
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                result = new Uri[]{data.getData()};
            }
            fileCallback.onReceiveValue(result);
            fileCallback = null;
        }
    }


    /** Mouse nativo na Box inteira: pede a ativação uma vez só. */
    private void pedirMouseNativoUmaVez() {
        try {
            String ativos = android.provider.Settings.Secure.getString(
                    getContentResolver(),
                    android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (ativos != null && ativos.contains(getPackageName() + "/")) return;
            android.content.SharedPreferences prefs =
                    getSharedPreferences("omega", MODE_PRIVATE);
            if (prefs.getBoolean("mouse_nativo_pedido", false)) return;
            prefs.edit().putBoolean("mouse_nativo_pedido", true).apply();
            new AlertDialog.Builder(this)
                    .setTitle("Mouse nativo do Ômega")
                    .setMessage("Para o cursor azul funcionar na TV Box inteira, "
                            + "ative uma vez só: Acessibilidade, Mouse nativo do Ômega, Ativar. "
                            + "Depois as setas movem e Enter clica em qualquer tela.")
                    .setPositiveButton("Ativar agora", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            try {
                                startActivity(new Intent(
                                        android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));
                            } catch (Exception ignored) {}
                        }
                    })
                    .setNegativeButton("Depois", null)
                    .show();
        } catch (Exception ignored) {}
    }


    private void aplicarTelaLigada() {
        boolean tela = getSharedPreferences("omega", MODE_PRIVATE)
                .getBoolean("tela_ligada", false);
        if (tela) {
            getWindow().addFlags(
                    android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(
                    android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    /** Painel nativo da Box: conexão, fila, espelho e as configurações
     *  do sistema (celular + computador) funcionando de verdade nela. */
    private void mostrarConexaoBox() {
        ConexaoBox.ligar(this);
        final android.content.SharedPreferences prefs =
                getSharedPreferences("omega", MODE_PRIVATE);
        String ip = ReceberArquivos.enderecoLocal();
        String endereco = ip == null ? "sem endereço — confira o Wi-Fi"
                : "http://" + ip + ":" + ConexaoBox.PORTA;
        FilaBox fila = new FilaBox(this);
        String estado = (ConexaoBox.online ? "Online" : "Offline — continua ligada")
                + "\nFila na Box: " + fila.quantidade() + " item(ns), "
                + fila.bytes() + " bytes"
                + "\nNo celular/computador, mesmo Wi-Fi, abra:\n" + endereco
                + "\nCódigo da ponte: " + ConexaoBox.codigo(this)
                + "\nSempre ligada: "
                + (prefs.getBoolean("manter_ligado", true) ? "sim" : "não")
                + " · Tela sempre ligada: "
                + (prefs.getBoolean("tela_ligada", false) ? "sim" : "não");
        final String[] opcoes = {
                "Ativar espelho da tela (celular vê e toca na Box)",
                "Hotspot reserva: ligar/desligar",
                "Sempre ligada: ligar/desligar",
                "Tela sempre ligada: ligar/desligar",
                "Mouse nativo (acessibilidade)",
                "Wi-Fi e rede",
                "Bluetooth",
                "Som",
                "Tela e brilho",
                "Teclado e entrada",
                "Aplicativos",
                "Armazenamento",
                "Data e hora",
                "Configurações do sistema"};
        new AlertDialog.Builder(this)
                .setTitle("Conexão Box")
                .setMessage(estado)
                .setItems(opcoes, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int qual) {
                        switch (qual) {
                            case 0:
                                startActivity(new Intent(MainActivity.this,
                                        EspelhoActivity.class));
                                break;
                            case 1:
                                boolean reserva = !prefs.getBoolean(
                                        "hotspot_reserva", false);
                                prefs.edit().putBoolean("hotspot_reserva",
                                        reserva).apply();
                                if (reserva && Build.VERSION.SDK_INT >= 23
                                        && checkSelfPermission(
                                                Manifest.permission
                                                        .ACCESS_FINE_LOCATION)
                                                != PackageManager
                                                        .PERMISSION_GRANTED) {
                                    requestPermissions(new String[]{
                                            Manifest.permission
                                                    .ACCESS_FINE_LOCATION},
                                            REQ_PERMISSIONS);
                                    Toast.makeText(MainActivity.this,
                                            "Permita a localização uma vez "
                                                    + "para o hotspot reserva.",
                                            Toast.LENGTH_LONG).show();
                                }
                                ConexaoBox.ligar(MainActivity.this);
                                mostrarConexaoBox();
                                break;
                            case 2:
                                prefs.edit().putBoolean("manter_ligado",
                                        !prefs.getBoolean("manter_ligado", true))
                                        .apply();
                                ConexaoBox.ligar(MainActivity.this);
                                mostrarConexaoBox();
                                break;
                            case 3:
                                prefs.edit().putBoolean("tela_ligada",
                                        !prefs.getBoolean("tela_ligada", false))
                                        .apply();
                                aplicarTelaLigada();
                                mostrarConexaoBox();
                                break;
                            case 4:
                                abrirConfiguracao(
                                        android.provider.Settings
                                                .ACTION_ACCESSIBILITY_SETTINGS);
                                break;
                            case 5:
                                abrirConfiguracao(
                                        android.provider.Settings
                                                .ACTION_WIFI_SETTINGS);
                                break;
                            case 6:
                                abrirConfiguracao(
                                        android.provider.Settings
                                                .ACTION_BLUETOOTH_SETTINGS);
                                break;
                            case 7:
                                abrirConfiguracao(
                                        android.provider.Settings
                                                .ACTION_SOUND_SETTINGS);
                                break;
                            case 8:
                                abrirConfiguracao(
                                        android.provider.Settings
                                                .ACTION_DISPLAY_SETTINGS);
                                break;
                            case 9:
                                abrirConfiguracao(
                                        android.provider.Settings
                                                .ACTION_INPUT_METHOD_SETTINGS);
                                break;
                            case 10:
                                abrirConfiguracao(
                                        android.provider.Settings
                                                .ACTION_APPLICATION_SETTINGS);
                                break;
                            case 11:
                                abrirConfiguracao(
                                        android.provider.Settings
                                                .ACTION_INTERNAL_STORAGE_SETTINGS);
                                break;
                            case 12:
                                abrirConfiguracao(
                                        android.provider.Settings
                                                .ACTION_DATE_SETTINGS);
                                break;
                            default:
                                abrirConfiguracao(
                                        android.provider.Settings
                                                .ACTION_SETTINGS);
                                break;
                        }
                    }
                })
                .setNegativeButton("Fechar", null)
                .show();
    }

    private void abrirConfiguracao(String acao) {
        try {
            startActivity(new Intent(acao));
        } catch (Exception e) {
            try {
                startActivity(new Intent(
                        android.provider.Settings.ACTION_SETTINGS));
            } catch (Exception ignored) {
                Toast.makeText(this, "Esta Box não abriu essa configuração.",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && web != null && web.canGoBack()) {
            web.goBack();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_MENU && web != null) {
            web.loadUrl(HOME);
            Toast.makeText(this, "Ômega — Apps das IAs", Toast.LENGTH_SHORT).show();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (web != null) {
            web.saveState(outState);
        }
    }

    @Override
    protected void onDestroy() {
        if (recebedor != null) recebedor.parar();
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
