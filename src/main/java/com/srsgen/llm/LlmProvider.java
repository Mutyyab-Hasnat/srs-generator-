package com.srsgen.llm;

import java.io.IOException;

/** Strategy interface: any AI backend that can answer a prompt with a JSON string. */
public interface LlmProvider {
    String name();
    String completeJson(String system, String user) throws IOException;
}
