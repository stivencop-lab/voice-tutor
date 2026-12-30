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
        ui.text(ui.content, l.ref() + "    /    " + l.module().title(), 13, ui.pine, 7);
        ui.text(ui.content, l.title(), 26, ui.ink, 4);
        player(n);
        LinearLayout tabs = ui.add(ui.content, ui.row(), 12);
        for (int i = 0; i < NAMES.length; i++) {
            int part = i;
            boolean active = n == i;
            Button b = ui.button(NAMES[i], 0, active ? ui.pine : ui.card,
                    active ? ui.onAccent : ui.ink, () -> select(part, 0, false));
            ui.inset(b, 1, 7);
            b.setTextSize(13);
            b.setSelected(active);
            b.setContentDescription(NAMES[i] + ", parte " + (i + 1) + " de 4");
            ui.flex(tabs, b, i == 0 ? 0 : 5);
        }

        LinearLayout card = ui.panel(ui.content, ui.card, 10);
        switch (n) {
            case 0 -> ideaCard(card, l);
            case 1 -> {
                ui.text(card, "Paso a paso", 20, ui.ink, 0);
                for (int i = 0; i < l.steps().length; i++) {
                    LinearLayout row = ui.add(card, ui.row(), 12);
                    TextView num = ui.add(row, ui.label("0" + (i + 1), 13, ui.pine, true), 0);
                    ui.inset(num, 6, 6);
                    ui.surface(num, ui.soft, 9, 0);
                    ui.flex(row, ui.label(l.steps()[i], 15, ui.ink, false), 10);
                }
            }
            case 2 -> {
                ui.text(card, "Ejemplo práctico", 20, ui.ink, 0);
                ui.text(card, l.example(), 15, ui.ink, 8);
                ui.text(card, "Para pensar", 14, ui.pine, 14);
                ui.text(card, l.task(), 15, ui.ink, 4);
            }
            case 3 -> {
                ui.text(card, "Evidencia posible", 20, ui.ink, 0);
                ui.text(card, l.evidence(), 15, ui.ink, 7);
                ui.text(card, "Antes de responder", 14, ui.pine, 14);
                ui.text(card, l.question(), 16, ui.ink, 4);
            }
        }
        if (n < 3)
            ui.primary(ui.content, "Seguir con " + NAMES[n + 1].toLowerCase(java.util.Locale.ROOT),
                    R.drawable.ic_right, () -> advance(false));
        ui.add(ui.content, ui.button("Tablero de respuestas  ·  " + ui.progress.count(l) + "/3", R.drawable.ic_train,
                n == 3 ? ui.pine : ui.card, n == 3 ? ui.onAccent : ui.pine, ui::board), 10);
        ui.second(ui.content, "Preguntar sobre este punto", R.drawable.ic_chat, () -> ui.coach.discuss(l, LESSON, ""));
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
            pill.setMinHeight(ui.dp(40));
            pill.setMinimumHeight(ui.dp(40));
            ui.inset(pill, 4, 4);
            pill.setSelected(active);
            ui.flex(levels, pill, i == 0 ? 0 : 6);
        }
        if (depth == 0) {
            ui.text(card, "Idea central", 20, ui.ink, 12);
            ui.add(card, ui.label(l.keyIdea(), 16, ui.ink, false), 7);
            ui.second(card, "Explicación detallada", R.drawable.ic_hint, () -> select(0, 1, false));
        } else if (depth == 1) {
            ui.text(card, "Explicación detallada", 20, ui.ink, 12);
            ui.text(card, paragraphs(l.explanation()), 15, ui.ink, 8);
            ui.second(card, "Explicación aún más detallada", R.drawable.ic_hint, () -> select(0, 2, false));
        } else {
            ui.text(card, "Matices y claves", 20, ui.ink, 12);
            ui.text(card, paragraphs(l.insight()), 15, ui.ink, 8);
            if (l.control()) ui.text(card, "Justifica su aplicabilidad según el numeral 6.1.3.", 13, ui.pine, 10);
            ui.text(card, l.pages(), 12, ui.muted, 12);
            Lesson link = ui.course.get(l.related());
            ui.second(card, "Relacionado · " + link.ref(), R.drawable.ic_right, () -> ui.open(link, MAP));
            ui.primary(card, "Que Milo lo explique en vivo", R.drawable.ic_mic,
                    () -> ui.coach.startLive(l, LESSON,
                            "Explícame aún más a fondo " + l.ref()
                                    + " en lenguaje sencillo, con un ejemplo cotidiano y una pregunta corta para comprobar si lo entendí."));
        }
    }

    private void player(int n) {
        LinearLayout box = ui.panel(ui.content, FOREST, 12);
        ui.inset(box, 14, 12);
        LinearLayout top = ui.add(box, ui.row(), 0);
        ui.buddy(top, MiloView.Mood.IDLE, 54, false);
        LinearLayout lines = ui.flex(top, ui.column(), 7);
        ui.text(lines, (ui.coach.hasCourseAudio() ? "GLORIA" : "MILO") + "   /   " + (n + 1) + " DE 4", 12, GOLD, 0);
        TextView status = ui.text(lines, "", 13, Color.WHITE, 3);
        Button help = ui.button("Guía de voz", 0, 0xff20585c, Color.WHITE, () -> ui.show(VOICE));
        help.setTextSize(13);
        ui.inset(help, 10, 8);
        ui.add(top, help, 4);
        ui.coach.interactive(box, status, null);
        Button live = ui.add(box, ui.button("Voz en vivo", R.drawable.ic_audio,
                0xff20585c, Color.WHITE, () -> ui.coach.startLive(ui.lesson, LESSON, "")), 8);
        ui.inset(live, 10, 7);
    }

    void help() {
        ui.text(ui.content, "Guía de voz", 27, ui.ink, 7);
        LinearLayout top = ui.panel(ui.content, FOREST, 12);
        LinearLayout row = ui.add(top, ui.row(), 0);
        LinearLayout copy = ui.flex(row, ui.column(), 0);
        ui.text(copy, "Habla con Milo", 21, Color.WHITE, 0);
        ui.text(copy, "Toca Hablar para comandos rápidos o inicia Voz en vivo para conversar turno a turno sin tocar nada.", 14, Color.WHITE, 7);
        ui.buddy(row, MiloView.Mood.WAVE, 76, false);
        ui.coach.listenButton(top, CourseAudio.HELP, "Escuchar guía");
        ui.text(top, "En lecciones el micrófono escucha al tocarlo. En Voz en vivo Milo te vuelve a escuchar al terminar de responder hasta que digas «salir» o pulses Detener.", 13, 0xffdef6ee, 10);
        ui.text(ui.content, ui.coach.hasCourseAudio()
                ? "Narración incluida · Gloria · Deepgram · Colombia"
                : "Lectura disponible · voz de Android", 13, ui.pine, 10);
        ui.text(ui.content, "Prueba en tu lección", 21, ui.ink, 18);
        ui.text(ui.content, "Di una frase desde Hablar o tócala aquí.", 14, ui.muted, 5);
        sample("Siga", "Avanzar una parte");
        sample("Repita", "Oír de nuevo");
        sample("Más despacio", "Bajar la velocidad");
        sample("Dame un ejemplo", "Ver un caso");
        sample("Profundiza", "Subir nivel de explicación");
        sample("Voz en vivo", "Conversar por voz con Milo");
        sample("Practicar", "Ir al tablero");
        LinearLayout sound = ui.panel(ui.content, ui.card, 14);
        ui.text(sound, "Ritmo de lectura", 19, ui.ink, 0);
        ui.speedChoices(ui.add(sound, ui.row(), 8));
        continuous(sound);
        ui.text(ui.content, "Para preguntar", 20, ui.ink, 17);
        ui.text(ui.content, "Prueba con «¿Cómo lo aplico?» o «¿Qué evidencia pediría?». En Voz en vivo puedes hablar de corrido y decir «salir» o «volver a la lección» cuando quieras.", 15, ui.ink, 6);
        ui.text(ui.content, ui.coach.ai() ? "Tu IA recibe las preguntas al terminar de hablar. Usa ejemplos ficticios."
                : "La guía local consulta las fichas. Para conversar con IA, ve a Ajustes y abre Conexiones y claves.", 14, ui.muted, 6);
        ui.text(ui.content, "Para responder", 20, ui.ink, 17);
        ui.text(ui.content, "En el tablero toca Responder y di «opción uno» u «opción dos». En Caso, toca Dictar respuesta. Puedes editar lo que dijiste antes de comparar.", 15, ui.ink, 6);
        ui.text(ui.content, "También puedes usar los botones y escribir. El dictado de Android puede requerir conexión.", 14, ui.muted, 6);
        ui.primary(ui.content, "Volver a la lección", R.drawable.ic_back, () -> ui.show(LESSON));
    }

    void continuous(LinearLayout box) {
        ui.toggle(box, "Leer las partes seguidas", ui.progress.continuous, value -> {
            ui.progress.continuous = value;
            ui.progress.save();
        });
        ui.text(box, "Al desactivarlo, Milo espera al final de cada parte.", 13, ui.muted, 0);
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
                ui.show(VOICE);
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
