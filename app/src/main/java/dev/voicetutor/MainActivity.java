package dev.voicetutor;

import static dev.voicetutor.MainActivity.Page.*;

import android.Manifest;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.DateFormat;
import java.time.LocalTime;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Ui {
    enum Page {
        WELCOME,
        TERMS,
        HOME,
        TOPICS,
        MAP,
        LESSON,
        QUIZ,
        RESULT,
        PRACTICE,
        CHAT,
        STATS,
        SETTINGS
    }

    private final BetaImport importer = new BetaImport();
    private final Chimes chimes = new Chimes();
    private Vault vault;
    Settings settings;
    boolean storedKeys;
    Progress progress;
    List<Course> courses;
    Course course;
    Study study;
    Page page;
    private Page mapParent = HOME;
    private String category, pending = "";
    private int level;
    private boolean consent;
    private EditText answer;
    private TextView feedback;
    private TextView greeting;
    private final BroadcastReceiver timeChanges =
            new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    updateGreeting(LocalTime.now());
                }
            };
    private Coach coach;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        progress = new Progress(this);
        courses = Course.load(this);
        vault = new Vault(this);
        try {
            settings = vault.load();
            storedKeys = settings != null;
        } catch (Exception e) {
            toast(getString(R.string.read_error));
        }
        coach = new Coach(this);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher()
                    .registerOnBackInvokedCallback(
                            android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                            this::onBackPressed);
        }
        importer.start(
                this,
                progress,
                courses,
                () -> {
                    course = recent();
                    pending = progress.name;
                    show(progress.accepted() ? HOME : WELCOME);
                });
    }

    Course recent() {
        for (Course c : courses) if (c.id.equals(progress.recent)) return c;
        return courses.get(0);
    }

    void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    void sound(int... notes) {
        if (progress.sounds) chimes.play(notes);
    }

    void show(Page next) {
        if (!progress.accepted() && next != TERMS) next = WELCOME;
        if (page == QUIZ && answer != null && study != null)
            study.draft = answer.getText().toString();
        if (page == CHAT) coach.keepDraft();
        answer = null;
        feedback = null;
        greeting = null;
        coach.detach();
        if (getCurrentFocus() != null)
            getSystemService(InputMethodManager.class)
                    .hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        page = next;
        palette(progress.dark);
        layout();
        header();
        switch (next) {
            case WELCOME -> welcome();
            case TERMS -> terms();
            case HOME -> home();
            case TOPICS -> topics();
            case MAP -> map();
            case LESSON -> lesson();
            case QUIZ -> quiz();
            case RESULT -> result();
            case PRACTICE -> practice();
            case CHAT -> coach.chat();
            case STATS -> stats();
            case SETTINGS -> preferences();
        }
    }

    private void header() {
        boolean full = page != WELCOME && page != TERMS;
        if (full && page != HOME && page != CHAT && page != STATS && page != SETTINGS) {
            circle(bar, R.drawable.ic_back, "Volver", soft, pine, this::back);
        } else {
            art(bar, R.drawable.logo, 0, 32);
        }
        TextView brand = flex(bar, label("Voice Tutor", 21, ink, true), 8);
        if (full) clickable(brand, () -> show(HOME));
        if (full) {
            TextView xp = add(bar, label(progress.xp() + " XP", 12, terra, true), 4);
            xp.setCompoundDrawablesRelative(icon(R.drawable.ic_star, terra, 14), null, null, null);
            xp.setCompoundDrawablePadding(dp(4));
            inset(xp, 8, 7);
            surface(xp, warm, 14, 0);
            clickable(xp, () -> show(STATS));
            nav(HOME, "Aprender", R.drawable.ic_home);
            nav(CHAT, "Conversar", R.drawable.ic_chat);
            nav(STATS, "Progreso", R.drawable.ic_stats);
            nav(SETTINGS, "Ajustes", R.drawable.ic_settings);
        } else tabs.setVisibility(View.GONE);
        circle(
                bar,
                dark ? R.drawable.ic_sun : R.drawable.ic_moon,
                dark ? "Modo claro" : "Modo AMOLED",
                card,
                ink,
                this::theme);
    }

    private void nav(Page target, String name, int image) {
        boolean current =
                target == page
                        || (target == HOME && page != CHAT && page != STATS && page != SETTINGS);
        TextView tab = flex(tabs, label(name, 11, current ? pine : muted, true), 0);
        tab.setGravity(Gravity.CENTER);
        tab.setCompoundDrawables(null, icon(image, current ? pine : muted, 22), null, null);
        tab.setCompoundDrawablePadding(dp(4));
        inset(tab, 0, 8);
        surface(tab, current ? soft : Color.TRANSPARENT, 13, 0);
        tab.setSelected(current);
        clickable(
                tab,
                () -> {
                    if (target == CHAT && (page == LESSON || page == QUIZ))
                        coach.attach(study, page);
                    show(target);
                });
    }

    private void theme() {
        int y = scroll.getScrollY();
        progress.dark = !dark;
        if (progress.accepted()) progress.save();
        show(page);
        scroll.post(() -> scroll.scrollTo(0, y));
    }

    private void welcome() {
        buddy(content, MiloView.Mood.WAVE, 160, true);
        LinearLayout box = panel(content, card, 14);
        text(box, "VOICE TUTOR    /    BETA 0.2.1", 11, pine, 0);
        text(box, "¡Hola! Soy Milo.", 29, ink, 6);
        text(
                box,
                "Vamos a practicar juntos. Te daré pistas y volveremos a lo que más te cueste.",
                15,
                muted,
                8);
        text(box, "¿Cómo quieres que te llamemos?", 16, ink, 17);
        EditText field = add(box, input("Tu nombre o apodo", pending), 9);
        field.setFilters(
                new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(32)});
        field.addTextChangedListener(
                new android.text.TextWatcher() {
                    public void beforeTextChanged(
                            CharSequence s, int start, int count, int after) {}

                    public void afterTextChanged(android.text.Editable s) {
                        pending = s.toString();
                    }

                    public void onTextChanged(CharSequence s, int start, int before, int count) {}
                });
        second(box, "Leer términos y privacidad", R.drawable.ic_shield, () -> show(TERMS));
        toggle(
                box,
                "Acepto los términos y autorizo guardar en este dispositivo mi perfil y progreso.",
                consent,
                v -> consent = v);
        primary(
                box,
                "Empezar a aprender",
                R.drawable.ic_play,
                () -> {
                    if (pending.trim().isEmpty()) {
                        field.setError("Escribe tu apodo");
                        return;
                    }
                    if (!consent) {
                        toast("Lee y acepta los términos para continuar.");
                        return;
                    }
                    progress.accept(pending.trim());
                    sound(440, 660);
                    show(HOME);
                });
    }

    private void terms() {
        second(content, "Volver", R.drawable.ic_back, this::back);
        text(content, "Términos y privacidad", 27, ink, 18);
        text(content, "Colombia  ·  12 de diciembre de 2026", 13, pine, 6);
        for (String section : Course.asset(this, "terminos.txt").split("\n\n")) {
            if (section.startsWith("## ")) text(content, section.substring(3), 21, ink, 21);
            else text(content, section.trim(), 15, ink, 12);
        }
        if (progress.accepted())
            text(
                    content,
                    "Aceptaste "
                            + Progress.TERMS
                            + " el "
                            + DateFormat.getDateTimeInstance()
                                    .format(new Date(progress.acceptedAt())),
                    14,
                    pine,
                    18);
        primary(content, "Volver", R.drawable.ic_back, this::back);
    }

    void updateGreeting(LocalTime time) {
        if (greeting == null) return;
        int hour = time.getHour();
        boolean night = hour < 5 || hour >= 18;
        int message =
                night
                        ? R.string.good_night
                        : hour < 12 ? R.string.good_morning : R.string.good_afternoon;
        String welcome = getString(message, progress.name);
        if (welcome.contentEquals(greeting.getText())) return;
        greeting.setText(welcome);
        greeting.setCompoundDrawablesRelative(
                icon(night ? R.drawable.ic_moon : R.drawable.ic_sun, pine, 20), null, null, null);
    }

    private void home() {
        Course c = recent();
        int u = progress.next(c);
        greeting = text(content, "", 17, pine, 12);
        greeting.setCompoundDrawablePadding(dp(8));
        greeting.setGravity(Gravity.CENTER_VERTICAL);
        updateGreeting(LocalTime.now());
        text(content, "¿Qué quieres aprender hoy?", 29, ink, 5);
        LinearLayout hero = panel(content, dark ? 0xff0d261d : FOREST, 17);
        LinearLayout top = add(hero, row(), 0);
        LinearLayout summary = flex(top, column(), 0);
        text(summary, c.level(u).code() + "   /   " + c.name, 12, 0xffffcc75, 0);
        text(summary, c.units.get(u).title(), 23, Color.WHITE, 7);
        text(summary, progress.done(c) + " de " + c.size() + " retos", 14, 0xffd6eee2, 7);
        buddy(top, MiloView.Mood.WAVE, 107, false);
        add(
                hero,
                button(
                        progress.done(c) == 0 ? "Comenzar lección" : "Retomar mi ruta",
                        R.drawable.ic_play,
                        GOLD,
                        0xff17231f,
                        () -> {
                            course = c;
                            mapParent = HOME;
                            openUnit(u);
                        }),
                10);
        LinearLayout quick = add(content, row(), 12);
        flex(
                quick,
                button(
                        "Practicar",
                        R.drawable.ic_train,
                        card,
                        pine,
                        () -> {
                            course = c;
                            level = progress.next(c) / 2;
                            show(PRACTICE);
                        }),
                0);
        flex(
                quick,
                button(
                        "Hablar",
                        R.drawable.ic_mic,
                        terra,
                        onAccent,
                        () -> {
                            coach.reset();
                            show(CHAT);
                            coach.mic();
                        }),
                10);
        text(content, "Explora por tema", 23, ink, 20);
        topic("Idiomas", "Inglés, alemán, japonés, francés y portugués", R.drawable.ic_globe);
        topic("Tecnología", "SQL y Python", R.drawable.ic_py);
        topic("Matemáticas", "Fracciones, geometría y álgebra", R.drawable.ic_math);
        topic("Finanzas", "Ahorro, deudas e inversión", R.drawable.ic_fin);
        goal();
    }

    private void topic(String title, String caption, int icon) {
        tile(
                title,
                caption,
                icon,
                false,
                () -> {
                    category = title;
                    show(TOPICS);
                });
    }

    private void tile(String title, String caption, int image, boolean flag, Runnable action) {
        LinearLayout item = add(content, row(), 11);
        surface(item, card, 18, line);
        inset(item, 14, 14);
        android.widget.ImageView picture = art(item, image, flag ? 0 : pine, 48);
        if (!flag) {
            surface(picture, soft, 15, 0);
            inset(picture, 10, 10);
        } else {
            picture.getLayoutParams().height = dp(32);
            surface(picture, Color.WHITE, 5, line);
            picture.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);
            picture.setClipToOutline(true);
            inset(picture, 1, 1);
        }
        LinearLayout body = flex(item, column(), 13);
        text(body, title, 17, ink, 0);
        text(body, caption, 14, muted, 3);
        art(item, R.drawable.ic_right, muted, 20);
        clickable(item, action);
    }

    private void goal() {
        LinearLayout box = panel(content, soft, 18);
        text(box, "Meta diaria   ·   " + progress.daily() + " / 50 XP", 16, pine, 0);
        track(box, Math.min(50, progress.daily()), 50);
        TextView streak =
                text(
                        box,
                        "Racha de "
                                + progress.streak()
                                + (progress.streak() == 1 ? " día" : " días"),
                        14,
                        muted,
                        8);
        streak.setCompoundDrawablesRelative(icon(R.drawable.ic_flame, terra, 16), null, null, null);
        streak.setCompoundDrawablePadding(dp(5));
    }

    private void topics() {
        text(content, category, 30, ink, 15);
        text(
                content,
                category.equals("Idiomas")
                        ? "¿Qué idioma quieres aprender?"
                        : "Elige una ruta para empezar.",
                15,
                muted,
                6);
        for (Course c : courses) if (c.category.equals(category)) courseTile(c, TOPICS);
    }

    private void courseTile(Course c, Page parent) {
        String span = c.level(0).code() + " – " + c.level(c.units.size() - 1).code();
        tile(
                c.name,
                span + "   ·   " + progress.done(c) + "/" + c.size() + " retos",
                c.icon(),
                c.category.equals("Idiomas"),
                () -> {
                    course = c;
                    mapParent = parent;
                    level = progress.next(c) / 2;
                    show(MAP);
                });
    }

    private void stats() {
        text(content, "Tu progreso", 29, ink, 10);
        int total = 0;
        for (Course c : courses) total += c.size();
        TextView points =
                text(
                        content,
                        progress.xp() / 10
                                + " de "
                                + total
                                + " retos   ·   "
                                + progress.xp()
                                + " XP",
                        16,
                        pine,
                        9);
        points.setCompoundDrawablesRelative(
                icon(R.drawable.ic_trophy, terra, 22), null, null, null);
        points.setCompoundDrawablePadding(dp(6));
        track(content, progress.xp() / 10, total);
        goal();
        for (Course c : courses) courseTile(c, STATS);
    }

    private void levels() {
        for (int i = 0; i < course.levels.size(); i += 3) {
            LinearLayout buttons = add(content, row(), 8);
            for (int j = i; j < Math.min(i + 3, course.levels.size()); j++) {
                final int n = j;
                flex(
                        buttons,
                        button(
                                course.levels.get(j).code(),
                                0,
                                level == j ? pine : card,
                                level == j ? onAccent : ink,
                                () -> {
                                    level = n;
                                    sound(494);
                                    show(page);
                                }),
                        j == i ? 0 : 7);
            }
        }
    }

    private void map() {
        LinearLayout title = add(content, row(), 10);
        art(title, course.icon(), course.category.equals("Idiomas") ? 0 : pine, 42);
        flex(title, label(course.name, 24, ink, true), 11);
        text(
                content,
                progress.done(course)
                        + " / "
                        + course.size()
                        + " retos    ·    "
                        + course.units.size()
                        + " lecciones",
                14,
                muted,
                8);
        track(content, progress.done(course), course.size());
        text(content, "Elige tu nivel", 17, ink, 16);
        levels();
        LinearLayout stage = panel(content, soft, 14);
        LinearLayout heading = add(stage, row(), 0);
        Course.Level l = course.levels.get(level);
        LinearLayout info = flex(heading, column(), 0);
        text(info, "NIVEL  " + l.code(), 12, pine, 0);
        text(info, l.title(), 21, ink, 4);
        buddy(heading, MiloView.Mood.WAVE, 76, false);
        for (int i = 0; i < 2; i++) {
            int u = level * 2 + i, step = progress.step(course, u);
            boolean open = i == 0 || progress.unlocked(course, u);
            if (i > 0) {
                View connector = new View(this);
                surface(connector, step == 3 ? pine : muted, 3, 0);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(3), dp(24));
                lp.leftMargin = dp(33);
                stage.addView(connector, lp);
                if (motion()) {
                    connector.setPivotY(0);
                    connector.setScaleY(0);
                    connector.animate().scaleY(1).setDuration(320).start();
                }
            }
            LinearLayout node = add(stage, row(), 0);
            surface(node, card, 17, step == 3 ? pine : line);
            inset(node, 12, 14);
            int symbol =
                    !open ? R.drawable.ic_lock : step == 3 ? R.drawable.ic_ok : R.drawable.ic_play;
            android.widget.ImageView icon = art(node, symbol, open ? onAccent : muted, 42);
            surface(icon, open ? pine : line, 21, 0);
            inset(icon, 11, 11);
            LinearLayout body = flex(node, column(), 11);
            text(body, course.units.get(u).title(), 16, open ? ink : muted, 0);
            text(
                    body,
                    !open
                            ? "Completa la anterior"
                            : step == 3
                                    ? "Completada · Repasar"
                                    : step + " de 3   ·   " + (step > 0 ? "Continuar" : "Empezar"),
                    13,
                    open ? pine : muted,
                    4);
            if (open) clickable(node, () -> openUnit(u));
            else node.setEnabled(false);
            appear(node, i * 165);
        }
        second(content, "Practicar nivel " + l.code(), R.drawable.ic_train, () -> show(PRACTICE));
        toggle(
                content,
                "Explorar lecciones sin bloqueo",
                progress.explore,
                v -> {
                    progress.explore = v;
                    progress.save();
                    show(MAP);
                });
    }

    private void openUnit(int unit) {
        level = unit / 2;
        progress.choose(course, level);
        study = Study.lesson(course, unit, progress);
        sound(440, 659);
        show(LESSON);
        if (progress.auto) coach.readLesson();
    }

    private void lesson() {
        Course.Unit unit = study.unit();
        text(
                content,
                course.name + "   /   " + course.level(study.unitIndex()).code(),
                13,
                pine,
                9);
        text(content, unit.title(), 27, ink, 5);
        coach.controls(false);
        LinearLayout box = panel(content, card, 13);
        text(box, "LA IDEA CLAVE", 12, pine, 0);
        text(box, unit.info(), 16, ink, 8);
        LinearLayout example = panel(box, soft, 12);
        text(example, unit.example(), 16, pine, 0);
        clickable(example, () -> coach.local(unit.example(), course.lang));
        text(box, "Toca un término para oírlo", 13, muted, 13);
        for (int i = 0; i < unit.vocab().size(); i += 2) {
            LinearLayout words = add(box, row(), 7);
            for (int j = i; j < Math.min(i + 2, unit.vocab().size()); j++) {
                String word = unit.vocab().get(j);
                Button chip = button(word, 0, soft, pine, () -> coach.local(word, course.lang));
                chip.setTextSize(13);
                flex(words, chip, j == i ? 0 : 7);
            }
        }
        primary(
                content,
                "Ponerme a prueba",
                R.drawable.ic_play,
                () -> {
                    show(QUIZ);
                    if (progress.auto) coach.readQuestion();
                });
        second(content, "Pregúntale a Milo", R.drawable.ic_chat, this::discuss);
    }

    private void practice() {
        text(content, "Practica con nosotros", 27, ink, 11);
        text(
                content,
                "Seis retos en otro orden. Los que falles o resuelvas con pista volverán al final,"
                        + " sin opciones. Practicar no cambia tus XP.",
                15,
                muted,
                10);
        buddy(content, MiloView.Mood.WAVE, 110, false);
        text(content, "Curso", 16, ink, 5);
        Button picker =
                second(
                        content,
                        course.name,
                        course.icon(),
                        () -> {
                            String[] names = new String[courses.size()];
                            for (int i = 0; i < names.length; i++) names[i] = courses.get(i).name;
                            new AlertDialog.Builder(
                                            this,
                                            dark
                                                    ? android.R.style.Theme_Material_Dialog_Alert
                                                    : android.R.style
                                                            .Theme_Material_Light_Dialog_Alert)
                                    .setTitle("Elige el curso")
                                    .setItems(
                                            names,
                                            (d, i) -> {
                                                course = courses.get(i);
                                                level = progress.next(course) / 2;
                                                show(PRACTICE);
                                            })
                                    .show();
                        });
        if (course.category.equals("Idiomas")) {
            android.graphics.drawable.Drawable flag = icon(course.icon(), 0, 28);
            flag.setBounds(0, 0, dp(30), dp(19));
            picker.setCompoundDrawablesRelative(flag, null, null, null);
        }
        text(content, "Nivel", 16, ink, 13);
        levels();
        primary(
                content,
                "Empezar práctica",
                R.drawable.ic_train,
                () -> {
                    study = Study.practice(course, level, progress);
                    mapParent = HOME;
                    show(QUIZ);
                    if (progress.auto) coach.readQuestion();
                });
        if (course.category.equals("Idiomas")) {
            second(
                    content,
                    "Dictado a ciegas",
                    R.drawable.ic_audio,
                    () -> {
                        study = Study.dictation(course, level);
                        mapParent = HOME;
                        show(QUIZ);
                        coach.readQuestion();
                    });
            text(
                    content,
                    "Dos frases sin ver el texto. Usa la voz del idioma instalada en Android.",
                    14,
                    muted,
                    9);
        }
    }

    private void discuss() {
        if (study != null && !study.correct && page == QUIZ) study.help(progress);
        coach.attach(study, page);
        show(CHAT);
    }

    private void quiz() {
        int n = study.number();
        String round =
                study.practice
                        ? (study.position < study.originalCount
                                ? (study.dictation ? "Dictado" : "Práctica")
                                        + "   ·   "
                                        + (study.position + 1)
                                        + " de "
                                        + study.originalCount
                                : "Segunda vuelta")
                        : switch (n % 3) {
                            case 0 -> "1 / 3   ·   Reconoce";
                            case 1 -> "2 / 3   ·   Recuerda";
                            default -> "3 / 3   ·   Aplícalo";
                        };
        text(content, course.level(study.unitIndex()).code() + "    /    " + round, 13, pine, 10);
        track(
                content,
                study.practice
                        ? study.position + (study.correct ? 1 : 0)
                        : n % 3 + (study.correct ? 1 : 0),
                study.practice ? study.order.size() : 3);
        coach.controls(true);
        LinearLayout question = panel(content, card, 12);
        text(question, study.task().prompt(), 21, ink, 0);
        if (!study.correct) {
            TextView repeat = text(question, "Escuchar el reto", 13, pine, 6);
            repeat.setCompoundDrawablesRelative(
                    icon(R.drawable.ic_audio, pine, 18), null, null, null);
            repeat.setCompoundDrawablePadding(dp(6));
            repeat.setMinHeight(dp(40));
            repeat.setGravity(Gravity.CENTER_VERTICAL);
            clickable(repeat, coach::readQuestion);
        }
        if (study.correct) {
            milo.pose(MiloView.Mood.CHEER);
            text(question, study.task().model(), 17, pine, 12);
            text(question, study.feedback, 15, muted, 7);
            primary(
                    content,
                    study.last() ? "Ver resultado" : "Siguiente reto",
                    R.drawable.ic_right,
                    () -> {
                        if (study.last()) {
                            show(RESULT);
                            sound(523, 659, 784, 1047);
                        } else {
                            study.next();
                            show(QUIZ);
                            if (progress.auto || study.dictation) coach.readQuestion();
                        }
                    });
            return;
        }
        if (study.options.isEmpty())
            text(
                    question,
                    study.dictation
                            ? "Se admiten cambios de mayúsculas y puntuación."
                            : "Responde sin opciones. Puedes escribir o dictar.",
                    14,
                    muted,
                    8);
        answer = add(content, input("Tu respuesta", study.draft), 12);
        answer.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        answer.setOnEditorActionListener(
                (v, action, event) -> {
                    submit(answer.getText().toString());
                    return true;
                });
        primary(content, "Comprobar", R.drawable.ic_ok, () -> submit(answer.getText().toString()));
        feedback = text(content, study.feedback, 15, terra, 10);
        feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        feedback.setVisibility(study.feedback.isEmpty() ? View.GONE : View.VISIBLE);
        for (String option : study.options) {
            Button b = second(content, option, 0, () -> submit(option));
            b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        }
        LinearLayout help = add(content, row(), 11);
        flex(help, button("Pista", R.drawable.ic_hint, card, pine, this::hint), 0);
        if (study.dictation)
            flex(help, button("Más lento", R.drawable.ic_audio, card, pine, coach::slower), 9);
        else flex(help, button("Milo", R.drawable.ic_chat, card, pine, this::discuss), 9);
        if (!study.practice)
            second(
                    content,
                    "Repasar lección",
                    R.drawable.ic_home,
                    () -> {
                        study.help(progress);
                        show(LESSON);
                    });
    }

    private void hint() {
        study.help(progress);
        study.feedback = study.clue();
        feedback.setText(study.feedback);
        feedback.setVisibility(View.VISIBLE);
        coach.speak(study.feedback);
    }

    void submit(String raw) {
        if (page != QUIZ || study.correct || answer == null) return;
        coach.stop();
        if (raw.trim().isEmpty()) {
            answer.setError("Escribe o dicta tu respuesta");
            return;
        }
        answer.setText(raw);
        answer.setSelection(raw.length());
        int before = progress.xp();
        if (study.answer(raw, progress)) {
            String praise =
                    study.attempts > 1
                            ? "¡Lo lograste al corregir!"
                            : study.dictation
                                    ? "¡Buen oído! Captaste la frase completa."
                                    : study.number() % 3 == 2
                                            ? "¡Eso es! Ya sabes aplicarlo."
                                            : study.last()
                                                    ? "¡Bien hecho! Completaste la ronda."
                                                    : "¡Muy bien! Vamos con el siguiente paso.";
            study.feedback = praise + (progress.xp() > before ? "   +10 XP" : "");
            show(QUIZ);
            sound(523, 659, 784);
            if (progress.auto) coach.speak(praise);
        } else {
            milo.pose(MiloView.Mood.HINT);
            sound(349, 294);
            study.feedback = "Probemos otra vez. " + study.clue();
            if (study.attempts >= 2)
                study.feedback +=
                        "\n\nUna respuesta posible es «"
                                + study.task().model()
                                + "». Inténtalo de nuevo sin mirar.";
            feedback.setText(study.feedback);
            feedback.setVisibility(View.VISIBLE);
            feedback.requestRectangleOnScreen(
                    new android.graphics.Rect(0, 0, feedback.getWidth(), feedback.getHeight()));
            if (progress.auto) coach.speak(study.clue());
        }
    }

    private void result() {
        buddy(content, MiloView.Mood.CHEER, 174, true);
        center(
                content,
                study.practice ? "¡Práctica completada!" : "¡Lección completada!",
                26,
                ink,
                16);
        center(
                content,
                study.practice
                        ? study.score
                                + " de "
                                + study.originalCount
                                + " sin ayuda al primer intento"
                        : study.unit().title() + "   ·   +" + study.earned + " XP",
                17,
                pine,
                10);
        if (study.practice) {
            center(
                    content,
                    (study.order.size() - study.originalCount)
                            + " retos de refuerzo. Tus puntos se mantienen.",
                    15,
                    muted,
                    8);
            primary(content, "Otra práctica", R.drawable.ic_train, () -> show(PRACTICE));
        } else if (progress.done(course) < course.size()) {
            int next = progress.next(course);
            primary(
                    content,
                    "Seguir con " + course.units.get(next).title(),
                    R.drawable.ic_play,
                    () -> openUnit(next));
        }
        second(content, "Ver mapa", R.drawable.ic_home, () -> show(MAP));
        second(content, "Mi progreso", R.drawable.ic_stats, () -> show(STATS));
    }

    private void preferences() {
        text(content, "Ajustes", 29, ink, 10);
        LinearLayout box = panel(content, card, 13);
        text(box, "Tu perfil", 22, ink, 0);
        EditText field = add(box, input("Tu apodo", progress.name), 12);
        second(
                box,
                "Actualizar apodo",
                0,
                () -> {
                    String value = field.getText().toString().trim();
                    if (value.isEmpty() || value.length() > 32) {
                        field.setError("Usa de 1 a 32 caracteres");
                        return;
                    }
                    progress.name = value;
                    progress.save();
                    toast("Apodo actualizado");
                });
        toggle(box, "Modo AMOLED", dark, v -> theme());
        toggle(
                box,
                "Sonidos de práctica",
                progress.sounds,
                v -> {
                    progress.sounds = v;
                    progress.save();
                    sound(523, 659);
                });
        toggle(
                box,
                "Lectura automática",
                progress.auto,
                v -> {
                    progress.auto = v;
                    progress.save();
                    if (!v) coach.stop();
                });
        LinearLayout voices = panel(content, card, 14);
        text(voices, "La voz de Milo", 22, ink, 0);
        Course recent = recent();
        Course.Level current = recent.level(progress.next(recent));
        text(
                voices,
                String.format(
                        new Locale("es", "CO"),
                        "Auto ajusta el ritmo al nivel. En %s usa %.2f×.",
                        current.code(),
                        current.automaticRate()),
                14,
                muted,
                8);
        LinearLayout speeds = add(voices, row(), 8);
        speedChoices(speeds);
        coach.controls(voices, false);
        if (settings != null) {
            text(
                    voices,
                    settings.label() + (storedKeys ? "   ·   Cifrada" : "   ·   Temporal"),
                    16,
                    pine,
                    14);
            toggle(
                    voices,
                    "Usar conexiones en línea",
                    progress.cloud,
                    v -> {
                        progress.cloud = v;
                        coach.stop();
                        coach.reset();
                        progress.save();
                    });
        }
        second(
                voices,
                "Conexiones y claves",
                R.drawable.ic_shield,
                () -> {
                    coach.stop();
                    new SettingsDialog(this).show(settings);
                });
        text(
                voices,
                "Una clave de Deepgram basta para la voz. Se envía el texto al proveedor y se"
                        + " pueden aplicar cargos.",
                14,
                muted,
                10);
        second(content, "Términos y privacidad", R.drawable.ic_shield, () -> show(TERMS));
        add(content, button("Eliminar mis datos", 0, warm, terra, this::confirmErase), 12);
        center(content, "Voice Tutor   ·   Beta 0.2.1", 12, muted, 15);
    }

    private void speedChoices(LinearLayout speeds) {
        speeds.removeAllViews();
        for (Progress.VoiceRate rate : Progress.VoiceRate.values()) {
            boolean selected = progress.rate == rate;
            Button choice =
                    button(
                            rate.label,
                            0,
                            selected ? pine : soft,
                            selected ? onAccent : pine,
                            () -> {
                                if (selected) return;
                                coach.stop();
                                progress.rate = rate;
                                progress.save();
                                speedChoices(speeds);
                            });
            inset(choice, 3, 9);
            choice.setSelected(selected);
            flex(speeds, choice, rate == Progress.VoiceRate.AUTO ? 0 : 6);
        }
    }

    boolean configure(Settings next, boolean persist) {
        try {
            if (next == null) vault.clear();
            else if (persist) vault.save(next);
        } catch (Exception e) {
            toast(getString(R.string.write_error));
            return false;
        }
        storedKeys = next != null && persist;
        settings = next;
        coach.reset();
        progress.cloud = next != null;
        progress.temporary = next != null && !persist;
        progress.save();
        show(SETTINGS);
        if (next != null) scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
        toast(next == null ? "Claves eliminadas" : next.label() + " activada");
        return true;
    }

    private void confirmErase() {
        new AlertDialog.Builder(
                        this,
                        dark
                                ? android.R.style.Theme_Material_Dialog_Alert
                                : android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle("¿Eliminar tus datos?")
                .setMessage(
                        "Se borrarán el apodo, la aceptación, el progreso, las claves y el chat del"
                                + " dispositivo.")
                .setPositiveButton(
                        "Eliminar",
                        (d, w) -> {
                            coach.stop();
                            coach.reset();
                            vault.clear();
                            progress.erase();
                            importer.erase(this);
                            settings = null;
                            storedKeys = false;
                            study = null;
                            pending = "";
                            consent = false;
                            progress = new Progress(this);
                            course = recent();
                            show(WELCOME);
                        })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void back() {
        if (page == null) {
            finish();
            return;
        }
        switch (page) {
            case TERMS -> show(progress.accepted() ? SETTINGS : WELCOME);
            case MAP -> show(mapParent);
            case QUIZ, LESSON, RESULT -> show(study.practice ? PRACTICE : MAP);
            case CHAT -> coach.leaveChat();
            case HOME, WELCOME -> finish();
            default -> show(HOME);
        }
    }

    @Override
    public void onBackPressed() {
        if (coach.busy()) coach.stop();
        else back();
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request == 1)
            coach.permission(results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED);
    }

    void requestMic() {
        requestPermissions(new String[] {Manifest.permission.RECORD_AUDIO}, 1);
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter actions = new IntentFilter(Intent.ACTION_TIME_TICK);
        actions.addAction(Intent.ACTION_TIME_CHANGED);
        actions.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(timeChanges, actions);
        updateGreeting(LocalTime.now());
    }

    @Override
    protected void onPause() {
        unregisterReceiver(timeChanges);
        super.onPause();
    }

    @Override
    protected void onStop() {
        coach.stop();
        chimes.stop();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        importer.close();
        coach.close();
        super.onDestroy();
    }
}
