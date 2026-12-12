package dev.voicetutor;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaDataSource;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONException;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final List<String> history = new ArrayList<>();
    private final Runnable timeLimit = this::send;
    private Vault vault;
    private Settings settings;
    private Button action, voice, reset, setup, learn;
    private String lessonContext;
    private TextView status;
    private ScrollView scroll;
    private LinearLayout messages;
    private MediaRecorder recorder;
    private File recording;
    private MediaPlayer player;
    private HttpsTransport request;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        vault = new Vault(this);
        action = findViewById(R.id.action);
        voice = findViewById(R.id.voice);
        reset = findViewById(R.id.reset);
        setup = findViewById(R.id.settings);
        learn = findViewById(R.id.learn);
        learn.setOnClickListener(v -> startActivityForResult(new Intent(this, LearningActivity.class), 20));
        status = findViewById(R.id.status);
        scroll = findViewById(R.id.scroll);
        messages = findViewById(R.id.messages);
        setup.setOnClickListener(v -> new SettingsDialog(this).show(settings));
        voice.setOnClickListener(v -> setup.performClick());
        reset.setOnClickListener(v -> clearTopic());
        action.setOnClickListener(v -> {
            if (settings == null) setup.performClick();
            else if (recorder != null) send();
            else if (request != null || player != null) stop();
            else if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) record();
            else requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
        });
        try {
            settings = vault.load();
            idle();
        } catch (Exception e) {
            idle();
            status.setText(R.string.read_error);
        }
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code != 20 || result != RESULT_OK || data == null) return;
        String context = data.getStringExtra("lesson");
        if (context == null || context.isEmpty()) return;
        clearTopic();
        lessonContext = context;
        message(context, false);
        idle();
    }

    boolean configure(Settings next) {
        try {
            if (next == null) vault.clear();
            else vault.save(next);
        } catch (Exception e) {
            status.setText(R.string.write_error);
            return false;
        }
        boolean newProvider = next == null || settings == null || !next.base.equals(settings.base)
                || !next.chatKey.equals(settings.chatKey) || !next.model.equals(settings.model);
        settings = next;
        if (newProvider && (lessonContext == null || !history.isEmpty() || next == null)) clearTopic();
        else idle();
        return true;
    }

    private void clearTopic() {
        history.clear();
        lessonContext = null;
        while (messages.getChildCount() > 2) messages.removeViewAt(2);
        messages.getChildAt(0).setVisibility(View.VISIBLE);
        messages.getChildAt(1).setVisibility(View.VISIBLE);
        idle();
    }

    private void idle() {
        setup.setEnabled(true);
        learn.setEnabled(true);
        reset.setEnabled(messages.getChildCount() > 2);
        voice.setEnabled(true);
        voice.setText(settings == null ? "Elegir voz" : "Voz · " + settings.voice);
        action.setText(settings == null ? "Configurar" : getString(R.string.talk));
        action.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.mic, 0, 0, 0);
        action.setPaddingRelative(dp(24), 0, dp(50), 0);
        status.setText(settings == null ? R.string.setup : lessonContext == null ? R.string.ready : R.string.lesson_hint);
    }

    private void busy(int button, int label) {
        setup.setEnabled(false);
        learn.setEnabled(false);
        reset.setEnabled(false);
        voice.setEnabled(false);
        action.setCompoundDrawables(null, null, null, null);
        action.setPadding(0, 0, 0, 0);
        action.setText(button);
        status.setText(label);
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code != 1) return;
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) record();
        else status.setText(R.string.permission);
    }

    @SuppressWarnings("deprecation")
    private void record() {
        try {
            recording = File.createTempFile("question-", ".m4a", getCacheDir());
            recorder = new MediaRecorder();
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioSamplingRate(16000);
            recorder.setAudioEncodingBitRate(64000);
            recorder.setOutputFile(recording);
            recorder.setOnErrorListener((source, what, extra) -> {
                if (source == recorder) fail("Error de grabación. Inténtalo de nuevo.");
            });
            recorder.prepare();
            recorder.start();
            busy(R.string.send, R.string.recording);
            ui.postDelayed(timeLimit, 60000);
        } catch (IOException | RuntimeException e) {
            fail("No se pudo abrir el micrófono.");
        }
    }

    private void releaseRecorder() {
        ui.removeCallbacks(timeLimit);
        if (recorder != null) recorder.release();
        recorder = null;
        if (recording != null) recording.delete();
        recording = null;
    }

    private void send() {
        if (recorder == null) return;
        byte[] audio;
        try {
            recorder.stop();
            audio = Files.readAllBytes(recording.toPath());
        } catch (IOException | RuntimeException e) {
            fail("No se pudo leer el audio. Graba una pregunta más larga.");
            return;
        } finally {
            releaseRecorder();
        }
        busy(R.string.cancel, R.string.transcribing);
        request = new HttpsTransport();
        HttpsTransport current = request;
        Settings config = settings;
        List<String> context = new ArrayList<>(history);
        String lesson = lessonContext;
        worker.execute(() -> converse(current, config, context, audio, lesson));
    }

    // Only the active turn may update the conversation, including after cancellation.
    private void update(HttpsTransport current, Runnable change) {
        ui.post(() -> {
            if (request == current) change.run();
        });
    }

    private void converse(HttpsTransport current, Settings config, List<String> context, byte[] audio, String lesson) {
        Tutor tutor = new Tutor(config, current);
        String stage = "Deepgram";
        try {
            String question = tutor.transcribe(audio);
            update(current, () -> {
                message(question, true);
                status.setText(R.string.thinking);
            });
            stage = "IA";
            String prompt = lesson == null ? question : "Lección actual: " + lesson + "\nPregunta del alumno: " + question;
            String answer = tutor.answer(context, prompt);
            stage = config.voice;
            update(current, () -> {
                history.add(question);
                history.add(answer);
                if (history.size() > 12) history.subList(0, 2).clear();
                message(answer, false);
                status.setText(getString(R.string.generating, config.voice));
            });
            byte[] wav = tutor.speak(answer);
            update(current, () -> play(wav));
        } catch (IOException | JSONException | RuntimeException e) {
            String detail = e.getClass() == IOException.class ? e.getMessage() : null;
            String error = stage + " · " + (detail == null ? "Revisa la conexión y la respuesta del servicio." : detail);
            update(current, () -> fail(error));
        }
    }

    private int dp(int n) {
        return Math.round(n * getResources().getDisplayMetrics().density);
    }

    private void message(String text, boolean user) {
        messages.getChildAt(0).setVisibility(View.GONE);
        messages.getChildAt(1).setVisibility(View.GONE);
        TextView bubble = new TextView(this);
        bubble.setText(text);
        bubble.setTextSize(17);
        bubble.setLineSpacing(dp(3), 1);
        bubble.setPadding(dp(18), dp(14), dp(18), dp(14));
        GradientDrawable surface = new GradientDrawable();
        surface.setColor(Color.parseColor(user ? "#DAF3DA" : "#FFFFFF"));
        surface.setCornerRadius(dp(20));
        bubble.setBackground(surface);
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-2, -2);
        layout.gravity = user ? Gravity.END : Gravity.START;
        layout.setMargins(user ? dp(28) : 0, dp(6), user ? 0 : dp(28), dp(6));
        messages.addView(bubble, layout);
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    private void play(byte[] wav) {
        request = null;
        player = new MediaPlayer();
        try {
            player.setDataSource(new MediaDataSource() {
                @Override public long getSize() { return wav.length; }
                @Override public void close() {}
                @Override public int readAt(long position, byte[] buffer, int offset, int size) {
                    if (position < 0 || position >= wav.length) return -1;
                    int count = Math.min(size, wav.length - (int) position);
                    System.arraycopy(wav, (int) position, buffer, offset, count);
                    return count;
                }
            });
            player.setOnPreparedListener(p -> {
                if (p == player) {
                    busy(R.string.stop, R.string.playing);
                    p.start();
                }
            });
            player.setOnCompletionListener(p -> { if (p == player) stop(); });
            player.setOnErrorListener((p, what, extra) -> {
                if (p == player) fail("No se pudo reproducir la voz.");
                return true;
            });
            player.prepareAsync();
        } catch (RuntimeException e) {
            fail("Formato de audio no compatible.");
        }
    }

    private void fail(String message) {
        stop();
        status.setText(message);
    }

    private void stop() {
        releaseRecorder();
        if (request != null) request.cancel();
        request = null;
        if (player != null) player.release();
        player = null;
        idle();
    }

    @Override protected void onStop() {
        super.onStop();
        stop();
    }

    @Override protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
}
