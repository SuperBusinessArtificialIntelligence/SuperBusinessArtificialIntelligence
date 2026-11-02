package ai.businessintelligence.olap.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class CubeDefinition {
    private Long id;
    private String name;
    private String description;
    private String sourceTable;
    private Long dataSourceId;
    private String dimensionsJson;
    private String measuresJson;
    private Integer status;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
