package dev.voicetutor;

import static dev.voicetutor.MainActivity.Page.*;
import static dev.voicetutor.MiloView.Mood.*;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import dev.voicetutor.Course.Lesson;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.json.JSONArray;

final class Coach {
    private enum State { IDLE, PERMISSION, LISTEN, RECORD, WAIT, PLAY }
    private final MainActivity ui;
    private final VoiceSession session;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<String> history = new ArrayList<>();
    private List<Lesson> lastRefs = Collections.emptyList(), pendingRefs = Collections.emptyList();
    private MainActivity.Page origin = HOME;
    private Lesson context;
    private int turn;
    private State state = State.IDLE;
    private String draft = "", question = "", pendingAudio = "";
    private boolean lecture, externalSpeech, paused, listening, bundled, live, showHistory;
    private Runnable resumeLive;
    private TextView status;
    private EditText field;
    private Button control, discard, playingButton, livePrimary;
    private Button listen, talk, helpButton;
    private String playingLabel, boardAudio;

    Coach(MainActivity activity) {
        ui = activity;
        session = new VoiceSession(ui, this::event);
    }

    boolean hasCourseAudio() { return session.hasCourseAudio(); }
    boolean isLive() { return live; }
    String lastSpoken() { return pendingAudio; }

    boolean busy() { return state != State.IDLE; }
    private boolean cloud() { return ui.progress.cloud && ui.settings != null; }
    boolean ai() { return cloud() && ui.settings.hasChat(); }
    String voiceName() { return cloud() ? ui.settings.label() : "Español · Android"; }

    private void cancelResume() {
        if (resumeLive != null) {
            main.removeCallbacks(resumeLive);
            resumeLive = null;
        }
    }

    void stop() {
        cancelResume();
        ++turn;
        session.stop();
        listening = lecture = externalSpeech = bundled = false;
        pendingAudio = "";
        if (playingButton != null) {
            playingButton.setText(playingLabel);
            playingButton = null;
        }
        update(State.IDLE, "");
    }

    void stopLive() { stopLive(true); }

    void stopLive(boolean refresh) {
        boolean was = live;
        live = false;
        stop();
        if (refresh && was && ui.page == CHAT) ui.show(CHAT);
    }

    void detach(MainActivity.Page next) {
        if (next != CHAT) {
            live = false;
            showHistory = false;
        }
        stop();
        paused = false;
        listen = talk = helpButton = livePrimary = null;
        boardAudio = null;
        field = null;
        status = null;
        control = discard = null;
    }

    void close() {
        cancelResume();
        session.close();
    }

    void reset() {
        live = false;
        showHistory = false;
        stop();
        history.clear();
        lastRefs = pendingRefs = Collections.emptyList();
        context = null;
        origin = HOME;
        draft = question = "";
    }

    void attach(Lesson lesson, MainActivity.Page source, String initial) {
        if (context != lesson || !initial.isEmpty()) reset();
        context = lesson;
        origin = source;
        if (!initial.isEmpty()) draft = initial;
    }

    void discuss(Lesson l, MainActivity.Page page, String initial) {
        attach(l, page, initial);
        ui.show(CHAT);
    }

    void startLive(Lesson l, MainActivity.Page source, String autoPrompt) {
        if (l != null) attach(l, source, "");
        live = true;
        ui.show(CHAT);
        if (!autoPrompt.isEmpty()) ask(autoPrompt);
        else mic();
    }

    void saveContext(android.os.Bundle out) {
        if (context == null) return;
        out.putBoolean("lessonChat", true);
        out.putBoolean("fromBoard", origin == BOARD);
        out.putString("point", context.id());
    }

    void leaveChat() {
        live = false;
        if (context != null) {
            if (ui.lesson != context) {
                ui.guide.setDepth(0);
                ui.lesson = context;
                ui.module = context.module();
                ui.study.begin();
            }
            ui.show(origin);
        } else ui.show(HOME);
    }

    // In lessons and quizzes the user can interrupt the player with one tap on the mic.
    void interactive(LinearLayout parent, TextView caption, String questionText) {
        status = caption;
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        boardAudio = questionText;
        boolean lesson = ui.page == LESSON;
        LinearLayout row = ui.add(parent, ui.row(), 9);
        listen = ui.flex(row, ui.button("Escuchar", 0, lesson ? Ui.GOLD : ui.soft,
                lesson ? 0xff14291f : ui.pine, () -> {
            if (busy() && !listening) {
                paused = lecture;
                stop();
                if (paused) update(State.IDLE, "En pausa");
            } else if (lesson) readPart(true);
            else speak(boardAudio);
        }), 0);
        talk = ui.flex(row, ui.button("", 0, lesson ? 0xffffffff : ui.pine,
                lesson ? Ui.FOREST : ui.onAccent, () -> {
            if (listening) stop();
            else mic();
        }), 8);
        ui.inset(listen, 9, 8);
        ui.inset(talk, 9, 8);
        update(State.IDLE, "");
    }

    private void interactiveState(String message) {
        boolean lesson = ui.page == LESSON;
        boolean reading = busy() && !listening;
        String idle = lesson ? (ui.progress.continuous ? "Continuo" : "Milo") : "";
        String shown = message.isEmpty() ? idle : message;
        status.setText(shown);
        if (!lesson) status.setVisibility(shown.isEmpty() ? View.GONE : View.VISIBLE);
        listen.setText(reading ? (lesson ? "Pausar" : "Detener") : paused ? "Retomar" : "Escuchar");
        listen.setCompoundDrawablesRelative(ui.icon(reading ? R.drawable.ic_stop : R.drawable.ic_play,
                listen.getCurrentTextColor(), 18), null, null, null);
        talk.setText(listening ? "Cancelar" : lesson || !ui.study.acceptsAnswer() ? "Hablar" : "Responder");
        talk.setCompoundDrawablesRelative(ui.icon(listening ? R.drawable.ic_stop : R.drawable.ic_mic,
                talk.getCurrentTextColor(), 18), null, null, null);
    }

    Button voiceControl(LinearLayout parent, TextView statusLine, boolean withMic, int bg, int fg, int gap) {
        status = statusLine;
        if (status != null) status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        control = ui.button("", 0, bg, fg, () -> {
            if (state == State.RECORD) session.send();
            else if (state == State.PLAY && withMic) mic();
            else if (busy()) stop();
            else if (withMic) mic();
            else speak("Hola, soy Milo. ¿Estudiamos juntos?");
        });
        ui.flex(parent, control, gap);
        return control;
    }

    void finishVoiceControl(LinearLayout parent) {
        discard = ui.add(parent, ui.button("Descartar", 0, ui.warm, ui.terra, this::stop), 6);
        update(State.IDLE, "");
    }

    private void update(State next, String message) {
        state = next;
        if (livePrimary != null && status != null) {
            String label = switch (state) {
                case PLAY -> "Interrumpir";
                case RECORD -> "Enviar";
                case LISTEN -> "Pausar";
                case WAIT, PERMISSION -> "Cancelar";
                default -> "Hablar";
            };
            int icon = switch (state) {
                case PLAY, IDLE -> R.drawable.ic_mic;
                case RECORD -> R.drawable.ic_ok;
                default -> R.drawable.ic_stop;
            };
            String base = switch (state) {
                case LISTEN -> "Te escucho…";
                case RECORD -> "Grabando…";
                case WAIT -> "Pensando…";
                case PLAY -> "Hablando…";
                default -> "En pausa";
            };
            status.setText(message.isEmpty() ? base : message);
            livePrimary.setText(label);
            livePrimary.setCompoundDrawablesRelative(
                    ui.icon(icon, livePrimary.getCurrentTextColor(), 18), null, null, null);
        } else if (listen != null) interactiveState(message);
        else if (control != null) {
            boolean mic = ui.page == CHAT || ui.page == BOARD;
            String idle = switch (ui.page) {
                case CHAT -> "Voz";
                case BOARD -> "Dictar";
                default -> "Probar voz";
            };
            String label = switch (state) {
                case RECORD -> "Enviar";
                case LISTEN, WAIT, PERMISSION -> "Cancelar";
                case PLAY -> mic ? idle : "Detener";
                default -> idle;
            };
            int icon = state == State.RECORD ? R.drawable.ic_ok
                    : (state == State.IDLE || (state == State.PLAY && mic))
                            ? (mic ? R.drawable.ic_mic : R.drawable.ic_audio)
                            : R.drawable.ic_stop;
            if (status != null) {
                String shown = message.isEmpty() ? (state == State.IDLE ? "" : "...") : message;
                status.setText(shown);
                status.setVisibility(shown.isEmpty() ? View.GONE : View.VISIBLE);
            }
            control.setText(label);
            control.setCompoundDrawablesRelative(ui.icon(icon, control.getCurrentTextColor(), 18), null, null, null);
            if (discard != null) discard.setVisibility(next == State.RECORD ? View.VISIBLE : View.GONE);
        }
        if (ui.milo != null) ui.milo.pose(switch (state) {
            case PLAY -> TALK;
            case WAIT, PERMISSION -> THINK;
            case LISTEN, RECORD -> LISTEN;
            default -> IDLE;
        });
    }

    void listenButton(LinearLayout parent, String value) { listenButton(parent, value, "Escuchar"); }

    void listenButton(LinearLayout parent, String value, String label) {
        Button b = ui.second(parent, label, R.drawable.ic_audio, () -> {});
        if (ui.page == VOICE) helpButton = b;
        b.setOnClickListener(v -> {
            if (playingButton == b && busy()) { stop(); return; }
            stop();
            playingButton = b;
            playingLabel = label;
            b.setText(R.string.stop);
            play(value, false);
        });
    }

    void readHelp() { if (helpButton != null) helpButton.performClick(); }

    void rateChanged() {
        float speed = Progress.SPEEDS[ui.progress.rate];
        if (state == State.PLAY) {
            session.setSpeed(speed);
            if (status != null) status.setText(section());
        } else if (busy()) {
            stop();
        } else if (listen != null) {
            interactiveState("");
        }
    }

    void readPart(boolean prompt) {
        stop();
        paused = false;
        lecture = true;
        play(ui.guide.script(), false);
    }

    void speak(String text) {
        stop();
        play(text, false);
    }

    private String section() {
        return lecture ? ui.guide.title() : "Hablando…";
    }

    private void play(String text, boolean fallback) {
        pendingAudio = Course.spoken(text);
        float speed = Progress.SPEEDS[ui.progress.rate];
        boolean fixed = lecture || ui.page == VOICE;
        bundled = fixed && !fallback && session.hasCourseAudio();
        externalSpeech = false;
        if (bundled) {
            update(State.PLAY, section());
            if (session.bundled(pendingAudio, speed, turn)) return;
            bundled = false;
        }
        // A missing lesson never triggers a charge to the participant's Deepgram account.
        externalSpeech = !fixed && !fallback && cloud() && ui.settings.onlineVoice() && pendingAudio.length() <= 1800;
        if (externalSpeech) {
            update(State.WAIT, "Preparando voz · " + section());
            session.speak(ui.settings, pendingAudio, speed, turn);
        } else {
            update(State.PLAY, section());
            JSONArray data = new JSONArray();
            String remaining = pendingAudio;
            while (!remaining.isEmpty()) {
                int end = Math.min(1600, remaining.length());
                if (end < remaining.length() && remaining.lastIndexOf(' ', end) > 0)
                    end = remaining.lastIndexOf(' ', end);
                data.put(new JSONArray().put(remaining.substring(0, end)).put("es-CO"));
                remaining = remaining.substring(end).trim();
            }
            session.read(data.toString(), speed, turn);
        }
    }

    private void mic() {
        stop();
        listening = true;
        if (ui.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            update(State.PERMISSION, "Permiso de micrófono");
            ui.requestMic();
        } else startListening();
    }

    void permission(boolean granted) {
        if (state != State.PERMISSION) return;
        if (granted) startListening();
        else {
            live = false;
            stop();
            update(State.IDLE, ui.getString(R.string.permission));
        }
    }

    private void startListening() {
        update(State.WAIT, "Preparando micrófono…");
        if (ui.page == CHAT && cloud() && ui.progress.transcribe && ui.settings.useRecorder())
            session.record(ui.settings, live, turn);
        else session.listen("es-CO", turn);
    }

    private void event(int id, String type, String value) {
        if (id != turn) return;
        switch (type) {
            case "recording" -> update(State.RECORD, "Grabando…");
            case "listening" -> update(State.LISTEN, "Te escucho…");
            case "waiting" -> update(State.WAIT, "Transcribiendo…");
            case "speaking" -> update(State.PLAY, live ? "Hablando…" : section());
            case "silence" -> {
                stop();
                update(State.IDLE, "No te escuché");
            }
            case "end" -> {
                boolean advance = lecture && ui.progress.continuous && ui.guide.index() < 3;
                boolean handoff = live && ui.page == CHAT && !lecture;
                paused = false;
                stop();
                if (advance) ui.guide.advance(true);
                else if (handoff) {
                    int expected = turn;
                    update(State.IDLE, "Escuchando…");
                    resumeLive = () -> {
                        resumeLive = null;
                        if (live && ui.page == CHAT && turn == expected && !busy()) mic();
                    };
                    main.postDelayed(resumeLive, 350);
                }
            }
            case "error" -> {
                if (bundled || externalSpeech) {
                    ui.toast(value + " Continúo con la voz del teléfono.");
                    play(pendingAudio, true);
                    return;
                }
                stop();
                update(State.IDLE, value);
                ui.toast(value);
            }
            case "meter" -> {
                String[] meter = value.split(",");
                if (ui.milo != null) ui.milo.meter(Integer.parseInt(meter[0]));
                if (state == State.RECORD && status != null)
                    status.setText(ui.getString(R.string.recording, meter[1]));
            }
            case "heard" -> {
                stop();
                heard(value);
            }
            case "reply" -> {
                history.add(question);
                history.add(value);
                if (history.size() > 12) history.subList(0, 2).clear();
                lastRefs = pendingRefs;
                question = draft = "";
                ui.show(CHAT);
                if (live || ui.progress.auto) speak(value);
            }
            case "pong" -> {
                String model = ui.settings != null ? ui.settings.model : "IA";
                stop();
                update(State.IDLE, "IA conectada · " + model);
                ui.toast("Conexión IA lista · " + model);
            }
        }
    }

    void testAi() {
        if (!ai()) {
            ui.toast("Configura el endpoint, el modelo y la clave en Conexiones y claves.");
            return;
        }
        stop();
        update(State.WAIT, "Probando conexión IA…");
        session.ping(ui.settings, turn);
    }

    private void heard(String raw) {
        if (raw.trim().isEmpty()) {
            update(State.IDLE, "No te escuché");
            return;
        }
        if (ui.page == BOARD) {
            ui.study.heard(raw);
            return;
        }
        VoiceCommands cmd = VoiceCommands.parse(raw);
        if (ui.page == LESSON) {
            if (cmd != VoiceCommands.QUESTION) {
                ui.guide.command(cmd);
                return;
            }
            discuss(ui.lesson, LESSON, "");
        } else if (ui.page == CHAT && live && cmd == VoiceCommands.STOP) {
            stopLive();
            ui.toast("Voz en vivo finalizada");
            return;
        } else if (ui.page == CHAT && cmd == VoiceCommands.LIVE) {
            if (!live) startLive(context, origin, "");
            else mic();
            return;
        } else if (ui.page == CHAT && context != null
                && ((origin == LESSON && (cmd == VoiceCommands.NEXT || cmd == VoiceCommands.RETURN))
                        || (origin == BOARD && cmd == VoiceCommands.RETURN))) {
            live = false;
            leaveChat();
            if (origin == LESSON && cmd == VoiceCommands.NEXT) ui.guide.advance(true);
            return;
        }
        ask(raw);
    }

    private void liveStudio(LinearLayout content) {
        LinearLayout box = ui.panel(content, Ui.FOREST, 10);
        ui.inset(box, 14, 12);
        LinearLayout top = ui.add(box, ui.row(), 0);
        ui.buddy(top, IDLE, 56, false);
        LinearLayout copy = ui.flex(top, ui.column(), 10);
        ui.text(copy, "VOZ EN VIVO", 11, Ui.GOLD, 0);
        status = ui.text(copy, "", 15, Color.WHITE, 3);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        LinearLayout actions = ui.add(box, ui.row(), 10);
        livePrimary = ui.flex(actions, ui.button("", 0, Ui.GOLD, 0xff14291f, () -> {
            if (state == State.RECORD) session.send();
            else if (state == State.PLAY || state == State.IDLE) mic();
            else stop();
        }), 0);
        Button exit = ui.button("Salir", R.drawable.ic_stop, 0xff20585c, Color.WHITE, this::stopLive);
        ui.inset(exit, 14, 9);
        ui.add(actions, exit, 8);
        update(state, "");
    }

    void chat() {
        LinearLayout content = ui.content;
        LinearLayout head = ui.add(content, ui.row(), 6);
        LinearLayout titleCol = ui.flex(head, ui.column(), 0);
        ui.text(titleCol, "Milo", 25, ui.ink, 0);
        TextView sub = ui.text(titleCol, ai() ? ui.settings.model : "Modo local · Configurar IA", 12, ui.pine, 2);
        if (!ai()) ui.clickable(sub, ui::connections);
        if (!live) {
            Button liveBtn = ui.button("En vivo", R.drawable.ic_audio, Ui.FOREST, Color.WHITE,
                    () -> startLive(context, origin, ""));
            liveBtn.setTextSize(13);
            liveBtn.setMinHeight(ui.dp(40));
            liveBtn.setMinimumHeight(ui.dp(40));
            ui.inset(liveBtn, 12, 6);
            ui.add(head, liveBtn, 8);
        }
        if (context != null) {
            TextView ctx = ui.text(content, context.ref() + " · " + context.title(), 13, ui.pine, 8);
            ui.surface(ctx, ui.soft, 10, 0);
            ui.inset(ctx, 10, 7);
            ui.clickable(ctx, this::leaveChat);
        }
        if (live) liveStudio(content);
        if (!history.isEmpty()) {
            LinearLayout answer = ui.panel(content, ui.card, 10);
            ui.text(answer, "TÚ", 11, ui.muted, 0);
            ui.text(answer, history.get(history.size() - 2), 14, ui.muted, 2).setTextIsSelectable(true);
            ui.text(answer, "MILO", 11, ui.pine, 10);
            String last = history.get(history.size() - 1);
            ui.text(answer, last, 15, ui.ink, 3).setTextIsSelectable(true);
            if (!live) listenButton(answer, last);
            if (!lastRefs.isEmpty()) {
                int count = ai() || Course.clean(history.get(history.size()-2)).matches(".*(diferencia|compara).*")
                    ? lastRefs.size() : 1;
                for (int i = 0; i < count; i++) {
                    Lesson ref = lastRefs.get(i);
                    TextView link = ui.text(answer, ref.ref() + " · " + ref.title(), 13, ui.pine, 8);
                    ui.surface(link, ui.soft, 10, 0);
                    ui.inset(link, 10, 8);
                    ui.clickable(link, () -> ui.open(ref, HOME));
                }
            }
        }
        if (!live) {
            field = ui.response(content, "Escribe tu pregunta…", draft, 1600);
            ui.changed(field, value -> draft = value);
            TextView voiceStatus = ui.text(content, "", 13, ui.pine, 6);
            LinearLayout bar = ui.add(content, ui.row(), 8);
            voiceControl(bar, voiceStatus, true, ui.soft, ui.pine, 0);
            ui.flex(bar, ui.button("Preguntar", R.drawable.ic_chat, ui.pine, ui.onAccent,
                    () -> ask(field.getText().toString())), 8);
            finishVoiceControl(content);
            boolean boardReview = context != null && origin == BOARD && ui.study.part < 2
                    && ui.progress.status(context, ui.study.part) != 0;
            String[] prompts = context == null && lastRefs.isEmpty()
                    ? new String[]{"¿Qué es un SGSI?", "¿Cuántos controles tiene el Anexo A?", "Compara 6.1.2 y 8.2"}
                    : boardReview
                            ? new String[]{"¿Por qué es correcta la respuesta?", "Dame otro ejemplo", "¿Qué evidencia pediría?"}
                            : new String[]{"Explícame paso a paso", "Dame otro ejemplo", "¿Qué evidencia pediría?"};
            int show = history.isEmpty() ? prompts.length : 2;
            for (int i = 0; i < show; i++) {
                String prompt = prompts[i];
                Button chip = ui.button(prompt, 0, ui.card, ui.ink, () -> ask(prompt));
                chip.setTextSize(13);
                chip.setMinHeight(ui.dp(40));
                chip.setMinimumHeight(ui.dp(40));
                ui.inset(chip, 12, 6);
                ui.add(content, chip, 7);
            }
            if (!history.isEmpty()) {
                LinearLayout tail = ui.add(content, ui.row(), 8);
                if (history.size() > 2) {
                    int prior = (history.size() - 2) / 2;
                    ui.flex(tail, ui.button(showHistory ? "Ocultar anteriores" : "Anteriores (" + prior + ")",
                            0, ui.soft, ui.pine, () -> {
                        showHistory = !showHistory;
                        ui.show(CHAT);
                    }), 0);
                }
                ui.flex(tail, ui.button("Nuevo tema", 0, ui.card, ui.muted, () -> {
                    reset();
                    ui.show(CHAT);
                }), history.size() > 2 ? 8 : 0);
            }
        }
        if (history.size() > 2 && showHistory) {
            for (int i = history.size() - 4; i >= 0; i -= 2) {
                LinearLayout turnCard = ui.panel(content, ui.card, 8);
                ui.text(turnCard, "TÚ", 11, ui.muted, 0);
                ui.text(turnCard, history.get(i), 14, ui.muted, 2).setTextIsSelectable(true);
                ui.text(turnCard, "MILO", 11, ui.pine, 8);
                String reply = history.get(i + 1);
                ui.text(turnCard, reply, 15, ui.ink, 3).setTextIsSelectable(true);
                if (!live) listenButton(turnCard, reply);
            }
        }
    }

    void ask(String raw) {
        if (raw.trim().isEmpty()) {
            if (field != null) field.setError("Escribe o dicta tu pregunta.");
            return;
        }
        stop();
        question = raw.trim();
        if (question.length() > 1600) question = question.substring(0, 1600);
        draft = question;
        if (field != null) field.setText(question);
        Lesson focus = context != null ? context : lastRefs.isEmpty() ? null : lastRefs.get(0);
        pendingRefs = ui.course.references(question, focus);
        update(State.WAIT, ai() ? "Consultando a tu IA…" : "Buscando en el curso…");
        if (ai()) {
            StringBuilder support = new StringBuilder("Fichas de estudio de ISO/IEC 27001:2022.\n");
            if (context != null) {
                support.append("Punto abierto por el estudiante: ").append(context.ref());
                if (origin == LESSON) support.append(" (sección: ").append(ui.guide.title()).append(')');
                support.append('\n');
            }
            for (Lesson l : pendingRefs) support.append("\n").append(l.context()).append("\n");
            if (context != null && origin == BOARD) {
                int part = ui.study.part;
                int result = ui.progress.status(context, part);
                if (part == 0) {
                    support.append("\nActividad en tablero (Concepto): ").append(context.question());
                    if (result != 0) {
                        support.append("\nRespuesta esperada: ").append(context.right())
                                .append("\nDistractor: ").append(context.wrong())
                                .append("\nResultado del estudiante: ").append(result > 0 ? "correcto" : "necesita refuerzo");
                    } else {
                        support.append("\nEl estudiante aún no responde; orienta con pistas sin revelar directamente qué opción elegir.");
                    }
                } else if (part == 1) {
                    support.append("\nActividad en tablero (Evidencia): identificar la evidencia más pertinente para ")
                            .append(context.ref()).append('.');
                    if (result != 0) {
                        support.append("\nEvidencia esperada: ").append(context.evidence())
                                .append("\nResultado del estudiante: ").append(result > 0 ? "correcto" : "necesita refuerzo");
                    } else {
                        support.append("\nEl estudiante aún no responde; orienta sobre qué buscar en la evidencia sin dar la respuesta directa.");
                    }
                } else {
                    support.append("\nCaso para resolver: ").append(context.task())
                            .append("\nGuía de evaluación: ").append(context.solution());
                }
            }
            if (pendingRefs.isEmpty()) support.append("No se identificaron fichas. Solicita el numeral o tema.");
            session.ask(ui.settings, history, question, support.toString(), turn);
        } else event(turn, "reply", Course.local(question, pendingRefs));
    }
}
