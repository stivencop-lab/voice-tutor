package dev.voicetutor;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Course {
    record Level(String code, String title) {
        float automaticRate() {
            return switch (code) {
                case "A1", "A1+", "N1" -> 1.08f;
                case "A2", "N2", "B1" -> 1.12f;
                default -> 1.15f;
            };
        }

        String guidance() {
            return switch (code) {
                case "A1", "A1+", "N1" ->
                        "Ve paso a paso. Define cada término nuevo con un ejemplo muy corto.";
                case "A2", "N2" -> "Guía con un ejemplo y deja un paso para el estudiante.";
                case "B1" ->
                        "Simula una situación cotidiana. Pide una frase completa y corrige un"
                            + " error.";
                default ->
                        "Plantea un caso real. Pide justificar la respuesta y ofrece una corrección"
                            + " precisa.";
            };
        }
    }

    record Task(String prompt, List<String> answers, List<String> options, String hint) {
        String model() {
            return answers.get(0);
        }
    }

    record Unit(String title, String info, String example, List<String> vocab, List<Task> tasks) {}

    final String id, name, desc, category, lang;
    final List<Level> levels = new ArrayList<>();
    final List<Unit> units = new ArrayList<>();

    private Course(JSONObject json) throws JSONException {
        id = json.getString("id");
        name = json.getString("name");
        category = json.getString("cat");
        desc = json.getString("desc");
        lang = json.getString("lang");
        JSONArray data = json.getJSONArray("levels");
        for (int i = 0; i < data.length(); i++) {
            JSONObject level = data.getJSONObject(i);
            levels.add(new Level(level.getString("code"), level.getString("name")));
        }
        data = json.getJSONArray("units");
        for (int i = 0; i < data.length(); i++) {
            JSONObject unit = data.getJSONObject(i);
            JSONArray challenges = unit.getJSONArray("tasks");
            List<Task> tasks = new ArrayList<>();
            for (int j = 0; j < challenges.length(); j++) {
                JSONObject t = challenges.getJSONObject(j);
                tasks.add(
                        new Task(
                                t.getString("prompt"),
                                strings(t.getJSONArray("answers")),
                                strings(t.optJSONArray("options")),
                                t.optString("hint")));
            }
            units.add(
                    new Unit(
                            unit.getString("title"),
                            unit.getString("info"),
                            unit.getString("example"),
                            strings(unit.getJSONArray("vocab")),
                            tasks));
        }
    }

    Level level(int unit) {
        return levels.get(unit / 2);
    }

    Task task(int number) {
        return units.get(number / 3).tasks.get(number % 3);
    }

    int size() {
        return units.size() * 3;
    }

    private static List<String> strings(JSONArray array) throws JSONException {
        List<String> values = new ArrayList<>();
        if (array != null) for (int i = 0; i < array.length(); i++) values.add(array.getString(i));
        return values;
    }

    static String asset(Context context, String name) {
        try (InputStream stream = context.getAssets().open(name);
                ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int n;
            while ((n = stream.read(buffer)) != -1) bytes.write(buffer, 0, n);
            return bytes.toString(StandardCharsets.UTF_8.name());
        } catch (IOException error) {
            throw new IllegalStateException(name, error);
        }
    }

    static List<Course> load(Context context) {
        try {
            JSONArray json = new JSONArray(asset(context, "courses.json"));
            List<Course> courses = new ArrayList<>();
            for (int i = 0; i < json.length(); i++) courses.add(new Course(json.getJSONObject(i)));
            return courses;
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
    }

    boolean matchesExample(int unit, String text) {
        return !text.trim().isEmpty()
                && normalize(text, unit * 3).equals(normalize(units.get(unit).example, unit * 3));
    }

    boolean accepts(int number, String answer) {
        if (answer.trim().isEmpty()) return false;
        String value = normalize(answer, number);
        for (String candidate : task(number).answers) {
            if (normalize(candidate, number).equals(value)) return true;
        }
        return false;
    }

    // Preserve identifiers, operators and string literals. Never execute learner input.
    private static final Pattern TOKENS =
            Pattern.compile("\"[^\"]*\"|'[^']*'|[\\p{L}0-9_]+|==|!=|<=|>=|\\*\\*|\\S");

    private String normalize(String text, int number) {
        text =
                Normalizer.normalize(text.trim(), Normalizer.Form.NFKC)
                        .replace('’', '\'')
                        .replace('‘', '\'')
                        .replace('“', '"')
                        .replace('”', '"')
                        .replace('−', '-');
        if ((id.equals("py") || id.equals("sql")) && number % 3 == 2) {
            boolean sql = id.equals("sql");
            if (sql) text = text.replaceFirst(";$", "").toLowerCase(Locale.ROOT);
            Matcher matcher = TOKENS.matcher(text);
            StringBuilder key = new StringBuilder();
            while (matcher.find()) key.append(matcher.group()).append('\n');
            return key.toString();
        }
        String value =
                Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                        .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                        .replaceAll("[¿¡!?、。'.,;:]", "")
                        .replaceAll("\\s+", " ")
                        .trim();
        return id.equals("ja") ? value.replace(" ", "") : value;
    }

    String clue(int n) {
        Task t = task(n);
        if (!t.hint.isEmpty()) return t.hint;
        if (t.model().length() < 2)
            return "Usa el ejemplo para identificar qué cambia en este caso.";
        return "Empieza con «" + t.model().substring(0, 1) + "». Busca la idea en la explicación.";
    }

    int icon() {
        return switch (id) {
            case "en" -> R.drawable.flag_en;
            case "de" -> R.drawable.flag_de;
            case "fr" -> R.drawable.flag_fr;
            case "pt" -> R.drawable.flag_pt;
            case "ja" -> R.drawable.flag_ja;
            case "sql" -> R.drawable.ic_sql;
            case "py" -> R.drawable.ic_py;
            case "math" -> R.drawable.ic_math;
            default -> R.drawable.ic_fin;
        };
    }

    List<Integer> practice(int level) {
        List<Integer> tasks = new ArrayList<>();
        for (int i = 0; i < 6; i++) tasks.add(level * 6 + i);
        Collections.shuffle(tasks);
        return tasks;
    }
}
