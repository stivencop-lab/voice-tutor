package dev.voicetutor;

import static dev.voicetutor.MainActivity.Page.*;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import dev.voicetutor.Course.Lesson;
import java.util.Random;

/** A 3-part board per lesson. Self-assessments never increase the graded score. */
final class Study {
    private static final String[] NAMES = {"Concepto", "Evidencia", "Caso"};
    private final MainActivity ui;
    private final Random random = new Random();
    private boolean comparing, retry, firstRight;
    int part;
    private EditText answer;
    private String audio = "";
    private TextView header, caseState;
    private LinearLayout outcome;

    Study(MainActivity ui) { this.ui = ui; }

    void begin() {
        int start = 0;
        while (start < 3 && ui.progress.status(ui.lesson, start) > 0) start++;
        select(start == 3 ? 0 : start);
    }

    void restore(int number) { select(number); }

    private void select(int number) {
        part = number;
        firstRight = random.nextBoolean();
        retry = false;
        comparing = ui.progress.status(ui.lesson, 2) != 0;
        answer = null;
    }

    private void switchTo(int number) {
        select(number);
        ui.show(BOARD);
    }

    void show() {
        Lesson l = ui.lesson;
        Progress p = ui.progress;
        LinearLayout content = ui.content;
        int n = p.count(l);
        header = ui.text(content, l.ref() + "    /    " + n + " de 3", 13, ui.pine, 7);
        ui.text(content, "Tablero de respuestas", 25, ui.ink, 4);
        ui.text(content, l.title(), 15, ui.muted, 5);
        LinearLayout buttons = ui.add(content, ui.row(), 13);
        for (int i = 0; i < 3; i++) {
            int target = i, status = p.status(l, i);
            boolean active = part == i;
            LinearLayout cell = ui.flex(buttons, ui.column(), i == 0 ? 0 : 6);
            ui.surface(cell, active ? ui.pine : ui.card, 13, active ? 0 : ui.line);
            ui.inset(cell, 2, 11);
            ui.center(cell, NAMES[i], 13, active ? ui.onAccent : ui.ink, 0);
            TextView mark = ui.center(cell, status == 1 ? "Listo" : status == -1 ? "Revisar" : "Pendiente",
                    11, active ? ui.onAccent : status == -1 ? ui.terra : ui.muted, 3);
            if (i == 2) caseState = mark;
            cell.setSelected(active);
            ui.clickable(cell, () -> switchTo(target));
        }
        if (part == 2) written(l);
        else choice(l);
        outcome = ui.add(content, ui.column(), 0);
        if (p.count(l) == 3) {
            LinearLayout end = ui.panel(outcome, ui.soft, 14);
            ui.text(end, "Ficha completada", 18, ui.pine, 0);
            int correct = (p.first(l, 0) == 1 ? 1 : 0) + (p.first(l, 1) == 1 ? 1 : 0);
            ui.text(end, correct + " de 2 aciertos al primer intento y un caso autoevaluado.", 14, ui.ink, 4);
            ui.next(outcome, l);
        } else if (p.status(l, part) == 1) {
            ui.primary(outcome, "Siguiente actividad", R.drawable.ic_right, () -> {
                begin();
                ui.show(BOARD);
            });
        }
        ui.second(content, "Volver a la explicación", R.drawable.ic_back, () -> ui.show(LESSON));
        ui.second(content, "Preguntar al tutor", R.drawable.ic_chat, () -> ui.coach.discuss(l, BOARD, ""));
    }

    private void choice(Lesson l) {
        Progress p = ui.progress;
        boolean concept = part == 0;
        String prompt = concept ? l.question() : "¿Cuál de estas evidencias se relaciona más directamente con este punto?";
        Lesson other = ui.course.alternative(l);
        String right = concept ? l.right() : l.evidence();
        String wrong = concept ? l.wrong() : other.evidence();
        int status = retry ? 0 : p.status(l, part);
        LinearLayout panel = ui.panel(ui.content, ui.card, 13);
        ui.text(panel, prompt, 18, ui.ink, 0);
        String a = firstRight ? right : wrong;
        String b = firstRight ? wrong : right;
        TextView hint = ui.text(panel, "", 14, ui.pine, 10);
        if (status == 0) {
            audio = prompt + " Opción uno. " + a + ". Opción dos. " + b + ". " + voiceHint();
            ui.coach.interactive(panel, hint, audio);
            option(panel, 1, a, firstRight);
            option(panel, 2, b, !firstRight);
            return;
        }
        boolean ok = status > 0;
        ui.text(panel, ok ? "Correcto" : "Revisa la respuesta", 17, ok ? ui.pine : ui.terra, 12);
        ui.text(panel, "Tu elección", 13, ui.muted, 9);
        ui.text(panel, ok ? right : wrong, 15, ui.ink, 3);
        if (!ok) {
            ui.text(panel, "Respuesta esperada", 13, ui.pine, 11);
            ui.text(panel, right, 15, ui.ink, 4);
        }
        String why = concept ? l.explanation() : "Buscamos evidencia de cómo se aplica este punto. "
            + l.example() + " La otra opción corresponde a " + other.ref() + ", " + other.title() + ".";
        ui.text(panel, "Por qué", 13, ui.pine, 11);
        ui.text(panel, why, 15, ui.ink, 4);
        ui.text(panel, "Intentos: " + p.attempts(l, part) + "   ·   Primer intento "
                + (p.first(l, part) == 1 ? "correcto" : "incorrecto"), 13, ui.muted, 10);
        audio = (ok ? "Correcto. " : "Revisa tu respuesta. Se esperaba lo siguiente. ")
                + right + ". " + why + " " + voiceHint();
        ui.coach.interactive(panel, hint, audio);
        ui.second(panel, "Volver a intentar", R.drawable.ic_train, this::retry);
        ui.second(panel, "Hablar sobre esta respuesta", R.drawable.ic_chat,
                () -> ui.coach.discuss(l, BOARD,
                        ok ? "Dame otro ejemplo práctico de " + l.ref()
                                : "¿Por qué es correcta la respuesta esperada en " + l.ref() + "?"));
    }

    private void option(LinearLayout panel, int number, String text, boolean right) {
        LinearLayout row = ui.add(panel, ui.row(), 9);
        ui.surface(row, ui.soft, 15, 0);
        ui.inset(row, 8, 1);
        TextView badge = ui.add(row, ui.label(String.valueOf(number), 15, ui.onAccent, true), 0);
        ui.surface(badge, ui.pine, 11, 0);
        badge.setGravity(Gravity.CENTER);
        badge.setMinWidth(ui.dp(32));
        badge.setMinHeight(ui.dp(32));
        ui.flex(row, ui.label(text, 15, ui.ink, true), 10);
        row.setMinimumHeight(ui.dp(56));
        row.setContentDescription("Opción " + number + ". " + text);
        ui.clickable(row, () -> grade(right, false));
    }

    private void grade(boolean right, boolean spoken) {
        if (!acceptsAnswer()) return;
        ui.progress.grade(ui.lesson, part, right);
        retry = false;
        ui.show(BOARD);
        if (spoken && ui.progress.auto) read();
        else if (ui.progress.sounds) {
            if (right) ui.chimes.play(523, 659, 784);
            else ui.chimes.play(392, 330);
        }
    }

    boolean acceptsAnswer() {
        return part < 2 && (retry || ui.progress.status(ui.lesson, part) == 0);
    }

    String voiceHint() {
        if (acceptsAnswer()) return "Toca Responder y di «opción uno» u «opción dos».";
        return ui.progress.status(ui.lesson, part) > 0
            ? "Toca Hablar y di «siga» para continuar."
            : "Toca Hablar y di «reintentar» para probar otra vez.";
    }

    void read() { ui.coach.speak(part == 2 ? ui.lesson.task() + " Toca Dictar respuesta para proponer una solución." : audio); }

    void heard(String value) {
        if (part == 2) { dictate(value); return; }
        VoiceCommands cmd = VoiceCommands.parse(value);
        if (cmd == VoiceCommands.REPEAT) { read(); return; }
        if (cmd == VoiceCommands.RETURN) { ui.show(LESSON); return; }
        if (!acceptsAnswer()) {
            if (cmd == VoiceCommands.NEXT && ui.progress.status(ui.lesson, part) > 0) {
                if (ui.progress.count(ui.lesson) == 3) ui.guide.command(VoiceCommands.NEXT_LESSON);
                else { ui.board(); read(); }
            } else if (Course.clean(value).matches("reintentar|reintenta|volver a intentar")) {
                retry();
                read();
            } else ui.toast(voiceHint());
            return;
        }
        int n = VoiceCommands.choice(value);
        if (n == 0) {
            ui.toast("No registré respuesta. Di solo «opción uno» u «opción dos».");
            return;
        }
        grade(n == 1 ? firstRight : !firstRight, true);
    }

    private void retry() {
        retry = true;
        firstRight = random.nextBoolean();
        ui.show(BOARD);
    }

    private void written(Lesson l) {
        LinearLayout box = ui.panel(ui.content, ui.card, 12);
        ui.text(box, l.task(), 18, ui.ink, 0);
        ui.coach.listenButton(box, l.task());
        ui.text(box, "Usa datos ficticios.", 13, ui.muted, 6);
        answer = ui.response(box, "Escribe o dicta tu respuesta", ui.progress.note(l), 1200);
        ui.coach.controls(box, true);
        Button compare = ui.primary(box, "Comparar con la guía", R.drawable.ic_ok, () -> {
            if (answer.getText().toString().trim().isEmpty()) {
                answer.setError("Primero escribe o dicta tu respuesta.");
                return;
            }
            comparing = true;
            ui.show(BOARD);
            android.widget.ScrollView scroller = ui.scroll;
            scroller.post(() -> scroller.smoothScrollTo(0, Math.max(0, scroller.getChildAt(0).getHeight() - scroller.getHeight())));
        });
        LinearLayout guide = ui.panel(ui.content, ui.soft, 12);
        ui.text(guide, "Una posible respuesta", 18, ui.pine, 0);
        ui.text(guide, l.solution(), 15, ui.ink, 7);
        ui.coach.listenButton(guide, l.solution());
        ui.text(guide, "Autoevaluación", 16, ui.pine, 12);
        ui.text(guide, "¿Tu propuesta resuelve el caso y cómo verificarlo?", 14, ui.ink, 5);
        ui.primary(guide, "Lo pude resolver", R.drawable.ic_ok, () -> assess(l, true));
        ui.add(guide, ui.button("Necesito reforzar", R.drawable.ic_hint, ui.card, ui.terra, () -> assess(l, false)), 8);
        if (ui.coach.ai()) ui.second(guide, "Pedir revisión con IA", R.drawable.ic_chat,
                () -> ui.coach.discuss(l, BOARD, "Evalúa mi respuesta al caso de " + l.ref()
                        + ". Mi propuesta es la siguiente. " + ui.progress.note(l)));
        else ui.text(guide, "Puedes activar la revisión con IA en Ajustes → Conexiones y claves.", 14, ui.muted, 10);
        guide.setVisibility(comparing ? View.VISIBLE : View.GONE);
        compare.setVisibility(comparing ? View.GONE : View.VISIBLE);
        ui.changed(answer, value -> {
            if (ui.page != BOARD || ui.lesson != l) return;
            boolean assessed = ui.progress.status(l, 2) != 0;
            ui.progress.write(l, value);
            if (assessed && ui.progress.status(l, 2) == 0) {
                header.setText(ui.getString(R.string.board_count, l.ref(), ui.progress.count(l)));
                caseState.setText(R.string.pending);
                outcome.setVisibility(View.GONE);
                ui.refreshProgress();
            }
            comparing = false;
            guide.setVisibility(View.GONE);
            compare.setVisibility(View.VISIBLE);
        });
    }

    void dictate(String value) {
        if (part != 2 || answer == null) return;
        String previous = answer.getText().toString().trim();
        answer.setText(previous.isEmpty() ? value : previous + " " + value);
        answer.setSelection(answer.length());
    }

    private void assess(Lesson l, boolean done) {
        if (ui.progress.note(l).trim().isEmpty()) return;
        ui.progress.grade(l, 2, done);
        if (done && ui.progress.count(l) == 3) {
            comparing = false;
            switchTo(0);
            android.widget.ScrollView scroller = ui.scroll;
            scroller.post(() -> scroller.fullScroll(View.FOCUS_DOWN));
        } else {
            ui.show(BOARD);
            ui.toast(done ? "Caso autoevaluado" : "Caso guardado para repasar");
        }
    }
}
