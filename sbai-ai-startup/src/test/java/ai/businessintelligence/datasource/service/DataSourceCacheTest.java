package ai.businessintelligence.datasource.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ai.businessintelligence.datasource.cache.QueryResultCache;
import ai.businessintelligence.datasource.dao.DataSourceDao;
import ai.businessintelligence.datasource.dao.DataSourceTypeDao;
import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import ai.businessintelligence.datasource.entity.DataSourceType;
import ai.businessintelligence.datasource.entity.QueryResult;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 验证 DataSourceService.query 的缓存接线：
 * 相同查询第二次命中缓存；cacheable=false 完全绕过缓存（不读不写）；不同 SQL 各自回源。
 */
class DataSourceCacheTest {

    private static final String JDBC_URL = "jdbc:h2:mem:cachetest;DB_CLOSE_DELAY=-1";

    private DataSourceService service;

    @BeforeEach
    void setUp() throws Exception {
        InMemoryCache.getCalls.set(0);
        InMemoryCache.putCalls.set(0);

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

        try (Connection connection = DriverManager.getConnection(JDBC_URL, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS demo_orders (id INT PRIMARY KEY, amount DECIMAL(10,2))");
            statement.execute("DELETE FROM demo_orders");
            for (int i = 1; i <= 5; i++) {
                statement.execute("INSERT INTO demo_orders VALUES (" + i + ", " + i + ".50)");
            }
        }

        service = new DataSourceService();
        ReflectionTestUtils.setField(service, "dataSourceDao", dataSourceDao);
        ReflectionTestUtils.setField(service, "dataSourceTypeDao", dataSourceTypeDao);
        ReflectionTestUtils.setField(service, "queryResultCache", new InMemoryCache());
    }

    @AfterEach
    void tearDown() {
        service.evictAll();
    }

    private SqlExecuteRequest request(String sql, Boolean cacheable) {
        SqlExecuteRequest request = new SqlExecuteRequest();
        request.setDataSourceId(1L);
        request.setSql(sql);
        request.setMaxRows(100);
        request.setCacheable(cacheable);
        return request;
    }

    @Test
    @DisplayName("第二次相同查询命中缓存：读取 2 次但只写入 1 次（回源 1 次）")
    void secondQueryHitsCache() {
        service.query(request("SELECT id, amount FROM demo_orders ORDER BY id", null));
        QueryResult second = service.query(request("SELECT id, amount FROM demo_orders ORDER BY id", null));

        assertThat(second.getRows()).hasSize(5);
        assertThat(second.getElapsedMs()).isEqualTo(0);
        assertThat(InMemoryCache.getCalls.get()).isEqualTo(2);
        assertThat(InMemoryCache.putCalls.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("cacheable=false 强制回源：完全绕过缓存（不读不写）")
    void cacheableFalseBypasses() {
        service.query(request("SELECT id FROM demo_orders ORDER BY id", null));
        service.query(request("SELECT id FROM demo_orders ORDER BY id", false));

        // 第一次：1 get + 1 put；第二次：0 get + 0 put
        assertThat(InMemoryCache.getCalls.get()).isEqualTo(1);
        assertThat(InMemoryCache.putCalls.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("不同 SQL 各自回源：2 次读取全部未命中，2 次写入")
    void differentSqlMisses() {
        service.query(request("SELECT id FROM demo_orders ORDER BY id", null));
        service.query(request("SELECT amount FROM demo_orders ORDER BY id", null));

        assertThat(InMemoryCache.getCalls.get()).isEqualTo(2);
        assertThat(InMemoryCache.putCalls.get()).isEqualTo(2);
    }

    /** 内存版缓存：键含 SQL，统计 get/put 次数以验证接线行为。 */
    static class InMemoryCache extends QueryResultCache {
        static final AtomicInteger getCalls = new AtomicInteger(0);
        static final AtomicInteger putCalls = new AtomicInteger(0);
        private final java.util.Map<String, QueryResult> store = new java.util.HashMap<>();

        @Override
        public boolean isEnabled() {
            return true;
        }

        @Override
        public QueryResult get(Long dataSourceId, String sql, int maxRows) {
            getCalls.incrementAndGet();
            return store.get(dataSourceId + "|" + maxRows + "|" + sql);
        }

        @Override
        public void put(Long dataSourceId, String sql, int maxRows, QueryResult result) {
            putCalls.incrementAndGet();
            store.put(dataSourceId + "|" + maxRows + "|" + sql, result);
        }
    }
}
