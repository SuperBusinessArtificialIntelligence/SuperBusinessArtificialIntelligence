package ai.businessintelligence.ai.entity;

import lombok.Data;

@Data
public class AiQueryRequest {
    private Long dataSourceId;
    private String question;
}
