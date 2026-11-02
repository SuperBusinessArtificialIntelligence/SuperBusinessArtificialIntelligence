package ai.businessintelligence.ai.llm;

import org.springframework.stereotype.Component;

@Component
public class OllamaLlmClient implements LlmClient {
    public String chat(String prompt) { return "Ollama response to: " + prompt; }
    public String chatWithSystem(String systemPrompt, String userPrompt) { return "Ollama response"; }
}
