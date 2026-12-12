package ai.businessintelligence.visual.dto;

import lombok.Data;

@Data
public class FilterValuesRequest {
    private Long dataSourceId;
    private String table;
    private String field;
    private Integer limit;
}
