package ai.businessintelligence.visual.dao;

import ai.businessintelligence.visual.entity.DashboardAcl;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class DashboardAclDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<DashboardAcl> rowMapper = new BeanPropertyRowMapper<>(DashboardAcl.class);

    public List<DashboardAcl> findByDashboard(Long dashboardId) {
        return jdbcTemplate.query("SELECT * FROM t_visual_dashboard_acl WHERE dashboard_id=?", rowMapper, dashboardId);
    }

    public Long insert(DashboardAcl t) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var ps = connection.prepareStatement(
                "INSERT INTO t_visual_dashboard_acl(dashboard_id,role_code,user_id,effect,created_by) VALUES(?,?,?,?,?)",
                java.sql.Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, t.getDashboardId());
            ps.setString(2, t.getRoleCode());
            if (t.getUserId() == null) ps.setObject(3, null); else ps.setLong(3, t.getUserId());
            ps.setString(4, t.getEffect());
            ps.setString(5, t.getCreatedBy());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public int delete(Long id) {
        return jdbcTemplate.update("DELETE FROM t_visual_dashboard_acl WHERE id=?", id);
    }
}
