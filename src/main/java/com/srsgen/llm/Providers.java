package com.srsgen.llm;

import com.srsgen.config.Config;
import java.util.ArrayList;
import java.util.List;

/** Factory: builds the provider chain from the configured keys. */
public final class Providers {
    private Providers() { }

    public static ProviderChain fromConfig() {
        Config c = Config.get();
        List<LlmProvider> list = new ArrayList<>();
        String groq = c.value("GROQ_API_KEY", "");
        if (!groq.isEmpty()) list.add(new GroqProvider(groq, c.value("GROQ_MODEL", "openai/gpt-oss-120b")));
        String gem = c.value("GEMINI_API_KEY", "");
        if (!gem.isEmpty()) list.add(new GeminiProvider(gem, c.value("GEMINI_MODEL", "gemini-flash-latest")));
        return new ProviderChain(list);
    }
}
