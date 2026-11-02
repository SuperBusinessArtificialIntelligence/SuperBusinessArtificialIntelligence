package ai.businessintelligence.visual.dto;

import java.util.List;
import lombok.Data;

@Data
public class ChartFilter {
    private String field;
    private String column;
    private String operator;
    private Object value;
    private List<Object> values;
}
