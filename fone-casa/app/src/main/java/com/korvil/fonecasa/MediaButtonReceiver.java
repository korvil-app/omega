package com.korvil.fonecasa;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.view.KeyEvent;

/**
 * Recebe botoes de midia do fone Bluetooth quando o Android entrega
 * pelo caminho antigo (broadcast MEDIA_BUTTON) e repassa ao servico.
 */
public class MediaButtonReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null
                || !Intent.ACTION_MEDIA_BUTTON.equals(intent.getAction())) {
            return;
        }
        KeyEvent event = intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
        if (event == null
                || event.getAction() != KeyEvent.ACTION_DOWN
                || event.getRepeatCount() != 0) {
            return;
        }
        if (!CasaStore.isServicoAtivo(context)) {
            return;
        }
        Intent servico = new Intent(context, FoneService.class);
        servico.setAction(FoneService.ACTION_MEDIA_BUTTON);
        servico.putExtra(FoneService.EXTRA_KEYCODE, event.getKeyCode());
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(servico);
            } else {
                context.startService(servico);
            }
        } catch (Exception e) {
            // Se o Android barrar iniciar o servico agora, trata aqui
            // mesmo para o toque nao se perder.
            CasaStore.tratarBotaoMidia(context, event.getKeyCode(), "fone");
        }
    }
}
