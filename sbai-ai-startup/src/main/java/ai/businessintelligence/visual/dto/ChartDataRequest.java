package ai.businessintelligence.visual.dto;

import java.util.List;
import lombok.Data;

@Data
public class ChartDataRequest {
    private Long dataSourceId;
    private List<String> fields;
    private List<String> dimensions;
    private List<String> metrics;
    private List<ChartFilter> filters;
    private List<ChartFilter> having;
    private String timeColumn;
    private String timeGrain;
    private String orderBy;
    private Integer limit;
    private ChartDrill drill;
}
