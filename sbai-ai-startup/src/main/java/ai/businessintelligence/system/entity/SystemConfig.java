package ai.businessintelligence.system.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class SystemConfig {
    private Long id;
    private String configKey;
    private String configValue;
    private String configGroup;
    private String description;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
}
