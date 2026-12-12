package ai.businessintelligence.metric.dao;

import ai.businessintelligence.metric.entity.MetricAlertLog;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class MetricAlertLogDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<MetricAlertLog> rowMapper = new BeanPropertyRowMapper<>(MetricAlertLog.class);

    public List<MetricAlertLog> findByRule(Long ruleId) {
        return jdbcTemplate.query("SELECT * FROM t_metric_alert_log WHERE rule_id=? ORDER BY id DESC LIMIT 100", rowMapper, ruleId);
    }

    public Long insert(MetricAlertLog t) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var ps = connection.prepareStatement(
                "INSERT INTO t_metric_alert_log(rule_id,rule_name,metric_value,threshold,operator,status,message,notified) VALUES(?,?,?,?,?,?,?,?)",
                java.sql.Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, t.getRuleId());
            ps.setString(2, t.getRuleName());
            if (t.getMetricValue() == null) ps.setObject(3, null); else ps.setDouble(3, t.getMetricValue());
            if (t.getThreshold() == null) ps.setObject(4, null); else ps.setDouble(4, t.getThreshold());
            ps.setString(5, t.getOperator());
            ps.setString(6, t.getStatus());
            ps.setString(7, t.getMessage());
            ps.setInt(8, t.getNotified() == null ? 0 : t.getNotified());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }
}
