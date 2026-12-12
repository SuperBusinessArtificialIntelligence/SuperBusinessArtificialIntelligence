package ai.businessintelligence.visual.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import ai.businessintelligence.datasource.dao.DataSourceDao;
import ai.businessintelligence.datasource.dao.DataSourceTypeDao;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import ai.businessintelligence.datasource.entity.DataSourceType;
import ai.businessintelligence.datasource.service.DataSourceService;
import ai.businessintelligence.visual.dao.ChartDao;
import ai.businessintelligence.visual.dto.ChartDataRequest;
import ai.businessintelligence.visual.dto.ChartFilter;
import ai.businessintelligence.visual.dto.FilterValuesRequest;
import ai.businessintelligence.visual.entity.Chart;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ChartServiceTest {

    private static final String JDBC_URL = "jdbc:h2:mem:charttest;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=FALSE";

    @Mock private ChartDao chartDao;
    @Mock private DataSourceDao dataSourceDao;
    @Mock private DataSourceTypeDao dataSourceTypeDao;
    @InjectMocks private DataSourceService dataSourceService;

    private ChartService chartService;

    @BeforeEach
    void setUp() throws Exception {
        chartService = new ChartService();
        ReflectionTestUtils.setField(chartService, "chartDao", chartDao);
        ReflectionTestUtils.setField(chartService, "dataSourceService", dataSourceService);

        DataSourceType h2 = new DataSourceType();
        h2.setCode("H2");
        h2.setName("H2");
        h2.setDriverClass("org.h2.Driver");
        h2.setUrlTemplate(JDBC_URL);
        when(dataSourceTypeDao.findByCode("H2")).thenReturn(h2);

        DataSourceConfig config = new DataSourceConfig();
        config.setId(1L);
        config.setName("demo-h2");
        config.setTypeCode("H2");
        config.setConnConfigJson("{\"username\":\"sa\",\"password\":\"\"}");
        when(dataSourceDao.findById(1L)).thenReturn(config);

        Chart chart = new Chart();
        chart.setId(1L);
        chart.setName("Sales Chart");
        chart.setChartType("bar");
        chart.setDataSourceId(1L);
        chart.setDatasetConfigJson("{\"table\":\"sales\",\"fields\":[\"Region\",\"Revenue\"]}");
        chart.setChartConfigJson("{\"xAxis\":\"Region\",\"yAxis\":[\"Revenue\"]}");
        when(chartDao.findById(1L)).thenReturn(chart);

        try (Connection connection = DriverManager.getConnection(JDBC_URL, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS sales (id INT PRIMARY KEY, Region VARCHAR(64), Revenue DECIMAL(14,2))");
            statement.execute("DELETE FROM sales");
            statement.execute("INSERT INTO sales (id, Region, Revenue) VALUES (1, 'North', 100.00)");
            statement.execute("INSERT INTO sales (id, Region, Revenue) VALUES (2, 'South', 50.00)");
        }
    }

    @AfterEach
    void tearDown() {
        dataSourceService.evictAll();
    }

    @Test
    @DisplayName("端到端渲染图表数据：经真实数据源执行数据集 SQL")
    void rendersChartData() {
        Map<String, Object> result = chartService.getData(1L, new ChartDataRequest());

        assertThat(result.get("chartType")).isEqualTo("bar");
        assertThat(result.get("rowCount")).isEqualTo(2L);
        assertThat((String) result.get("sql")).isEqualTo("SELECT Region, Revenue FROM sales LIMIT 1000");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) result.get("rows");
        assertThat(rows.get(0)).containsEntry("Region", "North").containsEntry("Revenue", "100.00");
        assertThat(result.get("chartConfig")).isInstanceOf(Map.class);
        assertThat(result.get("semantic")).isEqualTo(false);
    }

    @Test
    @DisplayName("请求可覆盖数据集字段与过滤")
    void overridesDataset() {
        ChartDataRequest request = new ChartDataRequest();
        request.setFields(List.of("sum(Revenue)"));
        ChartFilter filter = new ChartFilter();
        filter.setField("Region");
        filter.setOperator("=");
        filter.setValue("North");
        request.setFilters(List.of(filter));

        Map<String, Object> result = chartService.getData(1L, request);

        assertThat(result.get("rowCount")).isEqualTo(1L);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) result.get("rows");
        assertThat(rows.get(0)).containsEntry("SUM(Revenue)", "100.00");
    }

    @Test
    @DisplayName("兼容前端保存的 dimensions/metrics + tableName/filters 结构")
    void rendersFrontendShapeChart() {
        Chart chart = new Chart();
        chart.setId(3L);
        chart.setName("Frontend Chart");
        chart.setChartType("bar");
        chart.setDataSourceId(1L);
        chart.setDatasetConfigJson("{\"dimensions\":[\"Region\"],\"metrics\":[\"sum(Revenue)\"]}");
        chart.setChartConfigJson("{\"tableName\":\"sales\",\"filters\":[{\"field\":\"Region\",\"operator\":\"=\",\"value\":\"North\"}]}");
        when(chartDao.findById(3L)).thenReturn(chart);

        Map<String, Object> result = chartService.getData(3L, new ChartDataRequest());

        assertThat((String) result.get("sql"))
            .isEqualTo("SELECT Region, SUM(Revenue) FROM sales WHERE Region = 'North' GROUP BY Region LIMIT 1000");
        assertThat(result.get("rowCount")).isEqualTo(1L);
        assertThat(result.get("dimensionColumns")).isEqualTo(List.of("Region"));
        assertThat(result.get("metricColumns")).isEqualTo(List.of("SUM(Revenue)"));
        assertThat(result.get("semantic")).isEqualTo(true);
    }

    @Test
    @DisplayName("时间粒度 + 多指标：SQL 按方言生成并返回维度/指标列")
    void rendersTimeGrainAndMultipleMetrics() throws Exception {
        try (Connection connection = DriverManager.getConnection(JDBC_URL, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE sales ADD COLUMN IF NOT EXISTS created_at TIMESTAMP");
            statement.execute("ALTER TABLE sales ADD COLUMN IF NOT EXISTS Cost DECIMAL(14,2)");
            statement.execute("UPDATE sales SET created_at = TIMESTAMP '2026-01-15 10:00:00', Cost = 10 WHERE id = 1");
            statement.execute("UPDATE sales SET created_at = TIMESTAMP '2026-02-15 10:00:00', Cost = 20 WHERE id = 2");
        }

        Chart chart = new Chart();
        chart.setId(4L);
        chart.setName("Monthly Chart");
        chart.setChartType("line");
        chart.setDataSourceId(1L);
        chart.setDatasetConfigJson("{\"dimensions\":[\"Region\"],\"metrics\":[\"Revenue\",\"Cost\"],"
            + "\"timeColumn\":\"created_at\",\"timeGrain\":\"month\"}");
        chart.setChartConfigJson("{\"tableName\":\"sales\"}");
        when(chartDao.findById(4L)).thenReturn(chart);

        Map<String, Object> result = chartService.getData(4L, new ChartDataRequest());

        assertThat((String) result.get("sql")).isEqualTo(
            "SELECT DATE_TRUNC('month', created_at), Region, SUM(Revenue), SUM(Cost) "
                + "FROM sales GROUP BY DATE_TRUNC('month', created_at), Region LIMIT 1000");
        assertThat(result.get("rowCount")).isEqualTo(2L);
        assertThat((List<?>) result.get("dimensionColumns")).hasSize(2);
        @SuppressWarnings("unchecked")
        List<String> metricColumns = (List<String>) result.get("metricColumns");
        assertThat(metricColumns).containsExactly("SUM(Revenue)", "SUM(Cost)");
    }

    @Test
    @DisplayName("图表不存在时报错")
    void rejectsUnknownChart() {
        assertThatThrownBy(() -> chartService.getData(999L, new ChartDataRequest()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("图表不存在");
    }

    @Test
    @DisplayName("未绑定数据源时报错")
    void rejectsUnboundDataSource() {
        Chart unbound = new Chart();
        unbound.setId(2L);
        unbound.setChartType("line");
        unbound.setDatasetConfigJson("{\"table\":\"sales\"}");
        when(chartDao.findById(2L)).thenReturn(unbound);

        assertThatThrownBy(() -> chartService.getData(2L, new ChartDataRequest()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("未绑定数据源");
    }

    @Test
    @DisplayName("图表类型清单包含 bar 且带显示名")
    void listsTypes() {
        List<Map<String, Object>> types = chartService.types();

        assertThat(types).isNotEmpty();
        assertThat(types.get(0)).containsEntry("type", "bar").containsEntry("name", "Bar");
    }

    @Test
    @DisplayName("筛选器候选值：按字段去重并排序")
    void returnsDistinctFilterValues() {
        FilterValuesRequest request = new FilterValuesRequest();
        request.setDataSourceId(1L);
        request.setTable("sales");
        request.setField("Region");

        Map<String, Object> result = chartService.filterValues(request);

        assertThat((List<Object>) result.get("values")).containsExactly("North", "South");
        assertThat(result.get("rowCount")).isEqualTo(2);
        assertThat((String) result.get("sql"))
            .isEqualTo("SELECT DISTINCT Region FROM sales WHERE Region IS NOT NULL ORDER BY Region LIMIT 200");
    }

    @Test
    @DisplayName("筛选器候选值：非法字段被拒绝")
    void rejectsUnsafeFilterField() {
        FilterValuesRequest request = new FilterValuesRequest();
        request.setDataSourceId(1L);
        request.setTable("sales");
        request.setField("Region; DROP TABLE sales");

        assertThatThrownBy(() -> chartService.filterValues(request))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("非法标识符");
    }

    @Test
    @DisplayName("创建图表校验名称与类型")
    void validatesCreate() {
        assertThatThrownBy(() -> chartService.create(new Chart()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("图表名称不能为空");
    }
}
