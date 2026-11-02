package ai.businessintelligence.olap.entity;

import java.util.List;
import lombok.Data;

@Data
public class CubeQueryRequest {
    private Long cubeId;
    private Long dataSourceId;
    private List<String> dimensions;
    private List<String> measures;
    private List<String> filters;
    private String orderBy;
    private Integer limit;
}
