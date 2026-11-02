package ai.businessintelligence.visual.service;

import ai.businessintelligence.common.SecurityUtils;
import ai.businessintelligence.visual.dao.DashboardViewDao;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** 看板访问统计：计数 + 最近访问明细。 */
@Service
public class DashboardViewStatsService {

    @Autowired private DashboardViewDao dashboardViewDao;
    @Autowired private JdbcTemplate jdbcTemplate;

    public Map<String, Object> recordView(Long dashboardId) {
        if (dashboardId == null) {
            throw new IllegalArgumentException("缺少 dashboardId");
        }
        Long userId = SecurityUtils.isAuthenticated() ? SecurityUtils.getCurrentUserId() : null;
        String clientIp = null;
        try {
            // 可选：由调用方传 IP；此处仅记用户
        } catch (Exception ignored) {
        }
        dashboardViewDao.recordView(dashboardId, userId, clientIp);
        incrementDenormalizedCount(dashboardId);
        Map<String, Object> out = new HashMap<>();
        out.put("dashboardId", dashboardId);
        out.put("viewCount", dashboardViewDao.countByDashboard(dashboardId));
        out.put("recordedAt", LocalDateTime.now().toString());
        return out;
    }

    public Map<String, Object> stats(Long dashboardId) {
        Map<String, Object> out = new HashMap<>();
        out.put("dashboardId", dashboardId);
        out.put("viewCount", dashboardViewDao.countByDashboard(dashboardId));
        out.put("uniqueViewers", dashboardViewDao.countUniqueViewers(dashboardId));
        List<Map<String, Object>> recent = dashboardViewDao.recentViews(dashboardId, 20);
        out.put("recentViews", recent);
        return out;
    }

    private void incrementDenormalizedCount(Long dashboardId) {
        try {
            jdbcTemplate.update("UPDATE t_visual_dashboard SET view_count = COALESCE(view_count,0)+1, last_viewed_at=? WHERE id=?",
                LocalDateTime.now(), dashboardId);
        } catch (Exception ignored) {
            // 列不存在时静默（旧库兼容）
        }
    }
}
