package ai.businessintelligence.etl.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class EtlPipeline {
    private Long id;
    private String name;
    private String description;
    private String dagDefinitionJson;
    private String scheduleCron;
    private String runMode;
    private Integer status;
    private LocalDateTime lastRunAt;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
