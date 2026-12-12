package ai.businessintelligence.metric.entity;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 指标阈值告警规则（对齐 Superset metric alerts 的核心能力）：
 * 定时执行只读 SQL 得到指标值，与阈值比较，越界时按渠道通知订阅人（带静默窗口防轰炸）。
 */
@Data
public class MetricAlertRule {
    public static final String STATUS_OK = "OK";
    public static final String STATUS_ALERT = "ALERT";
    public static final String STATUS_ERROR = "ERROR";

    private Long id;
    private String name;
    private Long dataSourceId;
    /** 只读指标 SQL：返回单行单列数值，如 SELECT SUM(amount) FROM sales WHERE dt = '2026-12-11' */
    private String metricSql;
    /** 比较运算符：= != > < >= <= */
    private String operator;
    private Double threshold;
    private String scheduleCron;
    private Integer enabled;
    /** 触发后静默分钟数，防止每轮调度重复轰炸；默认 60 */
    private Integer quietMinutes;
    /** 订阅人：逗号分隔的用户 ID；为空则只记录不通知 */
    private String recipients;
    /** 通知渠道：IN_APP / EMAIL / IM（同 NotificationService 约定） */
    private String channel;
    private LocalDateTime lastRunAt;
    private LocalDateTime lastTriggeredAt;
    private Double lastValue;
    private String lastStatus;
    private String description;
    private String createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
