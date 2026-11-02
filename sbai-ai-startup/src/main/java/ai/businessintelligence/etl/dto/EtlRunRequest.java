package ai.businessintelligence.etl.dto;

import lombok.Data;

@Data
public class EtlRunRequest {
    private Long dataSourceId;
    private Integer maxRows;
}
