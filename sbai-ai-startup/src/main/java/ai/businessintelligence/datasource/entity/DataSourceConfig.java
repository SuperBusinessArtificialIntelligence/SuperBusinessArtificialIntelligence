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
}
