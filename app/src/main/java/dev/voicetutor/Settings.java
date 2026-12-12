package dev.voicetutor;

import java.net.URI;

final class Settings {
    static final String GEMINI = "Gemini";
    static final String DEEPGRAM = "Deepgram";
    final String base, model, chatKey, deepgramKey, geminiKey, voice;

    Settings(String base, String model, String chatKey, String deepgramKey, String geminiKey, String voice) {
        this.base = base.trim().replaceAll("/+$", "");
        this.model = model.trim();
        this.chatKey = chatKey.trim();
        this.deepgramKey = deepgramKey.trim();
        this.geminiKey = geminiKey.trim();
        this.voice = voice;
    }

    String error() {
        try {
            URI uri = URI.create(base);
            if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null
                    || uri.getQuery() != null || uri.getFragment() != null || base.endsWith("/chat/completions")) {
                return "Usa la URL base HTTPS, sin /chat/completions, credenciales ni parámetros.";
            }
        } catch (IllegalArgumentException e) {
            return "Revisa la URL base de la IA.";
        }
        if (model.isEmpty() || chatKey.isEmpty()) return "Faltan el modelo o la clave de la IA.";
        if (deepgramKey.isEmpty()) return "Falta la clave de Deepgram para transcribir.";
        if (voice.equals(GEMINI) && geminiKey.isEmpty()) return "Añade la clave de Gemini o elige Deepgram.";
        return null;
    }
}
