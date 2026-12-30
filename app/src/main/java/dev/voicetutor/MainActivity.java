package dev.voicetutor;

import static dev.voicetutor.MainActivity.Page.*;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

import android.Manifest;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import dev.voicetutor.Course.Lesson;
import dev.voicetutor.Course.Module;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.time.LocalTime;
import java.util.Date;
import java.util.List;
import java.util.function.Consumer;

public final class MainActivity extends Ui {
    enum Page { WELCOME, TERMS, HOME, MAP, LESSON, BOARD, CHAT, STATS, SETTINGS }

    final Chimes chimes = new Chimes();
    private Vault vault;
    Settings settings;
    boolean storedKeys;
    Progress progress;
    Course course;
    Lesson lesson;
    Module module;
    Page page;
    private Page mapParent = HOME;
    private String pending = "", searchTerm = "";
    private boolean consent, reviewOnly;
    private TextView progressBadge;
    Coach coach;
    Study study;

    String asset(String file) {
        try (InputStream in = getAssets().open(file);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
            return out.toString(StandardCharsets.UTF_8.name());
        } catch (IOException e) {
            throw new IllegalStateException(file, e);
        }
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        course = new Course(asset("iso27001.txt"));
        progress = new Progress(this);
        lesson = progress.resume(course);
        module = lesson.module();
        pending = progress.name;
        vault = new Vault(this);
        try {
            settings = vault.load();
            storedKeys = settings != null;
        } catch (Exception e) {
            toast(getString(R.string.read_error));
        }
        coach = new Coach(this);
        study = new Study(this);
        if (android.os.Build.VERSION.SDK_INT >= 33)
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::onBackPressed);
        if (state != null) {
            Lesson saved = course.get(state.getString("point"));
            if (saved != null) {
                lesson = saved;
                module = lesson.module();
            }
            study.restore(state.getInt("part"));
            Page savedPage = Page.valueOf(state.getString("page", "HOME"));
            if (savedPage == CHAT && state.getBoolean("lessonChat"))
                coach.attach(lesson, state.getBoolean("fromBoard") ? BOARD : LESSON, "");
            show(savedPage);
        } else show(HOME);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("page", page.name());
        out.putString("point", page == MAP ? module.lessons().get(0).id() : lesson.id());
        out.putInt("part", study.part);
        if (page == CHAT) coach.saveContext(out);
    }

    void toast(String msg) { Toast.makeText(this, msg, Toast.LENGTH_LONG).show(); }

    void show(Page next) {
        if (!progress.accepted() && next != TERMS) next = WELCOME;
        coach.detach();
        if (getCurrentFocus() != null)
            getSystemService(InputMethodManager.class)
                .hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        page = next;
        palette(progress.dark);
        layout();
        header();
        switch (page) {
            case WELCOME -> welcome();
            case TERMS -> terms();
            case HOME -> home();
            case MAP -> map();
            case LESSON -> details();
            case BOARD -> study.show();
            case STATS -> stats();
            case CHAT -> coach.chat();
            case SETTINGS -> preferences();
        }
    }

    private void header() {
        boolean full = page != WELCOME && page != TERMS;
        if (page == MAP || page == LESSON || page == BOARD || page == TERMS || page == CHAT)
            circle(bar, R.drawable.ic_back, "Volver", soft, pine, this::back);
        else art(bar, R.drawable.logo, 0, 32);
        TextView brand = flex(bar, label("Voice Tutor", 21, ink, true), 9);
        if (full) clickable(brand, () -> show(HOME));
        if (full) {
            TextView current = add(bar, label(progress.done(course.all) + " / " + course.all.size(), 12, pine, true), 5);
            progressBadge = current;
            surface(current, soft, 14, 0);
            inset(current, 9, 7);
            clickable(current, () -> show(STATS));
            nav(HOME, "Ruta", R.drawable.ic_home);
            nav(CHAT, "Tutor", R.drawable.ic_chat);
            nav(STATS, "Tablero", R.drawable.ic_stats);
            nav(SETTINGS, "Ajustes", R.drawable.ic_settings);
        } else tabs.setVisibility(View.GONE);
        circle(bar, dark ? R.drawable.ic_sun : R.drawable.ic_moon,
            dark ? "Modo claro" : "Modo oscuro", card, ink, this::theme);
    }

    void refreshProgress() {
        if (progressBadge != null)
            progressBadge.setText(getString(R.string.progress_count, progress.done(course.all), course.all.size()));
    }

    private void nav(Page target, String name, int image) {
        boolean current = target == page || (target == HOME && (page == MAP || page == LESSON))
            || (target == STATS && page == BOARD);
        int fg = current ? pine : muted;
        TextView tab = flex(tabs, label(name, 12, fg, true), 0);
        tab.setGravity(Gravity.CENTER);
        tab.setCompoundDrawables(null, icon(image, fg, 22), null, null);
        tab.setCompoundDrawablePadding(dp(4));
        inset(tab, 0, 8);
        surface(tab, current ? soft : Color.TRANSPARENT, 14, 0);
        tab.setSelected(current);
        clickable(tab, () -> {
            if (target == CHAT && (page == LESSON || page == BOARD)) coach.attach(lesson, page, "");
            if (target == HOME) searchTerm = "";
            show(target);
        });
    }

    private void theme() {
        int y = scroll.getScrollY();
        progress.dark = !dark;
        if (progress.accepted()) progress.save();
        show(page);
        android.widget.ScrollView pageScroll = scroll;
        pageScroll.post(() -> pageScroll.scrollTo(0, y));
    }

    void changed(EditText field, Consumer<String> after) {
        field.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int end) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            public void afterTextChanged(Editable s) { after.accept(s.toString()); }
        });
    }

    EditText response(LinearLayout box, String hint, String draft, int limit) {
        EditText input = add(box, input(hint, draft), 9);
        input.setSingleLine(false);
        input.setMinLines(2);
        input.setMaxLines(6);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});
        input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        return input;
    }

    private void welcome() {
        LinearLayout box = panel(content, FOREST, 12);
        LinearLayout intro = add(box, row(), 0);
        LinearLayout lines = flex(intro, column(), 0);
        text(lines, "CURSO DE SEGURIDAD", 11, GOLD, 0);
        text(lines, "ISO 27001", 30, Color.WHITE, 5);
        text(lines, "Edición 2022", 15, 0xffcbebe2, 4);
        buddy(intro, MiloView.Mood.WAVE, 106, false);
        text(box, "Soy Milo. Vamos a escuchar, resolver casos y comprobar lo aprendido desde el numeral 0.1.", 15, Color.WHITE, 7);
        text(content, "Empieza tu ruta", 26, ink, 18);
        text(content, "Las lecciones y el tablero funcionan sin cuenta. La conversación con IA se configura en Ajustes.", 15, muted, 6);
        EditText field = add(content, input("Apodo opcional", pending), 12);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(32)});
        changed(field, value -> pending = value);
        second(content, "Leer términos y privacidad", R.drawable.ic_shield, () -> show(TERMS));
        toggle(content, "Acepto los términos y autorizo guardar mi progreso y respuestas en este dispositivo.", consent, value -> consent = value);
        primary(content, "Empezar el curso", R.drawable.ic_play, () -> {
            if (!consent) { toast("Revisa y acepta los términos para continuar."); return; }
            progress.accept(pending.trim());
            show(HOME);
        });
    }

    private void terms() {
        text(content, "Términos y privacidad", 27, ink, 14);
        text(content, "Colombia  ·  30 de diciembre de 2026", 13, pine, 6);
        for (String section : asset("terminos.txt").split("\n\n")) {
            if (section.startsWith("## ")) text(content, section.substring(3), 21, ink, 21);
            else text(content, section.trim(), 15, ink, 12);
        }
        if (progress.accepted()) text(content, "Aceptaste " + Progress.TERMS + " el "
                + DateFormat.getDateTimeInstance().format(new Date(progress.acceptedAt())), 14, pine, 18);
        primary(content, "Volver", R.drawable.ic_back, this::back);
    }

    String greeting(LocalTime time) {
        int hour = time.getHour();
        int message = hour < 5 || hour >= 18 ? R.string.good_night :
                hour < 12 ? R.string.good_morning : R.string.good_afternoon;
        return getString(message, progress.name).replace(", !", "!");
    }

    private void home() {
        Lesson start = progress.resume(course);
        int done = progress.done(course.all);
        text(content, greeting(LocalTime.now()), 15, pine, 8);
        text(content, "ISO/IEC 27001:2022", 27, ink, 4);
        LinearLayout hero = panel(content, FOREST, 14);
        LinearLayout top = add(hero, row(), 0);
        LinearLayout lines = flex(top, column(), 0);
        text(lines, start.ref().toUpperCase(java.util.Locale.ROOT), 12, GOLD, 0);
        text(lines, start.title(), 24, Color.WHITE, 6);
        text(lines, done + " de " + course.all.size() + " fichas completas", 14, 0xffcbebe2, 6);
        buddy(top, MiloView.Mood.WAVE, 96, false);
        add(hero, button(done == course.all.size() ? "Repasar el curso" :
            start.index() == 0 && done == 0 ? "Comenzar en 0.1" : "Continuar en " + start.id(),
            R.drawable.ic_play, GOLD, 0xff14291f, () -> open(start, HOME)), 9);
        LinearLayout shortcuts = add(content, row(), 10);
        flex(shortcuts, button("Preguntar", R.drawable.ic_chat, card, pine,
                () -> { coach.reset(); show(CHAT); }), 0);
        flex(shortcuts, button("Mis respuestas", R.drawable.ic_stats, soft, pine, () -> show(STATS)), 9);
        text(content, "Temario", 23, ink, 18);
        text(content, "Busca un punto o abre cualquier módulo.", 14, muted, 3);
        search();
    }

    private void search() {
        EditText field = add(content, input("Buscar por tema, 6.1.3 o A.8.13", searchTerm), 10);
        LinearLayout results = add(content, column(), 0);
        Consumer<String> refresh = value -> {
            searchTerm = value;
            results.removeAllViews();
            if (value.trim().isEmpty()) {
                for (Module m : course.modules) moduleTile(results, m, HOME);
            } else {
                List<Lesson> found = course.search(value, 20);
                if (found.isEmpty()) text(results, "No encontré ese tema. Prueba con otro término o un numeral.", 15, muted, 16);
                for (Lesson l : found) lessonTile(results, l, HOME);
            }
        };
        changed(field, refresh);
        refresh.accept(searchTerm);
    }

    private LinearLayout item(LinearLayout parent, String code, String title, String subtitle,
                              boolean marked, Runnable action) {
        LinearLayout tile = add(parent, row(), 10);
        surface(tile, card, 17, line);
        inset(tile, 13, 14);
        TextView badge = label(code, code.length() > 5 ? 12 : 14, marked ? terra : pine, true);
        badge.setGravity(Gravity.CENTER);
        badge.setMinHeight(dp(41));
        surface(badge, marked ? warm : soft, 12, 0);
        place(tile, badge, dp(code.length() > 4 ? 64 : 48), WRAP_CONTENT, 0, 0);
        LinearLayout info = flex(tile, column(), 12);
        text(info, title, 16, ink, 0);
        text(info, subtitle, 13, marked ? terra : muted, 4);
        art(tile, R.drawable.ic_right, muted, 18);
        clickable(tile, action);
        return info;
    }

    private void moduleTile(LinearLayout parent, Module m, Page from) {
        int done = progress.done(m.lessons());
        int n = m.lessons().size();
        LinearLayout info = item(parent, m.id(), m.title(), done + " de " + n
                + (n == 1 ? " ficha" : " fichas"), false, () -> {
            module = m;
            mapParent = from;
            show(MAP);
        });
        if (from == STATS || done > 0) track(info, done, n);
    }

    void lessonTile(LinearLayout parent, Lesson l, Page from) {
        boolean review = progress.review(l);
        int n = progress.count(l);
        String state = review ? "Para reforzar" : n == 3 ? "Completada" :
            n == 0 && progress.note(l).isEmpty() ? "Por empezar" : "En curso";
        item(parent, l.id(), l.title(), state + "   ·   " + n + "/3", review, () -> {
            open(l, from);
            if (from == STATS || from == MAP && mapParent == STATS) board();
        });
    }

    void open(Lesson l, Page from) {
        if (from != MAP) mapParent = from == STATS ? STATS : HOME;
        module = l.module();
        lesson = l;
        progress.recent = l.id();
        progress.save();
        study.begin();
        show(LESSON);
    }

    void board() { study.begin(); show(BOARD); }

    private void map() {
        text(content, "MÓDULO  " + module.id(), 12, pine, 10);
        text(content, module.title(), 27, ink, 5);
        text(content, module.description(), 15, muted, 6);
        int n = progress.done(module.lessons());
        text(content, n + " de " + module.lessons().size() + " fichas completas", 14, pine, 13);
        track(content, n, module.lessons().size());
        for (Lesson l : module.lessons()) lessonTile(content, l, MAP);
        second(content, "Volver al temario", R.drawable.ic_home, () -> show(HOME));
    }

    void next(LinearLayout parent, Lesson l) {
        LinearLayout pair = add(parent, row(), 12);
        Lesson prev = course.adjacent(l, -1), next = course.adjacent(l, 1);
        if (prev != null) flex(pair, button("Anterior", R.drawable.ic_back, card, pine, () -> open(prev, MAP)), 0);
        if (next != null) flex(pair, button("Siguiente", R.drawable.ic_right, card, pine, () -> open(next, MAP)), prev == null ? 0 : 8);
        else flex(pair, button("Ver tablero", R.drawable.ic_stats, pine, onAccent, () -> show(STATS)), 8);
    }

    private void details() {
        Lesson l = lesson;
        text(content, l.ref() + "    /    " + l.module().title(), 13, pine, 7);
        text(content, l.title(), 27, ink, 5);
        coach.player();
        primary(content, "Tablero de respuestas  ·  " + progress.count(l) + "/3", R.drawable.ic_train, this::board);
        second(content, "Preguntar sobre este punto", R.drawable.ic_chat, () -> coach.discuss(l, LESSON, ""));
        text(content, "La idea central", 22, ink, 20);
        text(content, l.explanation(), 15, ink, 8);
        LinearLayout steps = panel(content, card, 15);
        text(steps, "Paso a paso", 21, ink, 0);
        for (int i = 0; i < l.steps().length; i++) {
            LinearLayout row = add(steps, row(), 12);
            TextView num = add(row, label("0" + (i + 1), 13, pine, true), 0);
            inset(num, 6, 6);
            surface(num, soft, 9, 0);
            flex(row, label(l.steps()[i], 15, ink, false), 10);
        }
        LinearLayout example = panel(content, soft, 13);
        text(example, "Ejemplo", 20, pine, 0);
        text(example, l.example(), 15, ink, 7);
        text(example, "Evidencia posible", 16, pine, 14);
        text(example, l.evidence(), 15, ink, 5);
        text(content, l.pages(), 13, pine, 17);
        text(content, "Páginas del visor de los PDF de 2022. Los ejemplos y las evidencias son ilustrativos.", 14, muted, 5);
        if (l.control()) text(content, "Justifica su aplicabilidad según el numeral 6.1.3.", 14, muted, 5);
        primary(content, "Resolver actividades", R.drawable.ic_train, this::board);
        next(content, l);
    }

    private void stats() {
        int first = 0, attempted = 0, reviewed = 0, review = 0;
        for (Lesson l : course.all) {
            for (int p = 0; p < 2; p++) {
                if (progress.first(l, p) != 0) attempted++;
                if (progress.first(l, p) > 0) first++;
            }
            if (progress.status(l, 2) == 1) reviewed++;
            if (progress.review(l)) review++;
        }
        text(content, "Mi tablero", 28, ink, 8);
        int done = progress.done(course.all);
        LinearLayout summary = panel(content, card, 13);
        text(summary, done + " de " + course.all.size() + " fichas completas", 20, ink, 0);
        track(summary, done, course.all.size());
        LinearLayout metrics = add(summary, row(), 14);
        metric(metrics, first + "/" + attempted, "Aciertos al primer intento", pine, 0);
        metric(metrics, String.valueOf(reviewed), "Casos autoevaluados", pine, 7);
        metric(metrics, String.valueOf(review), "Fichas por reforzar", terra, 7);
        text(content, "Cada ficha tiene dos preguntas calificadas y un caso que tú revisas. Los reintentos conservan el primer resultado.", 14, muted, 12);
        second(content, reviewOnly ? "Mostrar todos los módulos" : "Repasar errores y casos pendientes",
            R.drawable.ic_train, () -> { reviewOnly = !reviewOnly; show(STATS); });
        if (reviewOnly) {
            if (review == 0) {
                text(content, "Aún no tienes fichas marcadas para reforzar.", 15, muted, 15);
                primary(content, "Volver a la ruta", R.drawable.ic_home, () -> show(HOME));
            }
            for (Lesson l : course.all) if (progress.review(l)) lessonTile(content, l, STATS);
        } else {
            text(content, "Respuestas por módulo", 22, ink, 20);
            text(content, "Abre un módulo y selecciona el punto para revisar tus respuestas.", 14, muted, 5);
            for (Module m : course.modules) moduleTile(content, m, STATS);
        }
    }

    private void metric(LinearLayout row, String value, String caption, int color, int gap) {
        LinearLayout cell = flex(row, column(), gap);
        center(cell, value, 19, color, 0);
        center(cell, caption, 12, muted, 4);
    }

    private void preferences() {
        text(content, "Ajustes", 27, ink, 9);
        LinearLayout online = panel(content, card, 13);
        text(online, "Tutor y conexiones", 21, ink, 0);
        text(online, coach.ai() ? "IA activa · " + settings.model : "Guía local del curso", 15, pine, 7);
        text(online, "Usa tu modelo compatible con OpenAI para conversar y recibir comentarios sobre tus casos. La voz de Android se puede usar sin clave.", 14, muted, 6);
        primary(online, "Conexiones y claves", R.drawable.ic_shield, this::connections);
        if (settings != null) {
            text(online, storedKeys ? "Claves cifradas en el dispositivo" : "Configuración temporal", 13, muted, 9);
            toggle(online, "Activar servicios configurados", progress.cloud, v -> {
                progress.cloud = v;
                progress.save();
                coach.reset();
                show(SETTINGS);
            });
        }
        LinearLayout voices = panel(content, card, 13);
        text(voices, "Voz y velocidad", 21, ink, 0);
        text(voices, "Ajusta el ritmo y prueba cómo se escucha.", 14, muted, 5);
        speedChoices(add(voices, row(), 9));
        coach.controls(voices, false);
        toggle(voices, "Leer las respuestas del tutor en voz alta", progress.auto, v -> {
            progress.auto = v;
            progress.save();
            if (!v) coach.stop();
        });
        toggle(voices, "Sonidos de práctica", progress.sounds, v -> {
            progress.sounds = v;
            progress.save();
            if (v) chimes.play(440, 660);
        });
        LinearLayout profile = panel(content, card, 13);
        text(profile, "Mi perfil", 21, ink, 0);
        EditText alias = add(profile, input("Apodo opcional", progress.name), 10);
        alias.setFilters(new InputFilter[]{new InputFilter.LengthFilter(32)});
        second(profile, "Guardar apodo", 0, () -> {
            progress.name = alias.getText().toString().trim();
            progress.save();
            toast("Perfil actualizado");
        });
        toggle(profile, "Modo oscuro", progress.dark, value -> theme());
        second(content, "Términos y privacidad", R.drawable.ic_shield, () -> show(TERMS));
        add(content, button("Eliminar mis datos", 0, warm, terra, this::confirmErase), 12);
        center(content, "Voice Tutor ISO   ·   1.0 beta", 12, muted, 15);
    }

    void connections() {
        coach.stop();
        new SettingsDialog(this).show(settings);
    }

    void speedChoices(LinearLayout row) {
        row.removeAllViews();
        for (int i = 0; i < Progress.RATES.length; i++) {
            int n = i;
            boolean active = n == progress.rate;
            Button choice = button(Progress.RATES[n], 0, active ? pine : card,
                active ? onAccent : pine, () -> {
                    progress.rate = n;
                    progress.save();
                    coach.rateChanged();
                    speedChoices(row);
                });
            inset(choice, 1, 7);
            choice.setSelected(active);
            flex(row, choice, n == 0 ? 0 : 5);
        }
    }

    boolean configure(Settings next, boolean persist) {
        try {
            if (next == null) vault.clear();
            else if (persist) vault.save(next);
        } catch (Exception ex) {
            toast(getString(R.string.write_error));
            return false;
        }
        storedKeys = next != null && persist;
        settings = next;
        coach.reset();
        progress.cloud = next != null;
        progress.temporary = next != null && !persist;
        progress.save();
        show(page == CHAT ? CHAT : SETTINGS);
        toast(next == null ? "Claves eliminadas" : "Conexión configurada");
        return true;
    }

    private void confirmErase() {
        new AlertDialog.Builder(this, dark ? android.R.style.Theme_Material_Dialog_Alert
            : android.R.style.Theme_Material_Light_Dialog_Alert)
            .setTitle("¿Eliminar tus datos?")
            .setMessage("Se eliminarán apodo, aceptación, respuestas, progreso y claves de esta app.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Eliminar", (d, w) -> {
                coach.reset();
                vault.clear();
                progress.erase();
                settings = null;
                storedKeys = consent = reviewOnly = false;
                pending = searchTerm = "";
                progress = new Progress(this);
                lesson = course.all.get(0);
                module = lesson.module();
                mapParent = HOME;
                study = new Study(this);
                show(WELCOME);
            }).show();
    }

    void back() {
        switch (page) {
            case TERMS -> show(progress.accepted() ? SETTINGS : WELCOME);
            case MAP -> show(mapParent);
            case BOARD -> show(LESSON);
            case LESSON -> show(MAP);
            case CHAT -> coach.leaveChat();
            case HOME, WELCOME -> finish();
            default -> { searchTerm = ""; show(HOME); }
        }
    }

    @Override public void onBackPressed() {
        if (coach.busy()) coach.stop();
        else back();
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request == 1) coach.permission(results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED);
    }

    void requestMic() { requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1); }

    @Override protected void onStop() {
        coach.stop();
        chimes.stop();
        super.onStop();
    }

    @Override protected void onDestroy() {
        coach.close();
        super.onDestroy();
    }
}
