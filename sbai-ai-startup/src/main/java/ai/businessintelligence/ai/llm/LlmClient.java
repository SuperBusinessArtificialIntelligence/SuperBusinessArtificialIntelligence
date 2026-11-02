package ai.businessintelligence.ai.llm;

public interface LlmClient {
    String chat(String prompt);
    String chatWithSystem(String systemPrompt, String userPrompt);
}
