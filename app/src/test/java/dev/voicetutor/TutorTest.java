package dev.voicetutor;

import static org.junit.Assert.*;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class TutorTest {
    private static Settings settings(String voice) {
        return new Settings(
                "https://example.org/custom/v1/",
                "test-model",
                "chat-key",
                "dg-key",
                Settings.GEMINI.equals(voice) ? "gem-key" : "",
                voice);
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private interface CheckedPost {
        byte[] post(String url, String header, String key, String type, byte[] body)
                throws Exception;
    }

    private static Tutor.Transport mock(CheckedPost check) {
        return (url, header, key, type, body) -> {
            try {
                return check.post(url, header, key, type, body);
            } catch (Exception e) {
                throw new AssertionError(e);
            }
        };
    }

    private static JSONObject json(byte[] body) throws Exception {
        return new JSONObject(new String(body, StandardCharsets.UTF_8));
    }

    @Test
    public void deepgramHandlesBothEndsWithoutGeminiKey() throws Exception {
        Settings config = settings(Settings.DEEPGRAM);
        assertNull(config.error());
        byte[] audio = bytes("question");
        byte[] wav = bytes("RIFF");
        Tutor tutor =
                new Tutor(
                        config,
                        mock(
                                (url, header, credential, type, body) -> {
                                    assertEquals("Authorization", header);
                                    if (url.startsWith("https://api.deepgram.com/v1/listen?")) {
                                        assertEquals("Token dg-key", credential);
                                        assertTrue(url.contains("language=es"));
                                        assertEquals("audio/mp4", type);
                                        assertArrayEquals(audio, body);
                                        return bytes(
                                                """
{"results":{"channels":[{"alternatives":[{"transcript":"¿Y el mar?"}]}]}}
""");
                                    }
                                    assertEquals("application/json", type);
                                    JSONObject payload = json(body);
                                    if (url.startsWith("https://api.deepgram.com/v1/speak?")) {
                                        assertTrue(url.contains("aura-2-celeste-es"));
                                        assertTrue(url.contains("container=wav"));
                                        assertEquals("Token dg-key", credential);
                                        assertEquals("Es azul.", payload.getString("text"));
                                        return wav;
                                    }
                                    assertEquals(
                                            "https://example.org/custom/v1/chat/completions", url);
                                    assertEquals("Bearer chat-key", credential);
                                    assertEquals("test-model", payload.getString("model"));
                                    JSONArray messages = payload.getJSONArray("messages");
                                    assertEquals(4, messages.length());
                                    assertEquals(
                                            "system", messages.getJSONObject(0).getString("role"));
                                    assertEquals(
                                            "El cielo",
                                            messages.getJSONObject(1).getString("content"));
                                    assertEquals(
                                            "assistant",
                                            messages.getJSONObject(2).getString("role"));
                                    assertEquals(
                                            "¿Y el mar?",
                                            messages.getJSONObject(3).getString("content"));
                                    return bytes(
                                            """
                                            {"choices":[{"message":{"content":"Es azul."}}]}
                                            """);
                                }));
        String text = tutor.transcribe(audio);
        String answer = tutor.answer(List.of("El cielo", "Parece azul."), text);
        assertArrayEquals(wav, tutor.speak(answer));
    }

    @Test
    public void geminiUsesOnlyItsKeyAndDecodesAudio() throws Exception {
        Tutor tutor =
                new Tutor(
                        settings(Settings.GEMINI),
                        mock(
                                (url, header, key, type, body) -> {
                                    assertEquals(
                                            "https://generativelanguage.googleapis.com/v1beta/interactions",
                                            url);
                                    assertEquals("x-goog-api-key", header);
                                    assertEquals("gem-key", key);
                                    JSONObject payload = json(body);
                                    assertFalse(payload.getBoolean("store"));
                                    assertEquals(
                                            "audio/wav",
                                            payload.getJSONObject("response_format")
                                                    .getString("mime_type"));
                                    assertEquals(
                                            "Hola",
                                            payload.getJSONArray("input")
                                                    .getJSONObject(0)
                                                    .getJSONArray("content")
                                                    .getJSONObject(0)
                                                    .getString("text"));
                                    return bytes(
                                            """
{"steps":[{"type":"model_output","content":[{"type":"text"},{"type":"audio","data":"UklGRg=="}]}]}
""");
                                }));
        assertArrayEquals(bytes("RIFF"), tutor.speak("Hola"));
    }

    @Test
    public void silenceStopsTheTurn() {
        Tutor tutor =
                new Tutor(
                        settings(Settings.GEMINI),
                        (url, header, key, type, body) ->
                                bytes(
                                        """
{"results":{"channels":[{"alternatives":[{"transcript":"  "}]}]}}
"""));
        assertThrows(IOException.class, () -> tutor.transcribe(new byte[1]));
    }

    @Test
    public void emptyChatAndMissingSpeechFailExplicitly() {
        Tutor tutor =
                new Tutor(
                        settings(Settings.GEMINI),
                        (url, header, key, type, body) ->
                                bytes(
                                        """
                                        {"choices":[{"message":{"content":null}}],"steps":[]}
                                        """));
        assertThrows(IOException.class, () -> tutor.answer(List.of(), "¿Qué es la luz?"));
        assertThrows(IOException.class, () -> tutor.speak("Hola"));
    }

    @Test
    public void validatesEndpointAndProviderKeys() {
        for (String base :
                List.of(
                        "http://example.org",
                        "https://a@b.com",
                        "https://a.com/?x",
                        "https://a.com/v1/chat/completions")) {
            assertNotNull(new Settings(base, "m", "k", "d", "", Settings.DEEPGRAM).error());
        }
        assertNotNull(new Settings("https://a.com", "m", "k", "d", "", Settings.GEMINI).error());
        assertNull(new Settings("https://a.com", "m", "k", "", "g", Settings.GEMINI).error());
        assertNull(new Settings("https://a.com", "m", "k", "", "", Settings.DEVICE).error());
        assertNotNull(new Settings("https://a.com", "m", "k", "", "", Settings.GLORIA).error());
    }

    @Test
    public void miloCanSpeakWithOnlyDeepgramConfigured() throws Exception {
        Settings config =
                new Settings("https://example.org/v1", "", "", "test-dg", "", Settings.MILO);
        assertNull(config.error());
        assertFalse(config.hasChat());
        Tutor tutor =
                new Tutor(
                        config,
                        mock(
                                (url, header, credential, type, body) -> {
                                    assertEquals("Token test-dg", credential);
                                    assertTrue(
                                            url.startsWith(
                                                    "https://api.deepgram.com/v1/speak?model=aura-2-luciano-es&"));
                                    assertEquals("Te escucho.", json(body).getString("text"));
                                    return bytes("RIFF");
                                }));
        assertArrayEquals(bytes("RIFF"), tutor.speak("Te escucho."));
    }

    @Test
    public void locatesAudioAfterOptionalWavMetadata() {
        byte[] wave = new byte[56];
        System.arraycopy(bytes("JUNK"), 0, wave, 12, 4);
        wave[16] = 4;
        System.arraycopy(bytes("data"), 0, wave, 24, 4);
        assertEquals(32, VoiceSession.dataOffset(wave));
        wave[19] = (byte) 0xff;
        assertEquals(-1, VoiceSession.dataOffset(wave));
        assertEquals(-1, VoiceSession.dataOffset(bytes("RIFF")));
    }

    @Test public void groundedTutorSeparatesNotesAndQuestion() throws Exception {
        Tutor tutor = new Tutor(settings(Settings.GLORIA), mock((url, header, credential, type, body) -> {
            if (url.contains("/speak")) {
                assertTrue(url.contains("aura-2-gloria-es"));
                return bytes("RIFF");
            }
            JSONArray turns = json(body).getJSONArray("messages");
            assertTrue(turns.getJSONObject(0).getString("content").contains("ISO/IEC 27001:2022"));
            assertTrue(turns.getJSONObject(0).getString("content").contains("Ficha 6.1.3"));
            assertEquals("¿Qué es la SoA?", turns.getJSONObject(1).getString("content"));
            return bytes("{\"choices\":[{\"message\":{\"content\":\"Declaración de aplicabilidad\"}}]}");
        }));
        assertEquals("Declaración de aplicabilidad", tutor.answer(List.of(), "¿Qué es la SoA?", "Ficha 6.1.3"));
        assertArrayEquals(bytes("RIFF"), tutor.speak("Ejemplo de audio."));
    }

    @Test
    public void supportsStructuredContentArraysPingAndDeepgramOnlySetup() throws Exception {
        Settings deepgramOnly = new Settings("", "", "", "dg-key", "", Settings.GLORIA);
        assertNull(deepgramOnly.error());
        assertTrue(deepgramOnly.useRecorder());
        assertEquals("", deepgramOnly.host());

        Settings androidWithDeepgram = new Settings("https://api.example.org/v1", "m", "k", "dg-key", "", Settings.DEVICE);
        assertNull(androidWithDeepgram.error());
        assertTrue(androidWithDeepgram.useRecorder());
        assertEquals("api.example.org", androidWithDeepgram.host());

        Tutor tutor = new Tutor(androidWithDeepgram, mock((url, header, credential, type, body) -> {
            assertEquals("https://api.example.org/v1/chat/completions", url);
            return bytes("{\"choices\":[{\"message\":{\"content\":[{\"type\":\"text\",\"text\":\"Conexión lista.\"}]}}]}");
        }));
        assertEquals("Conexión lista.", tutor.ping());
    }
}
