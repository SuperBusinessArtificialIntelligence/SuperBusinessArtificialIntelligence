package ai.businessintelligence.governance.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class MetadataTable {
    private Long id;
    private Long datasourceId;
    private String schemaName;
    private String tableName;
    private String tableComment;
    private String tableType;
    private Long rowCount;
    private Long sizeBytes;
    private Integer syncStatus;
    private LocalDateTime lastSyncAt;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
