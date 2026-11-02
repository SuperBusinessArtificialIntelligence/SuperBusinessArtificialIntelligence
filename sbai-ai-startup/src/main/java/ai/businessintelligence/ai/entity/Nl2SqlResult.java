package ai.businessintelligence.ai.entity;

import lombok.Data;

@Data
public class Nl2SqlResult {
    private String sql;
    private String explanation;
    private Object data;
}
