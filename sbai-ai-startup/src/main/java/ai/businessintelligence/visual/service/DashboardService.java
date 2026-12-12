package ai.businessintelligence.visual.service;

import ai.businessintelligence.auth.dao.UserDao;
import ai.businessintelligence.auth.entity.User;
import ai.businessintelligence.common.SecurityUtils;
import ai.businessintelligence.visual.dao.ChartDao;
import ai.businessintelligence.visual.dao.DashboardChartDao;
import ai.businessintelligence.visual.dao.DashboardDao;
import ai.businessintelligence.visual.entity.Chart;
import ai.businessintelligence.visual.entity.Dashboard;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {

    @Autowired private DashboardDao dashboardDao;
    @Autowired private DashboardChartDao dashboardChartDao;
    @Autowired private ChartDao chartDao;
    // 单元测试手动构造时可为 null：导入时 createdBy 退化为空
    @Autowired(required = false)
    private UserDao userDao;
    // 多租户隔离：单元测试手动构造时可为 null（不过滤租户）
    @Autowired(required = false)
    private ai.businessintelligence.system.service.TenantIsolationService tenantIsolationService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<Dashboard> list() {
        return tenantFiltered(dashboardDao.findAll());
    }

    public List<Dashboard> list(String search) {
        List<Dashboard> dashboards = search != null && !search.isBlank()
            ? dashboardDao.search(search) : dashboardDao.findAll();
        return tenantFiltered(dashboards);
    }

    /** 多租户：非管理员仅见本租户看板（tenantId NULL 视为默认租户） */
    private List<Dashboard> tenantFiltered(List<Dashboard> dashboards) {
        if (tenantIsolationService == null) {
            return dashboards;
        }
        return dashboards.stream()
            .filter(d -> tenantIsolationService.canAccessTenant(d.getTenantId()))
            .collect(java.util.stream.Collectors.toList());
    }

    private void applyTenant(Dashboard dashboard) {
        if (tenantIsolationService != null && dashboard != null && dashboard.getTenantId() == null) {
            dashboard.setTenantId(tenantIsolationService.currentTenantId());
        }
    }

    public Map<String, Object> get(Long id) {
        Dashboard dashboard = require(id);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("dashboard", dashboard);
        payload.put("charts", charts(id));
        return payload;
    }

    public List<Chart> charts(Long id) {
        require(id);
        List<Long> chartIds = dashboardChartDao.findChartIdsByDashboard(id);
        return chartIds.isEmpty() ? new ArrayList<>() : chartDao.findByIds(chartIds);
    }

    public List<Chart> linkCharts(Long id, List<Long> chartIds) {
        require(id);
        if (chartIds != null) {
            for (Long chartId : chartIds) {
                if (chartId != null) {
                    dashboardChartDao.link(id, chartId);
                }
            }
        }
        return charts(id);
    }

    public List<Chart> unlinkChart(Long id, Long chartId) {
        require(id);
        dashboardChartDao.unlink(id, chartId);
        return charts(id);
    }

    public Dashboard create(Dashboard dashboard) {
        if (dashboard == null || dashboard.getName() == null || dashboard.getName().isBlank()) {
            throw new IllegalArgumentException("仪表盘名称不能为空");
        }
        applyTenant(dashboard);
        Long id = dashboardDao.insert(dashboard);
        if (id != null) {
            dashboard.setId(id);
            syncLinks(id, dashboard.getLayoutJson());
        }
        return dashboard;
    }

    public Dashboard update(Long id, Dashboard dashboard) {
        Dashboard existing = require(id);
        if (dashboard.getName() != null) existing.setName(dashboard.getName());
        if (dashboard.getDescription() != null) existing.setDescription(dashboard.getDescription());
        if (dashboard.getLayoutJson() != null) existing.setLayoutJson(dashboard.getLayoutJson());
        if (dashboard.getAutoRefreshSeconds() != null) existing.setAutoRefreshSeconds(dashboard.getAutoRefreshSeconds());
        if (dashboard.getTags() != null) existing.setTags(dashboard.getTags());
        if (dashboard.getThumbnailUrl() != null) existing.setThumbnailUrl(dashboard.getThumbnailUrl());
        if (dashboard.getShareStatus() != null) existing.setShareStatus(dashboard.getShareStatus());
        if (dashboard.getUpdatedBy() != null) existing.setUpdatedBy(dashboard.getUpdatedBy());
        dashboardDao.update(existing);
        syncLinks(id, existing.getLayoutJson());
        return require(id);
    }

    public void delete(Long id) {
        require(id);
        dashboardChartDao.deleteByDashboard(id);
        dashboardDao.delete(id);
    }

    public Dashboard publish(Long id) {
        Dashboard dashboard = require(id);
        dashboard.setShareStatus(1);
        dashboardDao.update(dashboard);
        return require(id);
    }

    public Dashboard clone(Long id) {
        Dashboard source = require(id);
        List<Long> chartIds = dashboardChartDao.findChartIdsByDashboard(id);
        source.setId(null);
        source.setName(source.getName() + " (Copy)");
        source.setShareStatus(0);
        Long newId = dashboardDao.insert(source);
        if (newId == null) {
            return source;
        }
        dashboardChartDao.replace(newId, chartIds);
        return require(newId);
    }

    /**
     * 看板迁移包导出（对齐 Superset dashboard export）：看板元数据 + 布局 + 全部图表定义。
     * 实体统一转为 Map（含 JSR310 时间序列化），保证 JSON 化后仍可导入。
     */
    public Map<String, Object> exportBundle(Long id) {
        Dashboard dashboard = require(id);
        Map<String, Object> bundle = new LinkedHashMap<>();
        bundle.put("version", 1);
        bundle.put("dashboard", objectMapper.convertValue(dashboard, new TypeReference<Map<String, Object>>() {}));
        List<Map<String, Object>> chartMaps = new ArrayList<>();
        for (Chart chart : charts(id)) {
            chartMaps.add(objectMapper.convertValue(chart, new TypeReference<Map<String, Object>>() {}));
        }
        bundle.put("charts", chartMaps);
        return bundle;
    }

    /**
     * 看板迁移包导入：先按包内图表定义创建新 Chart，再重映射布局中的 chartId 后建看板。
     * @param bundle {@link #exportBundle} 的结构
     * @param nameSuffix 新看板名称后缀（可空）
     */
    public Dashboard importBundle(Map<String, Object> bundle, String nameSuffix) {
        if (bundle == null) {
            throw new IllegalArgumentException("导入包缺少 dashboard 节点");
        }
        Map<?, ?> dashboardMap = asMap(bundle.get("dashboard"));
        if (dashboardMap == null) {
            throw new IllegalArgumentException("导入包缺少 dashboard 节点");
        }
        String name = String.valueOf(dashboardMap.get("name"));
        if (name == null || name.isBlank() || "null".equals(name)) {
            throw new IllegalArgumentException("导入包看板名称为空");
        }
        Dashboard dashboard = new Dashboard();
        dashboard.setName(name + (nameSuffix == null || nameSuffix.isBlank() ? "" : nameSuffix));
        dashboard.setDescription(strOrNull(dashboardMap.get("description")));
        dashboard.setLayoutJson(strOrNull(dashboardMap.get("layoutJson")));
        dashboard.setAutoRefreshSeconds(toInt(dashboardMap.get("autoRefreshSeconds")));
        dashboard.setCreatedBy(currentUsername());
        // 导入产生的新看板/图表归属导入者所在租户
        applyTenant(dashboard);

        Map<Long, Long> chartIdMap = new HashMap<>();
        if (bundle.get("charts") instanceof List<?> chartList) {
            for (Object item : chartList) {
                Map<?, ?> chartMap = asMap(item);
                if (chartMap == null) {
                    continue;
                }
                Chart chart = new Chart();
                chart.setName(strOrNull(chartMap.get("name")));
                chart.setChartType(strOrNull(chartMap.get("chartType")));
                chart.setDataSourceId(toLong(chartMap.get("dataSourceId")));
                chart.setDatasetConfigJson(strOrNull(chartMap.get("datasetConfigJson")));
                chart.setChartConfigJson(strOrNull(chartMap.get("chartConfigJson")));
                chart.setCreatedBy(currentUsername());
                if (tenantIsolationService != null) {
                    chart.setTenantId(tenantIsolationService.currentTenantId());
                }
                Long oldId = toLong(chartMap.get("id"));
                Long newId = chartDao.insert(chart);
                if (newId != null) {
                    chart.setId(newId);
                    if (oldId != null) {
                        chartIdMap.put(oldId, newId);
                    }
                }
            }
        }
        dashboard.setLayoutJson(remapChartIds(dashboard.getLayoutJson(), chartIdMap));
        Long id = dashboardDao.insert(dashboard);
        if (id != null) {
            dashboard.setId(id);
            syncLinks(id, dashboard.getLayoutJson());
        }
        return require(dashboard.getId());
    }

    /** 布局中的 chartId 旧→新映射；解析失败时返回原布局（图表链接由 syncLinks 兜底）。兼容旧数组与 {widgets:[...]} 包装两种格式。 */
    private String remapChartIds(String layoutJson, Map<Long, Long> chartIdMap) {
        if (layoutJson == null || layoutJson.isBlank() || chartIdMap.isEmpty()) {
            return layoutJson;
        }
        try {
            JsonNode root = objectMapper.readTree(layoutJson);
            List<JsonNode> widgets = layoutWidgetsOf(root);
            boolean changed = false;
            List<Map<String, Object>> rewritten = new ArrayList<>();
            for (JsonNode widgetNode : widgets) {
                Map<String, Object> widget = objectMapper.convertValue(widgetNode, new TypeReference<Map<String, Object>>() {});
                Long oldId = toLong(widget.get("chartId"));
                if (oldId != null && chartIdMap.containsKey(oldId)) {
                    widget.put("chartId", chartIdMap.get(oldId).intValue());
                    changed = true;
                }
                rewritten.add(widget);
            }
            if (!changed) {
                return layoutJson;
            }
            if (root.isObject()) {
                ObjectNode wrapper = ((ObjectNode) root);
                wrapper.set("widgets", objectMapper.valueToTree(rewritten));
                return objectMapper.writeValueAsString(wrapper);
            }
            return objectMapper.writeValueAsString(rewritten);
        } catch (JsonProcessingException e) {
            return layoutJson;
        } catch (Exception e) {
            return layoutJson;
        }
    }

    /** 从布局 JSON 提取控件列表：兼容旧数组与 {widgets:[...]} 包装。 */
    private List<JsonNode> layoutWidgetsOf(JsonNode root) {
        List<JsonNode> out = new ArrayList<>();
        JsonNode array = root.isArray() ? root : root.isObject() ? root.get("widgets") : null;
        if (array != null && array.isArray()) {
            array.forEach(out::add);
        }
        return out;
    }

    private String currentUsername() {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            if (userDao == null || userId == null) {
                return null;
            }
            User user = userDao.findById(userId);
            return user == null ? null : user.getUsername();
        } catch (Exception e) {
            return null;
        }
    }

    private String strOrNull(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    /** 实体（导出旧格式）或 Map 均可；无法转换返回 null。 */
    private Map<?, ?> asMap(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Map<?, ?> map) {
            return map;
        }
        try {
            return objectMapper.convertValue(value, Map.class);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private Integer toInt(Object value) {
        Long longValue = toLong(value);
        return longValue == null ? null : longValue.intValue();
    }

    private void syncLinks(Long dashboardId, String layoutJson) {
        dashboardChartDao.replace(dashboardId, extractChartIds(layoutJson));
    }

    private List<Long> extractChartIds(String layoutJson) {
        List<Long> ids = new ArrayList<>();
        if (layoutJson == null || layoutJson.isBlank()) {
            return ids;
        }
        JsonNode root;
        try {
            root = objectMapper.readTree(layoutJson);
        } catch (JsonProcessingException e) {
            return ids;
        }
        Set<Long> distinct = new LinkedHashSet<>();
        for (JsonNode widget : layoutWidgetsOf(root)) {
            if (widget == null || !widget.isObject()) {
                continue;
            }
            Long chartId = toLong(widget.get("chartId"));
            if (chartId != null) {
                distinct.add(chartId);
            }
        }
        ids.addAll(distinct);
        return ids;
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Dashboard require(Long id) {
        Dashboard dashboard = dashboardDao.findById(id);
        if (dashboard == null) {
            throw new IllegalArgumentException("仪表盘不存在：" + id);
        }
        return dashboard;
    }
}
