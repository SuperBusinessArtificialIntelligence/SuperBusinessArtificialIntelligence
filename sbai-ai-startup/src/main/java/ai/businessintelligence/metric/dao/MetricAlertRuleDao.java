package ai.businessintelligence.metric.dao;

import ai.businessintelligence.metric.entity.MetricAlertRule;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class MetricAlertRuleDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<MetricAlertRule> rowMapper = new BeanPropertyRowMapper<>(MetricAlertRule.class);

    public List<MetricAlertRule> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_metric_alert_rule WHERE deleted=0 ORDER BY id DESC", rowMapper);
    }

    public MetricAlertRule findById(Long id) {
        List<MetricAlertRule> list = jdbcTemplate.query("SELECT * FROM t_metric_alert_rule WHERE id=? AND deleted=0", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public Long insert(MetricAlertRule t) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var ps = connection.prepareStatement(
                "INSERT INTO t_metric_alert_rule(name,data_source_id,metric_sql,operator,threshold,schedule_cron,enabled,quiet_minutes,recipients,channel,description,created_by) "
                    + "VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
                java.sql.Statement.RETURN_GENERATED_KEYS);
            fill(ps, t, true);
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public int update(MetricAlertRule t) {
        return jdbcTemplate.update(
            "UPDATE t_metric_alert_rule SET name=?,data_source_id=?,metric_sql=?,operator=?,threshold=?,schedule_cron=?,enabled=?,quiet_minutes=?,recipients=?,channel=?,"
                + "last_run_at=?,last_triggered_at=?,last_value=?,last_status=?,description=? WHERE id=? AND deleted=0",
            t.getName(), t.getDataSourceId(), t.getMetricSql(), t.getOperator(), t.getThreshold(), t.getScheduleCron(),
            t.getEnabled() == null ? 1 : t.getEnabled(), t.getQuietMinutes() == null ? 60 : t.getQuietMinutes(),
            t.getRecipients(), t.getChannel(), t.getLastRunAt(), t.getLastTriggeredAt(), t.getLastValue(), t.getLastStatus(),
            t.getDescription(), t.getId());
    }

    private void fill(java.sql.PreparedStatement ps, MetricAlertRule t, boolean forInsert) throws java.sql.SQLException {
        ps.setString(1, t.getName());
        if (t.getDataSourceId() == null) ps.setObject(2, null); else ps.setLong(2, t.getDataSourceId());
        ps.setString(3, t.getMetricSql());
        ps.setString(4, t.getOperator());
        if (t.getThreshold() == null) ps.setObject(5, null); else ps.setDouble(5, t.getThreshold());
        ps.setString(6, t.getScheduleCron());
        ps.setInt(7, t.getEnabled() == null ? 1 : t.getEnabled());
        ps.setInt(8, t.getQuietMinutes() == null ? 60 : t.getQuietMinutes());
        ps.setString(9, t.getRecipients());
        ps.setString(10, t.getChannel());
        if (forInsert) {
            ps.setString(11, t.getDescription());
            ps.setString(12, t.getCreatedBy());
        }
    }

    public int softDelete(Long id) {
        return jdbcTemplate.update("UPDATE t_metric_alert_rule SET deleted=1 WHERE id=?", id);
    }
}
