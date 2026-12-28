package cl.cuentas.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebViewClient;
import android.webkit.WebView;
import android.widget.FrameLayout;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/* Muestra la página publicada (así se actualiza sola) y le presta lo que un WebView no hace solo.
   Sin internet se abre la copia que la página guarda en el teléfono. */
public class MainActivity extends Activity {
    private static final int OPEN = 1, SAVE = 2;
    private static final String HOME = "https://geskritch.github.io/mis-cuentas/";
    private WebView web;
    private FrameLayout root;
    private ValueCallback<Uri[]> chooser;
    private String pending;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] { "android.permission.POST_NOTIFICATIONS" }, 3);
        }
        Reminders.schedule(this);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setWebViewClient(new WebViewClient() {
            /* Solo se muestra la app: así ninguna otra página puede usar el puente. */
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest request) {
                Uri url = request.getUrl();
                if (url.toString().startsWith(HOME)) return false;
                /* Los documentos se abren fuera, en su app o en el navegador. */
                if ("https".equals(url.getScheme())) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, url)); } catch (Exception e) { return true; }
                }
                return true;
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest request, WebResourceError error) {
                if (!request.isForMainFrame()) return;
                String page = "<meta name=viewport content='width=device-width'><body style='font-family:sans-serif;padding:24px'>"
                        + "<h2>Sin conexión</h2><p>La primera vez se necesita internet.</p><a href='" + HOME + "'>Reintentar</a></body>";
                v.loadDataWithBaseURL(HOME, page, "text/html", "UTF-8", null);
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (chooser != null) chooser.onReceiveValue(null);
                chooser = callback;
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
                startActivityForResult(i, OPEN);
                return true;
            }
        });

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(37, 99, 235));
        root.addView(web);
        /* Desde Android 15 la pantalla llega hasta los bordes: se deja margen para las barras y el teclado. */
        if (Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                Insets s = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime());
                v.setPadding(s.left, s.top, s.right, s.bottom);
                return WindowInsets.CONSUMED;
            });
        } else {
            root.setFitsSystemWindows(true);
        }
        setContentView(root);
        web.loadUrl(HOME);
    }

    private class Bridge {
        /* Sirve para que la página sepa si hace falta instalar una APK nueva. */
        @JavascriptInterface
        public int apk() { return 2; }

        /* Lista de vencimientos que la alarma diaria revisa. */
        @JavascriptInterface
        public void reminders(String json) {
            Reminders.prefs(MainActivity.this).edit().putString("avisos", json).apply();
        }

        @JavascriptInterface
        public void testReminder() { Reminders.show(MainActivity.this, true); }

        /* La barra superior sigue el color elegido en la app. */
        @JavascriptInterface
        public void bar(String color) {
            runOnUiThread(() -> root.setBackgroundColor(Color.parseColor(color)));
        }

        @JavascriptInterface
        public void save(String name, String type, String text) {
            runOnUiThread(() -> {
                pending = text;
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType(type).putExtra(Intent.EXTRA_TITLE, name);
                startActivityForResult(i, SAVE);
            });
        }

        @JavascriptInterface
        public void copy(String text) {
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Mis Cuentas", text));
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        Uri uri = result == RESULT_OK && data != null ? data.getData() : null;
        if (request == OPEN && chooser != null) {
            chooser.onReceiveValue(uri == null ? null : new Uri[] { uri });
            chooser = null;
        }
        if (request == SAVE) {
            boolean ok = false;
            if (uri != null && pending != null) {
                try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
                    out.write(pending.getBytes(StandardCharsets.UTF_8));
                    ok = true;
                } catch (Exception e) {
                    ok = false;
                }
            }
            pending = null;
            web.evaluateJavascript("window.onSaved && window.onSaved(" + ok + ")", null);
        }
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("window.goBack ? window.goBack() : false", handled -> {
            if (!"true".equals(handled)) finish();
        });
    }
}
