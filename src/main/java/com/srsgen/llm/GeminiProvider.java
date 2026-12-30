package com.srsgen.llm;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;

/** Google Gemini via an AI Studio API key (free tier). */
public class GeminiProvider implements LlmProvider {
    private final String key, model;

    public GeminiProvider(String key, String model) { this.key = key; this.model = model; }

    @Override public String name() { return "Gemini"; }

    @Override
    public String completeJson(String system, String user) throws IOException {
        JsonObject body = new JsonObject();
        body.add("systemInstruction", content(null, system));
        JsonArray contents = new JsonArray();
        contents.add(content("user", user));
        body.add("contents", contents);
        JsonObject cfg = new JsonObject();
        cfg.addProperty("temperature", 0.3);
        cfg.addProperty("responseMimeType", "application/json");
        body.add("generationConfig", cfg);
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent";
        String resp = Http.post(url, body.toString(), "x-goog-api-key", key);
        try {
            JsonArray parts = JsonParser.parseString(resp).getAsJsonObject().getAsJsonArray("candidates").get(0)
                    .getAsJsonObject().getAsJsonObject("content").getAsJsonArray("parts");
            StringBuilder sb = new StringBuilder();
            for (JsonElement p : parts) {
                JsonElement t = p.getAsJsonObject().get("text");
                if (t != null) sb.append(t.getAsString());
            }
            return sb.toString();
        } catch (RuntimeException e) {
            throw new IOException("Unexpected Gemini response", e);
        }
    }

    private static JsonObject content(String role, String text) {
        JsonObject part = new JsonObject();
        part.addProperty("text", text);
        JsonArray parts = new JsonArray();
        parts.add(part);
        JsonObject o = new JsonObject();
        if (role != null) o.addProperty("role", role);
        o.add("parts", parts);
        return o;
    }
}
