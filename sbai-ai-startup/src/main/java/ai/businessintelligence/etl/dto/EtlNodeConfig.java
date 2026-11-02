package ai.businessintelligence.etl.dto;

import lombok.Data;

@Data
public class EtlNodeConfig {
    private String type;
    private String table;
    private String sql;
    private Long dataSourceId;
}
