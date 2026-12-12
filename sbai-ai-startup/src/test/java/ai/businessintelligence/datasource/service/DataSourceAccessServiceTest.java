package ai.businessintelligence.datasource.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import ai.businessintelligence.auth.dao.UserDao;
import ai.businessintelligence.auth.entity.User;
import ai.businessintelligence.datasource.dao.DataSourceAclDao;
import ai.businessintelligence.datasource.entity.DataSourceAcl;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import java.util.List;
import java.util.Set;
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
 * 数据源级访问控制（对齐 Superset database-level access）：
 * 管理员/创建者放行；无规则默认开放；有规则仅命中角色/用户放行，其余 403。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DataSourceAccessServiceTest {

    @Mock private DataSourceAclDao aclDao;
    @Mock private UserDao userDao;
    @InjectMocks private DataSourceAccessService service;

    private DataSourceConfig ds;

    @BeforeEach
    void setUp() {
        ds = new DataSourceConfig();
        ds.setId(1L);
        ds.setName("restricted");
        ds.setTypeCode("H2");
        ds.setCreatedBy("creator");
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(Long userId, String username, String... roles) {
        User user = new User();
        user.setId(userId);
        user.setUsername(username);
        lenient().when(userDao.findById(userId)).thenReturn(user);
        var authorities = java.util.Arrays.stream(roles)
            .map(SimpleGrantedAuthority::new).toList();
        var authentication = new UsernamePasswordAuthenticationToken(userId, null, authorities);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private DataSourceAcl rule(String roleCode, Long userId) {
        DataSourceAcl acl = new DataSourceAcl();
        acl.setDatasourceId(1L);
        acl.setRoleCode(roleCode);
        acl.setUserId(userId);
        return acl;
    }

    @Test
    @DisplayName("未配置规则：默认对所有登录用户开放（含无角色用户）")
    void openWhenNoRules() {
        when(aclDao.findByDatasource(1L)).thenReturn(List.of());
        loginAs(5L, "analyst", "ROLE_ANALYST");

        assertThat(service.canQuery(ds)).isTrue();
    }

    @Test
    @DisplayName("配置规则后：角色命中的用户可查询")
    void allowsMatchedRole() {
        when(aclDao.findByDatasource(1L)).thenReturn(List.of(rule("ROLE_ANALYST", null)));
        loginAs(5L, "analyst", "ROLE_ANALYST");

        assertThat(service.canQuery(ds)).isTrue();
    }

    @Test
    @DisplayName("配置规则后：用户命中的用户可查询（角色不匹配）")
    void allowsMatchedUser() {
        when(aclDao.findByDatasource(1L)).thenReturn(List.of(rule(null, 5L)));
        loginAs(5L, "analyst", "ROLE_USER");

        assertThat(service.canQuery(ds)).isTrue();
    }

    @Test
    @DisplayName("配置规则后：角色与用户均不命中 → 拒绝并抛 SecurityException（403）")
    void deniesUnmatchedUser() {
        when(aclDao.findByDatasource(1L)).thenReturn(List.of(rule("ROLE_ANALYST", null)));
        loginAs(5L, "guest", "ROLE_USER");

        assertThat(service.canQuery(ds)).isFalse();
        assertThatThrownBy(() -> service.assertCanQuery(ds))
            .isInstanceOf(SecurityException.class)
            .hasMessageContaining("无权访问该数据源");
    }

    @Test
    @DisplayName("管理员与创建者不受规则限制")
    void adminAndCreatorBypassRules() {
        when(aclDao.findByDatasource(1L)).thenReturn(List.of(rule("ROLE_ADMIN", null)));

        loginAs(9L, "admin", "ROLE_ADMIN");
        assertThat(service.canQuery(ds)).isTrue();

        loginAs(9L, "creator", "ROLE_USER"); // 创建者名字匹配 ds.createdBy
        assertThat(service.canQuery(ds)).isTrue();
        assertThatCode(() -> service.assertCanQuery(ds)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("列表过滤：不可见数据源被剔除，可见数据源保留")
    void filterAccessibleFiltersList() {
        when(aclDao.findByDatasource(1L)).thenReturn(List.of(rule("ROLE_ADMIN", null)));

        DataSourceConfig visible = new DataSourceConfig();
        visible.setId(2L);
        visible.setName("open-ds");
        visible.setTypeCode("H2");

        loginAs(5L, "guest", "ROLE_USER");
        List<DataSourceConfig> filtered = service.filterAccessible(List.of(ds, visible));

        assertThat(filtered).extracting(DataSourceConfig::getId).containsExactly(2L);
    }

    @Test
    @DisplayName("未认证/匿名用户：有规则的数据源拒绝（fail-closed）")
    void anonymousDeniedWhenRestricted() {
        when(aclDao.findByDatasource(1L)).thenReturn(List.of(rule("ROLE_ANALYST", null)));

        assertThat(service.canQuery(ds)).isFalse();
        assertThatThrownBy(() -> service.assertCanQuery(ds)).isInstanceOf(SecurityException.class);
    }
}
