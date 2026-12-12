package dev.voicetutor;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.File;
import java.util.List;

/**
 * One-time, off-screen access to beta 0.1 storage on upgrades only. No document, Java interface,
 * external URL or credentials are loaded by this importer.
 */
final class BetaImport {
    private static final String ORIGIN = "https://appassets.androidplatform.net/";
    private WebView reader;

    @SuppressLint("SetJavaScriptEnabled")
    void start(Activity activity, Progress progress, List<Course> courses, Runnable ready) {
        if (progress.imported() || !new File(activity.getDataDir(), "app_webview").exists()) {
            if (!progress.imported()) progress.importBeta(null, courses);
            ready.run();
            return;
        }
        try {
            reader = new WebView(activity);
            reader.getSettings().setAllowFileAccess(false);
            reader.getSettings().setAllowContentAccess(false);
            reader.getSettings().setBlockNetworkLoads(true);
            reader.getSettings().setDomStorageEnabled(true);
            reader.getSettings().setJavaScriptEnabled(true);
            reader.setWebViewClient(
                    new WebViewClient() {
                        @Override
                        public void onPageFinished(WebView view, String url) {
                            if (view != reader) return;
                            view.evaluateJavascript(
                                    "localStorage.getItem('vt:milo:1')",
                                    result -> {
                                        if (view != reader) return;
                                        JSONObject old = null;
                                        try {
                                            Object raw = new JSONTokener(result).nextValue();
                                            if (raw instanceof String s) old = new JSONObject(s);
                                        } catch (Exception ignored) {
                                            /* An unreadable old profile cannot block native startup. */
                                        }
                                        progress.importBeta(old, courses);
                                        close();
                                        ready.run();
                                    });
                        }
                    });
            reader.postDelayed(
                    () -> {
                        if (reader == null) return;
                        close();
                        ready.run();
                    },
                    2500);
            reader.loadDataWithBaseURL(ORIGIN, "", "text/plain", "utf-8", null);
        } catch (RuntimeException unavailable) {
            close();
            ready.run();
        }
    }

    void erase(Activity activity) {
        if (new File(activity.getDataDir(), "app_webview").exists()) {
            try {
                WebStorage.getInstance().deleteAllData();
            } catch (RuntimeException ignored) {
                /* No WebView provider installed. */
            }
        }
    }

    void close() {
        WebView old = reader;
        reader = null;
        if (old != null) old.destroy();
    }
}
