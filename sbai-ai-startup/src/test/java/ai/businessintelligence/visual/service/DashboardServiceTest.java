package ai.businessintelligence.visual.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.businessintelligence.visual.dao.ChartDao;
import ai.businessintelligence.visual.dao.DashboardChartDao;
import ai.businessintelligence.visual.dao.DashboardDao;
import ai.businessintelligence.visual.entity.Chart;
import ai.businessintelligence.visual.entity.Dashboard;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.util.ReflectionTestUtils;

class DashboardServiceTest {

    private static final String JDBC_URL = "jdbc:h2:mem:dashboardtest;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=FALSE";

    private final DashboardDao dashboardDao = new DashboardDao();
    private final ChartDao chartDao = new ChartDao();
    private final DashboardChartDao dashboardChartDao = new DashboardChartDao();

    private DashboardService dashboardService;
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(JDBC_URL, "sa", "");
        jdbcTemplate = new JdbcTemplate(dataSource);

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS t_visual_dashboard ("
            + "id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(255), description VARCHAR(512), "
            + "layout_json CLOB, auto_refresh_seconds INT, share_status INT, tags VARCHAR(255), "
            + "thumbnail_url VARCHAR(255), created_by VARCHAR(64), created_at TIMESTAMP, "
            + "updated_by VARCHAR(64), updated_at TIMESTAMP, deleted INT DEFAULT 0, tenant_id BIGINT)");
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS t_visual_chart ("
            + "id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(255), description VARCHAR(512), "
            + "chart_type VARCHAR(32), data_source_id BIGINT, dataset_config_json CLOB, "
            + "chart_config_json CLOB, created_by VARCHAR(64), created_at TIMESTAMP, "
            + "updated_by VARCHAR(64), updated_at TIMESTAMP, deleted INT DEFAULT 0)");
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS t_visual_dashboard_chart ("
            + "id BIGINT AUTO_INCREMENT PRIMARY KEY, dashboard_id BIGINT NOT NULL, chart_id BIGINT NOT NULL, "
            + "position_json VARCHAR(512), created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
            + "CONSTRAINT uk_dashboard_chart UNIQUE(dashboard_id, chart_id))");

        jdbcTemplate.update("DELETE FROM t_visual_dashboard_chart");
        jdbcTemplate.update("DELETE FROM t_visual_chart");
        jdbcTemplate.update("DELETE FROM t_visual_dashboard");

        jdbcTemplate.update("INSERT INTO t_visual_chart(id,name,chart_type,data_source_id,deleted) VALUES (1,'C1','bar',1,0)");
        jdbcTemplate.update("INSERT INTO t_visual_chart(id,name,chart_type,data_source_id,deleted) VALUES (2,'C2','line',1,0)");
        jdbcTemplate.update("INSERT INTO t_visual_chart(id,name,chart_type,data_source_id,deleted) VALUES (3,'C3','pie',1,0)");
        jdbcTemplate.update("INSERT INTO t_visual_chart(id,name,chart_type,data_source_id,deleted) VALUES (4,'C4','bar',1,1)");

        ReflectionTestUtils.setField(dashboardDao, "jdbcTemplate", jdbcTemplate);
        ReflectionTestUtils.setField(chartDao, "jdbcTemplate", jdbcTemplate);
        ReflectionTestUtils.setField(dashboardChartDao, "jdbcTemplate", jdbcTemplate);

        dashboardService = new DashboardService();
        ReflectionTestUtils.setField(dashboardService, "dashboardDao", dashboardDao);
        ReflectionTestUtils.setField(dashboardService, "chartDao", chartDao);
        ReflectionTestUtils.setField(dashboardService, "dashboardChartDao", dashboardChartDao);
    }

    @Test
    @DisplayName("保存仪表盘时从 layoutJson 同步图表关联，get 返回 {dashboard, charts}")
    void syncsLinksFromLayoutAndReturnsPayload() {
        Long id = createDashboard("[{\"chartId\":1},{\"chartId\":2,\"x\":0,\"y\":0}]");

        assertThat(dashboardChartDao.findChartIdsByDashboard(id)).containsExactly(1L, 2L);

        Map<String, Object> payload = dashboardService.get(id);
        assertThat(payload).containsKeys("dashboard", "charts");
        assertThat(((Dashboard) payload.get("dashboard")).getId()).isEqualTo(id);
        assertThat(chartIds(payload)).containsExactlyInAnyOrder(1L, 2L);
    }

    @Test
    @DisplayName("更新仪表盘时重新同步关联（新增与移除）")
    void resyncsLinksOnUpdate() {
        Long id = createDashboard("[{\"chartId\":1},{\"chartId\":2}]");

        Dashboard patch = new Dashboard();
        patch.setLayoutJson("[{\"chartId\":2},{\"chartId\":3}]");
        dashboardService.update(id, patch);

        assertThat(dashboardChartDao.findChartIdsByDashboard(id)).containsExactlyInAnyOrder(2L, 3L);
    }

    @Test
    @DisplayName("显式挂载与卸载图表")
    void linksAndUnlinksExplicitly() {
        Long id = createDashboard(null);

        dashboardService.linkCharts(id, List.of(1L, 3L, 1L));
        assertThat(dashboardChartDao.findChartIdsByDashboard(id)).containsExactlyInAnyOrder(1L, 3L);

        List<Chart> remaining = dashboardService.unlinkChart(id, 1L);
        assertThat(remaining).extracting(Chart::getId).containsExactly(3L);
    }

    @Test
    @DisplayName("克隆仪表盘时复制图表关联")
    void cloneCopiesLinks() {
        Long id = createDashboard("[{\"chartId\":1},{\"chartId\":2}]");

        Dashboard copy = dashboardService.clone(id);

        assertThat(copy.getId()).isNotEqualTo(id);
        assertThat(dashboardChartDao.findChartIdsByDashboard(copy.getId())).containsExactlyInAnyOrder(1L, 2L);
    }

    @Test
    @DisplayName("删除仪表盘时清理关联表")
    void deleteRemovesLinks() {
        Long id = createDashboard("[{\"chartId\":1}]");

        dashboardService.delete(id);

        assertThat(dashboardChartDao.findChartIdsByDashboard(id)).isEmpty();
    }

    @Test
    @DisplayName("忽略无效或缺失的 chartId，并跳过已删除图表")
    void ignoresInvalidChartIds() {
        Long id = createDashboard("[{\"chartId\":\"abc\"},{\"i\":\"chart1\"},{\"chartId\":2},{\"chartId\":4}]");

        assertThat(dashboardChartDao.findChartIdsByDashboard(id)).containsExactly(2L, 4L);
        assertThat(chartIds(dashboardService.get(id))).containsExactly(2L);
    }

    @Test
    @DisplayName("保存并读取自动刷新间隔")
    void persistsAutoRefreshSeconds() {
        Dashboard dashboard = new Dashboard();
        dashboard.setName("自动刷新看板");
        dashboard.setAutoRefreshSeconds(30);

        Long id = dashboardService.create(dashboard).getId();

        assertThat(dashboardDao.findById(id).getAutoRefreshSeconds()).isEqualTo(30);
        Dashboard patch = new Dashboard();
        patch.setAutoRefreshSeconds(0);
        assertThat(dashboardService.update(id, patch).getAutoRefreshSeconds()).isZero();
    }

    @Test
    @DisplayName("仪表盘不存在时报错")
    void rejectsUnknownDashboard() {
        assertThatThrownBy(() -> dashboardService.get(999L))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("仪表盘不存在");
    }

    private Long createDashboard(String layoutJson) {
        Dashboard dashboard = new Dashboard();
        dashboard.setName("仪表盘");
        dashboard.setLayoutJson(layoutJson);
        return dashboardService.create(dashboard).getId();
    }

    @SuppressWarnings("unchecked")
    private List<Long> chartIds(Map<String, Object> payload) {
        return ((List<Chart>) payload.get("charts")).stream().map(Chart::getId).collect(Collectors.toList());
    }
}
