package ai.businessintelligence.ai.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AiEmbedding {
    private Long id;
    private String sourceType;
    private Long sourceId;
    private String content;
    private String embedding;
    private LocalDateTime createdAt;
}
