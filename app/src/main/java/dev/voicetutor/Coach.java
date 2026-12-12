package dev.voicetutor;

import static dev.voicetutor.MainActivity.Page.*;
import static dev.voicetutor.MiloView.Mood.*;

import android.Manifest;
import android.content.pm.PackageManager;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Conversation and playback belong to the current screen and one cancellable turn. */
final class Coach {
    private final MainActivity ui;
    private final VoiceSession session;
    private final List<String> messages = new ArrayList<>();
    private Study context;
    private MainActivity.Page origin;
    private String draft = "", question = "";
    private int turn;

    private enum State {
        IDLE,
        PERMISSION,
        LISTEN,
        RECORD,
        WAIT,
        PLAY
    }

    private State state = State.IDLE;
    private TextView status;
    private Button control, discard;
    private EditText field;

    Coach(MainActivity activity) {
        ui = activity;
        session = new VoiceSession(activity, this::event);
    }

    boolean busy() {
        return state != State.IDLE;
    }

    private boolean cloud() {
        return ui.progress.cloud && ui.settings != null;
    }

    void stop() {
        turn++;
        session.stop();
        update(State.IDLE, "");
    }

    void detach() {
        stop();
        status = null;
        field = null;
        control = discard = null;
    }

    void close() {
        session.close();
    }

    void keepDraft() {
        if (field != null) draft = field.getText().toString();
    }

    void reset() {
        messages.clear();
        context = null;
        origin = null;
        draft = question = "";
        if (field != null) field.setText("");
    }

    void attach(Study study, MainActivity.Page source) {
        if (context != study) reset();
        context = study;
        origin = source;
    }

    void leaveChat() {
        if (context == null) {
            ui.show(HOME);
            return;
        }
        ui.study = context;
        ui.course = context.course;
        ui.show(origin);
    }

    private Course.Level level() {
        if (ui.page == QUIZ || ui.page == LESSON)
            return ui.study.course.level(ui.study.unitIndex());
        if (ui.page == CHAT && context != null) return context.course.level(context.unitIndex());
        Course c = ui.recent();
        return c.level(ui.progress.next(c));
    }

    private float pace() {
        return ui.progress.rate.forLevel(level());
    }

    void controls(boolean withMic) {
        controls(ui.content, withMic);
    }

    void controls(LinearLayout parent, boolean withMic) {
        LinearLayout box = ui.panel(parent, ui.soft, 11);
        LinearLayout row = ui.add(box, ui.row(), 0);
        ui.buddy(row, IDLE, ui.page == CHAT ? 114 : 77, false);
        LinearLayout side = ui.flex(row, ui.column(), 8);
        status = ui.text(side, "", 13, ui.pine, 0);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        control =
                ui.add(
                        side,
                        ui.button(
                                "",
                                0,
                                ui.pine,
                                ui.onAccent,
                                () -> {
                                    if (state == State.RECORD) session.send();
                                    else if (busy()) stop();
                                    else if (withMic) mic();
                                    else if (ui.page == LESSON) readLesson();
                                    else
                                        speak(
                                                "¡Hola! Soy Milo. Si algo se te enreda, cambiamos"
                                                        + " de ejemplo y lo intentamos juntos.");
                                }),
                        7);
        discard =
                ui.add(box, ui.button("Descartar grabación", 0, ui.warm, ui.terra, this::stop), 5);
        update(State.IDLE, "");
    }

    private void update(State value, String text) {
        state = value;
        if (status == null || ui.milo == null) return;
        boolean microphone = ui.page == QUIZ || ui.page == CHAT;
        String prompt =
                ui.page == QUIZ
                        ? "Dictar"
                        : ui.page == CHAT
                                ? "Hablar"
                                : ui.page == SETTINGS ? "Probar voz" : "Escuchar";
        String caption =
                switch (value) {
                    case IDLE -> prompt;
                    case RECORD -> "Enviar audio";
                    case PLAY -> "Detener";
                    default -> "Cancelar";
                };
        int graphic =
                switch (value) {
                    case IDLE -> microphone ? R.drawable.ic_mic : R.drawable.ic_audio;
                    case RECORD -> R.drawable.ic_ok;
                    default -> R.drawable.ic_stop;
                };
        status.setText(
                text.isEmpty()
                        ? (cloud() ? ui.settings.label() : "Milo  ·  " + level().code())
                        : text);
        control.setText(caption);
        control.setCompoundDrawablesRelative(ui.icon(graphic, ui.onAccent, 18), null, null, null);
        discard.setVisibility(value == State.RECORD ? View.VISIBLE : View.GONE);
        if (ui.milo != null)
            ui.milo.pose(
                    switch (value) {
                        case IDLE -> ui.page == QUIZ && ui.study.correct ? CHEER : IDLE;
                        case WAIT, PERMISSION -> THINK;
                        case LISTEN, RECORD -> LISTEN;
                        case PLAY -> TALK;
                    });
    }

    void mic() {
        stop();
        if (ui.checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            update(State.PERMISSION, "Permiso de micrófono");
            ui.requestMic();
        } else startListening();
    }

    void permission(boolean granted) {
        if (state != State.PERMISSION) return;
        if (granted) startListening();
        else update(State.IDLE, ui.getString(R.string.permission));
    }

    private void startListening() {
        update(State.WAIT, "Preparando micrófono…");
        if (ui.page == CHAT && cloud()) session.record(ui.settings, turn);
        else {
            String language = "es-CO";
            if (ui.page == QUIZ) {
                String prompt = ui.study.task().prompt().toLowerCase(Locale.ROOT);
                if (!prompt.contains("significa") && !prompt.contains("en español"))
                    language = ui.course.lang;
            }
            session.listen(language, turn);
        }
    }

    private void event(int id, String type, String value) {
        if (id != turn) return;
        switch (type) {
            case "recording" -> update(State.RECORD, "Grabando · 0 / 60 s");
            case "listening" -> update(State.LISTEN, "Te escucho…");
            case "waiting" -> update(State.WAIT, "Transcribiendo…");
            case "speaking" -> update(State.PLAY, "Milo está hablando");
            case "end" -> update(State.IDLE, "");
            case "error" -> {
                update(State.IDLE, value);
                ui.toast(value);
            }
            case "meter" -> {
                String[] meter = value.split(",");
                if (ui.milo != null) ui.milo.meter(Integer.parseInt(meter[0]));
                if (state == State.RECORD)
                    status.setText(ui.getString(R.string.recording, meter[1]));
            }
            case "heard" -> {
                if (ui.page == QUIZ) ui.submit(value);
                else ask(value);
            }
            case "reply" -> {
                messages.add(question);
                messages.add(value);
                if (messages.size() > 12) messages.subList(0, 2).clear();
                question = "";
                ui.show(CHAT);
                if (ui.progress.auto) speak(value);
            }
        }
    }

    void slower() {
        local(ui.study.unit().example(), ui.course.lang, pace() * .8f);
    }

    void local(String text, String lang) {
        local(text, lang, pace());
    }

    private void local(String text, String lang, float speed) {
        stop();
        update(State.PLAY, "Milo está hablando");
        JSONArray data = new JSONArray().put(new JSONArray().put(text).put(lang));
        session.read(data.toString(), speed, turn);
    }

    void speak(String text) {
        if (!cloud()) {
            local(text, "es-CO");
            return;
        }
        stop();
        update(State.WAIT, "Preparando voz…");
        session.speak(ui.settings, text, pace(), turn);
    }

    void readLesson() {
        Course.Unit unit = ui.study.unit();
        if (cloud()) {
            speak(unit.info() + " Vamos a ponerlo a prueba. ¿Te animas?");
            return;
        }
        stop();
        update(State.PLAY, "Milo te explica");
        JSONArray parts = new JSONArray();
        for (String segment : unit.info().split("(?=“)|(?<=”)")) {
            if (segment.codePoints().anyMatch(Character::isLetterOrDigit))
                parts.put(
                        new JSONArray()
                                .put(segment)
                                .put(segment.startsWith("“") ? ui.course.lang : "es-CO"));
        }
        parts.put(new JSONArray().put(unit.example()).put(ui.course.lang));
        session.read(parts.toString(), pace(), turn);
    }

    void readQuestion() {
        if (ui.study.dictation) {
            local(ui.study.unit().example(), ui.course.lang);
            return;
        }
        String prompt = ui.study.task().prompt().replace("___", " espacio en blanco ");
        speak(prompt);
    }

    void chat() {
        ui.text(ui.content, "Habla con Milo", 27, ui.ink, 7);
        ui.text(
                ui.content,
                cloud() && ui.settings.hasChat()
                        ? "Conversación con IA"
                        : "Tutor local · Ejemplos del catálogo",
                13,
                ui.muted,
                5);
        if (messages.isEmpty()) {
            ui.text(
                    ui.content,
                    context == null
                            ? "Soy Milo. Cuéntame qué se te enreda y buscamos un ejemplo juntos."
                            : "Estamos en "
                                    + context.unit().title()
                                    + ". ¿Qué parte te gustaría practicar?",
                    15,
                    ui.ink,
                    10);
        }
        if (context != null)
            ui.second(
                    ui.content,
                    "Volver a " + context.unit().title(),
                    R.drawable.ic_back,
                    this::leaveChat);
        if (!messages.isEmpty()) {
            LinearLayout last = ui.panel(ui.content, ui.card, 10);
            ui.text(last, messages.get(messages.size() - 2), 14, ui.muted, 0);
            String reply = messages.get(messages.size() - 1);
            ui.text(last, reply, 16, ui.ink, 9);
            ui.second(last, "Oír de nuevo", R.drawable.ic_audio, () -> speak(reply));
        }
        controls(true);
        field = ui.add(ui.content, ui.input("Escribe tu pregunta", draft), 12);
        ui.primary(
                ui.content, "Preguntar", R.drawable.ic_chat, () -> ask(field.getText().toString()));
        field.setOnEditorActionListener(
                (v, action, event) -> {
                    ask(field.getText().toString());
                    return true;
                });
        for (String q :
                context == null
                        ? new String[] {"¿Cómo me presento en inglés?", "¿Para qué sirve SQL?"}
                        : new String[] {
                            "Explícame la lección", "Dame una pista", "Dame otro ejemplo"
                        }) {
            ui.second(ui.content, q, 0, () -> ask(q));
        }
        ui.second(
                ui.content,
                "Nuevo tema",
                0,
                () -> {
                    reset();
                    ui.show(CHAT);
                });
        if (messages.size() > 2) {
            ui.text(ui.content, "Antes en este tema", 18, ui.ink, 20);
            for (int i = messages.size() - 4; i >= 0; i -= 2) {
                ui.text(ui.content, messages.get(i), 14, ui.muted, 16);
                ui.text(ui.content, messages.get(i + 1), 15, ui.ink, 6);
            }
        }
    }

    void ask(String text) {
        if (text.trim().isEmpty()) return;
        stop();
        question = text.trim();
        if (question.length() > 1600) question = question.substring(0, 1600);
        field.setText("");
        draft = "";
        update(State.WAIT, "Estoy pensando…");
        if (cloud() && ui.settings.hasChat()) {
            String lesson =
                    context == null
                            ? ""
                            : "\n"
                                    + context.course.name
                                    + " · "
                                    + context.unit().title()
                                    + ". "
                                    + context.unit().info()
                                    + " Reto: "
                                    + context.task().prompt();
            String prompt =
                    "Nivel "
                            + level().code()
                            + ". "
                            + level().guidance()
                            + lesson
                            + "\nPregunta: "
                            + question;
            session.ask(ui.settings, messages, prompt, turn);
        } else event(turn, "reply", localReply(question.toLowerCase(Locale.ROOT)));
    }

    private String localReply(String input) {
        if (context != null) {
            if (input.contains("pista") || input.contains("ayuda")) {
                context.help(ui.progress);
                return context.clue();
            }
            if (input.contains("ejemplo"))
                return "Fíjate en este caso. " + context.unit().example();
            return context.unit().info() + " Ahora intenta explicarlo con tus palabras.";
        }
        if (input.contains("sql"))
            return "SQL te permite consultar datos de tablas. Para ver nombres escribe SELECT"
                    + " nombre FROM alumnos. ¿Qué columna usarías para ver los correos?";
        if (input.contains("present"))
            return "Di “Hi, my name is…” y añade tu nombre. ¿Cómo te presentarías en una reunión?";
        Course chosen = ui.recent();
        for (Course c : ui.courses)
            if (input.contains(c.name.split(" ")[0].toLowerCase(Locale.ROOT))) chosen = c;
        Course.Unit unit = chosen.units.get(ui.progress.next(chosen));
        return "Practiquemos "
                + unit.title()
                + ". "
                + unit.info()
                + " "
                + unit.tasks().get(0).prompt();
    }
}
