package dev.voicetutor;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

/** Produce identical phrases to the Android app without requiring the Android SDK. */
public final class ExportCourse {
    public static void main(String[] args) throws Exception {
        Course course = new Course(Files.readString(Path.of("app/src/main/assets/iso27001.txt")));
        if (course.all.size() != 146) throw new IllegalStateException("Revisar el temario");
        Set<String> files = new HashSet<>();
        for (var entry : CourseAudio.scripts(course).entrySet()) {
            String script = Course.spoken(entry.getValue());
            String file = CourseAudio.filename(script);
            if (script.length() < 10 || script.length() > 1700 || !Course.spoken(script).equals(script))
                throw new IllegalStateException("Revisar " + entry.getKey());
            if (files.add(file)) System.out.println(entry.getKey() + "\t" + file + "\t" + script);
        }
    }
}
