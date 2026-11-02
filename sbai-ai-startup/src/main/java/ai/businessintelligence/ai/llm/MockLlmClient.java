package ai.businessintelligence.ai.llm;

import org.springframework.stereotype.Component;

@Component
public class MockLlmClient implements LlmClient {
    public String chat(String prompt) { return "Mock LLM response to: " + prompt; }
    public String chatWithSystem(String systemPrompt, String userPrompt) { return "Mock LLM response"; }
}
