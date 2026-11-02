package ai.businessintelligence.ai.llm;

import lombok.Data;

@Data
public class LlmResponse {
    private String content;
    private Integer tokensUsed;
    private String finishReason;
    private ToolCallResult toolCall;
}
