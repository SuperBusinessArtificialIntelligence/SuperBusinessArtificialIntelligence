package ai.businessintelligence.governance.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class QualityRule {
    private Long id;
    private String name;
    private String description;
    private String ruleType;
    private Long targetTableId;
    private String targetColumn;
    private String targetTable;
    private String minValue;
    private String maxValue;
    private String customSql;
    private String ruleConfigJson;
    private String severity;
    private String scheduleCron;
    private LocalDateTime lastRunAt;
    private Integer notifyOnFail;
    private Integer status;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
