package ai.businessintelligence.olap.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class OlapAnalysis {
    private Long id;
    private String name;
    private Long cubeId;
    private String queryConfigJson;
    private String description;
    private Integer shared;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
