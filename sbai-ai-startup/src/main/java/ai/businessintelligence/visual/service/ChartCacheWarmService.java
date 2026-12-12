package ai.businessintelligence.visual.service;

import ai.businessintelligence.datasource.cache.QueryResultCache;
import ai.businessintelligence.visual.entity.Dashboard;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 看板图表缓存预热（对齐 Superset warm_up_cache）：
 * 遍历所有看板布局里的图表，按默认数据集配置执行一次取数，把结果写入查询缓存，
 * 让高峰期用户打开看板时直接命中缓存。
 *
 * <p>由 {@code SchedulerTick} 按 {@code query.cache.warm-cron}（默认每天 04:00）触发；
 * 缓存未开启时直接返回 stats.enabled=false。
 */
@Service
public class ChartCacheWarmService {

    private static final Logger log = LoggerFactory.getLogger(ChartCacheWarmService.class);

    @Autowired(required = false)
    private DashboardService dashboardService;

    @Autowired(required = false)
    private ChartService chartService;

    @Autowired(required = false)
    private QueryResultCache queryResultCache;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public Map<String, Object> warmAll() {
        Map<String, Object> stats = new LinkedHashMap<>();
        boolean enabled = queryResultCache != null && queryResultCache.isEnabled();
        stats.put("enabled", enabled);
        if (!enabled || dashboardService == null || chartService == null) {
            return stats;
        }

        int dashboards = 0;
        int charts = 0;
        int ok = 0;
        int failed = 0;
        long start = System.currentTimeMillis();
        List<Long> chartIds = collectChartIds();
        for (Dashboard dashboard : dashboardService.list()) {
            dashboards++;
        }
        for (Long chartId : chartIds) {
            charts++;
            try {
                chartService.getData(chartId, null);
                ok++;
            } catch (Exception e) {
                failed++;
                log.debug("预热失败 chartId={} : {}", chartId, e.getMessage());
            }
        }
        stats.put("dashboards", dashboards);
        stats.put("charts", charts);
        stats.put("ok", ok);
        stats.put("failed", failed);
        stats.put("elapsedMs", System.currentTimeMillis() - start);
        log.info("看板缓存预热完成 {}", stats);
        return stats;
    }

    /** 从全部看板布局中提取去重后的图表 ID。 */
    public List<Long> collectChartIds() {
        if (dashboardService == null) {
            return List.of();
        }
        Map<Long, Boolean> seen = new LinkedHashMap<>();
        for (Dashboard dashboard : dashboardService.list()) {
            String layoutJson = dashboard.getLayoutJson();
            if (layoutJson == null || layoutJson.isBlank()) {
                continue;
            }
            try {
                List<Map<String, Object>> widgets = objectMapper.readValue(layoutJson, new TypeReference<List<Map<String, Object>>>() {});
                for (Map<String, Object> widget : widgets) {
                    Long chartId = toLong(widget.get("chartId"));
                    if (chartId != null) {
                        seen.put(chartId, Boolean.TRUE);
                    }
                }
            } catch (Exception e) {
                log.debug("解析看板布局失败 id={} : {}", dashboard.getId(), e.getMessage());
            }
        }
        return new ArrayList<>(seen.keySet());
    }

    private Long toLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) return number.longValue();
        try {
            String text = String.valueOf(value).trim();
            return text.isEmpty() ? null : Long.parseLong(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
