package dev.voicetutor;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;

final class HttpsTransport implements Tutor.Transport {
    private volatile HttpsURLConnection active;
    private volatile boolean cancelled;

    void cancel() {
        cancelled = true;
        HttpsURLConnection connection = active;
        if (connection != null) connection.disconnect();
    }

    @Override public byte[] post(String url, String header, String credential, String type, byte[] body)
            throws IOException {
        HttpsURLConnection connection = (HttpsURLConnection) new URL(url).openConnection();
        active = connection;
        try {
            if (cancelled) throw new IOException();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(60000);
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", type);
            connection.setRequestProperty(header, credential);
            connection.setDoOutput(true);
            connection.setFixedLengthStreamingMode(body.length);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body);
            }
            int status = connection.getResponseCode();
            if (status == 401 || status == 403) throw new IOException("Revisa la clave y sus permisos.");
            if (status == 429) throw new IOException("Límite de uso alcanzado. Revisa la cuota.");
            if (status < 200 || status >= 300) throw new IOException("Error HTTP " + status + ". Revisa la configuración.");
            try (InputStream in = connection.getInputStream()) {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int count;
                while ((count = in.read(buffer)) != -1) {
                    if (cancelled || bytes.size() + count > 12 * 1024 * 1024) throw new IOException("Respuesta demasiado grande.");
                    bytes.write(buffer, 0, count);
                }
                return bytes.toByteArray();
            }
        } finally {
            active = null;
            connection.disconnect();
        }
    }
}
