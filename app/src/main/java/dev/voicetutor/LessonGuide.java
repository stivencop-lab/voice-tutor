package dev.voicetutor;

import static dev.voicetutor.MainActivity.Page.*;
import static dev.voicetutor.Ui.*;

import android.graphics.Color;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import dev.voicetutor.Course.Lesson;

/** The visible part, the narrated part and the position saved in the course always agree. */
final class LessonGuide {
    private static final String[] NAMES = {"Idea", "Pasos", "Ejemplo", "Reto"};
    private final MainActivity ui;
    int depth;
    boolean expanded;

    LessonGuide(MainActivity activity) { ui = activity; }

    void setDepth(int level) {
        depth = Math.max(0, Math.min(2, level));
        expanded = depth > 0;
    }

    int index() { return ui.progress.section(ui.lesson); }

    String title() {
        if (depth == 2) return "Aún más a fondo";
        if (depth == 1) return "Explicación detallada";
        return NAMES[index()];
    }

    String script() {
        return depth > 0 ? CourseAudio.detail(ui.lesson) : ui.lesson.narration()[index()];
    }

    void show() {
        Lesson l = ui.lesson;
        int n = index();
        LinearLayout meta = ui.add(ui.content, ui.row(), 4);
        ui.flex(meta, ui.label(l.ref(), 13, ui.pine, true), 0);
        Button speed = ui.button(Progress.RATES[ui.progress.rate], 0, ui.soft, ui.pine, () -> {});
        speed.setOnClickListener(v -> {
            ui.progress.rate = (ui.progress.rate + 1) % Progress.RATES.length;
            ui.progress.save();
            speed.setText(Progress.RATES[ui.progress.rate]);
            ui.coach.rateChanged();
        });
        speed.setTextSize(12);
        speed.setMinHeight(ui.dp(34));
        speed.setMinimumHeight(ui.dp(34));
        ui.inset(speed, 10, 4);
        ui.add(meta, speed, 6);

        ui.text(ui.content, l.title(), 24, ui.ink, 4);
        player();

        LinearLayout tabs = ui.add(ui.content, ui.row(), 10);
        for (int i = 0; i < NAMES.length; i++) {
            int part = i;
            boolean active = n == i;
            Button b = ui.button(NAMES[i], 0, active ? ui.pine : ui.card,
                    active ? ui.onAccent : ui.ink, () -> select(part, 0, false));
            ui.inset(b, 1, 6);
            b.setTextSize(13);
            b.setMinHeight(ui.dp(42));
            b.setMinimumHeight(ui.dp(42));
            b.setSelected(active);
            b.setContentDescription(NAMES[i] + ", parte " + (i + 1) + " de 4");
            ui.flex(tabs, b, i == 0 ? 0 : 5);
        }

        LinearLayout card = ui.panel(ui.content, ui.card, 10);
        switch (n) {
            case 0 -> ideaCard(card, l);
            case 1 -> {
                for (int i = 0; i < l.steps().length; i++) {
                    LinearLayout row = ui.add(card, ui.row(), i == 0 ? 0 : 12);
                    TextView num = ui.add(row, ui.label("0" + (i + 1), 13, ui.pine, true), 0);
                    ui.inset(num, 6, 6);
                    ui.surface(num, ui.soft, 9, 0);
                    ui.flex(row, ui.label(l.steps()[i], 15, ui.ink, false), 10);
                }
            }
            case 2 -> ui.text(card, paragraphs(l.example()), 15, ui.ink, 0);
            case 3 -> {
                ui.text(card, l.evidence(), 15, ui.ink, 0);
                ui.text(card, l.question(), 16, ui.pine, 12);
            }
        }
        if (n < 3) {
            ui.primary(ui.content, "Seguir", R.drawable.ic_right, () -> advance(false));
            LinearLayout actions = ui.add(ui.content, ui.row(), 8);
            ui.flex(actions, ui.button("Practicar · " + ui.progress.count(l) + "/3", R.drawable.ic_train,
                    ui.card, ui.pine, ui::board), 0);
            ui.flex(actions, ui.button("Preguntar", R.drawable.ic_chat,
                    ui.soft, ui.pine, () -> ui.coach.discuss(l, LESSON, "")), 8);
        } else {
            ui.primary(ui.content, "Practicar · " + ui.progress.count(l) + "/3", R.drawable.ic_train, ui::board);
            ui.second(ui.content, "Preguntar", R.drawable.ic_chat, () -> ui.coach.discuss(l, LESSON, ""));
        }
        ui.next(ui.content, l);
    }

    private static String paragraphs(String text) {
        String[] parts = text.split("(?<=[.!?])\\s+");
        if (parts.length <= 2) return text;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) out.append(i % 2 == 0 ? "\n\n" : " ");
            out.append(parts[i]);
        }
        return out.toString();
    }

    private void ideaCard(LinearLayout card, Lesson l) {
        LinearLayout levels = ui.add(card, ui.row(), 0);
        String[] labels = {"Resumen", "Detallada", "Más a fondo"};
        for (int i = 0; i < labels.length; i++) {
            int level = i;
            boolean active = depth == i;
            Button pill = ui.button(labels[i], 0, active ? ui.pine : ui.soft,
                    active ? ui.onAccent : ui.pine, () -> select(0, level, false));
            pill.setTextSize(12);
            pill.setMinHeight(ui.dp(38));
            pill.setMinimumHeight(ui.dp(38));
            ui.inset(pill, 4, 4);
            pill.setSelected(active);
            ui.flex(levels, pill, i == 0 ? 0 : 6);
        }
        if (depth == 0) {
            ui.add(card, ui.label(l.keyIdea(), 16, ui.ink, false), 12);
        } else if (depth == 1) {
            ui.text(card, paragraphs(l.explanation()), 15, ui.ink, 12);
        } else {
            ui.text(card, paragraphs(l.insight()), 15, ui.ink, 12);
            ui.text(card, l.pages(), 12, ui.muted, 10);
            Lesson link = ui.course.get(l.related());
            LinearLayout more = ui.add(card, ui.row(), 10);
            ui.flex(more, ui.button("Conversar", R.drawable.ic_mic, ui.pine, ui.onAccent,
                    () -> ui.coach.startLive(l, LESSON,
                            "Explícame aún más a fondo " + l.ref()
                                    + " en lenguaje sencillo, con un ejemplo cotidiano y una pregunta corta.")), 0);
            ui.flex(more, ui.button(link.ref(), R.drawable.ic_right, ui.soft, ui.pine, () -> ui.open(link, MAP)), 8);
        }
    }

    private void player() {
        LinearLayout box = ui.panel(ui.content, FOREST, 10);
        ui.inset(box, 12, 10);
        LinearLayout top = ui.add(box, ui.row(), 0);
        ui.buddy(top, MiloView.Mood.IDLE, 46, false);
        TextView status = ui.flex(top, ui.label("", 13, Color.WHITE, true), 8);
        Button live = ui.button("En vivo", R.drawable.ic_audio, 0xff20585c, Color.WHITE,
                () -> ui.coach.startLive(ui.lesson, LESSON, ""));
        live.setTextSize(13);
        live.setMinHeight(ui.dp(38));
        live.setMinimumHeight(ui.dp(38));
        ui.inset(live, 10, 4);
        ui.add(top, live, 6);
        ui.coach.interactive(box, status, null);
    }

    void help() {
        ui.text(ui.content, "Guía de voz", 26, ui.ink, 7);
        LinearLayout top = ui.panel(ui.content, FOREST, 10);
        LinearLayout row = ui.add(top, ui.row(), 0);
        LinearLayout copy = ui.flex(row, ui.column(), 0);
        ui.text(copy, "Comandos de voz", 20, Color.WHITE, 0);
        ui.text(copy, ui.coach.hasCourseAudio() ? "Gloria · sin conexión" : "Voz de Android", 13, 0xffcbebe2, 4);
        ui.buddy(row, MiloView.Mood.WAVE, 64, false);
        ui.coach.listenButton(top, CourseAudio.HELP, "Escuchar guía");
        sample("Siga", "Siguiente parte");
        sample("Repita", "Oír de nuevo");
        sample("Más despacio", "Bajar velocidad");
        sample("Más rápido", "Subir velocidad");
        sample("Profundiza", "Más detalle");
        sample("Voz en vivo", "Conversar con Milo");
        sample("Practicar", "Abrir práctica");
        LinearLayout sound = ui.panel(ui.content, ui.card, 12);
        ui.text(sound, "Velocidad", 17, ui.ink, 0);
        ui.speedChoices(ui.add(sound, ui.row(), 8));
        continuous(sound);
        ui.primary(ui.content, "Volver", R.drawable.ic_back, ui::back);
    }

    void continuous(LinearLayout box) {
        ui.toggle(box, "Leer las partes seguidas", ui.progress.continuous, value -> {
            ui.progress.continuous = value;
            ui.progress.save();
        });
    }

    private void sample(String phrase, String meaning) {
        LinearLayout row = ui.add(ui.content, ui.row(), 6);
        ui.surface(row, ui.card, 14, ui.line);
        ui.inset(row, 11, 5);
        row.setMinimumHeight(ui.dp(48));
        ui.flex(row, ui.label("«" + phrase + "»", 14, ui.pine, true), 0);
        ui.flex(row, ui.label(meaning, 13, ui.muted, false), 5);
        ui.art(row, R.drawable.ic_right, ui.pine, 18);
        ui.clickable(row, () -> command(VoiceCommands.parse(phrase)));
    }

    private void select(int n, int level, boolean read) {
        setDepth(n == 0 ? level : 0);
        ui.progress.section(ui.lesson, n);
        ui.show(LESSON);
        if (read) ui.coach.readPart(false);
    }

    void advance(boolean read) {
        if (index() < 3) select(index() + 1, 0, read);
        else {
            ui.board();
            if (read) ui.study.read();
        }
    }

    void command(VoiceCommands cmd) {
        switch (cmd) {
            case NEXT -> advance(true);
            case BACK -> select(Math.max(0, index() - 1), 0, true);
            case IDEA -> select(0, 0, true);
            case STEPS -> select(1, 0, true);
            case EXAMPLE -> select(2, 0, true);
            case CHALLENGE -> select(3, 0, true);
            case DETAIL -> select(0, index() == 0 && depth == 1 ? 2 : 1, true);
            case LIVE -> ui.coach.startLive(ui.lesson, LESSON, "");
            case BOARD -> {
                ui.board();
                ui.study.read();
            }
            case NEXT_LESSON -> {
                Lesson next = ui.course.adjacent(ui.lesson, 1);
                if (next == null) {
                    ui.show(STATS);
                    ui.toast("Llegaste al final del curso.");
                } else {
                    ui.progress.section(next, 0);
                    ui.open(next, MAP);
                    ui.coach.readPart(false);
                }
            }
            case HELP -> {
                ui.openVoiceHelp();
                ui.coach.readHelp();
            }
            case RETURN, STOP -> ui.show(LESSON);
            case SLOWER, FASTER, REPEAT -> {
                if (cmd != VoiceCommands.REPEAT) {
                    int delta = cmd == VoiceCommands.SLOWER ? -1 : 1;
                    ui.progress.rate = Math.max(0, Math.min(Progress.RATES.length - 1, ui.progress.rate + delta));
                    ui.progress.save();
                }
                select(index(), depth, true);
            }
            case QUESTION -> throw new IllegalArgumentException("Consulta para el tutor");
        }
    }
}
