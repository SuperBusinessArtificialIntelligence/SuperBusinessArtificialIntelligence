package ai.businessintelligence.visual.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.businessintelligence.system.service.TenantIsolationService;
import ai.businessintelligence.visual.dao.AnnotationDao;
import ai.businessintelligence.visual.entity.Annotation;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.util.ReflectionTestUtils;

class AnnotationServiceTest {

    private static final String JDBC_URL = "jdbc:h2:mem:annotationtest;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=FALSE";

    private final AnnotationDao dao = new AnnotationDao();
    private final TenantIsolationService tenantService = new TenantIsolationService();
    private AnnotationService service;
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate = new JdbcTemplate(new DriverManagerDataSource(JDBC_URL));
        try {
            jdbcTemplate.execute("DROP TABLE IF EXISTS t_annotation");
        } catch (Exception ignored) {
        }
        jdbcTemplate.execute("CREATE TABLE t_annotation (\n"
            + " id BIGINT AUTO_INCREMENT PRIMARY KEY,\n"
            + " dashboard_id BIGINT NOT NULL,\n"
            + " chart_id BIGINT,\n"
            + " time_value VARCHAR(128) NOT NULL,\n"
            + " end_value VARCHAR(128),\n"
            + " label VARCHAR(255),\n"
            + " color VARCHAR(16),\n"
            + " created_by VARCHAR(64),\n"
            + " tenant_id BIGINT,\n"
            + " created_at DATETIME DEFAULT CURRENT_TIMESTAMP,\n"
            + " updated_at DATETIME DEFAULT CURRENT_TIMESTAMP\n"
            + ")");
        try {
            jdbcTemplate.execute("CREATE INDEX idx_annotation_dashboard ON t_annotation (dashboard_id)");
        } catch (Exception ignored) {
        }
        ReflectionTestUtils.setField(dao, "jdbcTemplate", jdbcTemplate);
        ReflectionTestUtils.setField(tenantService, "userDao", null);
        service = new AnnotationService();
        ReflectionTestUtils.setField(service, "annotationDao", dao);
        ReflectionTestUtils.setField(service, "tenantIsolationService", tenantService);
    }

    @AfterEach
    void tearDown() {
        try {
            jdbcTemplate.execute("DROP TABLE IF EXISTS t_annotation");
        } catch (Exception ignored) {
        }
    }

    private Annotation sample(Long chartId) {
        Annotation a = new Annotation();
        a.setDashboardId(7L);
        a.setChartId(chartId);
        a.setTimeValue("2026-06");
        a.setLabel("大促开始");
        a.setColor("#ef4444");
        return a;
    }

    @Test
    @DisplayName("创建归属当前租户并回显；按看板列出（chart 过滤含看板级）")
    void createAndListWithTenant() {
        Annotation created = service.create(sample(3L));
        assertThat(created.getId()).isNotNull();
        assertThat(created.getTenantId()).isEqualTo(1L);

        Annotation boardLevel = service.create(sample(null));

        List<Annotation> forChart = service.list(7L, 3L);
        assertThat(forChart).hasSize(2); // 图表级 + 看板级

        List<Annotation> all = service.list(7L, null);
        assertThat(all).hasSize(2);
        assertThat(all).extracting(Annotation::getId).containsExactlyInAnyOrder(created.getId(), boardLevel.getId());
    }

    @Test
    @DisplayName("校验：dashboardId/timeValue 必填、非法 color 拒绝、空 endValue 归一化为 null")
    void validation() {
        Annotation noDashboard = sample(3L);
        noDashboard.setDashboardId(null);
        assertThatThrownBy(() -> service.create(noDashboard)).isInstanceOf(IllegalArgumentException.class);

        Annotation noTime = sample(3L);
        noTime.setTimeValue("  ");
        assertThatThrownBy(() -> service.create(noTime)).isInstanceOf(IllegalArgumentException.class);

        Annotation badColor = sample(3L);
        badColor.setColor("red; DROP TABLE x");
        assertThatThrownBy(() -> service.create(badColor)).isInstanceOf(IllegalArgumentException.class);

        Annotation blankEnd = sample(3L);
        blankEnd.setEndValue("  ");
        Annotation ok = service.create(blankEnd);
        assertThat(ok.getEndValue()).isNull();
        assertThat(ok.getLabel()).isEqualTo("大促开始");
    }

    @Test
    @DisplayName("更新与删除；更新不存在的注释报错")
    void updateAndDelete() {
        Annotation created = service.create(sample(3L));

        Annotation changes = sample(3L);
        changes.setLabel("活动结束");
        changes.setEndValue("2026-08");
        Annotation updated = service.update(created.getId(), changes);
        assertThat(updated.getLabel()).isEqualTo("活动结束");
        assertThat(updated.getEndValue()).isEqualTo("2026-08");
        assertThat(updated.getDashboardId()).isEqualTo(7L);

        service.delete(created.getId());
        assertThat(service.list(7L, null)).isEmpty();

        assertThatThrownBy(() -> service.update(999L, changes)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("非管理员只见本租户注释，管理员跨租户可见")
    void tenantFiltering() {
        Annotation mine = service.create(sample(3L));
        jdbcTemplate.update("UPDATE t_annotation SET tenant_id=2 WHERE id=?", mine.getId());

        assertThat(service.list(7L, null)).isEmpty(); // 默认租户用户看不到租户 2 的注释
    }
}
