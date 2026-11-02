package ai.businessintelligence.ai.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AiMessage {
    private Long id;
    private Long sessionId;
    private String role;
    private String messageType;
    private String content;
    private String metadataJson;
    private Integer tokensUsed;
    private LocalDateTime createdAt;
}
