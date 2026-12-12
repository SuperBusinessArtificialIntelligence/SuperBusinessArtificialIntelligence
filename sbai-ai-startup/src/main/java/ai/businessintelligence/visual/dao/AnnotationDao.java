package ai.businessintelligence.visual.dao;

import ai.businessintelligence.visual.entity.Annotation;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class AnnotationDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<Annotation> mapper = new BeanPropertyRowMapper<>(Annotation.class);

    public List<Annotation> findByDashboard(Long dashboardId, Long chartId) {
        if (chartId != null) {
            return jdbcTemplate.query(
                "SELECT * FROM t_annotation WHERE dashboard_id=? AND (chart_id IS NULL OR chart_id=?) ORDER BY time_value",
                mapper, dashboardId, chartId);
        }
        return jdbcTemplate.query(
            "SELECT * FROM t_annotation WHERE dashboard_id=? ORDER BY time_value", mapper, dashboardId);
    }

    public Annotation findById(Long id) {
        List<Annotation> rows = jdbcTemplate.query("SELECT * FROM t_annotation WHERE id=?", mapper, id);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public Long insert(Annotation a) {
        KeyHolder holder = new GeneratedKeyHolder();
        jdbcTemplate.update(
            conn -> {
                PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO t_annotation(dashboard_id, chart_id, time_value, end_value, label, color, created_by, tenant_id, created_at, updated_at)"
                        + " VALUES(?,?,?,?,?,?,?,?,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)",
                    Statement.RETURN_GENERATED_KEYS);
                ps.setObject(1, a.getDashboardId());
                ps.setObject(2, a.getChartId());
                ps.setString(3, a.getTimeValue());
                ps.setString(4, a.getEndValue());
                ps.setString(5, a.getLabel());
                ps.setString(6, a.getColor());
                ps.setString(7, a.getCreatedBy());
                ps.setObject(8, a.getTenantId());
                return ps;
            },
            holder);
        // H2 会把 DEFAULT CURRENT_TIMESTAMP 列也列为生成键，须按列名取 id
        if (holder.getKeys() != null) {
            for (var entry : holder.getKeys().entrySet()) {
                if (entry.getKey() != null && entry.getKey().equalsIgnoreCase("id") && entry.getValue() instanceof Number n) {
                    return n.longValue();
                }
            }
        }
        return holder.getKey() != null ? holder.getKey().longValue() : null;
    }

    public int update(Annotation a) {
        return jdbcTemplate.update(
            "UPDATE t_annotation SET chart_id=?, time_value=?, end_value=?, label=?, color=?, updated_at=CURRENT_TIMESTAMP WHERE id=?",
            a.getChartId(), a.getTimeValue(), a.getEndValue(), a.getLabel(), a.getColor(), a.getId());
    }

    public int delete(Long id) {
        return jdbcTemplate.update("DELETE FROM t_annotation WHERE id=?", id);
    }
}
