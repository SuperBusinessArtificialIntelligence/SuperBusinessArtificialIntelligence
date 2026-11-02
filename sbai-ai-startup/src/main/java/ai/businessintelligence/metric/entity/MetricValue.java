package ai.businessintelligence.metric.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class MetricValue {
    private Long id;
    private Long metricId;
    private BigDecimal value;
    private String dimensionValuesJson;
    private String periodType;
    private LocalDateTime periodStart;
    private LocalDateTime periodEnd;
    private LocalDateTime calculatedAt;
}
