package com.korvil.fonecasa;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.IBinder;
import android.view.KeyEvent;

/**
 * Servico em primeiro plano que mantem uma sessao de midia ativa.
 * E essa sessao que faz o Android entregar os toques do fone
 * Bluetooth (play/pause, proximo, anterior) para este programa,
 * mesmo com a tela fechada.
 */
public class FoneService extends Service {

    public static final String ACTION_START = "com.korvil.fonecasa.START";
    public static final String ACTION_STOP = "com.korvil.fonecasa.STOP";
    public static final String ACTION_MEDIA_BUTTON =
            "com.korvil.fonecasa.MEDIA_BUTTON";
    public static final String EXTRA_KEYCODE = "keycode";

    private static final String CHANNEL_ID = "korvil_fone_casa";
    private static final int NOTIF_ID = 2001;

    public static volatile boolean running = false;

    private MediaSession session;
    private AudioManager audioManager;
    private AudioFocusRequest focusRequest;

    public static void iniciar(Context ctx) {
        Intent i = new Intent(ctx, FoneService.class);
        i.setAction(ACTION_START);
        if (Build.VERSION.SDK_INT >= 26) {
            ctx.startForegroundService(i);
        } else {
            ctx.startService(i);
        }
    }

    public static void parar(Context ctx) {
        Intent i = new Intent(ctx, FoneService.class);
        i.setAction(ACTION_STOP);
        try {
            ctx.startService(i);
        } catch (Exception ignored) {
            ctx.stopService(new Intent(ctx, FoneService.class));
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        criarCanal();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : null;
        if (ACTION_STOP.equals(action)) {
            CasaStore.setServicoAtivo(this, false);
            pararTudo();
            stopSelf();
            return START_NOT_STICKY;
        }

        CasaStore.setServicoAtivo(this, true);
        startForeground(NOTIF_ID, montarNotificacao());
        garantirSessao();
        running = true;

        if (ACTION_MEDIA_BUTTON.equals(action) && intent != null) {
            int keyCode = intent.getIntExtra(EXTRA_KEYCODE, -1);
            if (keyCode >= 0) {
                CasaStore.tratarBotaoMidia(this, keyCode, "fone");
                atualizarNotificacao();
            }
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        pararTudo();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void garantirSessao() {
        if (session != null) {
            return;
        }
        // Pede foco de audio: ajuda o Android a entregar os botoes
        // de midia do fone para esta sessao.
        try {
            audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (audioManager != null && Build.VERSION.SDK_INT >= 26) {
                AudioAttributes attrs = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build();
                focusRequest = new AudioFocusRequest.Builder(
                        AudioManager.AUDIOFOCUS_GAIN)
                        .setAudioAttributes(attrs)
                        .setOnAudioFocusChangeListener(
                                new AudioManager.OnAudioFocusChangeListener() {
                                    @Override
                                    public void onAudioFocusChange(int f) {
                                        // Mantemos a sessao ativa mesmo
                                        // perdendo o foco momentaneamente.
                                    }
                                })
                        .build();
                audioManager.requestAudioFocus(focusRequest);
            }
        } catch (Exception ignored) {
        }

        session = new MediaSession(this, "KORVIL Fone Casa");
        session.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS
                | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        session.setCallback(new MediaSession.Callback() {
            @Override
            public boolean onMediaButtonEvent(Intent mediaButtonIntent) {
                KeyEvent event = mediaButtonIntent != null
                        ? (KeyEvent) mediaButtonIntent.getParcelableExtra(
                                Intent.EXTRA_KEY_EVENT)
                        : null;
                if (event != null
                        && event.getAction() == KeyEvent.ACTION_DOWN
                        && event.getRepeatCount() == 0) {
                    boolean tratado = CasaStore.tratarBotaoMidia(
                            FoneService.this, event.getKeyCode(), "fone");
                    atualizarNotificacao();
                    if (tratado) {
                        return true;
                    }
                }
                return super.onMediaButtonEvent(mediaButtonIntent);
            }

            @Override
            public void onPlay() {
                CasaStore.tratarBotaoMidia(FoneService.this,
                        KeyEvent.KEYCODE_MEDIA_PLAY, "fone");
                atualizarNotificacao();
            }

            @Override
            public void onPause() {
                CasaStore.tratarBotaoMidia(FoneService.this,
                        KeyEvent.KEYCODE_MEDIA_PAUSE, "fone");
                atualizarNotificacao();
            }

            @Override
            public void onSkipToNext() {
                CasaStore.tratarBotaoMidia(FoneService.this,
                        KeyEvent.KEYCODE_MEDIA_NEXT, "fone");
                atualizarNotificacao();
            }

            @Override
            public void onSkipToPrevious() {
                CasaStore.tratarBotaoMidia(FoneService.this,
                        KeyEvent.KEYCODE_MEDIA_PREVIOUS, "fone");
                atualizarNotificacao();
            }
        });
        session.setMetadata(new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, "KORVIL Fone Casa")
                .putString(MediaMetadata.METADATA_KEY_ARTIST,
                        "1 toque: lâmpada · 2: plugue · 3: os dois")
                .build());
        atualizarEstadoReproducao();
        session.setActive(true);
        CasaStore.log(this, "Serviço do fone ligado, esperando toques.");
    }

    private void atualizarEstadoReproducao() {
        if (session == null) {
            return;
        }
        long acoes = PlaybackState.ACTION_PLAY
                | PlaybackState.ACTION_PAUSE
                | PlaybackState.ACTION_PLAY_PAUSE
                | PlaybackState.ACTION_SKIP_TO_NEXT
                | PlaybackState.ACTION_SKIP_TO_PREVIOUS
                | PlaybackState.ACTION_STOP;
        session.setPlaybackState(new PlaybackState.Builder()
                .setActions(acoes)
                .setState(PlaybackState.STATE_PLAYING, 0, 1.0f)
                .build());
    }

    private void pararTudo() {
        running = false;
        if (session != null) {
            try {
                session.setActive(false);
                session.release();
            } catch (Exception ignored) {
            }
            session = null;
        }
        if (audioManager != null && focusRequest != null
                && Build.VERSION.SDK_INT >= 26) {
            try {
                audioManager.abandonAudioFocusRequest(focusRequest);
            } catch (Exception ignored) {
            }
        }
    }

    private void criarCanal() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager)
                    getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
                NotificationChannel canal = new NotificationChannel(
                        CHANNEL_ID, "KORVIL Fone Casa",
                        NotificationManager.IMPORTANCE_LOW);
                canal.setDescription(
                        "Mantém os toques do fone funcionando.");
                nm.createNotificationChannel(canal);
            }
        }
    }

    private Notification montarNotificacao() {
        Intent abrir = new Intent(this, MainActivity.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pi = PendingIntent.getActivity(this, 0, abrir, flags);
        String texto = "Lâmpada Steck: "
                + (CasaStore.isLigado(this, CasaStore.DEV_LAMPADA)
                        ? "LIGADA" : "desligada")
                + " · Plug: TV Sala: "
                + (CasaStore.isLigado(this, CasaStore.DEV_PLUGUE)
                        ? "LIGADO" : "desligado");
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        return b.setContentTitle("KORVIL Fone Casa ativo")
                .setContentText(texto)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
    }

    private void atualizarNotificacao() {
        try {
            NotificationManager nm = (NotificationManager)
                    getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && running) {
                nm.notify(NOTIF_ID, montarNotificacao());
            }
        } catch (Exception ignored) {
        }
        atualizarEstadoReproducao();
    }
}
