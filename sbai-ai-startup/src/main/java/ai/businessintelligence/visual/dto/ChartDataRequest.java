package ai.businessintelligence.visual.dto;

import java.util.List;
import lombok.Data;

@Data
public class ChartDataRequest {
    private Long dataSourceId;
    private List<String> fields;
    private List<ChartFilter> filters;
    private String orderBy;
    private Integer limit;
    private ChartDrill drill;
}
