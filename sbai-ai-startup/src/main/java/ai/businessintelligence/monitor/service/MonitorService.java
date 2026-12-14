package ai.businessintelligence.monitor.service;

import ai.businessintelligence.monitor.entity.SystemHealth;
import ai.businessintelligence.monitor.entity.ClusterNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.File;
import java.lang.management.ManagementFactory;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MonitorService {
    @Autowired private JdbcTemplate jdbcTemplate;

    public SystemHealth getHealth() {
        SystemHealth h = new SystemHealth();
        h.setStatus("UP");
        h.setTimestamp(LocalDateTime.now());

        Map<String, Object> components = new HashMap<>();
        try {
            java.lang.management.OperatingSystemMXBean os = ManagementFactory.getOperatingSystemMXBean();
            if (os instanceof com.sun.management.OperatingSystemMXBean sunOs) {
                double cpu = sunOs.getCpuLoad() * 100;
                components.put("cpu", cpu > 0 ? round(cpu) : 0);
                long totalMem = sunOs.getTotalMemorySize();
                long freeMem = sunOs.getFreeMemorySize();
                if (totalMem > 0) {
                    components.put("memory", round((totalMem - freeMem) * 100.0 / totalMem));
                }
            }
            File root = new File(System.getProperty("user.dir"));
            long totalSpace = root.getTotalSpace();
            long usableSpace = root.getUsableSpace();
            if (totalSpace > 0) {
                components.put("disk", round((totalSpace - usableSpace) * 100.0 / totalSpace));
            }
            // 网络吞吐无零依赖实现，保持 0（前端按百分比渲染）
            components.put("network", 0);
        } catch (Exception ignored) {
            // 指标采集失败不影响健康状态判定
        }
        h.setComponents(components);
        return h;
    }

    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();
        try {
            stats.put("aiChats", count("SELECT COUNT(*) FROM t_ai_agent_session WHERE deleted = 0"));
            stats.put("reports", count("SELECT COUNT(*) FROM t_report_definition WHERE deleted = 0"));

            // 近 7 天 AI 会话趋势（按 created_at 日期分组）
            LocalDate today = LocalDate.now();
            List<String> labels = new java.util.ArrayList<>();
            List<Long> data = new java.util.ArrayList<>();
            for (int i = 6; i >= 0; i--) {
                LocalDate day = today.minusDays(i);
                labels.add(day.format(java.time.format.DateTimeFormatter.ofPattern("MM-dd")));
                Long c = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM t_ai_agent_session WHERE deleted = 0 AND created_at >= ? AND created_at < ?",
                        Long.class, day.atStartOfDay(), day.plusDays(1).atStartOfDay());
                data.add(c == null ? 0 : c);
            }
            Map<String, Object> aiTrend = new LinkedHashMap<>();
            aiTrend.put("labels", labels);
            aiTrend.put("data", data);
            stats.put("aiTrend", aiTrend);
        } catch (Exception ignored) {
            // 表尚未初始化时返回空统计，避免首页报错
        }
        return stats;
    }

    public List<ClusterNode> getCluster() { return Collections.emptyList(); }

    private Long count(String sql) {
        Long c = jdbcTemplate.queryForObject(sql, Long.class);
        return c == null ? 0 : c;
    }

    private int round(double v) {
        return (int) Math.round(v);
    }
}
