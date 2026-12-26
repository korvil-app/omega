package com.korvil.omega;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.DisplayMetrics;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;

/**
 * Espelho da tela da Box para o celular: ele aceita uma vez na tela da
 * Box (o Android exige esse aceite para capturar a tela) e o quadro
 * passa a ser servido pela ConexaoBox em /espelho na rede de casa.
 */
public class EspelhoActivity extends Activity {

    private static final int REQ_ESPELHO = 21;

    private MediaProjection projecao;
    private VirtualDisplay telaVirtual;
    private ImageReader leitor;
    private HandlerThread fio;
    private long ultimoQuadro = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView texto = new TextView(this);
        texto.setText("Espelho da Box\n\nAceite para o celular ver esta tela. "
                + "Depois abra no celular o endereço da Conexão Box, em Espelho.");
        texto.setTextColor(0xFFFFFFFF);
        texto.setTextSize(20);
        texto.setPadding(40, 40, 40, 40);
        setContentView(texto);
        ConexaoBox.ligar(this);
        MediaProjectionManager gerente = (MediaProjectionManager)
                getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        startActivityForResult(gerente.createScreenCaptureIntent(), REQ_ESPELHO);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_ESPELHO) return;
        if (resultCode != RESULT_OK || data == null) {
            Toast.makeText(this, "Espelho não ativado. Sem aceite o Android "
                    + "não deixa capturar a tela.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        MediaProjectionManager gerente = (MediaProjectionManager)
                getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        projecao = gerente.getMediaProjection(resultCode, data);
        DisplayMetrics metricas = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(metricas);
        int largura = Math.min(metricas.widthPixels, 1280);
        int altura = (int) (largura * (metricas.heightPixels
                / (float) metricas.widthPixels));
        leitor = ImageReader.newInstance(largura, altura,
                PixelFormat.RGBA_8888, 2);
        fio = new HandlerThread("espelho-box");
        fio.start();
        Handler handler = new Handler(fio.getLooper());
        leitor.setOnImageAvailableListener(
                new ImageReader.OnImageAvailableListener() {
                    @Override
                    public void onImageAvailable(ImageReader reader) {
                        capturar(reader);
                    }
                }, handler);
        telaVirtual = projecao.createVirtualDisplay("espelho-box",
                largura, altura, metricas.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                leitor.getSurface(), null, handler);
        Toast.makeText(this, "Espelho ativo. Abra no celular o endereço "
                + "da Conexão Box.", Toast.LENGTH_LONG).show();
        moveTaskToBack(true);
    }

    private void capturar(ImageReader reader) {
        Image imagem = null;
        try {
            imagem = reader.acquireLatestImage();
            if (imagem == null) return;
            long agora = System.currentTimeMillis();
            if (agora - ultimoQuadro < 400) return;
            ultimoQuadro = agora;
            Image.Plane plano = imagem.getPlanes()[0];
            ByteBuffer buffer = plano.getBuffer();
            int largura = imagem.getWidth();
            int altura = imagem.getHeight();
            int passoPixel = plano.getPixelStride();
            int passoLinha = plano.getRowStride();
            int sobra = passoLinha - passoPixel * largura;
            Bitmap bitmap = Bitmap.createBitmap(
                    largura + sobra / passoPixel, altura,
                    Bitmap.Config.ARGB_8888);
            bitmap.copyPixelsFromBuffer(buffer);
            Bitmap cortado = Bitmap.createBitmap(bitmap, 0, 0, largura, altura);
            ByteArrayOutputStream saida = new ByteArrayOutputStream();
            cortado.compress(Bitmap.CompressFormat.JPEG, 65, saida);
            ConexaoBox.quadroEspelho = saida.toByteArray();
            ConexaoBox.quadroEspelhoEm = agora;
            if (cortado != bitmap) cortado.recycle();
            bitmap.recycle();
        } catch (Exception ignored) {
        } finally {
            if (imagem != null) imagem.close();
        }
    }

    @Override
    protected void onDestroy() {
        try {
            if (telaVirtual != null) telaVirtual.release();
        } catch (Exception ignored) {
        }
        try {
            if (projecao != null) projecao.stop();
        } catch (Exception ignored) {
        }
        try {
            if (leitor != null) leitor.close();
        } catch (Exception ignored) {
        }
        if (fio != null) fio.quitSafely();
        ConexaoBox.quadroEspelho = null;
        super.onDestroy();
    }
}
