package ai.businessintelligence.visual.service;

import ai.businessintelligence.visual.dao.ChartDao;
import ai.businessintelligence.visual.dao.DashboardChartDao;
import ai.businessintelligence.visual.dao.DashboardDao;
import ai.businessintelligence.visual.entity.Chart;
import ai.businessintelligence.visual.entity.Dashboard;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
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

    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<Dashboard> list() {
        return dashboardDao.findAll();
    }

    public List<Dashboard> list(String search) {
        return search != null && !search.isBlank() ? dashboardDao.search(search) : dashboardDao.findAll();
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

    private void syncLinks(Long dashboardId, String layoutJson) {
        dashboardChartDao.replace(dashboardId, extractChartIds(layoutJson));
    }

    private List<Long> extractChartIds(String layoutJson) {
        List<Long> ids = new ArrayList<>();
        if (layoutJson == null || layoutJson.isBlank()) {
            return ids;
        }
        List<Map<String, Object>> widgets;
        try {
            widgets = objectMapper.readValue(layoutJson, new TypeReference<List<Map<String, Object>>>() {});
        } catch (JsonProcessingException e) {
            return ids;
        }
        if (widgets == null) {
            return ids;
        }
        Set<Long> distinct = new LinkedHashSet<>();
        for (Map<String, Object> widget : widgets) {
            if (widget == null) {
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
