package ai.businessintelligence.report.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.QueryColumn;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.datasource.service.DataSourceService;
import ai.businessintelligence.report.dao.ReportDao;
import ai.businessintelligence.report.entity.ReportDefinition;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

class ReportSourceSqlTest {

    private final ReportDao reportDao = mock(ReportDao.class);
    private final DataSourceService dataSourceService = mock(DataSourceService.class);
    private ReportService service;

    @BeforeEach
    void setUp() {
        service = new ReportService();
        ReflectionTestUtils.setField(service, "reportDao", reportDao);
        ReflectionTestUtils.setField(service, "dataSourceService", dataSourceService);
        when(reportDao.insert(any(ReportDefinition.class))).thenReturn(9L);
    }

    private ReportDefinition saveAndStub(ReportDefinition report) {
        ReportDefinition created = service.create(report);
        when(reportDao.findById(created.getId())).thenReturn(created);
        return created;
    }

    private ReportDefinition newReport(String templateConfigJson) {
        ReportDefinition r = new ReportDefinition();
        r.setName("报表");
        r.setDataSourceId(1L);
        r.setTemplateConfigJson(templateConfigJson);
        return r;
    }

    private QueryResult mockQuery() {
        QueryResult result = new QueryResult();
        result.setColumns(List.of(new QueryColumn("Region", "Region", "VARCHAR")));
        result.setRows(List.<List<Object>>of(List.of("North")));
        when(dataSourceService.query(any(SqlExecuteRequest.class))).thenReturn(result);
        return result;
    }

    @Test
    @DisplayName("table 模式：按列/条件/排序白名单生成 SQL")
    void buildsSqlFromTableConfig() {
        ReportDefinition report = saveAndStub(newReport(
            "{\"table\":\"sales\",\"columns\":[\"Region\",\"Revenue\"],\"where\":[\"region = 'North'\"],\"orderBy\":\"id desc\"}"));
        mockQuery();

        service.generateReport(report.getId());

        ArgumentCaptor<SqlExecuteRequest> captor = ArgumentCaptor.forClass(SqlExecuteRequest.class);
        verify(dataSourceService).query(captor.capture());
        assertThat(captor.getValue().getSql())
            .isEqualTo("SELECT Region, Revenue FROM sales WHERE region = 'North' ORDER BY id DESC");
    }

    @Test
    @DisplayName("sql 模式：自定义只读 SQL 直接下发")
    void usesCustomSql() {
        ReportDefinition report = saveAndStub(newReport(
            "{\"sql\":\"SELECT region, SUM(amount) AS total FROM sales GROUP BY region\"}"));
        mockQuery();

        service.generateReport(report.getId());

        ArgumentCaptor<SqlExecuteRequest> captor = ArgumentCaptor.forClass(SqlExecuteRequest.class);
        verify(dataSourceService).query(captor.capture());
        assertThat(captor.getValue().getSql())
            .isEqualTo("SELECT region, SUM(amount) AS total FROM sales GROUP BY region");
    }

    @Test
    @DisplayName("未配置数据源时回退旧演示类型（兼容）")
    void fallsBackToLegacyTypes() {
        ReportDefinition report = saveAndStub(newReport(null));
        mockQuery();

        service.generateReport(report.getId());

        ArgumentCaptor<SqlExecuteRequest> captor = ArgumentCaptor.forClass(SqlExecuteRequest.class);
        verify(dataSourceService).query(captor.capture());
        assertThat(captor.getValue().getSql()).contains("FROM t_user");
    }

    @Test
    @DisplayName("SQL 模板渲染白名单变量后再过只读校验")
    void rendersTemplateVariables() {
        ReportDefinition report = saveAndStub(newReport("{\"sql\":\"SELECT region FROM sales WHERE dt = '{{ yesterday }}' AND owner = '{{ current_username }}'\"}"));
        mockQuery();

        service.generateReport(report.getId());

        ArgumentCaptor<SqlExecuteRequest> captor = ArgumentCaptor.forClass(SqlExecuteRequest.class);
        verify(dataSourceService).query(captor.capture());
        assertThat(captor.getValue().getSql()).matches(
            "SELECT region FROM sales WHERE dt = '\\d{4}-\\d{2}-\\d{2}' AND owner = '.*'");
    }

    @Test
    @DisplayName("保存时拒绝非法模板变量与 {% 控制块")
    void rejectsUnsafeTemplates() {
        assertThatThrownBy(() -> service.create(newReport("{\"sql\":\"SELECT {{ user_input }}\"}")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("非法模板变量");

        assertThatThrownBy(() -> service.create(newReport("{\"sql\":\"SELECT {% if 1 %}1{% endif %}\"}")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("不支持 {% %}");
    }

    @Test
    @DisplayName("保存时拒绝非查询 SQL（SqlGuard）")
    void rejectsNonQuerySql() {
        assertThatThrownBy(() -> service.create(newReport("{\"sql\":\"DELETE FROM sales\"}")))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("保存时拒绝非法标识符与注入条件")
    void rejectsUnsafeTableConfig() {
        assertThatThrownBy(() -> service.create(newReport("{\"table\":\"sales; DROP TABLE x\"}")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("报表源表");

        assertThatThrownBy(() -> service.create(newReport(
            "{\"table\":\"sales\",\"where\":[\"1=1; DROP TABLE x\"]}")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("非法过滤条件");
    }
}
