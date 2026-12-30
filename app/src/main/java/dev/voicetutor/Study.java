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
        header = ui.text(content, l.ref() + "   ·   " + n + " de 3", 13, ui.pine, 5);
        ui.text(content, l.title(), 22, ui.ink, 4);
        LinearLayout buttons = ui.add(content, ui.row(), 10);
        for (int i = 0; i < 3; i++) {
            int target = i, status = p.status(l, i);
            boolean active = part == i;
            LinearLayout cell = ui.flex(buttons, ui.column(), i == 0 ? 0 : 6);
            ui.surface(cell, active ? ui.pine : ui.card, 13, active ? 0 : ui.line);
            ui.inset(cell, 2, 9);
            ui.center(cell, NAMES[i], 13, active ? ui.onAccent : ui.ink, 0);
            TextView mark = ui.center(cell, status == 1 ? "Listo" : status == -1 ? "Revisar" : "Pendiente",
                    11, active ? ui.onAccent : status == -1 ? ui.terra : ui.muted, 2);
            if (i == 2) caseState = mark;
            cell.setSelected(active);
            ui.clickable(cell, () -> switchTo(target));
        }
        if (part == 2) written(l);
        else choice(l);
        outcome = ui.add(content, ui.column(), 0);
        if (p.count(l) == 3) {
            LinearLayout end = ui.panel(outcome, ui.soft, 12);
            ui.text(end, "Ficha completada", 17, ui.pine, 0);
            int correct = (p.first(l, 0) == 1 ? 1 : 0) + (p.first(l, 1) == 1 ? 1 : 0);
            ui.text(end, correct + " de 2 aciertos al primer intento.", 14, ui.ink, 4);
            ui.next(outcome, l);
        } else if (p.status(l, part) == 1) {
            ui.primary(outcome, "Siguiente actividad", R.drawable.ic_right, () -> {
                begin();
                ui.show(BOARD);
            });
        }
        if (part == 2 || p.status(l, part) == 0)
            ui.second(content, "Preguntar", R.drawable.ic_chat, () -> ui.coach.discuss(l, BOARD, ""));
    }

    private void choice(Lesson l) {
        Progress p = ui.progress;
        boolean concept = part == 0;
        String prompt = concept ? l.question() : "¿Cuál evidencia corresponde a este punto?";
        Lesson other = ui.course.alternative(l);
        String right = concept ? l.right() : l.evidence();
        String wrong = concept ? l.wrong() : other.evidence();
        int status = retry ? 0 : p.status(l, part);
        LinearLayout panel = ui.panel(ui.content, ui.card, 11);
        ui.text(panel, prompt, 17, ui.ink, 0);
        String a = firstRight ? right : wrong;
        String b = firstRight ? wrong : right;
        TextView hint = ui.text(panel, "", 13, ui.pine, 6);
        if (status == 0) {
            audio = prompt + " Opción uno. " + a + ". Opción dos. " + b + ".";
            ui.coach.interactive(panel, hint, audio);
            option(panel, 1, a, firstRight);
            option(panel, 2, b, !firstRight);
            return;
        }
        boolean ok = status > 0;
        ui.text(panel, ok ? "Correcto" : "Revisa la respuesta", 17, ok ? ui.pine : ui.terra, 10);
        if (!ok) {
            ui.text(panel, "Respuesta esperada", 12, ui.pine, 8);
            ui.text(panel, right, 15, ui.ink, 3);
        }
        String why = concept ? l.keyIdea() : l.example();
        ui.text(panel, why, 15, ui.ink, 8);
        audio = (ok ? "Correcto. " : "Incorrecto. ") + right + ". " + why;
        ui.coach.interactive(panel, hint, audio);
        LinearLayout actions = ui.add(panel, ui.row(), 10);
        ui.flex(actions, ui.button("Reintentar", R.drawable.ic_train, ui.soft, ui.pine, this::retry), 0);
        ui.flex(actions, ui.button("Preguntar", R.drawable.ic_chat, ui.card, ui.pine,
                () -> ui.coach.discuss(l, BOARD,
                        ok ? "Dame otro ejemplo práctico de " + l.ref()
                                : "¿Por qué es correcta la respuesta esperada en " + l.ref() + "?")), 8);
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

    String voiceHint() { return ""; }

    void read() { ui.coach.speak(part == 2 ? ui.lesson.task() : audio); }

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
            }
            return;
        }
        int n = VoiceCommands.choice(value);
        if (n == 0) {
            ui.toast("Di «opción uno» u «opción dos».");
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
        LinearLayout box = ui.panel(ui.content, ui.card, 11);
        ui.text(box, l.task(), 17, ui.ink, 0);
        answer = ui.response(box, "Escribe tu respuesta…", ui.progress.note(l), 1200);
        TextView voiceStatus = ui.text(box, "", 13, ui.pine, 6);
        LinearLayout tools = ui.add(box, ui.row(), 8);
        ui.flex(tools, ui.button("Escuchar", R.drawable.ic_audio, ui.soft, ui.pine, () -> ui.coach.speak(l.task())), 0);
        ui.coach.voiceControl(tools, voiceStatus, true, ui.pine, ui.onAccent, 8);
        ui.coach.finishVoiceControl(box);
        Button compare = ui.primary(box, "Comparar con la guía", R.drawable.ic_ok, () -> {
            if (answer.getText().toString().trim().isEmpty()) {
                answer.setError("Escribe o dicta tu respuesta.");
                return;
            }
            comparing = true;
            ui.show(BOARD);
            android.widget.ScrollView scroller = ui.scroll;
            scroller.post(() -> scroller.smoothScrollTo(0, Math.max(0, scroller.getChildAt(0).getHeight() - scroller.getHeight())));
        });
        LinearLayout guide = ui.panel(ui.content, ui.soft, 11);
        ui.text(guide, "Guía", 17, ui.pine, 0);
        ui.text(guide, l.solution(), 15, ui.ink, 6);
        ui.coach.listenButton(guide, l.solution());
        ui.text(guide, "¿Resolviste el caso?", 14, ui.pine, 10);
        LinearLayout judge = ui.add(guide, ui.row(), 8);
        ui.flex(judge, ui.button("Lo pude resolver", R.drawable.ic_ok, ui.pine, ui.onAccent, () -> assess(l, true)), 0);
        ui.flex(judge, ui.button("Reforzar", R.drawable.ic_hint, ui.card, ui.terra, () -> assess(l, false)), 8);
        if (ui.coach.ai()) ui.second(guide, "Revisar con IA", R.drawable.ic_chat,
                () -> ui.coach.discuss(l, BOARD, "Evalúa mi respuesta al caso de " + l.ref()
                        + ". Mi propuesta es la siguiente. " + ui.progress.note(l)));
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
