package ai.businessintelligence.knowledge.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class KnowledgeChunk {
    private Long id;
    private Long documentId;
    private Integer chunkIndex;
    private String content;
    private LocalDateTime createdAt;
}
