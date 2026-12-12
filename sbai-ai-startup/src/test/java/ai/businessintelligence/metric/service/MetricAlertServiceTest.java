package ai.businessintelligence.metric.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.QueryColumn;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.datasource.service.DataSourceService;
import ai.businessintelligence.metric.dao.MetricAlertLogDao;
import ai.businessintelligence.metric.dao.MetricAlertRuleDao;
import ai.businessintelligence.metric.entity.MetricAlertLog;
import ai.businessintelligence.metric.entity.MetricAlertRule;
import ai.businessintelligence.notification.service.NotificationService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.util.ReflectionTestUtils;

class MetricAlertServiceTest {

    private static final String JDBC_URL = "jdbc:h2:mem:alerttest;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=FALSE";

    private final MetricAlertRuleDao ruleDao = new MetricAlertRuleDao();
    private final MetricAlertLogDao logDao = new MetricAlertLogDao();
    private final DataSourceService dataSourceService = mock(DataSourceService.class);
    private final NotificationService notificationService = mock(NotificationService.class);

    private MetricAlertService service;
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(JDBC_URL, "sa", "");
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS t_metric_alert_rule ("
            + "id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(128), data_source_id BIGINT, "
            + "metric_sql CLOB, operator VARCHAR(8), threshold DOUBLE, schedule_cron VARCHAR(64), "
            + "enabled TINYINT DEFAULT 1, quiet_minutes INT, recipients VARCHAR(256), channel VARCHAR(16), "
            + "last_run_at DATETIME, last_triggered_at DATETIME, last_value DOUBLE, last_status VARCHAR(16), "
            + "description VARCHAR(256), created_by VARCHAR(64), created_at DATETIME, updated_at DATETIME, deleted TINYINT DEFAULT 0)");
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS t_metric_alert_log ("
            + "id BIGINT AUTO_INCREMENT PRIMARY KEY, rule_id BIGINT, rule_name VARCHAR(128), metric_value DOUBLE, "
            + "threshold DOUBLE, operator VARCHAR(8), status VARCHAR(16), message VARCHAR(1024), "
            + "notified INT, created_at DATETIME)");
        jdbcTemplate.update("DELETE FROM t_metric_alert_rule");
        jdbcTemplate.update("DELETE FROM t_metric_alert_log");

        ReflectionTestUtils.setField(ruleDao, "jdbcTemplate", jdbcTemplate);
        ReflectionTestUtils.setField(logDao, "jdbcTemplate", jdbcTemplate);

        service = new MetricAlertService();
        ReflectionTestUtils.setField(service, "alertRuleDao", ruleDao);
        ReflectionTestUtils.setField(service, "alertLogDao", logDao);
        ReflectionTestUtils.setField(service, "dataSourceService", dataSourceService);
        ReflectionTestUtils.setField(service, "notificationService", notificationService);
    }

    private MetricAlertRule newRule(Double threshold, String operator) {
        MetricAlertRule rule = new MetricAlertRule();
        rule.setName("日销售额告警");
        rule.setDataSourceId(1L);
        rule.setMetricSql("SELECT SUM(amount) FROM sales");
        rule.setOperator(operator);
        rule.setThreshold(threshold);
        rule.setRecipients("2, 3");
        rule.setChannel("IN_APP");
        return rule;
    }

    private void mockQuery(Number value) {
        QueryResult result = new QueryResult();
        result.setColumns(List.of(new QueryColumn("value", "value", "BIGINT")));
        result.setRows(List.<List<Object>>of(List.of(value)));
        when(dataSourceService.query(any(SqlExecuteRequest.class))).thenReturn(result);
    }

    @Test
    @DisplayName("越界触发：落告警日志并通知全部订阅人")
    void breachTriggersLogAndNotification() {
        mockQuery(150);
        MetricAlertRule rule = service.create(newRule(100d, ">"));

        Map<String, Object> result = service.evaluate(rule, LocalDateTime.now());

        assertThat(result.get("breach")).isEqualTo(true);
        assertThat(result.get("notified")).isEqualTo(2);
        assertThat(rule.getLastStatus()).isEqualTo("ALERT");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM t_metric_alert_log WHERE status='ALERT'", Integer.class)).isEqualTo(1);
        verify(notificationService, org.mockito.Mockito.times(2)).sendNotification(any());
    }

    @Test
    @DisplayName("未越界：状态 OK，不落日志不通知")
    void healthyDoesNothing() {
        mockQuery(50);
        MetricAlertRule rule = service.create(newRule(100d, ">"));

        Map<String, Object> result = service.evaluate(rule, LocalDateTime.now());

        assertThat(result.get("breach")).isEqualTo(false);
        assertThat(rule.getLastStatus()).isEqualTo("OK");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM t_metric_alert_log", Integer.class)).isEqualTo(0);
        verify(notificationService, never()).sendNotification(any());
    }

    @Test
    @DisplayName("静默窗口：重复越界不再轰炸通知")
    void quietWindowSuppressesRepeat() {
        mockQuery(150);
        MetricAlertRule rule = service.create(newRule(100d, ">"));
        LocalDateTime now = LocalDateTime.now();

        service.evaluate(rule, now);
        Map<String, Object> second = service.evaluate(rule, now.plusMinutes(10));

        assertThat(second.get("quiet")).isEqualTo(true);
        assertThat(second.containsKey("notified")).isFalse();
        verify(notificationService, org.mockito.Mockito.times(2)).sendNotification(any());
    }

    @Test
    @DisplayName("非法运算符与 INSERT SQL 在保存时被拒绝")
    void validatesRule() {
        assertThatThrownBy(() -> service.create(newRule(100d, "LIKE")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("非法比较运算符");

        MetricAlertRule badSql = newRule(100d, ">");
        badSql.setMetricSql("DELETE FROM sales");
        assertThatThrownBy(() -> service.create(badSql))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("指标 SQL 返回非数值 → ERROR 状态并落异常日志")
    void nonNumericValueMarksError() {
        QueryResult result = new QueryResult();
        result.setColumns(List.of(new QueryColumn("value", "value", "VARCHAR")));
        result.setRows(List.<List<Object>>of(List.of("not-a-number")));
        when(dataSourceService.query(any(SqlExecuteRequest.class))).thenReturn(result);
        MetricAlertRule rule = service.create(newRule(100d, ">"));

        Map<String, Object> out = service.evaluate(rule, LocalDateTime.now());

        assertThat(rule.getLastStatus()).isEqualTo("ERROR");
        assertThat(out).containsKey("error");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM t_metric_alert_log WHERE status='ERROR'", Integer.class)).isEqualTo(1);
    }

    @Test
    @DisplayName("比较运算符语义正确（>= 与 = 与 !=）")
    void operatorSemantics() {
        mockQuery(100);
        MetricAlertRule ge = service.create(newRule(100d, ">="));
        assertThat(service.evaluate(ge, LocalDateTime.now()).get("breach")).isEqualTo(true);

        mockQuery(100);
        MetricAlertRule neq = service.create(newRule(100d, "!="));
        // 值等于阈值时 != 不算越界
        assertThat(service.evaluate(neq, LocalDateTime.now()).get("breach")).isEqualTo(false);

        mockQuery(90);
        MetricAlertRule neqBreach = service.create(newRule(100d, "!="));
        assertThat(service.evaluate(neqBreach, LocalDateTime.now()).get("breach")).isEqualTo(true);

        mockQuery(99);
        MetricAlertRule eq = service.create(newRule(100d, "="));
        assertThat(service.evaluate(eq, LocalDateTime.now()).get("breach")).isEqualTo(false);
    }
}
