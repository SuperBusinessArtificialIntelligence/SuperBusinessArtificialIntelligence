package ai.businessintelligence.metric.service;

import ai.businessintelligence.common.sql.SqlTemplate;
import ai.businessintelligence.common.sql.SqlTokens;
import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.datasource.service.DataSourceService;
import ai.businessintelligence.datasource.support.SqlGuard;
import ai.businessintelligence.metric.dao.MetricAlertLogDao;
import ai.businessintelligence.metric.dao.MetricAlertRuleDao;
import ai.businessintelligence.metric.entity.MetricAlertLog;
import ai.businessintelligence.metric.entity.MetricAlertRule;
import ai.businessintelligence.notification.entity.NotificationRecord;
import ai.businessintelligence.notification.service.NotificationService;
import ai.businessintelligence.scheduler.CronSupport;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 指标阈值告警：定时执行只读指标 SQL → 与阈值比较 → 越界时落日志并按渠道通知。
 *
 * <p>与 Superset metric alerts 对齐的核心语义：
 * SQL 白名单校验（只读）、比较运算符白名单、静默窗口防轰炸、评估历史可回溯。
 */
@Service
public class MetricAlertService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Set<String> OPERATORS = Set.of("=", "!=", ">", "<", ">=", "<=");
    private static final int DEFAULT_QUIET_MINUTES = 60;

    @Autowired private MetricAlertRuleDao alertRuleDao;
    @Autowired private MetricAlertLogDao alertLogDao;
    @Autowired private DataSourceService dataSourceService;
    // 单元测试手动构造时可为 null：跳过通知发送
    @Autowired(required = false)
    private NotificationService notificationService;

    public List<MetricAlertRule> list() {
        return alertRuleDao.findAll();
    }

    public MetricAlertRule get(Long id) {
        MetricAlertRule rule = alertRuleDao.findById(id);
        if (rule == null) {
            throw new IllegalArgumentException("告警规则不存在：" + id);
        }
        return rule;
    }

    public List<MetricAlertLog> logs(Long ruleId) {
        get(ruleId);
        return alertLogDao.findByRule(ruleId);
    }

    public MetricAlertRule create(MetricAlertRule rule) {
        validate(rule);
        Long id = alertRuleDao.insert(rule);
        rule.setId(id);
        return rule;
    }

    public MetricAlertRule update(Long id, MetricAlertRule rule) {
        MetricAlertRule existing = get(id);
        if (rule.getName() != null) existing.setName(rule.getName());
        if (rule.getDataSourceId() != null) existing.setDataSourceId(rule.getDataSourceId());
        if (rule.getMetricSql() != null) existing.setMetricSql(rule.getMetricSql());
        if (rule.getOperator() != null) existing.setOperator(rule.getOperator());
        if (rule.getThreshold() != null) existing.setThreshold(rule.getThreshold());
        if (rule.getScheduleCron() != null) existing.setScheduleCron(rule.getScheduleCron());
        if (rule.getEnabled() != null) existing.setEnabled(rule.getEnabled());
        if (rule.getQuietMinutes() != null) existing.setQuietMinutes(rule.getQuietMinutes());
        if (rule.getRecipients() != null) existing.setRecipients(rule.getRecipients());
        if (rule.getChannel() != null) existing.setChannel(rule.getChannel());
        if (rule.getDescription() != null) existing.setDescription(rule.getDescription());
        validate(existing);
        alertRuleDao.update(existing);
        return get(id);
    }

    public void delete(Long id) {
        get(id);
        alertRuleDao.softDelete(id);
    }

    /** 手动触发评估（调度器按 cron 调用同一入口）。 */
    public Map<String, Object> evaluate(Long id) {
        MetricAlertRule rule = get(id);
        return evaluate(rule, LocalDateTime.now());
    }

    /** 供调度器批量调用的评估入口。 */
    public Map<String, Object> evaluate(MetricAlertRule rule, LocalDateTime now) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ruleId", rule.getId());
        out.put("name", rule.getName());
        rule.setLastRunAt(now);
        try {
            String sql = rule.getMetricSql().trim();
            sql = SqlTemplate.render(sql, SqlTemplate.currentUserContext(null));
            SqlGuard.validate(sql, false);
            SqlExecuteRequest request = new SqlExecuteRequest();
            request.setDataSourceId(rule.getDataSourceId());
            request.setSql(sql);
            request.setMaxRows(2);
            QueryResult result = dataSourceService.query(request);
            Double value = extractValue(result);
            boolean breach = isBreach(value, rule.getOperator(), rule.getThreshold());

            rule.setLastValue(value);
            rule.setLastStatus(breach ? MetricAlertRule.STATUS_ALERT : MetricAlertRule.STATUS_OK);
            out.put("value", value);
            out.put("threshold", rule.getThreshold());
            out.put("operator", rule.getOperator());
            out.put("breach", breach);

            if (breach) {
                boolean inQuiet = inQuietWindow(rule, now);
                out.put("quiet", inQuiet);
                if (!inQuiet) {
                    String message = String.format("指标 [%s] 当前值 %s %s 阈值 %s（评估时间 %s，SQL：%s）",
                        rule.getName(), value, rule.getOperator(), rule.getThreshold(), now.format(FMT), sql);
                    int notified = notify(rule, message);
                    MetricAlertLog log = new MetricAlertLog();
                    log.setRuleId(rule.getId());
                    log.setRuleName(rule.getName());
                    log.setMetricValue(value);
                    log.setThreshold(rule.getThreshold());
                    log.setOperator(rule.getOperator());
                    log.setStatus("ALERT");
                    log.setMessage(message);
                    log.setNotified(notified);
                    log.setCreatedAt(now);
                    alertLogDao.insert(log);
                    rule.setLastTriggeredAt(now);
                    out.put("notified", notified);
                }
            }
        } catch (Exception e) {
            rule.setLastStatus(MetricAlertRule.STATUS_ERROR);
            MetricAlertLog log = new MetricAlertLog();
            log.setRuleId(rule.getId());
            log.setRuleName(rule.getName());
            log.setThreshold(rule.getThreshold());
            log.setOperator(rule.getOperator());
            log.setStatus("ERROR");
            log.setMessage(e.getMessage());
            log.setNotified(0);
            log.setCreatedAt(now);
            try {
                alertLogDao.insert(log);
            } catch (Exception ignored) {
                // 日志失败不影响状态返回
            }
            out.put("error", e.getMessage());
        }
        alertRuleDao.update(rule);
        out.put("status", rule.getLastStatus());
        return out;
    }

    private boolean inQuietWindow(MetricAlertRule rule, LocalDateTime now) {
        LocalDateTime last = rule.getLastTriggeredAt();
        if (last == null) {
            return false;
        }
        int quiet = rule.getQuietMinutes() == null ? DEFAULT_QUIET_MINUTES : rule.getQuietMinutes();
        return last.plusMinutes(quiet).isAfter(now);
    }

    private int notify(MetricAlertRule rule, String message) {
        if (notificationService == null || !StringUtils.hasText(rule.getRecipients())) {
            return 0;
        }
        int count = 0;
        for (String part : rule.getRecipients().split(",")) {
            String trimmed = part.trim();
            if (!trimmed.matches("\\d+")) {
                continue;
            }
            try {
                NotificationRecord record = new NotificationRecord();
                record.setUserId(Long.parseLong(trimmed));
                record.setType("ALERT");
                record.setTitle("指标告警：" + rule.getName());
                record.setContent(message);
                record.setChannel(rule.getChannel() == null ? "IN_APP" : rule.getChannel().toUpperCase(Locale.ROOT));
                record.setStatus(1);
                notificationService.sendNotification(record);
                count++;
            } catch (Exception e) {
                // 单个订阅失败不影响其他订阅
            }
        }
        return count;
    }

    private Double extractValue(QueryResult result) {
        if (result == null || result.getRows() == null || result.getRows().isEmpty()
            || result.getRows().get(0) == null || result.getRows().get(0).isEmpty()) {
            throw new IllegalArgumentException("指标 SQL 未返回数值（需返回单行单列）");
        }
        Object raw = result.getRows().get(0).get(0);
        if (raw instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(raw));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("指标 SQL 返回值不是数值：" + raw);
        }
    }

    private boolean isBreach(Double value, String operator, Double threshold) {
        if (value == null || threshold == null) {
            return false;
        }
        String op = operator == null ? ">" : operator.trim();
        int cmp = Double.compare(value, threshold);
        return switch (op) {
            case ">" -> cmp > 0;
            case ">=" -> cmp >= 0;
            case "<" -> cmp < 0;
            case "<=" -> cmp <= 0;
            case "=" -> cmp == 0;
            case "!=" -> cmp != 0;
            default -> throw new IllegalArgumentException("非法比较运算符：" + operator);
        };
    }

    private void validate(MetricAlertRule rule) {
        if (rule == null || !StringUtils.hasText(rule.getName())) {
            throw new IllegalArgumentException("告警规则名称不能为空");
        }
        if (rule.getDataSourceId() == null) {
            throw new IllegalArgumentException("告警规则必须绑定数据源");
        }
        if (!StringUtils.hasText(rule.getMetricSql())) {
            throw new IllegalArgumentException("告警规则必须指定指标 SQL");
        }
        SqlTemplate.validate(rule.getMetricSql());
        SqlGuard.validate(SqlTemplate.render(rule.getMetricSql(), SqlTemplate.currentUserContext(null)), false);
        String operator = rule.getOperator() == null ? ">" : rule.getOperator().trim();
        if (!OPERATORS.contains(operator)) {
            throw new IllegalArgumentException("非法比较运算符：" + rule.getOperator());
        }
        rule.setOperator(operator);
        if (rule.getThreshold() == null) {
            throw new IllegalArgumentException("告警规则必须指定阈值");
        }
        if (StringUtils.hasText(rule.getScheduleCron()) && !CronSupport.isValid(rule.getScheduleCron())) {
            throw new IllegalArgumentException("非法 cron 表达式：" + rule.getScheduleCron());
        }
        if (StringUtils.hasText(rule.getChannel())) {
            String channel = rule.getChannel().trim().toUpperCase(Locale.ROOT);
            if (!List.of("IN_APP", "EMAIL", "IM").contains(channel)) {
                throw new IllegalArgumentException("非法通知渠道：" + rule.getChannel());
            }
            rule.setChannel(channel);
        }
        if (StringUtils.hasText(rule.getRecipients())) {
            for (String part : rule.getRecipients().split(",")) {
                String trimmed = part.trim();
                if (StringUtils.hasText(trimmed) && !SqlTokens.isIdentifier(trimmed) && !trimmed.matches("\\d+")) {
                    throw new IllegalArgumentException("订阅人必须是数字用户 ID，逗号分隔");
                }
            }
        }
    }
}
