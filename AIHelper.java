/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

public class AIHelper {
    private static final String CONFIG_FILE = "config.txt";
    private static final String LOG_FILE = "ai_log.txt";
    private static final String ENDPOINT_BASE =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent?key=";

    private String loadApiKey() throws AIServiceException {
        File cfg = new File(CONFIG_FILE);
        if (!cfg.exists() || !cfg.isFile()) {
            throw new AIServiceException("Missing " + CONFIG_FILE + " file for AI API key.");
        }

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(cfg), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                if (trimmed.startsWith("API_KEY=")) {
                    trimmed = trimmed.substring("API_KEY=".length()).trim();
                } else if (trimmed.startsWith("GEMINI_API_KEY=")) {
                    trimmed = trimmed.substring("GEMINI_API_KEY=".length()).trim();
                }
                if (!trimmed.isEmpty() && !trimmed.equalsIgnoreCase("YOUR_API_KEY_HERE")) {
                    return trimmed;
                }
            }
        } catch (IOException e) {
            throw new AIServiceException("Failed to read " + CONFIG_FILE + ": " + e.getMessage(), e);
        }

        throw new AIServiceException("No valid API key found in " + CONFIG_FILE + ".");
    }

    public String ask(String prompt) throws AIServiceException {
        if (prompt == null || prompt.trim().isEmpty()) {
            throw new AIServiceException("AI prompt cannot be empty.");
        }

        String apiKey = loadApiKey();
        HttpURLConnection conn = null;

        try {
            URL url = new URL(ENDPOINT_BASE + apiKey);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

            String escapedPrompt = escapeJson(prompt.trim());
            String requestBody = "{\"contents\":[{\"parts\":[{\"text\":\"" + escapedPrompt + "\"}]}]}";

            try (OutputStream os = conn.getOutputStream()) {
                os.write(requestBody.getBytes(StandardCharsets.UTF_8));
            }

            int statusCode = conn.getResponseCode();
            InputStream stream = (statusCode >= 200 && statusCode < 300)
                    ? conn.getInputStream()
                    : conn.getErrorStream();

            String rawResponse = readAll(stream);
            if (statusCode < 200 || statusCode >= 300) {
                throw new AIServiceException("AI API HTTP error (" + statusCode + "): " + rawResponse);
            }

            String reply = extractTextFromJson(rawResponse);
            logReply(prompt.trim(), reply);
            return reply;

        } catch (AIServiceException e) {
            logReply(prompt.trim(), "[AIServiceException] " + e.getMessage());
            throw e;
        } catch (Exception e) {
            String msg = "AI network/request failure: " + e.getMessage();
            logReply(prompt.trim(), "[AIServiceException] " + msg);
            throw new AIServiceException(msg, e);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private String readAll(InputStream input) throws IOException {
        if (input == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString().trim();
    }

    private String extractTextFromJson(String json) throws AIServiceException {
        if (json == null || json.isEmpty()) {
            throw new AIServiceException("Empty JSON response from AI service.");
        }

        String key = "\"text\"";
        int keyIdx = json.indexOf(key);
        if (keyIdx == -1) {
            throw new AIServiceException("Could not find \"text\" field in AI JSON response.");
        }

        int colonIdx = json.indexOf(':', keyIdx + key.length());
        if (colonIdx == -1) {
            throw new AIServiceException("Malformed JSON near \"text\" field.");
        }

        int quoteStart = json.indexOf('"', colonIdx + 1);
        if (quoteStart == -1) {
            throw new AIServiceException("Could not find opening quote of AI reply.");
        }

        StringBuilder out = new StringBuilder();
        boolean escaping = false;
        for (int i = quoteStart + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escaping) {
                if (c == 'n') {
                    out.append('\n');
                } else if (c == 'r') {
                    out.append('\r');
                } else if (c == 't') {
                    out.append('\t');
                } else if (c == 'u') {
                    int value = 0;
                    for (int digit = 0; digit < 4; digit++) {
                        int hex = ++i < json.length() ? Character.digit(json.charAt(i), 16) : -1;
                        if (hex < 0) throw new AIServiceException("Invalid Unicode escape in AI reply.");
                        value = value * 16 + hex;
                    }
                    out.append((char) value);
                } else {
                    out.append(c);
                }
                escaping = false;
            } else if (c == '\\') {
                escaping = true;
            } else if (c == '"') {
                String extracted = out.toString().trim();
                if (extracted.isEmpty()) {
                    throw new AIServiceException("Extracted AI reply text is empty.");
                }
                return extracted;
            } else {
                out.append(c);
            }
        }

        throw new AIServiceException("Unterminated string while parsing AI JSON response.");
    }

    private String escapeJson(String text) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\') {
                sb.append("\\\\");
            } else if (c == '"') {
                sb.append("\\\"");
            } else if (c == '\n') {
                sb.append("\\n");
            } else if (c == '\r') {
                sb.append("\\r");
            } else if (c == '\t') {
                sb.append("\\t");
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public void logReply(String prompt, String reply) {
        String cleanPrompt = prompt.replace("\r", " ").replace("\n", " ");
        String cleanReply = reply.replace("\r", " ").replace("\n", " | ");
        String entry = LocalDateTime.now() + " | PROMPT: " + cleanPrompt + " | REPLY: " + cleanReply;

        try (PrintWriter out = new PrintWriter(
                new OutputStreamWriter(new FileOutputStream(LOG_FILE, true), StandardCharsets.UTF_8))) {
            out.println(entry);
        } catch (IOException ignored) {
            // Avoid crashing UI if log file cannot be written.
        }
    }
}
