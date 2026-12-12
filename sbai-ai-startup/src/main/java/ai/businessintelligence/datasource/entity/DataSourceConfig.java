package ai.businessintelligence.datasource.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class DataSourceConfig {
    private Long id;
    private String name;
    private String typeCode;
    private String connConfigJson;
    private String description;
    private Integer healthStatus;
    private LocalDateTime lastHeartbeatAt;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
    /** 所属租户（NULL 视为默认租户 1；创建时自动带上创建者租户） */
    private Long tenantId;
}
