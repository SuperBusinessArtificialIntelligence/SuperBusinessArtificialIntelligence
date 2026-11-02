package ai.businessintelligence.visual.dto;

import lombok.Data;

@Data
public class ChartDrill {
    private String field;
    private Object value;
    private String next;
}
