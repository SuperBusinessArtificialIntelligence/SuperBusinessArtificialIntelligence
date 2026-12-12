package ai.businessintelligence.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.auth.dao.RoleDao;
import ai.businessintelligence.auth.dao.UserDao;
import ai.businessintelligence.auth.entity.Role;
import ai.businessintelligence.auth.entity.User;
import ai.businessintelligence.config.JwtProvider;
import ai.businessintelligence.config.TokenDenylist;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    @Mock private UserDao userDao;
    @Mock private RoleDao roleDao;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtProvider jwtProvider;
    @InjectMocks private AuthService authService;
    private TokenDenylist tokenDenylist;

    private User user;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "userDao", userDao);
        ReflectionTestUtils.setField(authService, "roleDao", roleDao);
        ReflectionTestUtils.setField(authService, "passwordEncoder", passwordEncoder);
        ReflectionTestUtils.setField(authService, "jwtProvider", jwtProvider);
        tokenDenylist = new TokenDenylist();
        ReflectionTestUtils.setField(authService, "tokenDenylist", tokenDenylist);

        user = new User();
        user.setId(1L);
        user.setUsername("demo");
        user.setPassword("{bcrypt}hashed");
        user.setDisplayName("Demo User");
        when(userDao.findByUsername("demo")).thenReturn(user);
        when(userDao.findById(1L)).thenReturn(user);
        when(passwordEncoder.matches("demo123456", "{bcrypt}hashed")).thenReturn(true);

        Role role = new Role();
        role.setCode("ROLE_USER");
        when(roleDao.findByUserId(1L)).thenReturn(List.of(role));
        when(jwtProvider.generateToken(eq(1L), eq("demo"), eq(List.of("ROLE_USER")))).thenReturn("jwt-token");
    }

    @Test
    @DisplayName("登录成功：校验密码、组装角色并签发 token；返回前端契约所需的角色/权限字段")
    void loginSuccess() {
        Map<String, Object> result = authService.login("demo", "demo123456");

        assertThat(result)
            .containsEntry("token", "jwt-token")
            .containsEntry("userId", 1L)
            .containsEntry("username", "demo")
            .containsEntry("displayName", "Demo User")
            .containsEntry("roles", List.of("ROLE_USER"))
            .containsEntry("permissions", List.of("ROLE_USER"));
        assertThat(result.get("refreshToken")).isEqualTo("jwt-token");
        verify(jwtProvider).generateToken(1L, "demo", List.of("ROLE_USER"));
    }

    @Test
    @DisplayName("用户不存在时登录失败（不区分账号错误与密码错误，防账号枚举）")
    void loginFailsWhenUserMissing() {
        assertThatThrownBy(() -> authService.login("ghost", "x"))
            .isInstanceOf(BadCredentialsException.class)
            .hasMessageContaining("用户名或密码错误");
    }

    @Test
    @DisplayName("密码错误时登录失败并累计失败次数")
    void loginFailsWhenPasswordInvalid() {
        assertThatThrownBy(() -> authService.login("demo", "wrong"))
            .isInstanceOf(BadCredentialsException.class)
            .hasMessageContaining("用户名或密码错误");
        verify(userDao).updateLoginFailCount(1L, 1);
    }

    @Test
    @DisplayName("注册：加密密码、置为启用状态并赋予默认角色")
    void registerEncodesPasswordAndActivates() {
        when(passwordEncoder.encode("plain")).thenReturn("{bcrypt}encoded");
        User form = new User();
        form.setUsername("new");
        form.setPassword("plain");
        form.setId(7L);

        User saved = authService.register(form, null);

        assertThat(saved.getPassword()).isEqualTo("{bcrypt}encoded");
        assertThat(saved.getStatus()).isEqualTo(1);
        verify(userDao).insert(saved);
        verify(userDao).assignDefaultRole(7L, "ROLE_USER");
    }

    @Test
    @DisplayName("注册治理：invite-code 模式下缺少/错误邀请码被拒绝")
    void registerRequiresInviteCodeInInviteMode() {
        ReflectionTestUtils.setField(authService, "registrationMode", "invite-code");
        ReflectionTestUtils.setField(authService, "registrationInviteCode", "SBAI-2026");
        User form = new User();
        form.setUsername("new");
        form.setPassword("plain");

        assertThatThrownBy(() -> authService.register(form, null))
            .isInstanceOf(BadCredentialsException.class)
            .hasMessageContaining("邀请码");
        assertThatThrownBy(() -> authService.register(form, "wrong-code"))
            .isInstanceOf(BadCredentialsException.class)
            .hasMessageContaining("邀请码");
        verify(userDao, org.mockito.Mockito.never()).insert(org.mockito.ArgumentMatchers.any());

        User ok = new User();
        ok.setUsername("new");
        ok.setPassword("plain");
        ok.setId(8L);
        authService.register(ok, "SBAI-2026");
        verify(userDao).insert(ok);
        verify(userDao).assignDefaultRole(8L, "ROLE_USER");
    }

    @Test
    @DisplayName("注册治理：closed 模式下注册一律拒绝")
    void registerRejectedWhenClosed() {
        ReflectionTestUtils.setField(authService, "registrationMode", "closed");
        User form = new User();
        form.setUsername("new");
        form.setPassword("plain");

        assertThatThrownBy(() -> authService.register(form, null))
            .isInstanceOf(BadCredentialsException.class)
            .hasMessageContaining("注册已关闭");
        verify(userDao, org.mockito.Mockito.never()).insert(org.mockito.ArgumentMatchers.any());
    }

    @Test
    @DisplayName("登录防爆破：连续失败达到阈值后锁定账号")
    void lockoutAfterMaxFailures() {
        ReflectionTestUtils.setField(authService, "maxFailAttempts", 3);
        ReflectionTestUtils.setField(authService, "lockMinutes", 15);
        user.setLoginFailCount(1);

        // 第 2 次失败：未达阈值 3，普通密码错误提示
        assertThatThrownBy(() -> authService.login("demo", "wrong"))
            .isInstanceOf(BadCredentialsException.class)
            .hasMessageContaining("用户名或密码错误");
        verify(userDao).updateLoginFailCount(1L, 2);

        user.setLoginFailCount(2); // 再失败一次即达阈值 3
        assertThatThrownBy(() -> authService.login("demo", "wrong"))
            .isInstanceOf(BadCredentialsException.class)
            .hasMessageContaining("账号已锁定");
        verify(userDao).lock(eq(1L), any(LocalDateTime.class));
    }

    @Test
    @DisplayName("登录防爆破：锁定窗口内即使密码正确也拒绝")
    void lockedAccountCannotLogin() {
        user.setLockedUntil(LocalDateTime.now().plusMinutes(10));

        assertThatThrownBy(() -> authService.login("demo", "demo123456"))
            .isInstanceOf(BadCredentialsException.class)
            .hasMessageContaining("账号已锁定");
    }

    @Test
    @DisplayName("登录成功：清零失败计数并记录最后登录时间")
    void successResetsFailures() {
        user.setLoginFailCount(3);

        authService.login("demo", "demo123456");

        verify(userDao).recordLoginSuccess(1L);
    }

    @Test
    @DisplayName("密码过期：拒绝登录并提示重置")
    void expiredPasswordRejected() {
        user.setPwdExpireAt(LocalDateTime.now().minusDays(1));

        assertThatThrownBy(() -> authService.login("demo", "demo123456"))
            .isInstanceOf(BadCredentialsException.class)
            .hasMessageContaining("密码已过期");
    }

    @Test
    @DisplayName("刷新 token：从数据库重取角色（不再降权 ROLE_USER）并重签")
    void refreshResignsToken() {
        when(jwtProvider.getUserIdFromToken("old")).thenReturn(1L);
        when(jwtProvider.getUsernameFromToken("old")).thenReturn("demo");
        when(jwtProvider.generateToken(eq(1L), eq("demo"), eq(List.of("ROLE_USER")))).thenReturn("new-token");

        Map<String, Object> result = authService.refreshToken("old");

        assertThat(result).containsEntry("token", "new-token").containsEntry("roles", List.of("ROLE_USER"));
    }

    @Test
    @DisplayName("刷新 token：管理员刷新后保留管理员角色（回归：原实现硬编码 ROLE_USER 掉权）")
    void refreshKeepsAdminRole() {
        when(jwtProvider.getUserIdFromToken("admin-token")).thenReturn(9L);
        when(jwtProvider.getUsernameFromToken("admin-token")).thenReturn("admin");
        User admin = new User();
        admin.setId(9L);
        admin.setUsername("admin");
        admin.setStatus(1);
        when(userDao.findById(9L)).thenReturn(admin);
        Role adminRole = new Role();
        adminRole.setCode("ROLE_ADMIN");
        when(roleDao.findByUserId(9L)).thenReturn(List.of(adminRole));
        when(jwtProvider.generateToken(eq(9L), eq("admin"), eq(List.of("ROLE_ADMIN")))).thenReturn("admin-new");

        Map<String, Object> result = authService.refreshToken("admin-token");

        assertThat(result).containsEntry("roles", List.of("ROLE_ADMIN"));
    }

    @Test
    @DisplayName("刷新 token：用户被禁用/删除后拒绝刷新")
    void refreshRejectsDisabledUser() {
        when(jwtProvider.getUserIdFromToken("dead")).thenReturn(2L);
        when(jwtProvider.getUsernameFromToken("dead")).thenReturn("ghost");
        User disabled = new User();
        disabled.setId(2L);
        disabled.setUsername("ghost");
        disabled.setStatus(0);
        when(userDao.findById(2L)).thenReturn(disabled);

        assertThatThrownBy(() -> authService.refreshToken("dead"))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("禁用");
    }

    @Test
    @DisplayName("登出：token 进入吊销名单，之后刷新被拒绝、过滤器视其为未认证")
    void logoutRevokesToken() {
        io.jsonwebtoken.Claims claims = org.mockito.Mockito.mock(io.jsonwebtoken.Claims.class);
        when(claims.getExpiration()).thenReturn(new java.util.Date(System.currentTimeMillis() + 60_000L));
        when(jwtProvider.parseClaims("jwt-token")).thenReturn(claims);
        when(jwtProvider.getUserIdFromToken("jwt-token")).thenReturn(1L);
        when(jwtProvider.getUsernameFromToken("jwt-token")).thenReturn("demo");
        when(jwtProvider.generateToken(eq(1L), eq("demo"), eq(List.of("ROLE_USER")))).thenReturn("renewed");

        authService.logout("jwt-token");

        assertThat(tokenDenylist.isRevoked("jwt-token")).isTrue();
        assertThat(tokenDenylist.isRevoked("another-token")).isFalse();
        assertThatThrownBy(() -> authService.refreshToken("jwt-token"))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("登出");
    }

    @Test
    @DisplayName("登出：伪造/过期 token 解析失败时不报错，也不进名单")
    void logoutIgnoresInvalidToken() {
        when(jwtProvider.parseClaims("garbage")).thenReturn(null);

        authService.logout("garbage");

        assertThat(tokenDenylist.isRevoked("garbage")).isFalse();
        assertThat(tokenDenylist.size()).isZero();
    }
}
