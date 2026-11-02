package ai.businessintelligence.knowledge.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class KnowledgeSetting {
    private Long id;
    private Integer chunkSize;
    private Integer chunkOverlap;
    private String embeddingModel;
    private String updatedBy;
    private LocalDateTime updatedAt;
}
