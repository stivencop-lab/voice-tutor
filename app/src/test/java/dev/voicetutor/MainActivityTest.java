package dev.voicetutor;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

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
        tap("Empezar el curso");
        assertEquals(MainActivity.Page.WELCOME, activity.page);
        tap("Leer términos y privacidad");
        assertEquals(MainActivity.Page.TERMS, activity.page);
        activity.back();
        assertEquals("Sofía", field().getText().toString());
        find(activity.root, v -> v instanceof CheckBox).performClick();
        activity.progress.auto = false;
        activity.progress.sounds = false;
        tap("Empezar el curso");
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

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void firstPointAndAnswerBoard() throws Exception {
        try (var ctrl = Robolectric.buildActivity(MainActivity.class).setup()) {
            activity = ctrl.get();
            capture("welcome");
            enter();
            capture("home");
            tap("Comenzar en 0.1");
            assertEquals("0.1", activity.lesson.id());
            capture("lesson");
            tap("Escuchar lección");
            assertTrue(activity.coach.busy());
            tap("Pausar");
            assertFalse(activity.coach.busy());
            tap("Retomar bloque");
            assertTrue(activity.coach.busy());
            tap("Pausar");
            tap("1,1×");
            assertEquals(2, activity.progress.rate);
            tap("Resolver actividades");
            capture("board");
            tap(activity.lesson.wrong());
            assertTrue(activity.progress.review(activity.lesson));
            tap("Volver a intentar");
            tap(activity.lesson.right());
            assertFalse(activity.progress.review(activity.lesson));
            assertEquals(-1, activity.progress.first(activity.lesson, 0));
            assertEquals(2, activity.progress.attempts(activity.lesson, 0));
            tap("Siguiente actividad");
            tap(activity.lesson.evidence());
            tap("Siguiente actividad");
            capture("case");
            field().setText("La disponibilidad se perdió. Verificaría la continuidad.");
            tap("Comparar con la guía");
            tap("Lo pude resolver");
            assertEquals(3, activity.progress.count(activity.lesson));
            assertEquals("0.2", activity.progress.resume(activity.course).id());
            Progress again = new Progress(activity);
            assertEquals(3, again.count(activity.lesson));
            assertTrue(again.note(activity.lesson).contains("disponibilidad"));
            tap("Tablero");
            capture("results");
            assertEquals(0, activity.scroll.getScrollY());
            tap("Ruta");
            field().setText("A.8.13");
            tap("Copias de seguridad y restauración");
            assertEquals("A.8.13", activity.lesson.id());
            tap("Preguntar sobre este punto");
            tap("¿Qué evidencia pediría?");
            assertNotNull(find(activity.root, v -> v instanceof TextView t
                    && t.getText().toString().contains("informe de restauración")));
            capture("chat");
            tap("Volver a Control A.8.13");
            assertEquals(MainActivity.Page.LESSON, activity.page);
            tap("Ajustes");
            capture("settings");
            CheckBox dark = (CheckBox) find(activity.root, v -> v instanceof CheckBox c
                    && c.getText().toString().equals("Modo oscuro"));
            assertNotNull(dark);
            dark.performClick();
            assertTrue(activity.progress.dark);
            assertTrue(activity.dark);
            capture("dark");
        }
    }

    @Test public void allPointsAreSearchableAndNarrated() {
        try (var ctrl = Robolectric.buildActivity(MainActivity.class).setup()) {
            Course course = ctrl.get().course;
            assertEquals(146, course.all.size());
            assertEquals(14, course.modules.size());
            assertEquals(93, course.all.stream().filter(Course.Lesson::control).count());
            for (Course.Lesson l : course.all) {
                assertSame(l, course.search(l.id(), 2).get(0));
                assertNotEquals(l.right(), l.wrong());
                assertNotEquals(l.evidence(), course.alternative(l).evidence());
                assertTrue(l.ntc().length() > 0);
                assertEquals(l.id().equals("B"), l.iso().isEmpty());
                assertEquals(3, l.steps().length);
                assertTrue(l.task().length() > 30);
                assertTrue(l.solution().length() > 30);
                for (String block : l.narration()) {
                    assertTrue(Course.spoken(block).length() < 1800);
                    assertTrue(block.length() > 30);
                }
            }
            assertEquals("0.1", course.search("¿Qué es un SGSI?", 1).get(0).id());
            assertEquals("6.1.3", course.search("declaración de aplicabilidad", 1).get(0).id());
            assertEquals("8.2", course.search("Numeral 8.2", 1).get(0).id());
            assertEquals("A.8.2", course.search("Control 8.2", 1).get(0).id());
            assertEquals("A.8.13", course.search("copias de seguridad", 1).get(0).id());
            assertEquals("0.1", course.search("numeral cero punto uno", 1).get(0).id());
            assertEquals("A.8.13", course.search("control A ocho punto trece", 1).get(0).id());
            assertEquals("A.8.34", course.search("control ocho punto treinta y cuatro", 1).get(0).id());
            assertEquals("A.8.13", course.references("¿Qué evidencia pediría?", course.get("A.8.13")).get(0).id());
            assertEquals("A.5.18", course.references("Retirar accesos", course.get("0.1")).get(0).id());
            assertEquals(2, course.references("Compara 6.1.2 y 8.2", null).size());
            assertTrue(Course.local("Compara 6.1.2 y 8.2", course.references("6.1.2 y 8.2", null)).contains("8.2"));
            assertTrue(Course.spoken("A.8.13").contains("8 punto 13"));
            assertTrue(Course.local("consulta", java.util.List.of()).contains("No encontré"));
        }
    }

    @Test public void androidVoiceIndependentOfChatAndPermissionCanBeCancelled() {
        try (var ctrl = Robolectric.buildActivity(MainActivity.class).setup()) {
            activity = ctrl.get();
            enter();
            assertTrue(activity.greeting(LocalTime.of(7,0)).contains("Buenos días"));
            assertTrue(activity.greeting(LocalTime.of(17,59)).contains("Buenas tardes"));
            assertTrue(activity.greeting(LocalTime.of(23,0)).contains("Buenas noches"));
            tap("Tutor");
            shadowOf(activity.getApplication()).grantPermissions(android.Manifest.permission.RECORD_AUDIO);
            tap("Preguntar por voz");
            shadowOf(android.os.Looper.getMainLooper()).idle();
            var listener = shadowOf(org.robolectric.shadows.ShadowSpeechRecognizer.getLatestSpeechRecognizer());
            listener.triggerOnReadyForSpeech(new android.os.Bundle());
            tap("Cancelar");
            assertTrue(listener.isDestroyed());
            var s = new Settings("https://example.org/v1", "model", "test", "", "", Settings.DEVICE);
            assertTrue(activity.configure(s, false));
            assertTrue(activity.coach.ai());
            assertFalse(s.onlineVoice());
            assertFalse(s.useRecorder());
            assertFalse(new Progress(activity).cloud);
            assertTrue(activity.configure(null, false));
            assertFalse(activity.coach.ai());
        }
    }

    @Test public void originalAndAnnexProgressRemainSeparate() {
        try (var ctrl = Robolectric.buildActivity(MainActivity.class).setup()) {
            activity = ctrl.get();
            enter();
            Course c = activity.course;
            Progress p = activity.progress;
            p.grade(c.get("8.2"), 0, false);
            assertTrue(p.review(c.get("8.2")));
            assertFalse(p.review(c.get("A.8.2")));
            p.write(c.get("0.1"), "respuesta");
            p.grade(c.get("0.1"), 2, true);
            assertEquals(0, p.first(c.get("0.1"), 2));
            p.write(c.get("0.1"), "cambio");
            assertEquals(0, p.count(c.get("0.1")));
            p.erase();
            assertTrue(new Progress(activity).note(c.get("0.1")).isEmpty());
        }
    }
}
