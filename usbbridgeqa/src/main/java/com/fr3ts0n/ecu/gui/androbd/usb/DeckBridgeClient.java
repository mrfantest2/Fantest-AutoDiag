package com.fr3ts0n.ecu.gui.androbd.usb;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Only reads the Deck loopback QA gateway through an explicit ADB reverse mapping.
 * No vehicle protocol, ECU commands, or USB writes can originate from this client.
 */
public final class DeckBridgeClient {
    private static final String BASE = "http://127.0.0.1:18762";
    private DeckBridgeClient() {}

    public static String read(String token, boolean passive) throws IOException {
        if (token == null || !token.matches("[0-9a-f]{64}")) {
            throw new IOException("Deck QA token not provisioned");
        }
        URL url = new URL(BASE + (passive ? "/v1/passive?seconds=3" : "/v1/status"));
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(2500);
        conn.setReadTimeout(passive ? 7000 : 3000);
        conn.setRequestProperty("Authorization", "Bearer " + token);
        conn.setRequestProperty("Accept", "application/json");
        conn.setUseCaches(false);
        try {
            int status = conn.getResponseCode();
            if (status != 200) {
                throw new IOException("Deck gateway HTTP " + status);
            }
            try (InputStream stream = conn.getInputStream(); ByteArrayOutputStream result = new ByteArrayOutputStream()) {
                byte[] buf = new byte[2048];
                int count;
                while ((count = stream.read(buf)) != -1) {
                    if (result.size() + count > 8192) throw new IOException("Oversized QA response");
                    result.write(buf, 0, count);
                }
                return result.toString(StandardCharsets.UTF_8.name());
            }
        } finally {
            conn.disconnect();
        }
    }
}
