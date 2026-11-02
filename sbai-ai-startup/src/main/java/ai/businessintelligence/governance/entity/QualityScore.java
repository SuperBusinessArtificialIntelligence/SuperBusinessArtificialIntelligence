package ai.businessintelligence.governance.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class QualityScore {
    private Long id;
    private String sourceType;
    private Long sourceId;
    private Double score;
    private Integer ruleCount;
    private Integer passCount;
    private LocalDateTime checkedAt;
    private LocalDateTime createdAt;
}
