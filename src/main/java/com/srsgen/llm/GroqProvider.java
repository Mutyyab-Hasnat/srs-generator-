package com.srsgen.llm;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;

/** Groq (OpenAI-compatible chat completions API, free tier). */
public class GroqProvider implements LlmProvider {
    private static final String URL = "https://api.groq.com/openai/v1/chat/completions";
    private final String key, model;

    public GroqProvider(String key, String model) { this.key = key; this.model = model; }

    @Override public String name() { return "Groq"; }

    @Override
    public String completeJson(String system, String user) throws IOException {
        JsonObject body = new JsonObject();
body.addProperty("model", model);
body.addProperty("temperature", 0.3);
body.addProperty("max_tokens", 8000);
if (model.contains("gpt-oss")) body.addProperty("reasoning_effort", "low");
JsonObject fmt = new JsonObject();
fmt.addProperty("type", "json_object");
body.add("response_format", fmt);
        JsonArray msgs = new JsonArray();
        msgs.add(msg("system", system));
        msgs.add(msg("user", user));
        body.add("messages", msgs);
        String resp = Http.post(URL, body.toString(), "Authorization", "Bearer " + key);
        try {
            return JsonParser.parseString(resp).getAsJsonObject().getAsJsonArray("choices").get(0)
                    .getAsJsonObject().getAsJsonObject("message").get("content").getAsString();
        } catch (RuntimeException e) {
            throw new IOException("Unexpected Groq response", e);
        }
    }

    private static JsonObject msg(String role, String content) {
        JsonObject o = new JsonObject();
        o.addProperty("role", role);
        o.addProperty("content", content);
        return o;
    }
}
