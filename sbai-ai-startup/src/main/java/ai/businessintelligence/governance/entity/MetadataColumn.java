package ai.businessintelligence.governance.entity;

import lombok.Data;

@Data
public class MetadataColumn {
    private Long id;
    private Long tableId;
    private String columnName;
    private String columnType;
    private String columnComment;
    private Integer nullable;
    private Integer primaryKey;
    private String defaultValue;
    private Integer ordinalPosition;
    private Integer deleted;
}
