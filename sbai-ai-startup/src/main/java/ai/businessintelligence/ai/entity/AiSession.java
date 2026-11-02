package ai.businessintelligence.ai.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AiSession {
    private Long id;
    private Long userId;
    private String title;
    private String agentType;
    private String contextJson;
    private Integer status;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
