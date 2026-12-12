package dev.voicetutor;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class Vault {
    private static final String ALIAS = "voice-tutor";
    private final SharedPreferences prefs;

    Vault(Context context) {
        prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    private SecretKey key() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (store.containsAlias(ALIAS)) return (SecretKey) store.getKey(ALIAS, null);
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return generator.generateKey();
    }

    void save(Settings s) throws Exception {
        JSONObject json = new JSONObject().put("base", s.base).put("model", s.model)
                .put("chat", s.chatKey).put("deepgram", s.deepgramKey)
                .put("gemini", s.geminiKey).put("voice", s.voice);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key());
        byte[] encrypted = cipher.doFinal(json.toString().getBytes(StandardCharsets.UTF_8));
        prefs.edit().putString("iv", Base64.getEncoder().encodeToString(cipher.getIV()))
                .putString("data", Base64.getEncoder().encodeToString(encrypted)).apply();
    }

    Settings load() throws Exception {
        if (!prefs.contains("data")) return null;
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        byte[] iv = Base64.getDecoder().decode(prefs.getString("iv", ""));
        cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, iv));
        byte[] data = cipher.doFinal(Base64.getDecoder().decode(prefs.getString("data", "")));
        JSONObject json = new JSONObject(new String(data, StandardCharsets.UTF_8));
        return new Settings(json.getString("base"), json.getString("model"), json.getString("chat"),
                json.getString("deepgram"), json.getString("gemini"), json.getString("voice"));
    }

    void clear() {
        prefs.edit().clear().apply();
    }
}
