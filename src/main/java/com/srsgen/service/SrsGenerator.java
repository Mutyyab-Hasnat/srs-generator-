package com.srsgen.service;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.srsgen.llm.LlmProvider;
import com.srsgen.model.Srs;
import java.io.IOException;

/** Runs the multi-step pipeline: scenario -> overview -> FR -> NFR -> use cases -> classes -> diagrams. */
public class SrsGenerator {
    /** Observer-style callback so the UI can show live progress. */
    public interface Listener { void onStage(int step, int total, String message); }

    private static final Gson GSON = new Gson();
    private static final int TOTAL = 6;
    private final LlmProvider llm;

    public SrsGenerator(LlmProvider llm) { this.llm = llm; }

    public Srs generate(String scenario, Listener l) throws IOException {
        l.onStage(1, TOTAL, "Analysing scenario: vision, scope, actors...");
        Srs srs = ask(Prompts.overview(scenario));
        l.onStage(2, TOTAL, "Deriving functional requirements...");
        srs.functional = ask(Prompts.functional(context(scenario, srs))).functional;
        l.onStage(3, TOTAL, "Deriving non-functional requirements...");
        srs.nonFunctional = ask(Prompts.nonFunctional(context(scenario, srs))).nonFunctional;
        l.onStage(4, TOTAL, "Modelling use cases...");
        srs.useCases = ask(Prompts.useCases(context(scenario, srs))).useCases;
        l.onStage(5, TOTAL, "Designing domain classes...");
        srs.classes = ask(Prompts.classes(context(scenario, srs))).classes;
        l.onStage(6, TOTAL, "Rendering diagrams...");
        try {
            srs.useCaseDiagram = DiagramService.useCaseDiagram(srs);
            srs.classDiagram = DiagramService.classDiagram(srs);
        } catch (Exception | LinkageError e) {
            l.onStage(6, TOTAL, "Diagrams could not be rendered: " + e.getMessage());
        }
        return srs;
    }

    private Srs ask(String user) throws IOException {
        IOException last = null;
        for (int i = 0; i < 2; i++) {
            String q = i == 0 ? user : user + "\n\nYour previous answer was not valid JSON. Return ONLY the JSON object.";
            String raw = llm.completeJson(Prompts.SYSTEM, q);
            try {
                Srs r = GSON.fromJson(JsonUtil.extract(raw), Srs.class);
                if (r != null) return r;
            } catch (JsonParseException e) {
                last = new IOException("The AI returned invalid JSON", e);
            }
        }
        throw last != null ? last : new IOException("The AI returned an empty answer");
    }

    private static String context(String scenario, Srs s) {
        StringBuilder b = new StringBuilder("Client scenario:\n").append(scenario)
                .append("\n\nProduct: ").append(s.title).append("\nVision: ").append(s.vision).append("\nActors: ");
        s.actors.forEach(a -> b.append(a.name).append("; "));
        if (!s.functional.isEmpty()) {
            b.append("\nFunctional requirements: ");
            s.functional.forEach(r -> b.append(r.title).append("; "));
        }
        return b.toString();
    }
}
