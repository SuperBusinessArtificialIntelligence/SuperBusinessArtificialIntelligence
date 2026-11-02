package ai.businessintelligence.ai.llm;

import org.springframework.stereotype.Component;

@Component
public class ApiLlmClient implements LlmClient {
    public String chat(String prompt) { return "API LLM response to: " + prompt; }
    public String chatWithSystem(String systemPrompt, String userPrompt) { return "API LLM response"; }
}
