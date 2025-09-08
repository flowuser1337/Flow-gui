package dev.lvstrng.argon.managers;

import dev.lvstrng.argon.utils.HWID;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.UUID;

public class AuthManager {

    private static final String API_BASE_URL = "https://flowclient.shop/api/verify_license.php";
    private final Path configDir = Paths.get(System.getProperty("user.home"), ".argon");
    private final Path keyFile;
    private String cachedKey = null;
    private String lastErrorMessage = "";
    private boolean isAuthenticated = false;

    public AuthManager() {
        try {
            if (!Files.exists(configDir)) {
                Files.createDirectories(configDir);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        this.keyFile = findOrCreateKeyFile();
        loadKey();
    }

    private Path findOrCreateKeyFile() {
        try {
            return Files.list(configDir)
                    .filter(p -> p.getFileName().toString().matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\.dat"))
                    .findFirst()
                    .orElse(configDir.resolve(UUID.randomUUID() + ".dat"));
        } catch (Exception e) {
            return configDir.resolve(UUID.randomUUID() + ".dat");
        }
    }

    private void loadKey() {
        try {
            if (Files.exists(keyFile)) {
                byte[] decodedBytes = Base64.getDecoder().decode(Files.readAllBytes(keyFile));
                this.cachedKey = new String(decodedBytes, StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            this.cachedKey = null;
        }
    }

    private void saveKey(String key) {
        try {
            byte[] encodedBytes = Base64.getEncoder().encode(key.getBytes(StandardCharsets.UTF_8));
            Files.write(keyFile, encodedBytes);
            this.cachedKey = key;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String performApiCall(String key, String hwid) {
        try {
            URL url = new URL(API_BASE_URL);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; utf-8");
            conn.setRequestProperty("Accept", "application/json");
            conn.setDoOutput(true);
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);

            String jsonInputString = "{\"key\": \"" + key + "\", \"hwid\": \"" + hwid + "\"}";

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonInputString.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int responseCode = conn.getResponseCode();
            InputStream inputStream = (responseCode >= 200 && responseCode <= 299) ? conn.getInputStream() : conn.getErrorStream();

            if (inputStream == null) {
                return "{\"status\": \"error\", \"message\": \"No se recibió respuesta del servidor (Código: " + responseCode + ")\"}";
            }

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                StringBuilder response = new StringBuilder();
                String responseLine;
                while ((responseLine = reader.readLine()) != null) {
                    response.append(responseLine.trim());
                }
                return response.toString();
            }

        } catch (Exception e) {
            e.printStackTrace();
            return "{\"status\": \"error\", \"message\": \"No se pudo conectar al servidor de autenticación.\"}";
        }
    }

    public boolean validateKey(String key, boolean isFromLoginScreen) {
        if (key == null || key.trim().isEmpty()) {
            this.lastErrorMessage = "La key no puede estar vacía.";
            return false;
        }
        String currentHwid = HWID.getHWID();
        String apiResponse = performApiCall(key, currentHwid);

        if (apiResponse.contains("\"status\":\"success\"")) {
            saveKey(key);
            this.isAuthenticated = true;
            return true;
        } else {
            if (apiResponse.contains("\"message\":\"")) {
                try {
                    this.lastErrorMessage = apiResponse.split("\"message\":\"")[1].split("\"")[0];
                } catch (Exception ignored) {
                    this.lastErrorMessage = "Error de autenticación desconocido.";
                }
            } else {
                this.lastErrorMessage = "Error de autenticación desconocido.";
            }
            return false;
        }
    }

    public void initialCheck() {
        if (this.cachedKey != null) {
            new Thread(() -> {
                String currentHwid = HWID.getHWID();
                String apiResponse = performApiCall(this.cachedKey, currentHwid);
                if (apiResponse.contains("\"status\":\"success\"")) {
                    this.isAuthenticated = true;
                } else {
                    try {
                        Files.deleteIfExists(keyFile);
                        this.cachedKey = null;
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }).start();
        }
    }
    
    public boolean isAuthenticated() {
        return this.isAuthenticated;
    }

    public String getLastErrorMessage() {
        return this.lastErrorMessage;
    }
}
