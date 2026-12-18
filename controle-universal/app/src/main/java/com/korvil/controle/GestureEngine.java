package com.korvil.controle;

import android.graphics.Bitmap;

import java.util.ArrayList;
import java.util.List;

/**
 * Gestos de mao por rastreamento de movimento (versao honesta, sem
 * MediaPipe): compara quadros seguidos da camera, acha o centro da area
 * que se mexeu (a mao, se for o que mais se move na frente da camera) e
 * segue a trajetoria desse centro.
 *
 * Reconhece: mover esquerda/direita/cima/baixo, acenar (vai-e-volta) e
 * presenca (movimento grande). Tambem casa trajetorias treinadas pelo
 * usuario (templates salvos no CommandStore).
 *
 * Limite real: isto NAO enxerga dedos nem formato da mao (nao e mao
 * aberta/punho/polegar). Para isso seria preciso um modelo de visao
 * (ex.: MediaPipe Gesture Recognizer), que nao entrou nesta versao
 * porque o build manual sem Gradle nao empacota o AAR + bibliotecas
 * nativas + modelo de forma confiavel aqui. O rastreamento de movimento
 * funciona com qualquer camera que o Android exponha, sem baixar nada.
 */
public class GestureEngine {

    public interface Listener {
        void onMotion(double level, float centroidX, float centroidY);

        void onGesture(String gestureId);
    }

    private static final int GRID_W = 64;
    private static final int GRID_H = 48;
    private static final int PIXEL_DIFF_THRESHOLD = 28;
    private static final long GESTURE_WINDOW_MS = 1600;
    private static final long GESTURE_COOLDOWN_MS = 1800;

    private int[] previousGray;
    private final List<float[]> trajectory = new ArrayList<>(); // x, y, tempoMs
    private long lastGestureAt = 0;
    private Listener listener;

    // Gravacao de gesto treinado
    private boolean recording = false;
    private final List<float[]> recordedPoints = new ArrayList<>();

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void reset() {
        previousGray = null;
        trajectory.clear();
    }

    public void startRecording() {
        recording = true;
        recordedPoints.clear();
    }

    public boolean isRecording() {
        return recording;
    }

    /** Termina a gravacao e devolve a trajetoria normalizada (x,y em 0..1). */
    public List<float[]> stopRecording() {
        recording = false;
        return new ArrayList<>(recordedPoints);
    }

    /**
     * Analisa um quadro. Chamar com bitmaps do preview (qualquer tamanho).
     * Retorna o nivel de movimento 0..1.
     */
    public double analyze(Bitmap frame) {
        if (frame == null) return 0;
        Bitmap small;
        try {
            small = Bitmap.createScaledBitmap(frame, GRID_W, GRID_H, false);
        } catch (Exception e) {
            return 0;
        }
        int[] pixels = new int[GRID_W * GRID_H];
        small.getPixels(pixels, 0, GRID_W, 0, 0, GRID_W, GRID_H);
        if (small != frame) {
            small.recycle();
        }
        int[] gray = new int[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            int c = pixels[i];
            int r = (c >> 16) & 0xFF;
            int g = (c >> 8) & 0xFF;
            int b = c & 0xFF;
            gray[i] = (r * 30 + g * 59 + b * 11) / 100;
        }
        if (previousGray == null) {
            previousGray = gray;
            return 0;
        }
        long changed = 0;
        double sumX = 0;
        double sumY = 0;
        for (int y = 0; y < GRID_H; y++) {
            for (int x = 0; x < GRID_W; x++) {
                int i = y * GRID_W + x;
                if (Math.abs(gray[i] - previousGray[i]) > PIXEL_DIFF_THRESHOLD) {
                    changed++;
                    sumX += x;
                    sumY += y;
                }
            }
        }
        previousGray = gray;
        double level = (double) changed / pixels.length;
        if (changed < 12) {
            // Quase sem movimento: limpa trajetoria velha.
            pruneTrajectory();
            if (listener != null) listener.onMotion(level, -1, -1);
            return level;
        }
        float cx = (float) (sumX / changed / GRID_W);
        float cy = (float) (sumY / changed / GRID_H);
        long now = System.currentTimeMillis();
        trajectory.add(new float[]{cx, cy, now});
        pruneTrajectory();
        if (recording) {
            recordedPoints.add(new float[]{cx, cy});
        }
        if (listener != null) listener.onMotion(level, cx, cy);

        if (!recording && now - lastGestureAt > GESTURE_COOLDOWN_MS) {
            String gesture = classify(level);
            if (gesture != null) {
                lastGestureAt = now;
                trajectory.clear();
                if (listener != null) listener.onGesture(gesture);
            }
        }
        return level;
    }

    private void pruneTrajectory() {
        long cutoff = System.currentTimeMillis() - GESTURE_WINDOW_MS;
        while (!trajectory.isEmpty() && trajectory.get(0)[2] < cutoff) {
            trajectory.remove(0);
        }
    }

    private String classify(double level) {
        if (level > 0.35) {
            return "presenca";
        }
        if (trajectory.size() < 6) {
            return null;
        }
        float[] first = trajectory.get(0);
        float[] last = trajectory.get(trajectory.size() - 1);
        float dx = last[0] - first[0];
        float dy = last[1] - first[1];

        // Acenar: muda de direcao horizontal pelo menos 2 vezes com amplitude.
        int reversals = 0;
        float minX = 1f, maxX = 0f;
        int lastSign = 0;
        for (int i = 1; i < trajectory.size(); i++) {
            float stepX = trajectory.get(i)[0] - trajectory.get(i - 1)[0];
            minX = Math.min(minX, trajectory.get(i)[0]);
            maxX = Math.max(maxX, trajectory.get(i)[0]);
            if (Math.abs(stepX) > 0.015f) {
                int sign = stepX > 0 ? 1 : -1;
                if (lastSign != 0 && sign != lastSign) reversals++;
                lastSign = sign;
            }
        }
        if (reversals >= 2 && (maxX - minX) > 0.18f) {
            return "acenar";
        }
        if (Math.abs(dx) > 0.22f && Math.abs(dx) > Math.abs(dy) * 1.4f) {
            return dx > 0 ? "mover_direita" : "mover_esquerda";
        }
        if (Math.abs(dy) > 0.22f && Math.abs(dy) > Math.abs(dx) * 1.4f) {
            return dy > 0 ? "mover_baixo" : "mover_cima";
        }
        return null;
    }

    /** Trajetoria atual normalizada, para casar com templates treinados. */
    public List<float[]> currentTrajectoryPoints() {
        List<float[]> points = new ArrayList<>();
        for (float[] p : trajectory) {
            points.add(new float[]{p[0], p[1]});
        }
        return points;
    }

    /**
     * Compara duas trajetorias reamostrando para N pontos e medindo a
     * distancia media. Retorna 0 (identica) a ~1.4 (muito diferente).
     */
    public static double trajectoryDistance(List<float[]> a, List<float[]> b) {
        if (a.size() < 3 || b.size() < 3) return 99;
        int n = 16;
        List<float[]> ra = resample(a, n);
        List<float[]> rb = resample(b, n);
        double sum = 0;
        for (int i = 0; i < n; i++) {
            double dx = ra.get(i)[0] - rb.get(i)[0];
            double dy = ra.get(i)[1] - rb.get(i)[1];
            sum += Math.sqrt(dx * dx + dy * dy);
        }
        return sum / n;
    }

    private static List<float[]> resample(List<float[]> points, int n) {
        List<float[]> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double pos = (double) i * (points.size() - 1) / (n - 1);
            int idx = (int) Math.floor(pos);
            int next = Math.min(idx + 1, points.size() - 1);
            double frac = pos - idx;
            float x = (float) (points.get(idx)[0] * (1 - frac) + points.get(next)[0] * frac);
            float y = (float) (points.get(idx)[1] * (1 - frac) + points.get(next)[1] * frac);
            out.add(new float[]{x, y});
        }
        return out;
    }
}
