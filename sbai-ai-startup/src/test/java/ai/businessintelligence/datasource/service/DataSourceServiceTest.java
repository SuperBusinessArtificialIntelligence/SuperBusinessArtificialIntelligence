package ai.businessintelligence.datasource.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import ai.businessintelligence.datasource.dao.DataSourceDao;
import ai.businessintelligence.datasource.dao.DataSourceTypeDao;
import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.ConnectionTestResult;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import ai.businessintelligence.datasource.entity.DataSourceType;
import ai.businessintelligence.datasource.entity.QueryResult;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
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

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DataSourceServiceTest {

    private static final String JDBC_URL = "jdbc:h2:mem:sbaitest;DB_CLOSE_DELAY=-1";

    @Mock private DataSourceDao dataSourceDao;
    @Mock private DataSourceTypeDao dataSourceTypeDao;
    @InjectMocks private DataSourceService service;

    @BeforeEach
    void setUp() throws Exception {
        DataSourceType h2 = new DataSourceType();
        h2.setCode("H2");
        h2.setName("H2");
        h2.setDriverClass("org.h2.Driver");
        h2.setUrlTemplate(JDBC_URL);
        when(dataSourceTypeDao.findByCode("H2")).thenReturn(h2);

        DataSourceConfig config = new DataSourceConfig();
        config.setId(1L);
        config.setName("test-h2");
        config.setTypeCode("H2");
        config.setConnConfigJson("{\"username\":\"sa\",\"password\":\"\"}");
        when(dataSourceDao.findById(1L)).thenReturn(config);

        try (Connection connection = DriverManager.getConnection(JDBC_URL, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS demo_orders ("
                + "id INT PRIMARY KEY, customer VARCHAR(64), amount DECIMAL(10,2))");
            statement.execute("DELETE FROM demo_orders");
            for (int i = 1; i <= 10; i++) {
                statement.execute("INSERT INTO demo_orders VALUES (" + i + ", 'cust-" + i + "', " + i + ".50)");
            }
        }
    }

    @AfterEach
    void tearDown() {
        service.evictAll();
    }

    @Test
    @DisplayName("查询返回列元数据与行数据")
    void queryReturnsColumnsAndRows() {
        QueryResult result = service.query(request("SELECT id, customer, amount FROM demo_orders ORDER BY id", null));

        assertThat(result.getColumns()).extracting("name").containsExactly("ID", "CUSTOMER", "AMOUNT");
        assertThat(result.getRows()).hasSize(10);
        assertThat(result.getRows().get(0)).containsExactly(1, "cust-1", "1.50");
        assertThat(result.isTruncated()).isFalse();
        assertThat(result.getRowCount()).isEqualTo(10);
    }

    @Test
    @DisplayName("超过 maxRows 时截断并标记 truncated")
    void queryEnforcesRowLimit() {
        QueryResult result = service.query(request("SELECT id FROM demo_orders ORDER BY id", 3));

        assertThat(result.getRows()).hasSize(3);
        assertThat(result.isTruncated()).isTrue();
    }

    @Test
    @DisplayName("拒绝写操作语句")
    void queryRejectsWriteStatements() {
        assertThatThrownBy(() -> service.query(request("DELETE FROM demo_orders", null)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("仅允许查询类语句");
    }

    @Test
    @DisplayName("拒绝一次执行多条语句")
    void queryRejectsMultipleStatements() {
        assertThatThrownBy(() -> service.query(request("SELECT 1; DROP TABLE demo_orders", null)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("单条");
    }

    @Test
    @DisplayName("字符串字面量中的分号不误判")
    void queryIgnoresSemicolonInsideLiteral() {
        QueryResult result = service.query(request("SELECT 'a;b' AS txt", null));

        assertThat(result.getRows()).hasSize(1);
        assertThat(result.getRows().get(0).get(0)).isEqualTo("a;b");
    }

    @Test
    @DisplayName("连接测试成功并返回数据库版本")
    void testConnectionSucceeds() {
        ConnectionTestResult result = service.test(1L);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getDatabaseProduct()).containsIgnoringCase("H2");
        assertThat(result.getLatencyMs()).isGreaterThanOrEqualTo(0);
    }

    @Test
    @DisplayName("连接失败时返回失败且不抛异常")
    void testConnectionFailsOnBadUrl() {
        DataSourceConfig bad = new DataSourceConfig();
        bad.setId(2L);
        bad.setName("bad");
        bad.setTypeCode("H2");
        bad.setConnConfigJson("{\"jdbcUrl\":\"jdbc:h2:mem:missing;IFEXISTS=TRUE\",\"username\":\"sa\"}");
        when(dataSourceDao.findById(2L)).thenReturn(bad);

        ConnectionTestResult result = service.test(2L);

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getMessage()).isNotBlank();
    }

    @Test
    @DisplayName("未知类型且未提供 jdbcUrl 时报错")
    void unknownTypeWithoutUrlFails() {
        DataSourceConfig unknown = new DataSourceConfig();
        unknown.setId(3L);
        unknown.setName("mystery");
        unknown.setTypeCode("UNKNOWN");
        unknown.setConnConfigJson("{\"host\":\"localhost\"}");
        when(dataSourceDao.findById(3L)).thenReturn(unknown);

        SqlExecuteRequest req = new SqlExecuteRequest();
        req.setDataSourceId(3L);
        req.setSql("SELECT 1");

        assertThatThrownBy(() -> service.query(req))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("未知的数据源类型");
    }

    private SqlExecuteRequest request(String sql, Integer maxRows) {
        SqlExecuteRequest request = new SqlExecuteRequest();
        request.setDataSourceId(1L);
        request.setSql(sql);
        request.setMaxRows(maxRows);
        return request;
    }
}
