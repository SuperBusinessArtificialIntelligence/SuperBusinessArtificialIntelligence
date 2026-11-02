package ai.businessintelligence.knowledge.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class KnowledgeDocument {
    private Long id;
    private String name;
    private String type;
    private Long size;
    private String status;
    private Integer chunkCount;
    private String filePath;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
