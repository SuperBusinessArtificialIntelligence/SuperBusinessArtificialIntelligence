package ai.businessintelligence.datasource.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ai.businessintelligence.datasource.dao.DataSourceDao;
import ai.businessintelligence.datasource.dao.DataSourceTypeDao;
import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import ai.businessintelligence.datasource.entity.DataSourceType;
import ai.businessintelligence.datasource.entity.QueryResult;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

class AsyncQueryServiceTest {

    private static final String JDBC_URL = "jdbc:h2:mem:asynctest;DB_CLOSE_DELAY=-1";

    private AsyncQueryService service;
    private DataSourceService dataSourceService;
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() throws Exception {
        jdbcTemplate = new JdbcTemplate(new org.springframework.jdbc.datasource.DriverManagerDataSource(JDBC_URL, "sa", ""));
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS demo_orders (id INT PRIMARY KEY, amount DECIMAL(10,2))");
        jdbcTemplate.update("DELETE FROM demo_orders");
        for (int i = 1; i <= 3; i++) {
            jdbcTemplate.update("INSERT INTO demo_orders VALUES (" + i + ", " + i + ".50)");
        }

        DataSourceDao dataSourceDao = mock(DataSourceDao.class);
        DataSourceTypeDao dataSourceTypeDao = mock(DataSourceTypeDao.class);
        DataSourceType h2 = new DataSourceType();
        h2.setCode("H2");
        h2.setDriverClass("org.h2.Driver");
        h2.setUrlTemplate(JDBC_URL);
        when(dataSourceTypeDao.findByCode("H2")).thenReturn(h2);
        DataSourceConfig config = new DataSourceConfig();
        config.setId(1L);
        config.setName("test-h2");
        config.setTypeCode("H2");
        config.setConnConfigJson("{\"username\":\"sa\",\"password\":\"\"}");
        when(dataSourceDao.findById(1L)).thenReturn(config);

        dataSourceService = new DataSourceService();
        ReflectionTestUtils.setField(dataSourceService, "dataSourceDao", dataSourceDao);
        ReflectionTestUtils.setField(dataSourceService, "dataSourceTypeDao", dataSourceTypeDao);

        service = new AsyncQueryService();
        ReflectionTestUtils.setField(service, "dataSourceService", dataSourceService);

        // 以用户 7 提交/查询任务
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
            7L, "n/a", List.of(new SimpleGrantedAuthority("ROLE_USER"))));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        dataSourceService.evictAll();
    }

    private SqlExecuteRequest request(String sql) {
        SqlExecuteRequest request = new SqlExecuteRequest();
        request.setDataSourceId(1L);
        request.setSql(sql);
        request.setMaxRows(100);
        return request;
    }

    private Map<String, Object> awaitDone(String jobId) throws Exception {
        for (int i = 0; i < 100; i++) {
            Map<String, Object> snapshot = service.get(jobId);
            if (!"RUNNING".equals(snapshot.get("status"))) {
                return snapshot;
            }
            Thread.sleep(50);
        }
        throw new IllegalStateException("异步查询超时未完成");
    }

    @Test
    @DisplayName("提交→轮询：成功拿到结果集")
    void submitAndPoll() throws Exception {
        String jobId = String.valueOf(service.submit(request("SELECT id, amount FROM demo_orders ORDER BY id")).get("jobId"));

        Map<String, Object> snapshot = awaitDone(jobId);

        assertThat(snapshot.get("status")).isEqualTo("DONE");
        QueryResult result = (QueryResult) snapshot.get("result");
        assertThat(result.getRows()).hasSize(3);
    }

    @Test
    @DisplayName("执行失败：ERROR 状态带错误信息，可被他人提交者看到")
    void errorJobKeepsMessage() throws Exception {
        String jobId = String.valueOf(service.submit(request("SELECT * FROM not_exist_table")).get("jobId"));

        Map<String, Object> snapshot = awaitDone(jobId);

        assertThat(snapshot.get("status")).isEqualTo("ERROR");
        assertThat(String.valueOf(snapshot.get("error"))).isNotBlank();
    }

    @Test
    @DisplayName("任务按用户隔离：他人不可见，管理员可见")
    void jobsAreUserScoped() throws Exception {
        String jobId = String.valueOf(service.submit(request("SELECT 1")).get("jobId"));

        // 他人 → 拒绝
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
            8L, "n/a", List.of(new SimpleGrantedAuthority("ROLE_USER"))));
        assertThatThrownBy(() -> service.get(jobId))
            .isInstanceOf(SecurityException.class);

        // 管理员 → 可见
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
            1L, "n/a", List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        assertThat(service.get(jobId).get("jobId")).isEqualTo(jobId);
    }

    @Test
    @DisplayName("非法 SQL 在提交时即被拒绝（快速失败）")
    void rejectsUnsafeSqlOnSubmit() {
        assertThatThrownBy(() -> service.submit(request("DELETE FROM demo_orders")))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
