package ai.businessintelligence.metric.entity;

import java.time.LocalDateTime;
import lombok.Data;

/** 告警评估历史：每次触发/异常都落一条，便于回溯与静默窗口判断之外的审计。 */
@Data
public class MetricAlertLog {
    private Long id;
    private Long ruleId;
    private String ruleName;
    /** 本字段名为 metricValue（数据库列 metric_value）：value 是 H2 保留字，且便于前端读取 */
    private Double metricValue;
    private Double threshold;
    private String operator;
    /** ALERT（越界触发）/ ERROR（SQL 或取值失败） */
    private String status;
    private String message;
    private Integer notified;
    private LocalDateTime createdAt;
}
