package dev.voicetutor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A session keeps the same question order when pausing to ask Milo for help. */
final class Study {
    final Course course;
    final boolean practice, dictation;
    final List<Integer> order;
    final int originalCount;
    final List<String> options = new ArrayList<>();
    boolean assisted, correct;
    int score, position, earned, attempts;
    String draft = "", feedback = "";

    static Study lesson(Course course, int unit, Progress progress) {
        List<Integer> tasks = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            if (!progress.solved(course, unit * 3 + i)) tasks.add(unit * 3 + i);
        }
        if (tasks.isEmpty()) for (int i = 0; i < 3; i++) tasks.add(unit * 3 + i);
        return new Study(course, tasks, false, false);
    }

    static Study practice(Course c, int level, Progress progress) {
        List<Integer> tasks = c.practice(level);
        // First revisit the tasks the learner previously missed.
        Collections.sort(
                tasks, (a, b) -> Boolean.compare(progress.missed(c, b), progress.missed(c, a)));
        return new Study(c, tasks, true, false);
    }

    static Study dictation(Course c, int level) {
        List<Integer> units = new ArrayList<>();
        units.add(level * 6);
        units.add(level * 6 + 3);
        Collections.shuffle(units);
        return new Study(c, units, true, true);
    }

    private Study(Course course, List<Integer> tasks, boolean practice, boolean dictation) {
        this.dictation = dictation;
        this.course = course;
        this.practice = practice;
        order = tasks;
        originalCount = tasks.size();
        prepare();
    }

    int number() {
        return order.get(position);
    }

    int unitIndex() {
        return number() / 3;
    }

    Course.Unit unit() {
        return course.units.get(unitIndex());
    }

    Course.Task task() {
        if (!dictation) return course.task(number());
        String model = unit().example();
        return new Course.Task(
                "Escucha y escribe la frase completa en el idioma del curso.",
                Collections.singletonList(model),
                Collections.emptyList(),
                "La frase empieza por «"
                        + model.split("[ ,!。！？、]")[0]
                        + "». Prueba a escuchar más despacio.");
    }

    String clue() {
        if (!dictation) return course.clue(number());
        return course.id.equals("ja")
                ? "El primer carácter es «" + unit().example().substring(0, 1) + "»."
                : task().hint();
    }

    boolean last() {
        return position + 1 == order.size();
    }

    void help(Progress progress) {
        assisted = true;
        if (!dictation) progress.miss(course, number());
    }

    boolean answer(String input, Progress progress) {
        if (correct || input.trim().isEmpty()) return false;
        attempts++;
        if (!(dictation
                ? course.matchesExample(unitIndex(), input)
                : course.accepts(number(), input))) {
            help(progress);
            return false;
        }
        correct = true;
        if (practice && position < originalCount) {
            if (assisted) order.add(number());
            else score++;
        }
        if (!dictation && progress.correct(course, number(), practice, !assisted)) earned += 10;
        return true;
    }

    void next() {
        if (!correct || last()) return;
        position++;
        prepare();
    }

    private void prepare() {
        draft = feedback = "";
        attempts = 0;
        assisted = correct = false;
        options.clear();
        if (!dictation && number() % 3 == 0 && position < originalCount) {
            options.addAll(task().options());
            Collections.shuffle(options);
        }
    }
}
