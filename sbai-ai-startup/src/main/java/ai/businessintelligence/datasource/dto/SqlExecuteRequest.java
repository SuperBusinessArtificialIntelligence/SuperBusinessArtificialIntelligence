package ai.businessintelligence.datasource.dto;

import lombok.Data;

@Data
public class SqlExecuteRequest {
    private Long dataSourceId;
    private String sql;
    private Integer maxRows;
    private Integer timeoutSeconds;
    private Boolean allowDml;
}
