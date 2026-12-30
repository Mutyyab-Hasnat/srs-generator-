package com.srsgen.service;

/** All prompts in one place. Each stage returns JSON whose keys match the Srs model fields. */
public final class Prompts {
    private Prompts() { }

    public static final String SYSTEM =
            "You are a senior software requirements engineer who writes IEEE 29148 style SRS content. "
            + "Reply with exactly one valid JSON object and nothing else: no markdown, no commentary. "
            + "Be specific to the scenario, concise and testable.";

    public static String overview(String scenario) {
        return "Client scenario:\n" + scenario + "\n\n"
                + "Return JSON with exactly these keys:\n"
                + "{\"title\":\"short product name\",\"purpose\":\"2-3 sentences\",\"vision\":\"2-3 sentence product vision\","
                + "\"inScope\":[\"5-7 items\"],\"outOfScope\":[\"3-5 items\"],"
                + "\"actors\":[{\"name\":\"\",\"role\":\"what this actor does with the system\"}],"
                + "\"assumptions\":[\"3-5 items\"],\"constraints\":[\"3-5 items\"],"
                + "\"definitions\":[{\"term\":\"\",\"meaning\":\"\"}]}\n"
                + "Use 3-6 actors and 4-6 definitions.";
    }

    public static String functional(String context) {
        return context + "\n\nWrite 12-16 functional requirements covering all main features. Return JSON:\n"
                + "{\"functional\":[{\"id\":\"FR-01\",\"category\":\"module name\",\"title\":\"short title\","
                + "\"description\":\"The system shall ...\",\"priority\":\"High|Medium|Low\"}]}";
    }

    public static String nonFunctional(String context) {
        return context + "\n\nWrite 8-10 measurable non-functional requirements. Return JSON:\n"
                + "{\"nonFunctional\":[{\"id\":\"NFR-01\",\"category\":\"Performance|Security|Usability|Reliability|Maintainability|Portability\","
                + "\"title\":\"short title\",\"description\":\"with a measurable target\",\"priority\":\"High|Medium|Low\"}]}";
    }

    public static String useCases(String context) {
        return context + "\n\nWrite 8-12 use cases. The actor of each must exactly match one of the actor names above. Return JSON:\n"
                + "{\"useCases\":[{\"id\":\"UC-01\",\"name\":\"verb phrase\",\"actor\":\"actor name\",\"description\":\"one sentence\"}]}";
    }

    public static String classes(String context) {
        return context + "\n\nDesign 6-9 domain classes for an object-oriented implementation. "
                + "Relation type must be one of: inheritance, composition, aggregation, association, dependency; "
                + "\"to\" must be the name of another class in your list. Return JSON:\n"
                + "{\"classes\":[{\"name\":\"PascalCase\",\"attributes\":[\"- id: int\"],\"methods\":[\"+ register(): void\"],"
                + "\"relations\":[{\"to\":\"OtherClass\",\"type\":\"association\",\"label\":\"places\"}]}]}";
    }
}
