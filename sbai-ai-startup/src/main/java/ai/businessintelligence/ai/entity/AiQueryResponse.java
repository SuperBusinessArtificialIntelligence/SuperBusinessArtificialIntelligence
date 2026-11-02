package ai.businessintelligence.ai.entity;

import lombok.Data;

@Data
public class AiQueryResponse {
    private String sql;
    private String explanation;
    private Object data;
    private String chartRecommendation;
}
