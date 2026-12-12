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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.util.ReflectionTestUtils;

class DashboardBundleTest {

    private static final String JDBC_URL = "jdbc:h2:mem:bundletest;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=FALSE";

    private final DashboardDao dashboardDao = new DashboardDao();
    private final ChartDao chartDao = new ChartDao();
    private final DashboardChartDao dashboardChartDao = new DashboardChartDao();
    private DashboardService service;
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
            + "updated_by VARCHAR(64), updated_at TIMESTAMP, deleted INT DEFAULT 0, tenant_id BIGINT)");
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS t_visual_dashboard_chart ("
            + "id BIGINT AUTO_INCREMENT PRIMARY KEY, dashboard_id BIGINT NOT NULL, chart_id BIGINT NOT NULL, "
            + "position_json VARCHAR(512), created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
            + "CONSTRAINT uk_dashboard_chart UNIQUE(dashboard_id, chart_id))");
        jdbcTemplate.update("DELETE FROM t_visual_dashboard_chart");
        jdbcTemplate.update("DELETE FROM t_visual_chart");
        jdbcTemplate.update("DELETE FROM t_visual_dashboard");

        ReflectionTestUtils.setField(dashboardDao, "jdbcTemplate", jdbcTemplate);
        ReflectionTestUtils.setField(chartDao, "jdbcTemplate", jdbcTemplate);
        ReflectionTestUtils.setField(dashboardChartDao, "jdbcTemplate", jdbcTemplate);

        service = new DashboardService();
        ReflectionTestUtils.setField(service, "dashboardDao", dashboardDao);
        ReflectionTestUtils.setField(service, "chartDao", chartDao);
        ReflectionTestUtils.setField(service, "dashboardChartDao", dashboardChartDao);
    }

    private Long seedSourceDashboard() {
        jdbcTemplate.update("INSERT INTO t_visual_chart(id,name,chart_type,data_source_id,dataset_config_json,deleted) "
            + "VALUES (11,'C1','bar',1,'{\"dimensions\":[\"Region\"]}',0)");
        jdbcTemplate.update("INSERT INTO t_visual_dashboard(id,name,description,layout_json,auto_refresh_seconds,share_status,deleted) "
            + "VALUES (100,'D1','销售看板','[{\"id\":1,\"type\":\"Bar\",\"chartId\":11,\"dimensions\":[\"Region\"]}]',30,0,0)");
        jdbcTemplate.update("INSERT INTO t_visual_dashboard_chart(dashboard_id,chart_id) VALUES (100,11)");
        return 100L;
    }

    @Test
    @DisplayName("导出→导入：图表重建、布局 chartId 重映射、链接重建")
    void exportThenImport() {
        seedSourceDashboard();

        Map<String, Object> bundle = service.exportBundle(100L);
        Dashboard imported = service.importBundle(bundle, " (Imported)");

        assertThat(imported.getId()).isNotEqualTo(100L);
        assertThat(imported.getName()).isEqualTo("D1 (Imported)");
        assertThat(imported.getAutoRefreshSeconds()).isEqualTo(30);

        // 布局 chartId 已重映射为新图表
        assertThat(imported.getLayoutJson()).contains("\"chartId\":" + firstImportedChartId());
        assertThat(imported.getLayoutJson()).doesNotContain("\"chartId\":11");

        // 图表已复制且链接同步
        Integer chartCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM t_visual_dashboard_chart WHERE dashboard_id=" + imported.getId(), Integer.class);
        assertThat(chartCount).isEqualTo(1);
        Chart copied = chartDao.findById(firstImportedChartId());
        assertThat(copied.getName()).isEqualTo("C1");
        assertThat(copied.getChartType()).isEqualTo("bar");
    }

    @Test
    @DisplayName("缺少 dashboard 节点或名称为空时拒绝导入")
    void rejectsBadBundle() {
        assertThatThrownBy(() -> service.importBundle(Map.of("charts", List.of()), null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("dashboard");

        assertThatThrownBy(() -> service.importBundle(
            Map.of("dashboard", Map.of("description", "no name")), null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("名称");
    }

    private Long firstImportedChartId() {
        return jdbcTemplate.queryForObject(
            "SELECT chart_id FROM t_visual_dashboard_chart ORDER BY id DESC LIMIT 1", Long.class);
    }
}
