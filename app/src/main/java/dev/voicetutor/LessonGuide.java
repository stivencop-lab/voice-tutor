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
    boolean expanded;

    LessonGuide(MainActivity activity) { ui = activity; }

    int index() { return ui.progress.section(ui.lesson); }

    String title() { return expanded ? "En detalle" : NAMES[index()]; }

    String script() {
        return expanded ? CourseAudio.detail(ui.lesson) : ui.lesson.narration()[index()];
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
                    active ? ui.onAccent : ui.ink, () -> select(part, false, false));
            ui.inset(b, 1, 7);
            b.setTextSize(13);
            b.setSelected(active);
            b.setContentDescription(NAMES[i] + ", parte " + (i + 1) + " de 4");
            ui.flex(tabs, b, i == 0 ? 0 : 5);
        }

        LinearLayout card = ui.panel(ui.content, ui.card, 10);
        switch (n) {
            case 0 -> {
                ui.text(card, "Idea central", 20, ui.ink, 0);
                ui.add(card, ui.label(l.keyIdea(), 16, ui.ink, false), 7);
                ui.second(card, expanded ? "Ver resumen" : "Profundizar", R.drawable.ic_hint,
                        () -> select(0, !expanded, false));
                if (expanded) detail(card, l);
            }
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

    private void detail(LinearLayout card, Lesson l) {
        ui.text(card, "En detalle", 18, ui.pine, 15);
        ui.text(card, l.explanation(), 15, ui.ink, 6);
        ui.text(card, "Fíjate en esto", 16, ui.pine, 15);
        ui.text(card, l.insight(), 15, ui.ink, 5);
        if (l.control()) ui.text(card, "Justifica su aplicabilidad según el numeral 6.1.3.", 14, ui.muted, 10);
        ui.text(card, l.pages(), 13, ui.pine, 15);
        ui.text(card, "Páginas del visor de los PDF de 2022. Ejemplos y evidencias ilustrativos.", 13, ui.muted, 4);
        Lesson link = ui.course.get(l.related());
        ui.second(card, link.ref() + " · " + link.title(), R.drawable.ic_right, () -> ui.open(link, MAP));
    }

    private void player(int n) {
        LinearLayout box = ui.panel(ui.content, FOREST, 12);
        ui.inset(box, 14, 12);
        LinearLayout top = ui.add(box, ui.row(), 0);
        ui.buddy(top, MiloView.Mood.IDLE, 56, false);
        LinearLayout lines = ui.flex(top, ui.column(), 7);
        ui.text(lines, (ui.coach.hasCourseAudio() ? "GLORIA" : "MILO") + "   /   " + (n + 1) + " DE 4", 12, GOLD, 0);
        TextView status = ui.text(lines, "", 13, Color.WHITE, 3);
        Button help = ui.button("Guía de voz", 0, 0xff20585c, Color.WHITE, () -> ui.show(VOICE));
        help.setTextSize(13);
        ui.inset(help, 10, 8);
        ui.add(top, help, 4);
        ui.coach.interactive(box, status, null);
        ui.text(box, "Toca Hablar y di «siga», «repita» o haz una pregunta.", 14, 0xffdef6ee, 9);
        if (ui.coach.ai()) ui.text(box, "Las preguntas se envían a tu IA al terminar de hablar.", 12, GOLD, 5);
    }

    void help() {
        ui.text(ui.content, "Guía de voz", 27, ui.ink, 7);
        LinearLayout top = ui.panel(ui.content, FOREST, 12);
        LinearLayout row = ui.add(top, ui.row(), 0);
        LinearLayout copy = ui.flex(row, ui.column(), 0);
        ui.text(copy, "Habla con Milo", 21, Color.WHITE, 0);
        ui.text(copy, "Toca Hablar en la lección. Cuando veas «Te escucho», di una frase o haz una pregunta.", 14, Color.WHITE, 7);
        ui.buddy(row, MiloView.Mood.WAVE, 76, false);
        ui.coach.listenButton(top, CourseAudio.HELP, "Escuchar guía");
        ui.text(top, "El micrófono se activa solo al tocarlo. Vuelve a pulsarlo para cada intervención.", 13, 0xffdef6ee, 10);
        ui.text(ui.content, ui.coach.hasCourseAudio()
                ? "Narración incluida · Gloria · Deepgram · Colombia"
                : "Lectura disponible · voz de Android", 13, ui.pine, 10);
        ui.text(ui.content, "Prueba en tu lección", 21, ui.ink, 18);
        ui.text(ui.content, "Di una frase desde Hablar o tócala aquí.", 14, ui.muted, 5);
        sample("Siga", "Avanzar una parte");
        sample("Repita", "Oír de nuevo");
        sample("Más despacio", "Bajar la velocidad");
        sample("Dame un ejemplo", "Ver un caso");
        sample("Profundiza", "Ampliar la idea");
        sample("Practicar", "Ir al tablero");
        LinearLayout sound = ui.panel(ui.content, ui.card, 14);
        ui.text(sound, "Ritmo de lectura", 19, ui.ink, 0);
        ui.speedChoices(ui.add(sound, ui.row(), 8));
        continuous(sound);
        ui.text(ui.content, "Para preguntar", 20, ui.ink, 17);
        ui.text(ui.content, "Prueba con «¿Cómo lo aplico?» o «¿Qué evidencia pediría?». Desde el tutor di «volver a la lección» o «siga» para continuar.", 15, ui.ink, 6);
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

    private void select(int n, boolean detail, boolean read) {
        expanded = detail;
        ui.progress.section(ui.lesson, n);
        ui.show(LESSON);
        if (read) ui.coach.readPart(false);
    }

    void advance(boolean read) {
        if (index() < 3) select(index() + 1, false, read);
        else {
            ui.board();
            if (read) ui.study.read();
        }
    }

    void command(VoiceCommands cmd) {
        switch (cmd) {
            case NEXT -> advance(true);
            case BACK -> select(Math.max(0, index() - 1), false, true);
            case IDEA -> select(0, false, true);
            case STEPS -> select(1, false, true);
            case EXAMPLE -> select(2, false, true);
            case CHALLENGE -> select(3, false, true);
            case DETAIL -> select(0, true, true);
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
                select(index(), expanded, true);
            }
            case QUESTION -> throw new IllegalArgumentException("Consulta para el tutor");
        }
    }
}
