package ai.businessintelligence.olap.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import ai.businessintelligence.datasource.dao.DataSourceDao;
import ai.businessintelligence.datasource.dao.DataSourceTypeDao;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import ai.businessintelligence.datasource.entity.DataSourceType;
import ai.businessintelligence.datasource.service.DataSourceService;
import ai.businessintelligence.olap.dao.OlapDao;
import ai.businessintelligence.olap.entity.CubeDefinition;
import ai.businessintelligence.olap.entity.CubeQueryRequest;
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
class OlapServiceTest {

    private static final String JDBC_URL = "jdbc:h2:mem:olaptest;DB_CLOSE_DELAY=-1";

    @Mock private OlapDao olapDao;
    @Mock private DataSourceDao dataSourceDao;
    @Mock private DataSourceTypeDao dataSourceTypeDao;
    @InjectMocks private DataSourceService dataSourceService;

    private OlapService olapService;

    @BeforeEach
    void setUp() throws Exception {
        olapService = new OlapService();
        ReflectionTestUtils.setField(olapService, "olapDao", olapDao);
        ReflectionTestUtils.setField(olapService, "dataSourceService", dataSourceService);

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

        CubeDefinition cube = new CubeDefinition();
        cube.setId(1L);
        cube.setName("Sales Analysis");
        cube.setSourceTable("sales");
        cube.setDataSourceId(1L);
        when(olapDao.findById(1L)).thenReturn(cube);

        try (Connection connection = DriverManager.getConnection(JDBC_URL, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS sales ("
                + "id INT PRIMARY KEY, Region VARCHAR(64), Revenue DECIMAL(14,2))");
            statement.execute("DELETE FROM sales");
            statement.execute("INSERT INTO sales VALUES (1, 'North', 100.00)");
            statement.execute("INSERT INTO sales VALUES (2, 'North', 50.00)");
            statement.execute("INSERT INTO sales VALUES (3, 'South', 200.00)");
            statement.execute("INSERT INTO sales VALUES (4, 'South', 25.00)");
        }
    }

    @AfterEach
    void tearDown() {
        dataSourceService.evictAll();
    }

    @Test
    @DisplayName("端到端按维度聚合：查询经真实数据源执行")
    void runsCubeQueryAgainstRealDataSource() {
        CubeQueryRequest request = new CubeQueryRequest();
        request.setCubeId(1L);
        request.setDimensions(List.of("Region"));
        request.setMeasures(List.of("SUM(Revenue)"));
        request.setOrderBy("Region ASC");
        request.setLimit(100);

        Map<String, Object> result = olapService.query(request);

        assertThat(result.get("rowCount")).isEqualTo(2L);
        assertThat((String) result.get("sql")).contains("GROUP BY Region");
        @SuppressWarnings("unchecked")
        List<List<Object>> rows = (List<List<Object>>) result.get("rows");
        assertThat(rows.get(0)).containsExactly("North", "150.00");
        assertThat(rows.get(1)).containsExactly("South", "225.00");
        assertThat(result.get("truncated")).isEqualTo(false);
    }

    @Test
    @DisplayName("带过滤条件的聚合查询")
    void appliesFilter() {
        CubeQueryRequest request = new CubeQueryRequest();
        request.setCubeId(1L);
        request.setMeasures(List.of("SUM(Revenue)"));
        request.setFilters(List.of("Region = 'North'"));

        Map<String, Object> result = olapService.query(request);

        assertThat(result.get("rowCount")).isEqualTo(1L);
        @SuppressWarnings("unchecked")
        List<List<Object>> rows = (List<List<Object>>) result.get("rows");
        assertThat(rows.get(0)).containsExactly("150.00");
    }

    @Test
    @DisplayName("请求可覆盖数据集绑定的数据源")
    void requestOverridesDataSource() {
        CubeQueryRequest request = new CubeQueryRequest();
        request.setCubeId(1L);
        request.setDataSourceId(1L);
        request.setMeasures(List.of("COUNT(*)"));

        Map<String, Object> result = olapService.query(request);

        assertThat(result.get("dataSourceId")).isEqualTo(1L);
        assertThat(result.get("rowCount")).isEqualTo(1L);
    }

    @Test
    @DisplayName("数据集不存在时报错")
    void rejectsUnknownCube() {
        CubeQueryRequest request = new CubeQueryRequest();
        request.setCubeId(999L);
        request.setMeasures(List.of("SUM(Revenue)"));

        assertThatThrownBy(() -> olapService.query(request))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("数据集不存在");
    }

    @Test
    @DisplayName("数据集未绑定数据源且请求未指定时报错")
    void rejectsUnboundDataSource() {
        CubeDefinition unbound = new CubeDefinition();
        unbound.setId(2L);
        unbound.setName("Unbound");
        unbound.setSourceTable("sales");
        when(olapDao.findById(2L)).thenReturn(unbound);

        CubeQueryRequest request = new CubeQueryRequest();
        request.setCubeId(2L);
        request.setMeasures(List.of("SUM(Revenue)"));

        assertThatThrownBy(() -> olapService.query(request))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("未绑定数据源");
    }
}
