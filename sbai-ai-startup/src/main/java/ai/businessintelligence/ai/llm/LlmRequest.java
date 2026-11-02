package ai.businessintelligence.ai.llm;

import lombok.Data;
import java.util.List;

@Data
public class LlmRequest {
    private String model;
    private String prompt;
    private String systemPrompt;
    private Double temperature;
    private Integer maxTokens;
    private List<FunctionSpec> tools;
}
