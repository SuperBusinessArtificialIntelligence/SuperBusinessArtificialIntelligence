package ai.businessintelligence.report.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ReportDefinition {
    private Long id;
    private String name;
    private String description;
    private String reportType;
    private Long dataSourceId;
    private String templateConfigJson;
    private String scheduleCron;
    /** 1=启用调度 0=停用；与 scheduleCron 搭配 */
    private Integer scheduleEnabled;
    private LocalDateTime lastRunAt;
    private Long createdByUserId;
    private String exportFormat;
    private Integer status;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
    /** 所属租户（NULL 视为默认租户 1） */
    private Long tenantId;
}
