package ai.businessintelligence.governance.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class LineageEdge {
    private Long id;
    private Long sourceTableId;
    private String sourceColumn;
    private Long targetTableId;
    private String targetColumn;
    private String transformationType;
    private Long etlTaskId;
    private String createdBy;
    private LocalDateTime createdAt;
    private Integer deleted;
}
