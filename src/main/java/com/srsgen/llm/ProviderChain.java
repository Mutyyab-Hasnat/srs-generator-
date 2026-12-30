package com.srsgen.llm;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

/** Tries each provider in order; if one fails (rate limit, outage) the next one answers. */
public class ProviderChain implements LlmProvider {
    private final List<LlmProvider> providers;

    public ProviderChain(List<LlmProvider> providers) { this.providers = providers; }

    public boolean isEmpty() { return providers.isEmpty(); }

    @Override
    public String name() {
        return providers.stream().map(LlmProvider::name).collect(Collectors.joining(" > "));
    }

    @Override
    public String completeJson(String system, String user) throws IOException {
        IOException last = null;
        for (LlmProvider p : providers) {
            try {
                return p.completeJson(system, user);
            } catch (IOException e) {
                last = new IOException(p.name() + ": " + e.getMessage(), e);
            }
        }
        throw last != null ? last : new IOException("No API key configured");
    }
}
