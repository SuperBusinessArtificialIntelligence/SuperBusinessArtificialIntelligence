package ai.businessintelligence.dataentry.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class DataEntryForm {
    private Long id;
    private String name;
    private String description;
    private Long datasourceId;
    private String targetTable;
    private String schemaJson;
    private Integer status;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
