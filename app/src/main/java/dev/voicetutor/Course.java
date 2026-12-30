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
                  String right, String wrong, String[] steps, String task, String solution,
                  String keyIdea, String insight, String related) {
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
                ref() + ". " + title + ". " + keyIdea,
                "Paso uno. " + steps[0] + " Dos. " + steps[1] + " Tres. " + steps[2],
                "Por ejemplo. " + example + " Ahora tú. " + task,
                "Una evidencia posible. " + evidence + " " + question
            };
        }

        String context() {
            return reference() + "\n" + keyIdea + "\n" + explanation + "\n" + insight + "\nGuía de aplicación. " + String.join(" ", steps)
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
            if (group == null || p.length != 18 || byId.containsKey(p[0]))
                throw new IllegalArgumentException("Ficha inválida " + p[0]);
            Lesson l = new Lesson(all.size(), group, p[0], p[1], p[2], p[3], p[4], p[5],
                    p[6], p[7], p[8], p[9], Arrays.copyOfRange(p, 10, 13), p[13], p[14], p[15], p[16], p[17]);
            group.lessons.add(l);
            byId.put(l.id, l);
            all.add(l);
            index.put(l, new String[] {clean(l.title), clean(l.explanation + " " + l.keyIdea + " " + l.insight),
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
        + " hay debo puede quiero sobre dime das dar dame mas los las este esta eso esos sus otro"
        + " explica explicame puedes explicas necesito seria tiene pedir pido sirve ejemplo caso"
        + " ejemplos practica practico evidencia evidencias podria tema numeral norma iso 27001 2022"
        + " significa material ayuda aqui anterior entiendo hacer favor aplico aplicar punto paso pediria ";
    private static final String[] NUMBERS = ("cero uno dos tres cuatro cinco seis siete ocho nueve diez once doce "
        + "trece catorce quince dieciseis diecisiete dieciocho diecinueve veinte veintiuno veintidos veintitres "
        + "veinticuatro veinticinco veintiseis veintisiete veintiocho veintinueve treinta").split(" ");

    private static String normalizeReference(String input) {
        String s = Normalizer.normalize(input.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "");
        if (s.contains("punto") || s.matches(".*\\b(numeral|control|capitulo|clausula|apartado)\\b.*")) {
            s = " " + s.replaceAll("[¿?¡!]", " ") + " ";
            for (int n = 1; n <= 7; n++) s = s.replace(" treinta y " + NUMBERS[n] + " ", " " + (30+n) + " ");
            for (int n = 0; n < NUMBERS.length; n++) s = s.replace(" " + NUMBERS[n] + " ", " " + n + " ");
            s = s.trim().replaceAll("(?<=\\d)\\s+punto\\s+(?=\\d)", ".");
        }
        return s;
    }

    private List<Lesson> explicit(String text) {
        List<Lesson> hits = new ArrayList<>();
        String lower = normalizeReference(text);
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
        if (s.endsWith("iso 27001") || s.endsWith("iso iec 27001")) return "1";
        if (s.contains("liderazgo")) return "5.1";
        if (s.contains("pilares") || s.contains("fundamentos")) return "0.1";
        if (s.contains("control de acceso")) return "A.5.15";
        if (s.contains("retirar accesos") || s.contains("derechos de acceso")) return "A.5.18";
        if (s.contains("riesgos de seguridad") || s.equals("riesgos")) return "6.1.2";
        if (s.contains("tratamiento de riesgo")) return "6.1.3";
        if (s.contains("que es un incidente") || s.contains("evento e incidente")) return "A.5.25";
        if (s.contains("auditoria interna")) return s.contains("programa") ? "9.2.2" : "9.2";
        if (s.contains("revision por la direccion")) return "9.3";
        if (s.contains("toma de conciencia")) return "7.3";
        if (s.contains("trabajo remoto")) return "A.6.7";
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
        List<String> keywords = new ArrayList<>();
        for (String word : s.split(" ")) {
            if (word.length() < 3 || STOP.contains(" " + word + " ")) continue;
            keywords.add(word.length() > 5 ? word.replaceFirst("s$", "") : word);
        }
        for (Lesson l : all) {
            if (l == preferred) continue;
            String[] fields = index.get(l);
            int score = fields[0].equals(s) ? 80 : 0;
            if (l.module.lessons.get(0) == l && clean(l.module.title).equals(s)) score += 90;
            for (String stem : keywords) {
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
        if (focus != null && explicit(question).isEmpty()) {
            String s = clean(question);
            boolean followUp = refs.isEmpty() || s.contains("este punto") || s.contains("otro ejemplo")
                    || s.contains("esta leccion") || s.contains("este tema") || s.contains("esta ficha")
                    || s.contains("este numeral") || s.contains("este control") || s.contains("esta pregunta")
                    || s.contains("esta respuesta")
                    || s.matches("(un )?(resumen|pista|profundizar|mas detalle[s]?|error frecuente|explicame mas)")
                    || s.matches(".*(que evidencia|como lo aplico|como lo demuestro|dame una pista|no entendi|"
                    + "en pocas palabras|dame un ejemplo|ponme un ejemplo|explicame mejor|otras palabras|"
                    + "no me queda claro|hazme una pregunta|ponme una pregunta|evalua mi respuesta|"
                    + "revisa mi respuesta|por que es correcta|por que me equivoque|como funciona esto|"
                    + "que significa esto).*");
            if (followUp) return Collections.singletonList(focus);
            if (!refs.contains(focus)) {
                if (refs.size() < 3) refs.add(focus);
                else refs.set(2, focus);
            }
        }
        return refs.subList(0, Math.min(3, refs.size()));
    }

    static String local(String question, List<Lesson> refs) {
        if (refs.isEmpty()) return "No encontré ese tema en el curso. Prueba con un numeral, como 6.1.2, "
                + "o activa la IA en Ajustes para conversar.";
        String s = clean(question);
        Lesson l = refs.get(0);
        if (s.contains("evalua") || s.contains("revisa mi"))
            return "Guía de referencia para " + l.ref() + ". " + l.solution()
                    + "\n\nActiva tu IA personalizada en Ajustes para recibir retroalimentación conversacional.";
        if (s.contains("a fondo") || s.contains("aun mas"))
            return l.explanation + "\n\n" + l.insight + "\n\nEjemplo práctico: " + l.example
                    + "\n\nPara pensar: " + l.task;
        if (s.contains("por que") && (s.contains("correcta") || s.contains("error") || s.contains("equivoque")
                || s.contains("respuesta")))
            return "Respuesta esperada: " + l.right() + ".\n\n" + l.explanation() + " " + l.insight();
        if (s.contains("resumen") || s.contains("pocas palabras") || s.contains("no entendi")) return l.keyIdea;
        if (s.contains("profundiza") || s.contains("mas detalle") || s.contains("error frecuente")
                || s.contains("explicame mas")) return l.insight;
        if (s.contains("pista")) return l.steps[0];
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
        if (s.contains("hazme una pregunta") || s.contains("ponme una pregunta"))
            return l.question + "\n\nAbre el Tablero de respuestas para practicar Concepto, Evidencia y Caso.";
        if (s.contains("pregunta") || s.contains("reto")) return l.task;
        return l.explanation;
    }

    static String spoken(String text) {
        return text.replace("¿Qué es un SGSI?", "¿Qué es un sistema de gestión de seguridad de la información?")
                .replace("Un sistema de gestión de seguridad de la información (SGSI) cuida", "El SGSI cuida")
                .replace("ISO/IEC", "ISO i e ce").replace("Anexo SL", "anexo ese ele").replace("SGSI", "ese ge ese i")
                .replace("SoA", "ese o a").replace("27001", "veintisiete mil uno").replaceAll("A[.](?=[0-9])", "A punto ")
                .replaceAll("(?<=\\d)[.](?=\\d)", " punto ").replaceAll("[*#_\u0060]", "")
                .replace("?.", "?").replace("..", ".").replaceAll("\\s+", " ").trim();
    }
}
