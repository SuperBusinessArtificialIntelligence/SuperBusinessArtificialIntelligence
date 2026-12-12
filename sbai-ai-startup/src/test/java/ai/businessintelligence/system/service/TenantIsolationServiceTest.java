package ai.businessintelligence.system.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;

import ai.businessintelligence.auth.dao.UserDao;
import ai.businessintelligence.auth.entity.User;
import java.util.List;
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
 * 多租户请求级隔离：非管理员仅见本租户资产，管理员跨租户可见；
 * tenantId 为 NULL 视为默认租户 1（历史数据兼容）。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TenantIsolationServiceTest {

    @Mock private UserDao userDao;
    @InjectMocks private TenantIsolationService service;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(Long userId, Long tenantId, String... roles) {
        User user = new User();
        user.setId(userId);
        user.setUsername("u" + userId);
        user.setTenantId(tenantId);
        lenient().when(userDao.findById(userId)).thenReturn(user);
        var authorities = java.util.Arrays.stream(roles).map(SimpleGrantedAuthority::new).toList();
        SecurityContextHolder.getContext()
            .setAuthentication(new UsernamePasswordAuthenticationToken(userId, null, authorities));
    }

    @Test
    @DisplayName("租户 2 用户：可访问本租户与 NULL（默认租户）资产？——NULL 资产仅默认租户可见，跨租户拒绝")
    void crossTenantDenied() {
        loginAs(2L, 2L, "ROLE_USER");

        assertThat(service.canAccessTenant(2L)).isTrue();
        assertThat(service.canAccessTenant(null)).isFalse(); // NULL 资产归默认租户，跨租户拒绝
        assertThat(service.canAccessTenant(1L)).isFalse();
    }

    @Test
    @DisplayName("默认租户（tenantId NULL）用户：可访问默认租户与 NULL 资产，跨租户拒绝")
    void defaultTenantUserScope() {
        loginAs(3L, null, "ROLE_USER");

        assertThat(service.currentTenantId()).isEqualTo(1L);
        assertThat(service.canAccessTenant(1L)).isTrue();
        assertThat(service.canAccessTenant(null)).isTrue();
        assertThat(service.canAccessTenant(2L)).isFalse();
    }

    @Test
    @DisplayName("管理员跨租户可见全部资产")
    void adminSeesAllTenants() {
        loginAs(9L, 1L, "ROLE_ADMIN");

        assertThat(service.isAdmin()).isTrue();
        assertThat(service.canAccessTenant(1L)).isTrue();
        assertThat(service.canAccessTenant(2L)).isTrue();
        assertThat(service.canAccessTenant(null)).isTrue();
    }

    @Test
    @DisplayName("currentTenantId：租户 2 用户返回 2；未认证回退默认租户 1")
    void currentTenantResolution() {
        loginAs(2L, 2L, "ROLE_USER");
        assertThat(service.currentTenantId()).isEqualTo(2L);

        SecurityContextHolder.clearContext();
        assertThat(service.currentTenantId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("资产列表过滤：仅保留本租户与 NULL（默认租户）资产")
    void filterPatternForServiceLists() {
        loginAs(2L, 2L, "ROLE_USER");

        List<Long> tenantIds = java.util.Arrays.asList(1L, 2L, null, 3L);
        List<Long> accessible = tenantIds.stream()
            .filter(t -> service.canAccessTenant(t))
            .toList();

        assertThat(accessible).containsExactly(2L);
    }
}
