package ai.businessintelligence.ai.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AiModel {
    private Long id;
    private String name;
    private String provider;
    private String modelType;
    private String endpoint;
    private String apiKey;
    private Integer maxTokens;
    private Double temperature;
    private Boolean enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
