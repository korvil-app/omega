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
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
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
        s.setUserAgentString(s.getUserAgentString() + " KORVIL-OMEGA/1.0");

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
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
