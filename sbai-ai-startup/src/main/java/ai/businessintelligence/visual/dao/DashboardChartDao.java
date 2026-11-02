package ai.businessintelligence.visual.dao;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class DashboardChartDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<Long> findChartIdsByDashboard(Long dashboardId) {
        return jdbcTemplate.queryForList(
            "SELECT chart_id FROM t_visual_dashboard_chart WHERE dashboard_id=? ORDER BY id",
            Long.class, dashboardId);
    }

    public boolean exists(Long dashboardId, Long chartId) {
        Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM t_visual_dashboard_chart WHERE dashboard_id=? AND chart_id=?",
            Integer.class, dashboardId, chartId);
        return count != null && count > 0;
    }

    public int link(Long dashboardId, Long chartId) {
        if (exists(dashboardId, chartId)) {
            return 0;
        }
        return jdbcTemplate.update(
            "INSERT INTO t_visual_dashboard_chart(dashboard_id, chart_id) VALUES(?,?)",
            dashboardId, chartId);
    }

    public int unlink(Long dashboardId, Long chartId) {
        return jdbcTemplate.update(
            "DELETE FROM t_visual_dashboard_chart WHERE dashboard_id=? AND chart_id=?",
            dashboardId, chartId);
    }

    public int deleteByDashboard(Long dashboardId) {
        return jdbcTemplate.update(
            "DELETE FROM t_visual_dashboard_chart WHERE dashboard_id=?", dashboardId);
    }

    public int replace(Long dashboardId, List<Long> chartIds) {
        deleteByDashboard(dashboardId);
        int inserted = 0;
        if (chartIds != null) {
            for (Long chartId : chartIds) {
                if (chartId != null) {
                    inserted += jdbcTemplate.update(
                        "INSERT INTO t_visual_dashboard_chart(dashboard_id, chart_id) VALUES(?,?)",
                        dashboardId, chartId);
                }
            }
        }
        return inserted;
    }
}
