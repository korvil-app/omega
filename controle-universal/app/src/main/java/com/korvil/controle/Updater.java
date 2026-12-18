package com.korvil.controle;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.Base64;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Atualizacao pelo repositorio no GitHub, igual ao Omega:
 * le apk/version.json; se houver versao maior, oferece "Atualizar agora",
 * baixa o APK (guardado em texto .b64 no repositorio), confere o SHA-256
 * quando o version.json traz, e abre o instalador do Android.
 * O Android sempre pede a confirmacao da instalacao; nao e silencioso.
 */
public class Updater {

    public static final String VERSION_URL =
            "https://raw.githubusercontent.com/korvil-app/omega/main/controle-universal/apk/version.json";
    private static final String APK_FILE = "KORVIL-Controle-Universal.apk";

    public static void check(final Activity activity, final boolean manual) {
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(VERSION_URL).openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(8000);
                c.setRequestProperty("Cache-Control", "no-cache");
                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(
                        new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                }
                JSONObject json = new JSONObject(sb.toString());
                final int remoteCode = json.getInt("versionCode");
                final String remoteName = json.optString("versionName", "");
                final String apkUrl = json.getString("apkUrl");
                final String sha256 = json.optString("sha256", "");
                final String notes = json.optString("notes", "");
                int localCode = activity.getPackageManager()
                        .getPackageInfo(activity.getPackageName(), 0).versionCode;
                if (remoteCode > localCode) {
                    activity.runOnUiThread(() -> new AlertDialog.Builder(activity)
                            .setTitle("KORVIL Controle " + remoteName)
                            .setMessage("Tem uma versao nova no GitHub."
                                    + (notes.isEmpty() ? "" : "\n\n" + notes)
                                    + "\n\nBaixar e atualizar agora? Nao precisa de pendrive.")
                            .setPositiveButton("Atualizar agora",
                                    (d, w) -> download(activity, apkUrl, sha256))
                            .setNegativeButton("Depois", null)
                            .show());
                } else if (manual) {
                    activity.runOnUiThread(() -> Toast.makeText(activity,
                            "Ja esta na versao mais nova do GitHub.", Toast.LENGTH_LONG).show());
                }
            } catch (Exception e) {
                if (manual) {
                    activity.runOnUiThread(() -> Toast.makeText(activity,
                            "Nao consegui consultar o GitHub. Confere a internet.",
                            Toast.LENGTH_LONG).show());
                }
            }
        }).start();
    }

    private static void download(final Activity activity, final String apkUrl, final String sha256) {
        Toast.makeText(activity, "Baixando a atualizacao do GitHub...", Toast.LENGTH_LONG).show();
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(apkUrl).openConnection();
                c.setConnectTimeout(15000);
                c.setReadTimeout(60000);
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                try (InputStream in = c.getInputStream()) {
                    byte[] chunk = new byte[8192];
                    int n;
                    while ((n = in.read(chunk)) > 0) buffer.write(chunk, 0, n);
                }
                byte[] apk = buffer.toByteArray();
                if (apkUrl.endsWith(".b64")) {
                    apk = Base64.decode(new String(apk, StandardCharsets.UTF_8), Base64.DEFAULT);
                }
                if (sha256 != null && !sha256.isEmpty()) {
                    String actual = sha256Hex(apk);
                    if (!actual.equalsIgnoreCase(sha256.trim())) {
                        throw new Exception("o arquivo baixado nao confere com o SHA-256 do repositorio");
                    }
                }
                File out = new File(activity.getCacheDir(), APK_FILE);
                try (FileOutputStream fos = new FileOutputStream(out)) {
                    fos.write(apk);
                }
                activity.runOnUiThread(() -> install(activity));
            } catch (final Exception e) {
                activity.runOnUiThread(() -> Toast.makeText(activity,
                        "Nao consegui baixar a atualizacao: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private static void install(Activity activity) {
        if (Build.VERSION.SDK_INT >= 26
                && !activity.getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(activity,
                    "Permite instalar por este app e toca em atualizar de novo.",
                    Toast.LENGTH_LONG).show();
            try {
                Intent settings = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + activity.getPackageName()));
                activity.startActivity(settings);
            } catch (Exception ignored) {
            }
            return;
        }
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(Uri.parse("content://com.korvil.controle.files/" + APK_FILE),
                "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        activity.startActivity(intent);
    }

    private static String sha256Hex(byte[] data) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(data);
        StringBuilder sb = new StringBuilder();
        for (byte b : hash) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
