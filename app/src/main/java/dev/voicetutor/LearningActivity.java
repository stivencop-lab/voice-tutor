package dev.voicetutor;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

/** Local lesson surface. The packaged page never has access to credentials. */
public final class LearningActivity extends Activity {
    private WebView view;
    private TextToSpeech tts;
    private boolean ready;
    private int listening = -1;
    private int speaking = -1;

    @SuppressLint("SetJavaScriptEnabled")
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout frame = new FrameLayout(this);
        frame.setFitsSystemWindows(true);
        view = new WebView(this);
        frame.addView(view);
        setContentView(frame);
        tts = new TextToSpeech(this, status -> ready = status == TextToSpeech.SUCCESS);
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) {}
            @Override public void onDone(String id) { completed(id, true); }
            @Override public void onError(String id) { completed(id, false); }
        });

        WebSettings web = view.getSettings();
        web.setAllowFileAccess(false);
        web.setAllowContentAccess(false);
        web.setBlockNetworkLoads(true);
        web.setDomStorageEnabled(true);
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

    private void completed(String id, boolean ok) {
        runOnUiThread(() -> {
            if (view == null || speaking < 0 || id == null || !id.startsWith(speaking + ":")) return;
            if (ok && !id.endsWith(":last")) return;
            int token = speaking;
            stopSpeech();
            view.evaluateJavascript("deviceSpeechFinished(" + token + "," + ok + ")", null);
        });
    }

    private void stopSpeech() {
        speaking = -1;
        tts.stop();
    }

    private void readParts(String json, float speed, int token) {
        if (view == null) return;
        stopSpeech();
        speaking = token;
        try {
            JSONArray parts = new JSONArray(json);
            if (!ready || parts.length() == 0) {
                completed(token + ":last", false);
                return;
            }
            tts.setSpeechRate(speed);
            for (int i = 0; i < parts.length(); i++) {
                JSONArray part = parts.getJSONArray(i);
                Locale locale = Locale.forLanguageTag(part.optString(1, "es-ES"));
                if (tts.setLanguage(locale) < 0) tts.setLanguage(Locale.getDefault());
                String id = token + ":" + (i == parts.length() - 1 ? "last" : i);
                if (tts.speak(part.getString(0), TextToSpeech.QUEUE_ADD, null, id) == TextToSpeech.ERROR) {
                    completed(id, false);
                    return;
                }
            }
        } catch (JSONException e) {
            completed(token + ":last", false);
        }
    }

    private final class Device {
        @JavascriptInterface public void read(String json, float speed, int token) {
            runOnUiThread(() -> readParts(json, speed, token));
        }

        @JavascriptInterface public void stop() {
            runOnUiThread(() -> { if (view != null) stopSpeech(); });
        }

        @JavascriptInterface public void chat(String context) {
            runOnUiThread(() -> {
                setResult(RESULT_OK, new Intent().putExtra("lesson", context));
                finish();
            });
        }

        @JavascriptInterface public void listen(String language, int token) {
            runOnUiThread(() -> {
                if (view == null || listening >= 0) return;
                listening = token;
                Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
                try {
                    startActivityForResult(intent, 1);
                } catch (ActivityNotFoundException | SecurityException e) {
                    answer("");
                }
            });
        }
    }

    private void answer(String text) {
        if (view != null && listening >= 0) {
            view.evaluateJavascript("deviceAnswer(" + listening + "," + JSONObject.quote(text) + ")", null);
        }
        listening = -1;
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code != 1) return;
        List<String> matches = result == RESULT_OK && data != null
                ? data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS) : null;
        answer(matches == null || matches.isEmpty() ? "" : matches.get(0));
    }

    @Override public void onBackPressed() {
        view.evaluateJavascript("dialog.open ? (closePanel(),true) : page !== 'home' && (goBack(),true)",
                handled -> { if (!"true".equals(handled)) finish(); });
    }

    @Override protected void onStop() {
        stopSpeech();
        super.onStop();
    }

    @Override protected void onDestroy() {
        view.destroy();
        view = null;
        tts.shutdown();
        super.onDestroy();
    }
}
