package ai.businessintelligence.visual.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class Dashboard {
    private Long id;
    private String name;
    private String description;
    private String layoutJson;
    private Integer autoRefreshSeconds;
    private Integer shareStatus;
    private String tags;
    private String thumbnailUrl;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
    /** 所属租户（NULL 视为默认租户 1） */
    private Long tenantId;
}
