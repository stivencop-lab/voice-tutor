package dev.voicetutor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Shared by the Android player and the recording job. A changed sentence cannot play a stale clip. */
final class CourseAudio {
    static final String DIR = "narraciones";
    static final String INTRO = "Soy Milo. Toca Hablar y di siga para avanzar. "
        + "También puedes pedirme un ejemplo o hacer una pregunta.";
    static final String HELP = "Toca Escuchar para oír la parte que ves en pantalla. "
        + "Para hablar conmigo, toca Hablar y espera a que aparezca Te escucho. "
        + "Di siga para avanzar, repita para volver a oír esta parte, o más despacio para cambiar el ritmo. "
        + "Prueba con dame un ejemplo, profundiza o haz una pregunta sobre la lección. "
        + "Toca Hablar cada vez que quieras intervenir. Di practicar para abrir el tablero. "
        + "Allí toca Responder y di opción uno u opción dos. En el caso abierto puedes dictar y corregir tu texto.";
    static final String[] CUES = {
        "Para ir a los pasos, toca Hablar y di siga.",
        "¿Vemos un ejemplo? Toca Hablar y di siga.",
        "Toca Hablar y di siga para ver el reto.",
        "Para practicar, toca Hablar y di siga."
    };

    static String detail(Course.Lesson lesson) {
        return lesson.explanation() + " " + lesson.insight();
    }

    static String filename(String script) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(Course.spoken(script).getBytes(StandardCharsets.UTF_8));
            return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(digest) + ".mp3";
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }

    static Map<String, String> scripts(Course course) {
        Map<String, String> lines = new LinkedHashMap<>();
        lines.put("inicio", INTRO);
        lines.put("guia", HELP);
        for (int i = 0; i < CUES.length; i++) lines.put("pausa-" + i, CUES[i]);
        for (Course.Lesson lesson : course.all) {
            String[] parts = lesson.narration();
            for (int i = 0; i < parts.length; i++) lines.put(lesson.id() + "-" + i, parts[i]);
            lines.put(lesson.id() + "-detalle", detail(lesson));
        }
        return lines;
    }
}
