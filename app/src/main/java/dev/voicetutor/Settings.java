package dev.voicetutor;

import java.net.URI;

final class Settings {
    static final String DEVICE = "Android";
    static final String GLORIA = "Deepgram · Gloria";
    static final String GEMINI = "Gemini";
    static final String DEEPGRAM = "Deepgram";
    static final String MILO = "Milo · Luciano";

    boolean hasChat() {
        return !chatKey.isEmpty() && !model.isEmpty();
    }

    boolean onlineVoice() { return !DEVICE.equals(voice); }

    boolean useRecorder() {
        return !deepgramKey.isEmpty();
    }

    String host() {
        try {
            String host = URI.create(base).getHost();
            return host == null ? "" : host;
        } catch (IllegalArgumentException e) {
            return "";
        }
    }

    String label() {
        if (voice.equals(DEVICE)) return "Voz de Android";
        if (voice.equals(GLORIA)) return GLORIA;
        if (voice.equals(MILO)) return MILO;
        return voice.equals(DEEPGRAM) ? "Deepgram · Celeste" : "Gemini · Aoede";
    }

    final String base, model, chatKey, deepgramKey, geminiKey, voice;

    Settings(
            String base,
            String model,
            String chatKey,
            String deepgramKey,
            String geminiKey,
            String voice) {
        this.base = base.trim().replaceAll("/+$", "");
        this.model = model.trim();
        this.chatKey = chatKey.trim();
        this.deepgramKey = deepgramKey.trim();
        this.geminiKey = geminiKey.trim();
        this.voice = voice;
    }

    static String endpoint(String url) {
        String value = url.trim().replaceAll("/+$", "");
        return value.endsWith("/chat/completions")
                ? value.substring(0, value.length() - "/chat/completions".length()) : value;
    }

    String error() {
        if (hasChat() || !base.isEmpty()) {
            try {
                URI uri = URI.create(base);
                if (!"https".equals(uri.getScheme())
                        || uri.getHost() == null
                        || uri.getUserInfo() != null
                        || uri.getQuery() != null
                        || uri.getFragment() != null
                        || base.endsWith("/chat/completions")) {
                    return "Usa la URL base HTTPS, sin /chat/completions, credenciales ni parámetros.";
                }
            } catch (IllegalArgumentException e) {
                return "Revisa la URL base de la IA.";
            }
        }
        if (model.isEmpty() != chatKey.isEmpty())
            return "Para el chat añade tanto el modelo como su clave.";
        if (voice.equals(GEMINI) && geminiKey.isEmpty()) return "Añade la clave de Gemini.";
        if (onlineVoice() && !voice.equals(GEMINI) && deepgramKey.isEmpty())
            return "Añade la clave de Deepgram o elige Android.";
        return null;
    }
}
