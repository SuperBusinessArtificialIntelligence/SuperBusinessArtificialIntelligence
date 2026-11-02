package ai.businessintelligence.metric.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class MetricDefinition {
    private Long id;
    private String code;
    private String name;
    private String description;
    private String expression;
    private String aggregationType;
    private Long dataSourceId;
    private String sourceTable;
    private String dimensionFields;
    private String filterCondition;
    private String unit;
    private Integer refreshInterval;
    private Integer status;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
