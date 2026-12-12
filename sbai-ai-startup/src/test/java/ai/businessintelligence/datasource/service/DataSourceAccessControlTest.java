package ai.businessintelligence.datasource.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import ai.businessintelligence.auth.dao.UserDao;
import ai.businessintelligence.auth.entity.User;
import ai.businessintelligence.datasource.dao.DataSourceDao;
import ai.businessintelligence.datasource.dao.DataSourceAclDao;
import ai.businessintelligence.datasource.dao.DataSourceTypeDao;
import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.DataSourceAcl;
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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 数据源访问控制端到端：DataSourceService.query 在缓存命中之前做 ACL 校验，
 * 受限数据源对未命中用户 403，命中角色/管理员正常执行。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DataSourceAccessControlTest {

    private static final String JDBC_URL = "jdbc:h2:mem:sbaiaccess;DB_CLOSE_DELAY=-1";

    @Mock private DataSourceDao dataSourceDao;
    @Mock private DataSourceTypeDao dataSourceTypeDao;
    @Mock private DataSourceAclDao aclDao;
    @Mock private UserDao userDao;
    @InjectMocks private DataSourceAccessService accessService;

    private DataSourceService service;

    @BeforeEach
    void setUp() throws Exception {
        service = new DataSourceService();
        org.springframework.test.util.ReflectionTestUtils.setField(service, "dataSourceDao", dataSourceDao);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "dataSourceTypeDao", dataSourceTypeDao);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "dataSourceAccessService", accessService);

        DataSourceType h2 = new DataSourceType();
        h2.setCode("H2");
        h2.setUrlTemplate(JDBC_URL);
        when(dataSourceTypeDao.findByCode("H2")).thenReturn(h2);

        DataSourceConfig config = new DataSourceConfig();
        config.setId(1L);
        config.setName("restricted-ds");
        config.setTypeCode("H2");
        config.setCreatedBy("someone-else");
        config.setConnConfigJson("{\"username\":\"sa\",\"password\":\"\"}");
        when(dataSourceDao.findById(1L)).thenReturn(config);

        try (Connection connection = DriverManager.getConnection(JDBC_URL, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS demo (id INT PRIMARY KEY)");
            statement.execute("DELETE FROM demo");
            statement.execute("INSERT INTO demo VALUES (1)");
        }
    }

    @AfterEach
    void tearDown() {
        service.evictAll();
        SecurityContextHolder.clearContext();
    }

    private void loginAs(Long userId, String username, String... roles) {
        User user = new User();
        user.setId(userId);
        user.setUsername(username);
        when(userDao.findById(userId)).thenReturn(user);
        var authorities = java.util.Arrays.stream(roles).map(SimpleGrantedAuthority::new).toList();
        SecurityContextHolder.getContext()
            .setAuthentication(new UsernamePasswordAuthenticationToken(userId, null, authorities));
    }

    private SqlExecuteRequest request(String sql) {
        SqlExecuteRequest req = new SqlExecuteRequest();
        req.setDataSourceId(1L);
        req.setSql(sql);
        return req;
    }

    @Test
    @DisplayName("受限数据源：规则未命中的用户查询被拒绝（403），且不写缓存")
    void queryDeniedForUnmatchedUser() {
        when(aclDao.findByDatasource(1L)).thenReturn(java.util.List.of(rule("ROLE_ADMIN", null)));
        loginAs(5L, "guest", "ROLE_USER");

        assertThatThrownBy(() -> service.query(request("SELECT id FROM demo")))
            .isInstanceOf(SecurityException.class)
            .hasMessageContaining("无权访问该数据源");
    }

    @Test
    @DisplayName("受限数据源：规则命中角色或管理员可正常查询")
    void queryAllowedForMatchedRoleAndAdmin() {
        when(aclDao.findByDatasource(1L)).thenReturn(java.util.List.of(rule("ROLE_ANALYST", null)));

        loginAs(6L, "analyst", "ROLE_ANALYST");
        QueryResult result = service.query(request("SELECT id FROM demo"));
        assertThat(result.getRows()).hasSize(1);

        loginAs(9L, "admin", "ROLE_ADMIN");
        assertThat(service.query(request("SELECT id FROM demo")).getRows()).hasSize(1);
    }

    @Test
    @DisplayName("无规则数据源：登录用户默认可查询（开箱可用）")
    void queryAllowedWithoutRules() {
        when(aclDao.findByDatasource(1L)).thenReturn(java.util.List.of());
        loginAs(5L, "guest", "ROLE_USER");

        assertThat(service.query(request("SELECT id FROM demo")).getRows()).hasSize(1);
    }

    @Test
    @DisplayName("受限数据源对命中用户的查询结果写入缓存后，未命中用户不走该缓存")
    void cacheNotSharedAcrossAccess() {
        // 首次（命中角色）查询写缓存
        when(aclDao.findByDatasource(1L)).thenReturn(java.util.List.of(rule("ROLE_ANALYST", null)));
        loginAs(6L, "analyst", "ROLE_ANALYST");
        assertThat(service.query(request("SELECT id FROM demo")).getRows()).hasSize(1);

        // 未命中用户直接被 ACL 拒绝（在缓存命中判断之前），无法读到他人缓存数据
        loginAs(7L, "guest", "ROLE_USER");
        assertThatThrownBy(() -> service.query(request("SELECT id FROM demo")))
            .isInstanceOf(SecurityException.class);
    }

    private DataSourceAcl rule(String roleCode, Long userId) {
        DataSourceAcl acl = new DataSourceAcl();
        acl.setDatasourceId(1L);
        acl.setRoleCode(roleCode);
        acl.setUserId(userId);
        return acl;
    }
}
