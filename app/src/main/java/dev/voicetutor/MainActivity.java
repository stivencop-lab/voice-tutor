package dev.voicetutor;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Only the bundled document may use the voice bridge. Keys never enter the document. */
public final class MainActivity extends Activity {
    private WebView view;
    private FrameLayout frame;
    private Vault vault;
    private volatile Settings settings;
    private VoiceSession voice;
    private java.util.function.Consumer<Boolean> afterPermission;
    private boolean foreground;
    boolean dark;

    @SuppressLint("SetJavaScriptEnabled")
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        vault = new Vault(this);
        try {
            settings = vault.load();
        } catch (Exception e) {
            Toast.makeText(this, R.string.read_error, Toast.LENGTH_LONG).show();
        }
        voice = new VoiceSession(this, this::emit);
        frame = new FrameLayout(this);
        frame.setFitsSystemWindows(true);
        view = new WebView(this);
        frame.addView(view);
        setContentView(frame);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::onBackPressed);
        }
        WebSettings web = view.getSettings();
        web.setAllowFileAccess(false);
        web.setAllowContentAccess(false);
        web.setBlockNetworkLoads(true);
        web.setDomStorageEnabled(true);
        web.setMediaPlaybackRequiresUserGesture(false);
        web.setJavaScriptEnabled(true);
        view.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest request) {
                return true;
            }
        });
        view.addJavascriptInterface(new Device(), "LessonDevice");
        try (InputStream stream = getAssets().open("learn.html")) {
            ByteArrayOutputStream html = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int length;
            while ((length = stream.read(buf)) != -1) html.write(buf, 0, length);
            view.loadDataWithBaseURL("https://appassets.androidplatform.net/",
                    html.toString(StandardCharsets.UTF_8.name()), "text/html", "utf-8", null);
        } catch (IOException e) {
            finish();
        }
    }

    private void emit(int token, String event, String value) {
        if (view != null) view.evaluateJavascript("window.miloEvent && window.miloEvent(" +
                token + "," + JSONObject.quote(event) + "," + JSONObject.quote(value) + ")", null);
    }

    boolean configure(Settings next) {
        try {
            if (next == null) vault.clear();
            else vault.save(next);
        } catch (Exception e) {
            Toast.makeText(this, R.string.write_error, Toast.LENGTH_LONG).show();
            return false;
        }
        settings = next;
        emit(0, "provider", next == null ? "" : next.voice);
        return true;
    }

    @SuppressWarnings("deprecation")
    private void applyTheme(boolean amoled) {
        dark = amoled;
        frame.setBackgroundColor(dark ? Color.BLACK : Color.rgb(250, 247, 242));
        getWindow().getDecorView().setSystemUiVisibility(dark ? 0 :
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    }

    private void microphone(int token, Runnable action) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            action.run();
        } else {
            afterPermission = granted -> {
                if (granted) action.run();
                else emit(token, "error", getString(R.string.permission));
            };
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
        }
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == 1 && afterPermission != null) {
            var pending = afterPermission;
            afterPermission = null;
            pending.accept(foreground && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED);
        }
    }

    private void cancel() {
        afterPermission = null;
        voice.stop();
    }

    final class Device {
        private void dispatch(Runnable action) {
            runOnUiThread(() -> { if (view != null && foreground) action.run(); });
        }

        @JavascriptInterface public String provider() {
            Settings current = settings;
            return current == null ? "" : current.voice;
        }

        @JavascriptInterface public void theme(boolean amoled) {
            runOnUiThread(() -> { if (view != null) applyTheme(amoled); });
        }

        @JavascriptInterface public void manage() {
            dispatch(() -> new SettingsDialog(MainActivity.this).show(settings));
        }

        @JavascriptInterface public void erase() {
            dispatch(() -> {
                try {
                    vault.clear();
                    settings = null;
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "No se pudieron borrar las claves. Borra los datos desde Android.",
                            Toast.LENGTH_LONG).show();
                }
            });
        }

        @JavascriptInterface public void stop() { dispatch(MainActivity.this::cancel); }

        @JavascriptInterface public void listen(String language, int id) {
            dispatch(() -> microphone(id, () -> voice.listen(language, id)));
        }

        @JavascriptInterface public void read(String json, float speed, int id) {
            dispatch(() -> voice.read(json, speed, id));
        }

        @JavascriptInterface public void record(int id) {
            dispatch(() -> microphone(id, () -> voice.record(settings, id)));
        }

        @JavascriptInterface public void finishRecording() { dispatch(voice::send); }

        @JavascriptInterface public void ask(String history, String text, int id) {
            dispatch(() -> voice.ask(settings, history, text, id));
        }

        @JavascriptInterface public void speak(String text, float speed, int id) {
            dispatch(() -> voice.speak(settings, text, speed, id));
        }
    }

    @Override public void onBackPressed() {
        view.evaluateJavascript("window.miloBack && window.miloBack()",
                handled -> { if (!"true".equals(handled)) finish(); });
    }

    @Override protected void onStart() {
        super.onStart();
        foreground = true;
    }

    @Override protected void onStop() {
        foreground = false;
        cancel();
        super.onStop();
    }

    @Override protected void onDestroy() {
        voice.close();
        frame.removeView(view);
        view.destroy();
        view = null;
        super.onDestroy();
    }
}
