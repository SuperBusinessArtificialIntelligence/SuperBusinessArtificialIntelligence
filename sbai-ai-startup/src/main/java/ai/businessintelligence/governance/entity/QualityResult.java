package ai.businessintelligence.governance.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class QualityResult {
    private Long id;
    private Long ruleId;
    private String runId;
    private String status;
    private String actualValue;
    private String expectedValue;
    private Integer errorCount;
    private Integer totalCount;
    private Double passRate;
    private String errorSampleJson;
    private LocalDateTime checkedAt;
    private LocalDateTime createdAt;
}
