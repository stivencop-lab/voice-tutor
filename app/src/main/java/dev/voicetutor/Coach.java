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
    private boolean lecture, externalSpeech, paused, listening, introducing, cue, bundled, live, showHistory;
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
        listening = lecture = externalSpeech = introducing = cue = bundled = false;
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
                if (paused) update(State.IDLE, "En pausa · desde el inicio de esta parte");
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
        String speed = Progress.RATES[ui.progress.rate];
        String label = lesson ? (ui.progress.continuous ? "Continuo" : "Por partes") + " · " + speed
                : ui.study.voiceHint();
        status.setText(message.isEmpty() ? label : message);
        listen.setText(reading ? (lesson ? "Pausar" : "Detener") : paused ? "Retomar" : "Escuchar");
        listen.setCompoundDrawablesRelative(ui.icon(reading ? R.drawable.ic_stop : R.drawable.ic_play,
                listen.getCurrentTextColor(), 18), null, null, null);
        talk.setText(listening ? "Cancelar" : lesson || !ui.study.acceptsAnswer() ? "Hablar" : "Responder");
        talk.setCompoundDrawablesRelative(ui.icon(listening ? R.drawable.ic_stop : R.drawable.ic_mic,
                talk.getCurrentTextColor(), 18), null, null, null);
    }

    void controls(LinearLayout parent, boolean withMic) {
        LinearLayout row = ui.add(parent, ui.row(), 9);
        if (ui.page != BOARD) ui.buddy(row, IDLE, ui.page == CHAT ? 88 : 68, false);
        LinearLayout side = ui.flex(row, ui.column(), ui.page == BOARD ? 0 : 10);
        status = ui.text(side, "", 13, ui.pine, 0);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        control = ui.add(side, ui.button("", 0, ui.pine, ui.onAccent, () -> {
            if (state == State.RECORD) session.send();
            else if (busy()) stop();
            else if (withMic) mic();
            else speak("Hola, soy Milo. ¿Estudiamos juntos?");
        }), 5);
        discard = ui.add(parent, ui.button("Descartar grabación", 0, ui.warm, ui.terra, this::stop), 5);
        update(State.IDLE, "");
    }

    private void update(State next, String message) {
        state = next;
        if (livePrimary != null && status != null) {
            String label = switch (state) {
                case PLAY -> "Interrumpir y hablar";
                case RECORD -> "Enviar y seguir";
                case LISTEN -> "Pausar micrófono";
                case WAIT, PERMISSION -> "Cancelar";
                default -> "Hablar ahora";
            };
            int icon = switch (state) {
                case PLAY, IDLE -> R.drawable.ic_mic;
                case RECORD -> R.drawable.ic_ok;
                default -> R.drawable.ic_stop;
            };
            String base = switch (state) {
                case LISTEN -> "Te escucho… habla con naturalidad";
                case RECORD -> "Grabando… haz una pausa o pulsa Enviar";
                case WAIT -> "Pensando respuesta…";
                case PLAY -> "Milo está hablando…";
                default -> "En pausa · toca Hablar ahora para seguir";
            };
            status.setText(message.isEmpty() ? base : message);
            livePrimary.setText(label);
            livePrimary.setCompoundDrawablesRelative(
                    ui.icon(icon, livePrimary.getCurrentTextColor(), 18), null, null, null);
        } else if (listen != null) interactiveState(message);
        else if (status != null) {
            boolean mic = ui.page == CHAT || ui.page == BOARD;
            String idle = switch (ui.page) {
                case CHAT -> "Preguntar por voz";
                case BOARD -> "Dictar respuesta";
                default -> "Probar voz";
            };
            String label = switch (state) {
                case IDLE -> idle;
                case RECORD -> "Enviar audio";
                default -> "Cancelar";
            };
            int icon = state == State.IDLE ? (mic ? R.drawable.ic_mic : R.drawable.ic_audio)
                    : state == State.RECORD ? R.drawable.ic_ok : R.drawable.ic_stop;
            String base = mic ? (ui.page == CHAT && cloud() && ui.progress.transcribe && ui.settings.useRecorder()
                ? "Dictado · Deepgram" : "Dictado · Android") : voiceName();
            status.setText(message.isEmpty() ? base : message);
            control.setText(label);
            control.setCompoundDrawablesRelative(ui.icon(icon, ui.onAccent, 18), null, null, null);
            discard.setVisibility(next == State.RECORD ? View.VISIBLE : View.GONE);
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

    void rateChanged() { stop(); }

    void readPart(boolean prompt) {
        stop();
        paused = false;
        lecture = true;
        introducing = prompt && !ui.progress.introHeard;
        play(introducing ? CourseAudio.INTRO : ui.guide.script(), false);
    }

    void speak(String text) {
        stop();
        play(text, false);
    }

    private String section() {
        return introducing || cue ? "Guía de voz" : lecture ? ui.guide.title() + " · " + Progress.RATES[ui.progress.rate] : "Leyendo en voz alta";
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
            case "recording" -> update(State.RECORD, live ? "Grabando… se envía al hacer pausa" : "Grabando · 0 / 60 s");
            case "listening" -> update(State.LISTEN, "Te escucho…");
            case "waiting" -> update(State.WAIT, "Transcribiendo…");
            case "speaking" -> update(State.PLAY, live ? "Milo está hablando…" : section());
            case "silence" -> {
                stop();
                update(State.IDLE, live
                        ? "No oí tu voz · toca Hablar ahora para seguir"
                        : "No oí la frase. Toca el micrófono para repetir.");
            }
            case "end" -> {
                if (introducing) {
                    ui.progress.introHeard = true;
                    ui.progress.save();
                    introducing = false;
                    ++turn;
                    play(ui.guide.script(), false);
                    return;
                }
                if (lecture && !cue && (!ui.progress.continuous || ui.guide.index() == 3)) {
                    cue = true;
                    ++turn;
                    play(CourseAudio.CUES[ui.guide.index()], false);
                    return;
                }
                boolean advance = lecture && ui.progress.continuous && ui.guide.index() < 3;
                boolean handoff = live && ui.page == CHAT && !lecture;
                paused = false;
                stop();
                if (advance) ui.guide.advance(true);
                else if (handoff) {
                    int expected = turn;
                    update(State.IDLE, "Preparando micrófono…");
                    resumeLive = () -> {
                        resumeLive = null;
                        if (live && ui.page == CHAT && turn == expected && !busy()) mic();
                    };
                    main.postDelayed(resumeLive, 450);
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
            update(State.IDLE, "No oí la frase. Toca el micrófono para repetir.");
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
        LinearLayout box = ui.panel(content, Ui.FOREST, 12);
        ui.inset(box, 15, 13);
        LinearLayout top = ui.add(box, ui.row(), 0);
        ui.buddy(top, IDLE, 72, false);
        LinearLayout copy = ui.flex(top, ui.column(), 10);
        ui.text(copy, "VOZ EN VIVO  ·  " + (ai() ? ui.settings.model : "Guía local"), 12, Ui.GOLD, 0);
        status = ui.text(copy, "", 14, Color.WHITE, 4);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        ui.text(copy, voiceName(), 12, 0xffcbebe2, 3);
        LinearLayout actions = ui.add(box, ui.row(), 11);
        livePrimary = ui.flex(actions, ui.button("", 0, Ui.GOLD, 0xff14291f, () -> {
            if (state == State.RECORD) session.send();
            else if (state == State.PLAY || state == State.IDLE) mic();
            else stop();
        }), 0);
        Button exit = ui.button("Salir", R.drawable.ic_stop, 0xff20585c, Color.WHITE, this::stopLive);
        ui.inset(exit, 14, 9);
        ui.add(actions, exit, 8);
        ui.text(box, "Di «salir» para terminar.", 12, 0xffdef6ee, 8);
        update(state, "");
    }

    void chat() {
        LinearLayout content = ui.content;
        ui.text(content, "Pregúntale a Milo", 26, ui.ink, 7);
        ui.text(content, ai() ? "IA configurada · " + ui.settings.model + " · " + voiceName()
                : "Guía local · búsqueda en las fichas", 13, ui.pine, 5);
        if (context != null)
            ui.second(content, "Volver a " + context.ref(), R.drawable.ic_back, this::leaveChat);
        if (live) liveStudio(content);
        else ui.add(content, ui.button("Iniciar voz en vivo", R.drawable.ic_audio, Ui.FOREST, Color.WHITE,
                () -> startLive(context, origin, "")), 10);
        if (history.isEmpty()) {
            ui.text(content, context == null ? "Busca un punto o pregunta por un tema. Por ejemplo, ¿qué es la declaración de aplicabilidad?"
                    : context.title() + "\nPuedes pedirme un ejemplo, los pasos, una evidencia o conversar en vivo.", 15, ui.ink, 11);
        } else {
            LinearLayout answer = ui.panel(content, ui.card, 12);
            ui.text(answer, "TÚ", 11, ui.pine, 0);
            ui.text(answer, history.get(history.size() - 2), 14, ui.muted, 3).setTextIsSelectable(true);
            ui.text(answer, "MILO", 11, ui.pine, 11);
            String last = history.get(history.size() - 1);
            ui.text(answer, last, 15, ui.ink, 4).setTextIsSelectable(true);
            if (!live) listenButton(answer, last);
            if (!lastRefs.isEmpty()) {
                ui.text(answer, ai() ? "Fichas enviadas como contexto" : "Consulta el punto", 13, ui.pine, 12);
                int count = ai() || Course.clean(history.get(history.size()-2)).matches(".*(diferencia|compara).*")
                    ? lastRefs.size() : 1;
                for (int i = 0; i < count; i++) {
                    Lesson ref = lastRefs.get(i);
                    TextView link = ui.text(answer, ref.reference(), 13, ui.pine, 8);
                    ui.surface(link, ui.soft, 10, 0);
                    ui.inset(link, 10, 9);
                    ui.clickable(link, () -> ui.open(ref, HOME));
                }
            }
        }
        if (!live) {
            controls(content, true);
            field = ui.response(content, "Escribe tu pregunta", draft, 1600);
            ui.changed(field, value -> draft = value);
            ui.primary(content, "Preguntar", R.drawable.ic_chat, () -> ask(field.getText().toString()));
            ui.text(content, ai() ? "Usa casos ficticios y verifica la respuesta."
                    : "Modo local · configura tu IA en Ajustes para conversar libremente.", 13, ui.muted, 8);
            if (!ai()) ui.second(content, "Configurar IA", R.drawable.ic_settings, ui::connections);
            boolean boardReview = context != null && origin == BOARD && ui.study.part < 2
                    && ui.progress.status(context, ui.study.part) != 0;
            String[] prompts = context == null && lastRefs.isEmpty()
                    ? new String[]{"¿Qué es un SGSI?", "¿Cuántos controles tiene el Anexo A?", "Compara 6.1.2 y 8.2"}
                    : boardReview
                            ? new String[]{"¿Por qué es correcta la respuesta?", "Dame otro ejemplo", "¿Qué evidencia pediría?"}
                            : new String[]{"Explícame este punto paso a paso", "Dame otro ejemplo", "¿Qué evidencia pediría?"};
            for (String prompt : prompts) ui.second(content, prompt, 0, () -> ask(prompt));
            ui.second(content, "Nuevo tema", 0, () -> { reset(); ui.show(CHAT); });
        }
        if (history.size() > 2) {
            int prior = (history.size() - 2) / 2;
            ui.second(content, showHistory ? "Ocultar conversación anterior"
                    : "Ver conversación anterior (" + prior + ")", 0, () -> {
                showHistory = !showHistory;
                ui.show(CHAT);
            });
            if (showHistory) {
                for (int i = history.size() - 4; i >= 0; i -= 2) {
                    LinearLayout turnCard = ui.panel(content, ui.card, 10);
                    ui.text(turnCard, "TÚ", 11, ui.pine, 0);
                    ui.text(turnCard, history.get(i), 14, ui.muted, 3).setTextIsSelectable(true);
                    ui.text(turnCard, "MILO", 11, ui.pine, 10);
                    String reply = history.get(i + 1);
                    ui.text(turnCard, reply, 15, ui.ink, 4).setTextIsSelectable(true);
                    if (!live) listenButton(turnCard, reply);
                }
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
