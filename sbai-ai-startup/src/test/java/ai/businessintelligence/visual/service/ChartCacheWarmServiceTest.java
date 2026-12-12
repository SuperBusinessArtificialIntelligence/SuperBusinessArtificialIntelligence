package ai.businessintelligence.visual.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.datasource.cache.QueryResultCache;
import ai.businessintelligence.visual.entity.Dashboard;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ChartCacheWarmServiceTest {

    private ChartCacheWarmService service;
    private DashboardService dashboardService;
    private ChartService chartService;
    private QueryResultCache queryResultCache;

    @BeforeEach
    void setUp() {
        service = new ChartCacheWarmService();
        dashboardService = mock(DashboardService.class);
        chartService = mock(ChartService.class);
        queryResultCache = mock(QueryResultCache.class);
        ReflectionTestUtils.setField(service, "dashboardService", dashboardService);
        ReflectionTestUtils.setField(service, "chartService", chartService);
        ReflectionTestUtils.setField(service, "queryResultCache", queryResultCache);
    }

    private Dashboard dashboard(String layoutJson) {
        Dashboard dashboard = new Dashboard();
        dashboard.setId(1L);
        dashboard.setLayoutJson(layoutJson);
        return dashboard;
    }

    @Test
    @DisplayName("缓存开启：遍历看板图表逐个取数预热")
    void warmsChartsWhenEnabled() {
        when(queryResultCache.isEnabled()).thenReturn(true);
        when(dashboardService.list()).thenReturn(List.of(
            dashboard("[{\"chartId\":11},{\"chartId\":22}]"),
            dashboard("[{\"chartId\":22},{\"label\":\"文本\"}]")));
        when(chartService.getData(any(), any())).thenReturn(Map.of("rows", List.of()));

        Map<String, Object> stats = service.warmAll();

        assertThat(stats.get("enabled")).isEqualTo(true);
        assertThat(stats.get("dashboards")).isEqualTo(2);
        assertThat(stats.get("charts")).isEqualTo(2);
        assertThat(stats.get("ok")).isEqualTo(2);
        assertThat(stats.get("failed")).isEqualTo(0);
        verify(chartService, times(2)).getData(any(), any());
    }

    @Test
    @DisplayName("缓存未开启：直接返回 enabled=false，不触发取数")
    void skipsWhenDisabled() {
        when(queryResultCache.isEnabled()).thenReturn(false);

        Map<String, Object> stats = service.warmAll();

        assertThat(stats.get("enabled")).isEqualTo(false);
        verify(chartService, times(0)).getData(any(), any());
    }

    @Test
    @DisplayName("单图失败不中断：计入 failed 继续预热其余")
    void continuesOnFailure() {
        when(queryResultCache.isEnabled()).thenReturn(true);
        when(dashboardService.list()).thenReturn(List.of(dashboard("[{\"chartId\":11},{\"chartId\":22}]")));
        when(chartService.getData(any(), any()))
            .thenThrow(new IllegalStateException("chart missing"))
            .thenReturn(Map.of("rows", List.of()));

        Map<String, Object> stats = service.warmAll();

        assertThat(stats.get("ok")).isEqualTo(1);
        assertThat(stats.get("failed")).isEqualTo(1);
    }

    @Test
    @DisplayName("布局提取：去重 chartId，忽略非图表控件")
    void collectsDistinctChartIds() {
        when(dashboardService.list()).thenReturn(List.of(
            dashboard("[{\"chartId\":11},{\"chartId\":\"11\"},{\"type\":\"Filter\"}]")));

        assertThat(service.collectChartIds()).containsExactly(11L);
    }
}
