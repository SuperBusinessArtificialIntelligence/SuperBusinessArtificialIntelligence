package ai.businessintelligence.visual.dao;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class DashboardViewDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public int recordView(Long dashboardId, Long userId, String clientIp) {
        return jdbcTemplate.update(
            "INSERT INTO t_dashboard_view_log(dashboard_id,user_id,client_ip,viewed_at) VALUES(?,?,?,?)",
            dashboardId, userId, clientIp, LocalDateTime.now());
    }

    public int countByDashboard(Long dashboardId) {
        Integer n = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM t_dashboard_view_log WHERE dashboard_id=?", Integer.class, dashboardId);
        return n == null ? 0 : n;
    }

    public int countUniqueViewers(Long dashboardId) {
        Integer n = jdbcTemplate.queryForObject(
            "SELECT COUNT(DISTINCT COALESCE(user_id, 0)) FROM t_dashboard_view_log WHERE dashboard_id=?",
            Integer.class, dashboardId);
        return n == null ? 0 : n;
    }

    public List<Map<String, Object>> recentViews(Long dashboardId, int limit) {
        return jdbcTemplate.queryForList(
            "SELECT id, dashboard_id AS dashboardId, user_id AS userId, client_ip AS clientIp, viewed_at AS viewedAt "
                + "FROM t_dashboard_view_log WHERE dashboard_id=? ORDER BY id DESC LIMIT ?",
            dashboardId, limit);
    }
}
