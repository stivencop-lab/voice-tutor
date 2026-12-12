package dev.voicetutor;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAlertDialog;

import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalTime;
import java.util.function.Predicate;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "w390dp-h844dp-xhdpi")
public class MainActivityTest {
    private MainActivity activity;

    private View find(View view, Predicate<View> test) {
        if (test.test(view)) return view;
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = find(group.getChildAt(i), test);
                if (child != null) return child;
            }
        }
        return null;
    }

    private void tap(String label) {
        View view =
                find(
                        activity.root,
                        v -> v instanceof TextView t && t.getText().toString().equals(label));
        assertNotNull(label, view);
        while (!view.isClickable() && view.getParent() instanceof View v) view = v;
        assertTrue(label, view.performClick());
    }

    private EditText field() {
        return (EditText) find(activity.root, v -> v instanceof EditText);
    }

    private void enter() {
        assertEquals(MainActivity.Page.WELCOME, activity.page);
        field().setText("Sofía");
        tap("Empezar a aprender");
        assertEquals(MainActivity.Page.WELCOME, activity.page);
        tap("Leer términos y privacidad");
        assertEquals(MainActivity.Page.TERMS, activity.page);
        tap("Volver");
        assertEquals("Sofía", field().getText().toString());
        find(activity.root, v -> v instanceof CheckBox).performClick();
        activity.progress.auto = false;
        activity.progress.sounds = false;
        tap("Empezar a aprender");
        assertEquals(MainActivity.Page.HOME, activity.page);
    }

    private void capture(String name) throws Exception {
        int width = activity.dp(390), height = activity.dp(844);
        View root = activity.root;
        root.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, width, height);
        shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(700));
        root.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, width, height);
        Bitmap image = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        canvas.drawColor(activity.paper);
        root.draw(canvas);
        File dir = new File("build/reports/screens");
        dir.mkdirs();
        try (var out = new FileOutputStream(new File(dir, name + ".png"))) {
            assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, out));
        }
        image.recycle();
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void nativeScreensAndB1Lesson() throws Exception {
        try (var ctrl = Robolectric.buildActivity(MainActivity.class).setup()) {
            activity = ctrl.get();
            capture("welcome");
            enter();
            capture("home");
            activity.updateGreeting(LocalTime.of(8, 0));
            capture("morning");
            activity.updateGreeting(LocalTime.of(14, 0));
            capture("afternoon");
            activity.updateGreeting(LocalTime.of(20, 0));
            capture("night");
            tap("Idiomas");
            capture("languages");
            tap("Inglés de EE. UU.");
            tap("B1");
            capture("map");
            tap("Anécdotas de viaje");
            capture("lesson");
            tap("Ponerme a prueba");
            tap("went");
            tap("Siguiente reto");
            activity.submit("Do");
            assertFalse(activity.study.correct);
            activity.submit("Did");
            tap("Siguiente reto");
            activity.progress.dark = true;
            activity.show(MainActivity.Page.QUIZ);
            capture("aplica");
            activity.submit("went");
            assertFalse(activity.study.correct);
            activity.submit("Did you go to Miami yesterday?");
            assertTrue(activity.study.correct);
            tap("Ver resultado");
            capture("result");
            assertEquals(30, activity.progress.xp());
            assertEquals(7, activity.progress.next(activity.course));
            tap("Conversar");
            capture("chat");
            shadowOf(activity.getApplication())
                    .grantPermissions(android.Manifest.permission.RECORD_AUDIO);
            tap("Hablar");
            shadowOf(android.os.Looper.getMainLooper()).idle();
            var listener =
                    shadowOf(
                            org.robolectric.shadows.ShadowSpeechRecognizer
                                    .getLatestSpeechRecognizer());
            listener.triggerOnReadyForSpeech(new android.os.Bundle());
            listener.triggerOnRmsChanged(8);
            capture("listening");
            tap("Cancelar");
            assertTrue(listener.isDestroyed());
            tap("¿Para qué sirve SQL?");
            assertNotNull(
                    find(
                            activity.root,
                            v ->
                                    v instanceof TextView t
                                            && t.getText().toString().contains("SELECT")));
            tap("Aprender");
            tap("Practicar");
            capture("practice");
            tap("Ajustes");
            capture("settings");
        }
    }

    private void assertGreeting(int hour, int minute, String expected) {
        activity.updateGreeting(LocalTime.of(hour, minute));
        assertNotNull(
                expected,
                find(
                        activity.root,
                        v -> v instanceof TextView t && expected.contentEquals(t.getText())));
    }

    @Test
    public void greetingFollowsLocalTimeAndTheSavedNickname() {
        try (var ctrl = Robolectric.buildActivity(MainActivity.class).setup()) {
            activity = ctrl.get();
            enter();
            assertGreeting(0, 0, "¡Buenas noches, Sofía!");
            assertGreeting(4, 59, "¡Buenas noches, Sofía!");
            assertGreeting(5, 0, "¡Buenos días, Sofía!");
            assertGreeting(11, 59, "¡Buenos días, Sofía!");
            assertGreeting(12, 0, "¡Buenas tardes, Sofía!");
            assertGreeting(17, 59, "¡Buenas tardes, Sofía!");
            assertGreeting(18, 0, "¡Buenas noches, Sofía!");
            assertGreeting(23, 59, "¡Buenas noches, Sofía!");
            tap("Ajustes");
            field().setText("Álex");
            tap("Actualizar apodo");
            tap("Aprender");
            assertGreeting(19, 0, "¡Buenas noches, Álex!");
            assertEquals("Álex", new Progress(activity).name);
            // Resuming after a long background period must restore the actual local greeting.
            int hour = LocalTime.now().getHour();
            activity.updateGreeting(LocalTime.of((hour + 12) % 24, 0));
            ctrl.pause().resume();
            String greeting =
                    hour < 5 || hour >= 18
                            ? "Buenas noches"
                            : hour < 12 ? "Buenos días" : "Buenas tardes";
            String expected = "¡" + greeting + ", Álex!";
            assertNotNull(
                    find(
                            activity.root,
                            v -> v instanceof TextView t && expected.contentEquals(t.getText())));
        }
    }

    @Test
    public void automaticPaceAndManualSpeedsSurviveReloads() {
        try (var ctrl = Robolectric.buildActivity(MainActivity.class).setup()) {
            activity = ctrl.get();
            enter();
            Course.Level beginner = activity.courses.get(0).level(0);
            Course.Level advanced = activity.courses.get(0).level(10);
            assertEquals(Progress.VoiceRate.AUTO, activity.progress.rate);
            assertEquals(1.08f, activity.progress.rate.forLevel(beginner), .001f);
            assertEquals(1.15f, activity.progress.rate.forLevel(advanced), .001f);
            assertTrue(beginner.guidance().contains("paso a paso"));
            for (Course c : activity.courses) {
                for (Course.Level l : c.levels) {
                    assertTrue(l.automaticRate() >= 1.08f && l.automaticRate() <= 1.15f);
                }
            }
            tap("Ajustes");
            tap("1,2×");
            assertEquals(1.2f, new Progress(activity).rate.forLevel(beginner), .001f);
            assertEquals(1.2f, new Progress(activity).rate.forLevel(advanced), .001f);
            tap("1×");
            assertEquals(1f, new Progress(activity).rate.forLevel(beginner), .001f);
            tap("0,8×");
            assertEquals(.8f, new Progress(activity).rate.forLevel(advanced), .001f);
            tap("Auto");
            assertEquals(Progress.VoiceRate.AUTO, new Progress(activity).rate);
        }
    }

    @Test
    public void upgradesReplaceTheFormerDefaultAndKeepManualOverrides() {
        try (var ctrl = Robolectric.buildActivity(MainActivity.class).setup()) {
            activity = ctrl.get();
            var prefs = activity.getSharedPreferences("milo", 0);
            prefs.edit().putFloat("rate", 1f).apply();
            assertEquals(Progress.VoiceRate.AUTO, new Progress(activity).rate);
            prefs.edit().putFloat("rate", .8f).apply();
            assertEquals(Progress.VoiceRate.SLOW, new Progress(activity).rate);
            prefs.edit().putFloat("rate", 1.2f).apply();
            assertEquals(Progress.VoiceRate.FAST, new Progress(activity).rate);
        }
    }

    @Test
    public void onlyAsksOnDemandAndCanUseOneTemporaryKey() {
        try (var ctrl = Robolectric.buildActivity(MainActivity.class).setup()) {
            activity = ctrl.get();
            enter();
            assertNull(shadowOf(activity).getLastRequestedPermission());
            tap("Hablar");
            assertNotNull(shadowOf(activity).getLastRequestedPermission());
            activity.onRequestPermissionsResult(
                    1,
                    new String[] {android.Manifest.permission.RECORD_AUDIO},
                    new int[] {PackageManager.PERMISSION_DENIED});
            assertNotNull(field());
            tap("Ajustes");
            tap("Conexiones y claves");
            AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
            View content = shadowOf(dialog).getView();
            RadioGroup voices = (RadioGroup) find(content, v -> v instanceof RadioGroup);
            assertEquals(3, voices.getChildCount());
            assertTrue(((CheckBox) find(content, v -> v instanceof CheckBox)).isChecked());
            assertEquals(Settings.MILO, voices.getChildAt(0).getTag());
            ((EditText) find(content, v -> v instanceof EditText)).setText("mock-dg");
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            assertFalse(dialog.isShowing());
            assertTrue(activity.progress.cloud);
            assertFalse(activity.settings.hasChat());
            assertFalse(activity.getSharedPreferences("settings", 0).contains("data"));
        }
    }

    @Test
    public void allTasksAndReviewsAreSolvableAndNeverDuplicatePoints() {
        try (var ctrl = Robolectric.buildActivity(MainActivity.class).setup()) {
            activity = ctrl.get();
            Progress p = activity.progress;
            assertEquals(9, activity.courses.size());
            for (Course c : activity.courses) {
                assertEquals(2 * c.levels.size(), c.units.size());
                for (int i = 0; i < c.units.size(); i++) {
                    assertTrue(p.unlocked(c, i));
                    Study s = Study.lesson(c, i, p);
                    for (int n = 0; n < 3; n++) {
                        assertFalse(c.accepts(s.number(), ""));
                        if (n == 0)
                            assertTrue(
                                    s.options.stream().anyMatch(opt -> c.accepts(s.number(), opt)));
                        else assertTrue(s.options.isEmpty());
                        assertTrue(s.answer(s.task().model(), p));
                        assertFalse(s.answer(s.task().model(), p));
                        s.next();
                    }
                    assertEquals(30, s.earned);
                }
                Study practice = Study.practice(c, 0, p);
                int missed = practice.number();
                assertFalse(practice.answer("wrong answer", p));
                for (int i = 0; i < 6; i++) {
                    assertTrue(practice.answer(practice.task().model(), p));
                    practice.next();
                }
                assertEquals(5, practice.score);
                assertTrue(practice.options.isEmpty());
                assertEquals(missed, practice.number());
                assertTrue(p.missed(c, missed));
                assertTrue(practice.answer(practice.task().model(), p));
                assertFalse(p.missed(c, missed));
                assertEquals(0, practice.earned);
            }
            assertEquals(1800, new Progress(activity).xp());
            Course sql = activity.courses.get(5);
            assertTrue(sql.accepts(2, "select email from clientes;"));
            assertFalse(sql.accepts(2, "selectemailfromclientes"));
            assertFalse(sql.accepts(2, "select * from clientes"));
            assertFalse(activity.courses.get(6).accepts(8, "if puntos = 10:"));
        }
    }

    @Test
    public void dictationRevisitsErrorsWithoutChangingLessonProgress() {
        try (var ctrl = Robolectric.buildActivity(MainActivity.class).setup()) {
            activity = ctrl.get();
            for (Course c : activity.courses) {
                if (!c.category.equals("Idiomas")) continue;
                Study study = Study.dictation(c, 0);
                String phrase = study.task().model();
                assertTrue(study.options.isEmpty());
                assertFalse(study.answer("wrong answer", activity.progress));
                assertTrue(study.answer(phrase, activity.progress));
                study.next();
                assertTrue(study.answer(study.task().model(), activity.progress));
                study.next();
                assertEquals(phrase, study.task().model());
                assertEquals(1, study.score);
                assertTrue(study.last());
                assertEquals(0, activity.progress.xp());
            }
        }
    }

    @Test
    public void upgradingDoesNotCreditTheNewTasksOrReuseConsent() throws Exception {
        try (var ctrl = Robolectric.buildActivity(MainActivity.class).setup()) {
            activity = ctrl.get();
            activity.getSharedPreferences("milo", 0).edit().clear().commit();
            Progress p = new Progress(activity);
            p.importBeta(
                    new JSONObject(
                            "{\"name\":\"Luz\",\"solved\":{\"en\":[12,13,12,90]},\"start\":{\"en\":3}}"),
                    activity.courses);
            p = new Progress(activity);
            assertEquals(20, p.xp());
            assertFalse(p.accepted());
            assertEquals("Luz", p.name);
            assertEquals(20, Study.lesson(activity.courses.get(0), 6, p).number());
            p.erase();
            assertEquals(0, new Progress(activity).xp());
        }
    }
}
