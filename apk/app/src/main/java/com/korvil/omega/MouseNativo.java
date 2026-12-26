package com.korvil.omega;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.os.Build;
import android.view.Display;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

/**
 * Mouse nativo do Ômega na TV Box inteira, não só na página.
 * Ativado uma vez nas configurações de acessibilidade; depois o cursor
 * grande azul neon fica visível por cima de qualquer tela, as setas do
 * teclado movem e Enter/Espaço clica onde o cursor está.
 */
public class MouseNativo extends AccessibilityService {

    private WindowManager wm;
    private View cursor;
    private WindowManager.LayoutParams params;
    private int x, y, larguraTela, alturaTela;
    private static final int TAMANHO = 72;
    public static volatile MouseNativo instancia;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instancia = this;
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        Point tela = new Point();
        Display d = wm.getDefaultDisplay();
        d.getRealSize(tela);
        larguraTela = tela.x;
        alturaTela = tela.y;
        x = larguraTela / 2;
        y = alturaTela / 2;

        cursor = new View(this) {
            private final Paint tinta = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override
            protected void onDraw(Canvas c) {
                super.onDraw(c);
                Path seta = new Path();
                seta.moveTo(6, 4);
                seta.lineTo(6, 56);
                seta.lineTo(22, 42);
                seta.lineTo(32, 66);
                seta.lineTo(44, 60);
                seta.lineTo(34, 38);
                seta.lineTo(56, 38);
                seta.close();
                tinta.setStyle(Paint.Style.FILL);
                tinta.setColor(Color.rgb(0, 229, 255));
                c.drawPath(seta, tinta);
                tinta.setStyle(Paint.Style.STROKE);
                tinta.setStrokeWidth(4f);
                tinta.setColor(Color.rgb(0, 40, 90));
                c.drawPath(seta, tinta);
            }
        };
        int tipo = Build.VERSION.SDK_INT >= 22
                ? WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                : WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY;
        params = new WindowManager.LayoutParams(
                TAMANHO, TAMANHO, tipo,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = x;
        params.y = y;
        try {
            wm.addView(cursor, params);
            Toast.makeText(this, "Mouse nativo do Ômega ativo: setas movem, Enter clica",
                    Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            // Sem sobreposição o serviço continua; nada trava.
        }
    }

    private void mover(int dx, int dy) {
        x = Math.max(0, Math.min(larguraTela - 8, x + dx));
        y = Math.max(0, Math.min(alturaTela - 8, y + dy));
        if (wm != null && cursor != null && params != null) {
            params.x = x;
            params.y = y;
            try { wm.updateViewLayout(cursor, params); } catch (Exception ignored) {}
        }
    }

    private void clicar() {
        if (Build.VERSION.SDK_INT < 24) return;
        Path toque = new Path();
        toque.moveTo(x + 6, y + 4);
        GestureDescription gesto = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(toque, 0, 60))
                .build();
        dispatchGesture(gesto, null, null);
    }

    /** Toque vindo do celular pela rede: fração 0..1 da tela. */
    public boolean tocarRemoto(float fx, float fy) {
        if (Build.VERSION.SDK_INT < 24) return false;
        x = (int) (fx * larguraTela);
        y = (int) (fy * alturaTela);
        mover(0, 0);
        Path toque = new Path();
        toque.moveTo(x, y);
        return dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(toque, 0, 70))
                .build(), null, null);
    }

    public boolean arrastarRemoto(float fx1, float fy1, float fx2, float fy2) {
        if (Build.VERSION.SDK_INT < 24) return false;
        Path caminho = new Path();
        caminho.moveTo(fx1 * larguraTela, fy1 * alturaTela);
        caminho.lineTo(fx2 * larguraTela, fy2 * alturaTela);
        x = (int) (fx2 * larguraTela);
        y = (int) (fy2 * alturaTela);
        mover(0, 0);
        return dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(caminho, 0, 350))
                .build(), null, null);
    }

    public boolean acaoRemota(String nome) {
        if ("voltar".equals(nome)) return performGlobalAction(GLOBAL_ACTION_BACK);
        if ("inicio".equals(nome)) return performGlobalAction(GLOBAL_ACTION_HOME);
        if ("recentes".equals(nome)) return performGlobalAction(GLOBAL_ACTION_RECENTS);
        if ("notificacoes".equals(nome)) return performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS);
        return false;
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
        int passo = 24 + Math.min(10, event.getRepeatCount()) * 18;
        switch (event.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_LEFT: mover(-passo, 0); return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT: mover(passo, 0); return true;
            case KeyEvent.KEYCODE_DPAD_UP: mover(0, -passo); return true;
            case KeyEvent.KEYCODE_DPAD_DOWN: mover(0, passo); return true;
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
            case KeyEvent.KEYCODE_SPACE:
            case KeyEvent.KEYCODE_DPAD_CENTER:
                if (event.getRepeatCount() == 0) clicar();
                return true;
            default:
                return false;
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}

    @Override
    public void onDestroy() {
        if (instancia == this) instancia = null;
        if (wm != null && cursor != null) {
            try { wm.removeView(cursor); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }
}
