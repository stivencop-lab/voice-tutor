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
            assertEquals(1, activity.progress.rate);
            assertEquals(1.2f, Progress.SPEEDS[activity.progress.rate], 0.001f);
            capture("lesson");
            tap("Escuchar");
            assertTrue(activity.coach.busy());
            // Plays lesson script directly without nagging intro
            assertFalse(activity.coach.lastSpoken().contains("Toca Hablar"));
            assertTrue(activity.coach.lastSpoken().contains("Numeral 0 punto 1"));
            // Live speed toggle in lesson header without stopping playback
            tap("1,2×");
            assertEquals(2, activity.progress.rate);
            assertTrue(activity.coach.busy());
            tap("Pausar");
            assertFalse(activity.coach.busy());
            tap("Retomar");
            assertTrue(activity.coach.busy());
            tap("Pausar");
            tap("Detallada");
            assertEquals(1, activity.guide.depth);
            assertTrue(activity.guide.expanded);
            capture("detail");
            tap("Más a fondo");
            assertEquals(2, activity.guide.depth);
            capture("deep");
            tap("Resumen");
            assertEquals(0, activity.guide.depth);
            tap("Pasos");
            capture("steps");
            tap("Ejemplo");
            capture("example");
            tap("Reto");
            capture("challenge");
            tap("Practicar · 0/3");
            assertEquals("", activity.study.voiceHint());
            assertNull(find(activity.root, v -> v instanceof TextView t
                    && t.getText().toString().contains("Toca Responder")));
            capture("board");
            tap(activity.lesson.wrong());
            assertTrue(activity.progress.review(activity.lesson));
            tap("Reintentar");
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
            tap("Preguntar");
            tap("¿Qué evidencia pediría?");
            assertNotNull(find(activity.root, v -> v instanceof TextView t
                    && t.getText().toString().contains("informe de restauración")));
            capture("chat");
            activity.back();
            assertEquals(MainActivity.Page.LESSON, activity.page);
            tap("Ajustes");
            capture("settings");
            tap("Guía de voz");
            capture("voice");
            tap("Escuchar guía");
            assertTrue(activity.coach.busy());
            tap("Detener");
            tap("1,5×");
            assertEquals(3, activity.progress.rate);
            tap("Volver");
            assertEquals(MainActivity.Page.SETTINGS, activity.page);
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
                assertNotNull(course.get(l.related()));
                assertNotEquals(l.id(), l.related());
                assertTrue(l.keyIdea().length() >= 30);
                assertTrue(l.insight().length() >= 50);
                assertTrue(Course.spoken(CourseAudio.detail(l)).length() < 1800);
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
            tap("Voz");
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

    private void say(String button, String phrase) {
        tap(button);
        shadowOf(android.os.Looper.getMainLooper()).idle();
        var listener = shadowOf(org.robolectric.shadows.ShadowSpeechRecognizer.getLatestSpeechRecognizer());
        android.os.Bundle results = new android.os.Bundle();
        listener.triggerOnReadyForSpeech(results);
        results.putStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION,
                new java.util.ArrayList<>(java.util.Collections.singletonList(phrase)));
        listener.triggerOnResults(results);
        assertTrue(listener.isDestroyed());
    }

    @Test public void guidedVoiceAndAnswerBoardRespectContext() {
        try (var ctrl = Robolectric.buildActivity(MainActivity.class).setup()) {
            activity = ctrl.get();
            enter();
            shadowOf(activity.getApplication()).grantPermissions(android.Manifest.permission.RECORD_AUDIO);
            tap("Comenzar en 0.1");
            say("Hablar", "Milo, siga por favor.");
            assertEquals(1, activity.guide.index());
            say("Hablar", "Más despacio");
            assertEquals(0, activity.progress.rate);
            assertEquals(1, activity.guide.index());
            say("Hablar", "Dame un ejemplo");
            assertEquals(2, new Progress(activity).section(activity.lesson));
            say("Hablar", "¿Qué evidencia pediría?");
            assertEquals(MainActivity.Page.CHAT, activity.page);
            assertNotNull(find(activity.root, v -> v instanceof TextView t
                    && t.getText().toString().contains(activity.lesson.evidence())));
            say("Voz", "siga");
            assertEquals(3, activity.guide.index());
            say("Hablar", "Profundiza");
            assertEquals(1, activity.guide.depth);
            assertTrue(activity.guide.expanded);
            assertEquals(0, activity.guide.index());
            say("Hablar", "Profundiza");
            assertEquals(2, activity.guide.depth);
            say("Hablar", "practicar");
            assertEquals(MainActivity.Page.BOARD, activity.page);
            say("Responder", "¿Uno o dos?");
            assertEquals(0, activity.progress.attempts(activity.lesson, 0));
            View first = find(activity.root, v -> v.getContentDescription() != null
                    && v.getContentDescription().toString().startsWith("Opción 1."));
            assertNotNull(first);
            boolean right = first.getContentDescription().toString().contains(activity.lesson.right());
            say("Responder", right ? "La primera" : "Opción dos");
            assertEquals(1, activity.progress.first(activity.lesson, 0));
            activity.study.heard("dos");
            assertEquals(1, activity.progress.attempts(activity.lesson, 0));
            say("Hablar", "siga");
            assertEquals(1, activity.study.part);
            tap("Caso");
            activity.study.read();
            assertFalse(activity.coach.lastSpoken().contains("Dictar respuesta"));
            say("Dictar", "Siga");
            assertEquals("Siga", field().getText().toString());
            assertEquals(2, activity.study.part);
            assertEquals(0, activity.progress.status(activity.lesson, 2));
        }
    }

    @Test public void lessonVoicePackCoversAllPartsIndependentlyOfChatKeys() {
        try (var ctrl = Robolectric.buildActivity(MainActivity.class).setup()) {
            activity = ctrl.get();
            var lines = CourseAudio.scripts(activity.course);
            assertEquals(736, lines.size());
            int bytes = 0;
            java.util.Set<String> names = new java.util.HashSet<>();
            for (String script : lines.values()) {
                bytes += Course.spoken(script).getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
                assertTrue(names.add(CourseAudio.filename(script)));
                assertEquals(CourseAudio.filename(script), CourseAudio.filename(Course.spoken(script)));
            }
            assertTrue(bytes <= 166666);
            assertFalse(activity.coach.ai());
            assertFalse(activity.progress.transcribe);
            if (activity.coach.hasCourseAudio()) {
                for (String file : names) {
                    try (var fd = activity.getAssets().openFd(CourseAudio.DIR + "/" + file)) {
                        assertTrue(fd.getLength() > 2400);
                    } catch (java.io.IOException e) { fail(file); }
                }
            }
        }
    }

    @Test public void voiceCommandsAreExactAndScoped() {
        assertEquals(VoiceCommands.NEXT, VoiceCommands.parse("Continúa."));
        assertEquals(VoiceCommands.REPEAT, VoiceCommands.parse("¡Milo, repita!"));
        assertEquals(VoiceCommands.QUESTION, VoiceCommands.parse("¿Por qué pide que siga el procedimiento?"));
        assertEquals(VoiceCommands.QUESTION, VoiceCommands.parse("¿Qué es la disponibilidad?"));
        assertEquals(VoiceCommands.QUESTION, VoiceCommands.parse("Dame un ejemplo de A.5.9"));
        assertEquals(0, VoiceCommands.choice("opción uno o dos"));
        assertEquals(2, VoiceCommands.choice("elijo la opción 2"));
        assertEquals(1, VoiceCommands.choice("la primera opción"));
        assertEquals("https://example.org/v1", Settings.endpoint("https://example.org/v1/chat/completions/"));
        assertEquals("https://example.org/v1", Settings.endpoint("https://example.org/v1/"));
        assertEquals(VoiceCommands.RETURN, VoiceCommands.parse("volver al tablero"));
        assertEquals(VoiceCommands.LIVE, VoiceCommands.parse("Voz en vivo"));
        assertEquals(VoiceCommands.STOP, VoiceCommands.parse("salir de voz en vivo"));
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void multiTurnConversationAndLiveVoiceWorkCleanly() throws Exception {
        try (var ctrl = Robolectric.buildActivity(MainActivity.class).setup()) {
            activity = ctrl.get();
            enter();
            shadowOf(activity.getApplication()).grantPermissions(android.Manifest.permission.RECORD_AUDIO);

            // Focus lesson is preserved even on broad follow-up questions
            Course c = activity.course;
            var refs = c.references("¿Cómo aplico la política en un proveedor externo de nube?", c.get("0.1"));
            assertTrue(refs.contains(c.get("0.1")));
            assertEquals("0.1", c.references("Hazme una pregunta sobre este tema", c.get("0.1")).get(0).id());

            // Interact with board feedback -> discuss in chat -> collapsible multi-turn history -> return to board by voice
            tap("Comenzar en 0.1");
            tap("Practicar · 0/3");
            tap(activity.lesson.wrong());
            tap("Preguntar");
            assertEquals(MainActivity.Page.CHAT, activity.page);
            tap("Preguntar");
            tap("Dame otro ejemplo");
            tap("Anteriores (1)");
            assertNotNull(find(activity.root, v -> v instanceof TextView t
                    && t.getText().toString().equals("Ocultar anteriores")));
            say("Voz", "volver al tablero");
            assertEquals(MainActivity.Page.BOARD, activity.page);

            // Live voice mode: launch from lesson, speak question, verify live panel & voice exit
            activity.back();
            assertEquals(MainActivity.Page.LESSON, activity.page);
            tap("En vivo");
            shadowOf(android.os.Looper.getMainLooper()).idle();
            assertEquals(MainActivity.Page.CHAT, activity.page);
            assertTrue(activity.coach.isLive());
            assertNull(find(activity.root, v -> v instanceof TextView t
                    && t.getText().toString().contains("Di «salir»")));
            var listener = shadowOf(org.robolectric.shadows.ShadowSpeechRecognizer.getLatestSpeechRecognizer());
            android.os.Bundle results = new android.os.Bundle();
            listener.triggerOnReadyForSpeech(results);
            capture("live");
            results.putStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION,
                    new java.util.ArrayList<>(java.util.Collections.singletonList("¿Qué evidencia pediría?")));
            listener.triggerOnResults(results);
            shadowOf(android.os.Looper.getMainLooper()).idle();
            assertTrue(activity.coach.isLive());
            assertNotNull(find(activity.root, v -> v instanceof TextView t
                    && t.getText().toString().contains(activity.lesson.evidence())));
            // Barge-in while Milo speaks or is idle -> say "salir" exits live mode cleanly
            say(activity.coach.busy() ? "Interrumpir" : "Hablar", "salir");
            assertFalse(activity.coach.isLive());

            // Custom AI + Deepgram key together expose AI test button and Deepgram STT toggle
            var custom = new Settings("https://custom.ai.example/v1", "custom-model", "ai-key", "dg-key", "", Settings.DEVICE);
            assertTrue(activity.configure(custom, false));
            tap("Ajustes");
            assertEquals(MainActivity.Page.SETTINGS, activity.page);
            assertNotNull(find(activity.root, v -> v instanceof TextView t
                    && t.getText().toString().equals("Probar conexión IA")));
            assertNotNull(find(activity.root, v -> v instanceof CheckBox cb
                    && cb.getText().toString().contains("Transcribir el chat con Deepgram")));
        }
    }
}
