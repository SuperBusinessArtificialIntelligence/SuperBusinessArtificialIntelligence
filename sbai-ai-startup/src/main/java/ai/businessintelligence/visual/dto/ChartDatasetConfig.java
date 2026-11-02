package ai.businessintelligence.visual.dto;

import java.util.List;
import lombok.Data;

@Data
public class ChartDatasetConfig {
    private String table;
    private String tableName;
    private List<String> fields;
    private List<String> dimensions;
    private List<String> metrics;
    private List<ChartFilter> filters;
    private String orderBy;
    private Integer limit;
}
