package dev.voicetutor;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Original study notes. Page numbers refer to the PDF viewer, including the covers. */
final class Course {
    record Module(String id, String title, String description, List<Lesson> lessons) {
        // Each lesson points back to its module. Do not traverse the list for identity.
        @Override public int hashCode() { return id.hashCode(); }
        @Override public boolean equals(Object obj) { return obj instanceof Module m && id.equals(m.id); }
        @Override public String toString() { return id; }
    }
    record Lesson(int index, Module module, String id, String ntc, String iso, String title,
                  String explanation, String example, String evidence, String question,
                  String right, String wrong, String[] steps, String task, String solution) {
        boolean control() { return id.startsWith("A.") && id.lastIndexOf('.') > 1; }

        String kind() {
            if (control()) return "Control";
            if (id.startsWith("A.")) return "Grupo";
            if (id.equals("A") || id.equals("B")) return "Anexo";
            return id.equals("Fuentes") ? "Consulta" : "Numeral";
        }

        String ref() { return id.equals("Fuentes") ? "Fuentes" : kind() + " " + id; }

        String pages() {
            return "ICONTEC · pág. " + ntc + (iso.isEmpty() ? "" : "    /    ISO 2022 · pág. " + iso);
        }

        String reference() { return ref() + "  ·  " + title + "\n" + pages(); }

        String[] narration() {
            return new String[]{
                ref() + ". " + title + ". " + explanation,
                "Para llevarlo a la práctica. " + String.join(" ", steps),
                "Veamos un ejemplo. " + example,
                "Una evidencia posible. " + evidence + " Ahora piensa en esta pregunta. " + question
            };
        }

        String context() {
            return reference() + "\n" + explanation + "\nGuía de aplicación. " + String.join(" ", steps)
                    + "\nEjemplo ficticio. " + example + "\nEvidencia ilustrativa. " + evidence;
        }
    }

    final List<Module> modules = new ArrayList<>();
    final List<Lesson> all = new ArrayList<>();
    final Map<String, Lesson> byId = new LinkedHashMap<>();
    private final Map<Lesson, String[]> index = new HashMap<>();

    Course(String content) {
        Module group = null;
        for (String row : content.split("\\r?\\n")) {
            if (row.trim().isEmpty()) continue;
            String[] p = row.split("\\|", -1);
            if (row.startsWith("@") && p.length == 3) {
                group = new Module(p[0].substring(1), p[1], p[2], new ArrayList<>());
                modules.add(group);
                continue;
            }
            if (group == null || p.length != 15 || byId.containsKey(p[0]))
                throw new IllegalArgumentException("Ficha inválida " + p[0]);
            Lesson l = new Lesson(all.size(), group, p[0], p[1], p[2], p[3], p[4], p[5],
                    p[6], p[7], p[8], p[9], Arrays.copyOfRange(p, 10, 13), p[13], p[14]);
            group.lessons.add(l);
            byId.put(l.id, l);
            all.add(l);
            index.put(l, new String[] {clean(l.title), clean(l.explanation),
                    clean(l.example + " " + l.evidence + " " + l.task + " " + String.join(" ", l.steps))});
        }
        if (all.isEmpty()) throw new IllegalArgumentException("Falta el temario.");
    }

    Lesson get(String id) { return byId.get(id); }

    Lesson adjacent(Lesson l, int offset) {
        int i = l.index + offset;
        return i >= 0 && i < all.size() ? all.get(i) : null;
    }

    // Contrast evidence with examples from a different topic. Do not use the quiz answer as context.
    Lesson alternative(Lesson l) {
        return all.get((l.index + 37) % all.size());
    }

    static String clean(String s) {
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replaceAll("[^a-z0-9]+", " ").trim();
    }

    private static final Pattern REFS = Pattern.compile(
        "(?<![\\p{L}\\d.])(?:(?:anexo\\s+)?(a)\\s*[.\\- ]?\\s*|(?:control(?:es)?\\s+)(?:a\\s*\\.?\\s*)?)?"
        + "(10|[0-9])(?:[.,](\\d{1,2}))?(?:[.,](\\d{1,2}))?(?!\\d|[.,]\\d)");
    private static final String STOP = " que por como con del para una son cual cuales cuando quien donde"
        + " hay debo puede quiero sobre dime das dar dame mas del los las un este esta eso esos sus otro mi"
        + " explica explicame puedes explicas necesito seria tiene pedir pido sirve ejemplo caso ejemplo"
        + " ejemplo ejemplos practica practico evidencia evidencias podria tema numeral norma iso 27001 2022"
        + " significa material ayuda aqui anterior entiendo hacer datosreales favor aplico aplicar ";
    private List<Lesson> explicit(String text) {
        List<Lesson> hits = new ArrayList<>();
        String lower = text.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+punto\\s+", ".");
        Matcher match = REFS.matcher(lower);
        while (match.find()) {
            String prefix = match.group().matches("^(a|control).*") ? "A." : "";
            if (match.group(3) == null && prefix.isEmpty()
                    && !lower.matches(".*(cap[ií]tulo|numeral|punto|cl[aá]usula|apartado)\\s*"
                    + match.group(2) + "\\b.*") && !lower.equals(match.group())) continue;
            String key = prefix + match.group(2) + (match.group(3) == null ? "" : "." + match.group(3))
                    + (match.group(4) == null ? "" : "." + match.group(4));
            Lesson l = get(key);
            if (l == null && prefix.isEmpty() && match.group(3) != null) l = get("A." + key);
            if (l != null && !hits.contains(l)) hits.add(l);
        }
        return hits;
    }

    private static String topic(String s) {
        if (s.contains("teletrabajo")) return "A.6.7";
        if (s.contains("contrasena")) return "A.5.17";
        if (s.equals("iso 27001") || s.equals("iso iec 27001")) return "1";
        if (s.contains("evaluacion de riesgos") && !s.contains("cuando")) return "6.1.2";
        if (s.contains("declaracion de aplicabilidad") || s.matches(".*\\bsoa\\b.*")
                || s.contains("riesgo residual")) return "6.1.3";
        if (s.matches(".*\\b(anexo b|cambios entre ediciones)\\b.*")) return "B";
        if (s.contains("anexo a") || s.contains("cuantos controles") || s.equals("anexo")) return "A";
        if (s.matches(".*(backup|respaldos?|copias? de seguridad|restaurar).*")) return "A.8.13";
        if (s.matches(".*\\b(sgsi|confidencialidad|integridad|disponibilidad|triada)\\b.*")
                && (s.split(" ").length < 7 || s.contains("que es un sgsi"))) return "0.1";
        if (s.contains("no conformidad") || s.contains("accion correctiva")) return "10.2";
        if (s.contains("programa de auditoria")) return "9.2.2";
        if (s.contains("auditoria interna")) return "9.2";
        if (s.contains("27002") || s.contains("bibliografia")) return "Fuentes";
        return null;
    }

    List<Lesson> search(String query, int limit) {
        String code = query.trim().toUpperCase(Locale.ROOT);
        Lesson exact = get(code.equals("FUENTES") ? "Fuentes" : code);
        if (exact != null) return Collections.singletonList(exact);
        List<Lesson> matches = explicit(query);
        if (!matches.isEmpty()) return matches.subList(0, Math.min(limit, matches.size()));
        String s = clean(query);
        if (s.isEmpty()) return matches;
        Lesson preferred = get(topic(s));
        if (preferred != null) matches.add(preferred);
        Map<Lesson, Integer> scores = new HashMap<>();
        for (Lesson l : all) {
            if (l == preferred) continue;
            String[] fields = index.get(l);
            int score = fields[0].equals(s) ? 80 : 0;
            for (String word : s.split(" ")) {
                if (word.length() < 3 || STOP.contains(" " + word + " ")) continue;
                String stem = word.length() > 5 ? word.replaceFirst("s$", "") : word;
                if (fields[0].contains(stem)) score += 10;
                else if (fields[1].contains(stem)) score += 4;
                else if (fields[2].contains(stem)) score++;
            }
            if (score > 0) scores.put(l, score);
        }
        List<Lesson> ranked = new ArrayList<>(scores.keySet());
        ranked.sort(Comparator.<Lesson>comparingInt(scores::get).reversed().thenComparingInt(Lesson::index));
        matches.addAll(ranked);
        return matches.subList(0, Math.min(limit, matches.size()));
    }

    List<Lesson> references(String question, Lesson focus) {
        List<Lesson> refs = new ArrayList<>(search(question, 3));
        if (focus != null && !refs.contains(focus) && explicit(question).isEmpty())
            refs.add(topic(clean(question)) == null ? 0 : refs.size(), focus);
        return refs.subList(0, Math.min(3, refs.size()));
    }

    static String local(String question, List<Lesson> refs) {
        if (refs.isEmpty()) return "No encontré ese tema en el curso. Prueba con un numeral, como 6.1.2, "
                + "o activa la IA en Ajustes para conversar.";
        String s = clean(question);
        Lesson l = refs.get(0);
        if (s.contains("ejemplo") || s.contains("caso")) {
            if (s.contains("otro")) return l.task + "\n\n" + l.solution;
            return l.example;
        }
        if (s.contains("evidencia") || s.contains("demuestro") || s.contains("comprobar"))
            return "Una posibilidad para " + l.ref().toLowerCase(Locale.ROOT) + ". " + l.evidence;
        if (s.contains("paso") || s.contains("aplic") && !s.contains("aplicabilidad"))
            return String.join("\n", l.steps);
        if (refs.size() >= 2 && (s.contains("diferencia") || s.contains("compara"))) {
            Lesson b = refs.get(1);
            return l.ref() + ". " + l.explanation + "\n\n" + b.ref() + ". " + b.explanation;
        }
        if (s.contains("pregunta") || s.contains("reto")) return l.task;
        return l.explanation + "\n\n" + l.example;
    }

    static String spoken(String text) {
        return text.replace("ISO/IEC", "ISO IEC").replace("SGSI", "ese ge ese i")
                .replace("SoA", "declaración de aplicabilidad").replaceAll("A[.](?=[0-9])", "A punto ")
                .replaceAll("(?<=\\d)[.](?=\\d)", " punto ").replaceAll("[*#_\u0060]", "")
                .replace("?.", "?").replaceAll("\\s+", " ").trim();
    }
}
