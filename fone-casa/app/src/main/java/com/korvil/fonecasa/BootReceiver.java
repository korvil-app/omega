package com.korvil.fonecasa;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Religa o servico do fone depois que o aparelho reinicia. */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent != null
                && Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())
                && CasaStore.isServicoAtivo(context)) {
            try {
                FoneService.iniciar(context);
            } catch (Exception ignored) {
            }
        }
    }
}
