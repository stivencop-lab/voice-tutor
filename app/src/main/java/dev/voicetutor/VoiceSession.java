package dev.voicetutor;

import android.app.Activity;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.media.MediaDataSource;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.media.PlaybackParams;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.speech.tts.UtteranceProgressListener;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Single active turn, owned by the main thread. Only network calls run on the worker. */
final class VoiceSession {
    interface Events {
        void post(int token, String event, String value);
    }

    private interface Job<T> {
        T run(Tutor tutor) throws IOException, JSONException;
    }

    private final Activity activity;
    private final java.util.Set<String> clips = new java.util.HashSet<>();
    private final Events events;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Runnable timeLimit = this::send;
    private final Runnable meter = this::measure;
    private TextToSpeech tts;
    private boolean initialized, ready, spanishSelected;
    private Runnable queued;
    private SpeechRecognizer recognizer;
    private MediaRecorder recorder;
    private File recording;
    private long started;
    private boolean autoSend, heardSpeech;
    private int speechTicks, silentTicks;
    private MediaPlayer player;
    private HttpsTransport request;
    private Settings config;
    private int token = -1;

    VoiceSession(Activity activity, Events events) {
        this.activity = activity;
        this.events = events;
        try {
            String[] files = activity.getAssets().list(CourseAudio.DIR);
            if (files != null) java.util.Collections.addAll(clips, files);
        } catch (IOException ignored) {
            // Developer builds can run without the voice pack.
        }
    }

    private void begin(int id) {
        stop();
        token = id;
    }

    private void emit(String event, String value) {
        if (token >= 0) events.post(token, event, value);
    }

    private void finish(String event, String value) {
        int id = token;
        stop();
        if (id >= 0) events.post(id, event, value);
    }

    private void fail(String message) {
        finish("error", message);
    }

    void read(String json, float speed, int id) {
        begin(id);
        if (tts == null) {
            tts =
                    new TextToSpeech(
                            activity,
                            status ->
                                    ui.post(
                                            () -> {
                                                initialized = true;
                                                ready = status == TextToSpeech.SUCCESS;
                                                Runnable pending = queued;
                                                queued = null;
                                                if (pending != null) pending.run();
                                            }));
            tts.setOnUtteranceProgressListener(
                    new UtteranceProgressListener() {
                        @Override
                        public void onStart(String key) {}

                        @Override
                        public void onDone(String key) {
                            completed(key, true);
                        }

                        @Override
                        public void onError(String key) {
                            completed(key, false);
                        }
                    });
        }
        if (initialized) readParts(json, speed);
        else queued = () -> readParts(json, speed);
    }

    private void completed(String id, boolean ok) {
        ui.post(
                () -> {
                    if (token < 0 || id == null || !id.startsWith(token + ":")) return;
                    if (!ok) fail("Revisa las voces instaladas en Android.");
                    else if (id.endsWith(":last")) finish("end", "");
                });
    }

    // Prefer an installed Colombian voice, then another high-quality installed Spanish voice.
    private boolean spanish() {
        if (spanishSelected) return true;
        Voice best = null;
        int score = Integer.MIN_VALUE;
        java.util.Set<Voice> voices = tts.getVoices();
        if (voices != null) for (Voice v : voices) {
            if (!"es".equals(v.getLocale().getLanguage()) || v.isNetworkConnectionRequired()) continue;
            if (v.getFeatures() != null &&
                v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) continue;
            int quality = v.getQuality() + ("CO".equals(v.getLocale().getCountry()) ? 120 : 0);
            if (quality > score) {
                score = quality;
                best = v;
            }
        }
        spanishSelected = (best != null && tts.setVoice(best) == TextToSpeech.SUCCESS)
                || tts.setLanguage(Locale.forLanguageTag("es-CO")) >= 0
                || tts.setLanguage(Locale.forLanguageTag("es")) >= 0;
        return spanishSelected;
    }

    private void readParts(String json, float speed) {
        try {
            JSONArray parts = new JSONArray(json);
            if (!ready || parts.length() == 0) {
                fail("Revisa el motor de voz de Android.");
                return;
            }
            tts.setSpeechRate(speed);
            for (int i = 0; i < parts.length(); i++) {
                JSONArray part = parts.getJSONArray(i);
                if (!spanish()) {
                    fail("Instala una voz en español en los ajustes de síntesis de Android.");
                    return;
                }
                String id = token + ":" + (i == parts.length() - 1 ? "last" : i);
                if (tts.speak(part.getString(0), TextToSpeech.QUEUE_ADD, null, id)
                        == TextToSpeech.ERROR) {
                    fail("Revisa las voces instaladas en Android.");
                    return;
                }
            }
        } catch (JSONException | RuntimeException e) {
            fail("No pude leer esta lección.");
        }
    }

    void listen(String language, int id) {
        begin(id);
        try {
            SpeechRecognizer current = SpeechRecognizer.createSpeechRecognizer(activity);
            recognizer = current;
            current.setRecognitionListener(
                    new RecognitionListener() {
                        @Override
                        public void onReadyForSpeech(Bundle params) {
                            if (recognizer == current) emit("listening", "");
                        }

                        @Override
                        public void onRmsChanged(float rms) {
                            if (recognizer == current)
                                emit("meter", Math.max(1, Math.round(2 * rms)) + ",0");
                        }

                        @Override
                        public void onResults(Bundle data) {
                            if (recognizer != current) return;
                            List<String> matches =
                                    data.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                            if (matches == null || matches.isEmpty())
                                onError(SpeechRecognizer.ERROR_NO_MATCH);
                            else finish("heard", matches.get(0));
                        }

                        @Override
                        public void onError(int error) {
                            if (recognizer != current) return;
                            if (error == SpeechRecognizer.ERROR_NO_MATCH
                                    || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                                finish("silence", "");
                            } else {
                                fail(
                                        "No pude escucharte. Revisa el dictado de Android o escribe"
                                                + " tu respuesta.");
                            }
                        }

                        @Override
                        public void onBeginningOfSpeech() {}

                        @Override
                        public void onEndOfSpeech() {}

                        @Override
                        public void onBufferReceived(byte[] data) {}

                        @Override
                        public void onPartialResults(Bundle data) {}

                        @Override
                        public void onEvent(int type, Bundle data) {}
                    });
            current.startListening(
                    new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                            .putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1));
        } catch (RuntimeException e) {
            fail("No se pudo abrir el dictado de Android.");
        }
    }

    @SuppressWarnings("deprecation")
    void record(Settings settings, boolean sendOnSilence, int id) {
        begin(id);
        config = settings;
        autoSend = sendOnSilence;
        heardSpeech = false;
        speechTicks = silentTicks = 0;
        try {
            recording = File.createTempFile("question-", ".m4a", activity.getCacheDir());
            recorder = new MediaRecorder();
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioSamplingRate(16000);
            recorder.setAudioEncodingBitRate(64000);
            recorder.setOutputFile(recording);
            recorder.setOnErrorListener(
                    (source, what, extra) -> {
                        if (source == recorder) fail("Error de grabación. Inténtalo de nuevo.");
                    });
            recorder.prepare();
            recorder.start();
            started = SystemClock.elapsedRealtime();
            emit("recording", "");
            measure();
            ui.postDelayed(timeLimit, 60000);
        } catch (IOException | RuntimeException e) {
            fail("No se pudo abrir el micrófono.");
        }
    }

    private void releaseRecorder() {
        ui.removeCallbacks(timeLimit);
        ui.removeCallbacks(meter);
        autoSend = heardSpeech = false;
        speechTicks = silentTicks = 0;
        if (recorder != null) recorder.release();
        recorder = null;
        if (recording != null) recording.delete();
        recording = null;
    }

    private void measure() {
        if (recorder == null) return;
        try {
            long seconds = (SystemClock.elapsedRealtime() - started) / 1000;
            int amplitude = recorder.getMaxAmplitude();
            int volume = (int) Math.sqrt(amplitude / 50.0);
            emit("meter", Math.max(1, volume) + "," + seconds);
            if (autoSend) {
                if (amplitude > 900) {
                    speechTicks++;
                    if (speechTicks >= 2) heardSpeech = true;
                    silentTicks = 0;
                } else if (heardSpeech) {
                    silentTicks++;
                    if (silentTicks >= 18) {
                        send();
                        return;
                    }
                }
            }
            ui.postDelayed(meter, 90);
        } catch (RuntimeException e) {
            fail("No se pudo medir el audio.");
        }
    }

    void send() {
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
        emit("waiting", "");
        submit(config, "Deepgram", tutor -> tutor.transcribe(audio), text -> finish("heard", text));
    }

    void ask(Settings settings, List<String> history, String text, String sources, int id) {
        begin(id);
        List<String> prior = new ArrayList<>(history);
        submit(
                settings,
                "IA",
                tutor -> tutor.answer(prior, text, sources),
                answer -> finish("reply", answer));
    }

    void ping(Settings settings, int id) {
        begin(id);
        submit(settings, "IA", Tutor::ping, reply -> finish("pong", reply));
    }

    void speak(Settings settings, String text, float speed, int id) {
        begin(id);
        if (settings == null) {
            fail("Configura las conexiones en Ajustes.");
            return;
        }
        submit(settings, settings.voice, tutor -> tutor.speak(text), bytes -> play(bytes, speed));
    }

    private <T> void submit(Settings settings, String stage, Job<T> job, Consumer<T> result) {
        if (settings == null) {
            fail("Configura las conexiones en Ajustes.");
            return;
        }
        HttpsTransport current = new HttpsTransport();
        request = current;
        worker.execute(
                () -> {
                    try {
                        T data = job.run(new Tutor(settings, current));
                        ui.post(
                                () -> {
                                    if (request != current) return;
                                    request = null;
                                    result.accept(data);
                                });
                    } catch (IOException | JSONException | RuntimeException e) {
                        String detail = e.getClass() == IOException.class ? e.getMessage() : null;
                        ui.post(
                                () -> {
                                    if (request == current)
                                        fail(
                                                stage
                                                        + " · "
                                                        + (detail == null
                                                                ? "Revisa la conexión y la"
                                                                        + " respuesta del servicio."
                                                                : detail));
                                });
                    }
                });
    }

    // Both providers return mono PCM16 at 24 kHz. Locate the data chunk rather than
    // assuming a fixed header length. A different format falls back to animation.
    static int dataOffset(byte[] wav) {
        for (int i = 12; i >= 12 && i <= wav.length - 8; ) {
            if (wav[i] == 'd' && wav[i + 1] == 'a' && wav[i + 2] == 't' && wav[i + 3] == 'a')
                return i + 8;
            int len =
                    (wav[i + 4] & 255)
                            | ((wav[i + 5] & 255) << 8)
                            | ((wav[i + 6] & 255) << 16)
                            | (wav[i + 7] << 24);
            if (len < 0 || len > wav.length) break;
            i += 8 + len + (len & 1);
        }
        return -1;
    }

    private void samplePlayback(MediaPlayer source, byte[] wav, int offset) {
        if (source != player || offset < 0) return;
        int start = offset + 48 * source.getCurrentPosition();
        if (start < offset || start >= wav.length) return;
        int peak = 0;
        for (int i = start; i < Math.min(start + 2400, wav.length - 1); i += 8) {
            peak = Math.max(peak, Math.abs((wav[i + 1] << 8) | (wav[i] & 255)));
        }
        emit("meter", Math.min(24, peak / 550) + ",0");
        ui.postDelayed(() -> samplePlayback(source, wav, offset), 55);
    }

    boolean hasCourseAudio() { return clips.contains("voz.txt"); }

    boolean bundled(String script, float speed, int id) {
        if (!hasCourseAudio()) return false;
        String file = CourseAudio.filename(script);
        if (!clips.contains(file)) return false;
        begin(id);
        player = new MediaPlayer();
        try (AssetFileDescriptor fd = activity.getAssets().openFd(CourseAudio.DIR + "/" + file)) {
            player.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
            prepare(speed, null);
        } catch (IOException | RuntimeException e) {
            fail("No se pudo reproducir la grabación incluida.");
        }
        return true;
    }

    private void play(byte[] wav, float speed) {
        player = new MediaPlayer();
        try {
            player.setDataSource(
                    new MediaDataSource() {
                        @Override
                        public long getSize() {
                            return wav.length;
                        }

                        @Override
                        public void close() {}

                        @Override
                        public int readAt(long position, byte[] buffer, int offset, int size) {
                            if (position < 0 || position >= wav.length) return -1;
                            int count = Math.min(size, wav.length - (int) position);
                            System.arraycopy(wav, (int) position, buffer, offset, count);
                            return count;
                        }
                    });
            prepare(speed, wav);
        } catch (IOException | RuntimeException e) {
            fail("Formato de audio no compatible.");
        }
    }

    void setSpeed(float speed) {
        if (player != null) {
            try {
                player.setPlaybackParams(new PlaybackParams().setPitch(1f).setSpeed(speed));
            } catch (IllegalArgumentException | IllegalStateException ignored) {
                // Some players only support normal speed.
            }
        }
        if (tts != null && ready) tts.setSpeechRate(speed);
    }

    private void prepare(float speed, byte[] wav) throws IOException {
        player.setOnPreparedListener(
                p -> {
                    if (p == player) {
                        emit("speaking", "");
                        boolean speedSet = false;
                        try {
                            p.setPlaybackParams(new PlaybackParams().setPitch(1f).setSpeed(speed));
                            speedSet = true;
                        } catch (IllegalArgumentException | IllegalStateException ignored) {
                            // Some devices require start() before playback params.
                        }
                        if (!p.isPlaying()) p.start();
                        if (!speedSet) {
                            try {
                                p.setPlaybackParams(new PlaybackParams().setPitch(1f).setSpeed(speed));
                            } catch (IllegalArgumentException | IllegalStateException ignored) {
                                // Some players only support normal speed.
                            }
                        }
                        if (wav != null) samplePlayback(p, wav, dataOffset(wav));
                    }
                });
        player.setOnCompletionListener(
                p -> {
                    if (p == player) finish("end", "");
                });
        player.setOnErrorListener(
                (p, what, extra) -> {
                    if (p == player) fail("No se pudo reproducir la voz.");
                    return true;
                });
        player.prepareAsync();
    }

    void stop() {
        token = -1;
        queued = null;
        config = null;
        releaseRecorder();
        if (request != null) request.cancel();
        request = null;
        if (player != null) player.release();
        player = null;
        if (tts != null && ready) tts.stop();
        SpeechRecognizer old = recognizer;
        recognizer = null;
        if (old != null) {
            old.cancel();
            old.destroy();
        }
    }

    void close() {
        stop();
        if (tts != null) tts.shutdown();
        worker.shutdownNow();
    }
}
