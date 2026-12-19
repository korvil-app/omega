package com.korvil.fonecasa;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.KeyEvent;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Estado e regras do KORVIL Fone Casa.
 *
 * Dois dispositivos: Lampada Steck e Plug: TV Sala. O estado
 * (ligado/desligado) fica salvo no aparelho. Como ainda nao ha ponte
 * Tuya/SmartLife integrada, o controle real so acontece se o usuario
 * configurar uma "URL de comando" (webhook local) para o dispositivo:
 * ao alternar, o app chama essa URL. Sem URL, ele registra a intencao
 * no log e avisa que falta a ponte — nao finge que o aparelho obedeceu.
 */
public final class CasaStore {

    public static final String PREFS = "korvil_fone_casa";

    public static final int DEV_LAMPADA = 0;
    public static final int DEV_PLUGUE = 1;

    // Acoes possiveis para cada toque do fone.
    public static final int ACAO_NADA = 0;
    public static final int ACAO_LAMPADA = 1;
    public static final int ACAO_PLUGUE = 2;
    public static final int ACAO_AMBOS = 3;
    public static final String[] ACAO_NOMES = {
            "Nada", "Lâmpada Steck", "Plug: TV Sala", "Os dois juntos"
    };

    private static final String[] DEV_NOME = {"Lâmpada Steck", "Plug: TV Sala"};
    private static final String[] DEV_ID = {"lampada", "plugue"};

    // Ultimo botao recebido do fone (para a tela mostrar no teste).
    public static volatile String ultimoBotao = "nenhum ainda";
    public static volatile String ultimoResultado = "";

    private static long lastKeyTime = 0;
    private static int lastKeyCode = -1;

    private CasaStore() {
    }

    public static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String nomeDispositivo(int dev) {
        return DEV_NOME[dev];
    }

    public static boolean isLigado(Context ctx, int dev) {
        return prefs(ctx).getBoolean("estado_" + DEV_ID[dev], false);
    }

    private static void setLigado(Context ctx, int dev, boolean ligado) {
        prefs(ctx).edit().putBoolean("estado_" + DEV_ID[dev], ligado).apply();
    }

    public static String getUrl(Context ctx, int dev) {
        return prefs(ctx).getString("url_" + DEV_ID[dev], "");
    }

    public static void setUrl(Context ctx, int dev, String url) {
        prefs(ctx).edit().putString("url_" + DEV_ID[dev],
                url == null ? "" : url.trim()).apply();
    }

    /** Metodo HTTP da URL de comando: "GET" (padrao) ou "POST". */
    public static String getMetodo(Context ctx, int dev) {
        return prefs(ctx).getString("metodo_" + DEV_ID[dev], "GET");
    }

    public static void setMetodo(Context ctx, int dev, String metodo) {
        prefs(ctx).edit().putString("metodo_" + DEV_ID[dev], metodo).apply();
    }

    // ---- Mapeamento toque -> acao (salvo para sempre) ----

    /** toque: 1 = play/pause, 2 = proximo, 3 = anterior. */
    public static int getAcao(Context ctx, int toque) {
        int padrao = toque == 1 ? ACAO_LAMPADA
                : toque == 2 ? ACAO_PLUGUE : ACAO_AMBOS;
        return prefs(ctx).getInt("acao_toque_" + toque, padrao);
    }

    public static void setAcao(Context ctx, int toque, int acao) {
        prefs(ctx).edit().putInt("acao_toque_" + toque, acao).apply();
    }

    // ---- Fone escolhido ----

    public static String getFoneEndereco(Context ctx) {
        return prefs(ctx).getString("fone_endereco", "");
    }

    public static String getFoneNome(Context ctx) {
        return prefs(ctx).getString("fone_nome", "");
    }

    public static void setFone(Context ctx, String endereco, String nome) {
        prefs(ctx).edit()
                .putString("fone_endereco", endereco == null ? "" : endereco)
                .putString("fone_nome", nome == null ? "" : nome)
                .apply();
    }

    public static boolean isServicoAtivo(Context ctx) {
        return prefs(ctx).getBoolean("servico_ativo", true);
    }

    public static void setServicoAtivo(Context ctx, boolean ativo) {
        prefs(ctx).edit().putBoolean("servico_ativo", ativo).apply();
    }

    // ---- Log ----

    public static synchronized void log(Context ctx, String msg) {
        String hora = new SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                .format(new Date());
        SharedPreferences p = prefs(ctx);
        String atual = p.getString("log", "");
        String novo = hora + "  " + msg + "\n" + atual;
        // Mantem no maximo ~40 linhas.
        String[] linhas = novo.split("\n");
        if (linhas.length > 40) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 40; i++) {
                sb.append(linhas[i]).append("\n");
            }
            novo = sb.toString();
        }
        p.edit().putString("log", novo).apply();
    }

    public static String getLog(Context ctx) {
        String l = prefs(ctx).getString("log", "");
        return l.isEmpty() ? "(nenhuma ação ainda)" : l;
    }

    public static void limparLog(Context ctx) {
        prefs(ctx).edit().putString("log", "").apply();
    }

    // ---- Alternar dispositivo ----

    /**
     * Alterna um dispositivo: muda o estado salvo, da feedback
     * (som/vibracao), registra no log e, se houver URL de comando,
     * chama a URL. Sem URL, avisa que falta a ponte.
     * origem: texto curto de onde veio o comando ("tela", "fone 1 toque"...).
     */
    public static void alternar(final Context ctx, final int dev, String origem) {
        final Context app = ctx.getApplicationContext();
        final boolean novoEstado = !isLigado(app, dev);
        setLigado(app, dev, novoEstado);
        feedback(app, novoEstado);
        String estadoTxt = novoEstado ? "LIGADO" : "DESLIGADO";
        // Quem executa ligar/desligar e a Omega, ligada pela S.O.K.
        log(app, "Ômega executou: " + DEV_NOME[dev] + " "
                + (novoEstado ? "ligada" : "desligada")
                + " (" + origem + ")");

        final String url = getUrl(app, dev);
        if (url == null || url.trim().isEmpty()) {
            ultimoResultado = DEV_NOME[dev] + " marcado como " + estadoTxt
                    + ", mas sem ponte/URL ele ainda não obedece de verdade.";
            log(app, "Sem URL de comando: falta a ponte para "
                    + DEV_NOME[dev] + " obedecer de verdade.");
            return;
        }
        ultimoResultado = "Enviando comando para " + DEV_NOME[dev] + "...";
        final String metodo = getMetodo(app, dev);
        new Thread(new Runnable() {
            @Override
            public void run() {
                String resultado = chamarUrl(url.trim(), metodo, dev, novoEstado);
                ultimoResultado = resultado;
                log(app, resultado);
            }
        }, "korvil-webhook").start();
    }

    public static void executarAcao(Context ctx, int acao, String origem) {
        switch (acao) {
            case ACAO_LAMPADA:
                alternar(ctx, DEV_LAMPADA, origem);
                break;
            case ACAO_PLUGUE:
                alternar(ctx, DEV_PLUGUE, origem);
                break;
            case ACAO_AMBOS:
                alternar(ctx, DEV_LAMPADA, origem);
                alternar(ctx, DEV_PLUGUE, origem);
                break;
            default:
                ultimoResultado = "Toque sem ação configurada.";
                log(ctx, "Toque recebido sem ação (" + origem + ").");
                break;
        }
    }

    /**
     * Trata um botao de midia vindo do fone. Retorna true se era um
     * botao conhecido (e foi tratado).
     */
    public static boolean tratarBotaoMidia(Context ctx, int keyCode, String origem) {
        int toque;
        String nomeBotao;
        switch (keyCode) {
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
            case KeyEvent.KEYCODE_HEADSETHOOK:
                toque = 1;
                nomeBotao = "play/pause (1 toque)";
                break;
            case KeyEvent.KEYCODE_MEDIA_PLAY:
                toque = 1;
                nomeBotao = "play (1 toque)";
                break;
            case KeyEvent.KEYCODE_MEDIA_PAUSE:
                toque = 1;
                nomeBotao = "pause (1 toque)";
                break;
            case KeyEvent.KEYCODE_MEDIA_NEXT:
                toque = 2;
                nomeBotao = "próximo (2 toques na maioria dos fones)";
                break;
            case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
                toque = 3;
                nomeBotao = "anterior (3 toques na maioria dos fones)";
                break;
            case KeyEvent.KEYCODE_MEDIA_STOP:
                ultimoBotao = "stop";
                log(ctx, "Botão do fone: stop (sem ação).");
                return true;
            default:
                return false;
        }

        // Evita disparo duplicado (alguns fones mandam o evento 2x).
        long agora = System.currentTimeMillis();
        if (keyCode == lastKeyCode && agora - lastKeyTime < 500) {
            return true;
        }
        lastKeyCode = keyCode;
        lastKeyTime = agora;

        ultimoBotao = nomeBotao;
        int acao = getAcao(ctx, toque);
        log(ctx, "Botão do fone: " + nomeBotao + " -> " + ACAO_NOMES[acao]);
        executarAcao(ctx, acao, origem + " " + toque + " toque(s)");
        return true;
    }

    // ---- Webhook ----

    private static String chamarUrl(String urlBase, String metodo, int dev,
                                    boolean ligado) {
        HttpURLConnection conn = null;
        try {
            String estado = ligado ? "ligado" : "desligado";
            String onoff = ligado ? "on" : "off";
            String urlTxt = urlBase
                    .replace("{estado}", estado)
                    .replace("{onoff}", onoff)
                    .replace("{dispositivo}", DEV_ID[dev]);
            URL url = new URL(urlTxt);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            conn.setRequestMethod("POST".equals(metodo) ? "POST" : "GET");
            if ("POST".equals(metodo)) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json");
                String corpo = "{\"dispositivo\":\"" + DEV_ID[dev]
                        + "\",\"estado\":\"" + estado
                        + "\",\"onoff\":\"" + onoff + "\"}";
                OutputStream os = conn.getOutputStream();
                os.write(corpo.getBytes(StandardCharsets.UTF_8));
                os.close();
            }
            int codigo = conn.getResponseCode();
            // Le um pouco da resposta para completar a chamada.
            try {
                BufferedReader br = new BufferedReader(new InputStreamReader(
                        codigo >= 400 ? conn.getErrorStream()
                                : conn.getInputStream(),
                        StandardCharsets.UTF_8));
                br.readLine();
                br.close();
            } catch (Exception ignored) {
            }
            if (codigo >= 200 && codigo < 300) {
                return "Comando enviado para " + DEV_NOME[dev]
                        + " (resposta " + codigo + ").";
            }
            return "A URL de " + DEV_NOME[dev] + " respondeu " + codigo
                    + " — confira a ponte/URL. O estado salvo pode não ser o real.";
        } catch (Exception e) {
            String detalhe = e.getMessage();
            return "Falha ao chamar a URL de " + DEV_NOME[dev]
                    + (detalhe != null ? ": " + detalhe : "")
                    + ". O estado salvo pode não ser o real.";
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    // ---- Feedback ----

    private static void feedback(final Context ctx, final boolean ligado) {
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                try {
                    ToneGenerator tg = new ToneGenerator(
                            AudioManager.STREAM_MUSIC, 60);
                    tg.startTone(ligado
                            ? ToneGenerator.TONE_PROP_BEEP
                            : ToneGenerator.TONE_PROP_NACK, 150);
                    // Libera depois do bipe.
                    new Handler(Looper.getMainLooper()).postDelayed(
                            new Runnable() {
                                @Override
                                public void run() {
                                    try {
                                        tg.release();
                                    } catch (Exception ignored) {
                                    }
                                }
                            }, 400);
                } catch (Exception ignored) {
                }
                try {
                    Vibrator v = (Vibrator) ctx.getSystemService(
                            Context.VIBRATOR_SERVICE);
                    if (v != null && v.hasVibrator()) {
                        if (Build.VERSION.SDK_INT >= 26) {
                            v.vibrate(VibrationEffect.createOneShot(
                                    ligado ? 80 : 160,
                                    VibrationEffect.DEFAULT_AMPLITUDE));
                        } else {
                            v.vibrate(ligado ? 80 : 160);
                        }
                    }
                } catch (Exception ignored) {
                }
            }
        });
    }
}
