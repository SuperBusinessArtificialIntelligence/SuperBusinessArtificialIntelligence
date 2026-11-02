package ai.businessintelligence.metric.dao;

import ai.businessintelligence.metric.entity.MetricValue;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class MetricValueDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<MetricValue> findByMetricId(Long metricId) { return jdbcTemplate.query("SELECT * FROM t_metric_value WHERE metric_id=? ORDER BY period_start DESC", new BeanPropertyRowMapper<>(MetricValue.class), metricId); }
    public int insert(MetricValue v) { return jdbcTemplate.update("INSERT INTO t_metric_value(metric_id,value,dimension_values_json,period_type,period_start,period_end,calculated_at) VALUES(?,?,?,?,?,?,?)", v.getMetricId(), v.getValue(), v.getDimensionValuesJson(), v.getPeriodType(), v.getPeriodStart(), v.getPeriodEnd(), v.getCalculatedAt()); }
    public int deleteByMetricId(Long metricId) { return jdbcTemplate.update("DELETE FROM t_metric_value WHERE metric_id=?", metricId); }
}
