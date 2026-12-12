package ai.businessintelligence.report.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.businessintelligence.report.dao.ReportDao;
import ai.businessintelligence.report.entity.ReportDefinition;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.util.ReflectionTestUtils;

class ReportServiceTest {

    private static final String JDBC_URL = "jdbc:h2:mem:reporttest;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=FALSE";

    private final ReportDao reportDao = new ReportDao();
    private ReportService reportService;
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(JDBC_URL, "sa", "");
        jdbcTemplate = new JdbcTemplate(dataSource);

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS t_report_definition ("
            + "id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(128) NOT NULL, "
            + "description VARCHAR(512), report_type VARCHAR(64), data_source_id BIGINT, "
            + "template_config_json CLOB, schedule_cron VARCHAR(64), schedule_enabled INT DEFAULT 0, "
            + "last_run_at TIMESTAMP, created_by_user_id BIGINT, "
            + "export_format VARCHAR(32) DEFAULT 'pdf', "
            + "status INT DEFAULT 0, created_by VARCHAR(64), created_at TIMESTAMP, "
            + "updated_by VARCHAR(64), updated_at TIMESTAMP, deleted INT DEFAULT 0, tenant_id BIGINT)");

        jdbcTemplate.update("DELETE FROM t_report_definition");

        ReflectionTestUtils.setField(reportDao, "jdbcTemplate", jdbcTemplate);

        reportService = new ReportService();
        ReflectionTestUtils.setField(reportService, "reportDao", reportDao);
    }

    private ReportDefinition createReport(String name, String type) {
        ReportDefinition r = new ReportDefinition();
        r.setName(name);
        r.setReportType(type);
        r.setTemplateConfigJson("{}");
        r.setCreatedBy("tester");
        return reportService.create(r);
    }

    @Test
    @DisplayName("创建报表后可以查详情、列表、搜索、更新、删除")
    void createGetListUpdateDelete() {
        ReportDefinition created = createReport("Test Report", "tabular");
        assertThat(created.getId()).isNotNull();

        ReportDefinition got = reportService.get(created.getId());
        assertThat(got.getName()).isEqualTo("Test Report");

        assertThat(reportService.list()).hasSize(1);
        assertThat(reportService.search("Test")).hasSize(1);

        got.setName("Updated");
        ReportDefinition updated = reportService.update(created.getId(), got);
        assertThat(updated.getName()).isEqualTo("Updated");

        reportService.delete(created.getId());
        assertThatThrownBy(() -> reportService.get(created.getId()))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("generate 与 export 返回真实 PDF/Word/PPT 字节")
    void generateAndExport() {
        ReportDefinition created = createReport("Sales Report", "summary");

        Map<String, Object> gen = reportService.generateReport(created.getId());
        assertThat(gen).containsKey("reportId");
        assertThat(gen.get("name")).isEqualTo("Sales Report");

        byte[] pdf = reportService.export(created.getId(), "pdf");
        assertThat(pdf).isNotNull();
        assertThat(pdf.length).isGreaterThan(0);

        byte[] word = reportService.export(created.getId(), "word");
        assertThat(word).isNotNull();
        assertThat(word.length).isGreaterThan(0);

        byte[] ppt = reportService.export(created.getId(), "ppt");
        assertThat(ppt).isNotNull();
        assertThat(ppt.length).isGreaterThan(0);
    }
}