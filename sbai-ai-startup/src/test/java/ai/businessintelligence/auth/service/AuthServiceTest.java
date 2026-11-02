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
        when(userDao.findByUsername("demo")).thenReturn(user);
        when(passwordEncoder.matches("demo123456", "{bcrypt}hashed")).thenReturn(true);

        Role role = new Role();
        role.setCode("ROLE_USER");
        when(roleDao.findByUserId(1L)).thenReturn(List.of(role));
        when(jwtProvider.generateToken(eq(1L), eq("demo"), eq(List.of("ROLE_USER")))).thenReturn("jwt-token");
    }

    @Test
    @DisplayName("登录成功：校验密码、组装角色并签发 token")
    void loginSuccess() {
        Map<String, Object> result = authService.login("demo", "demo123456");

        assertThat(result).containsEntry("token", "jwt-token").containsEntry("user", user);
        verify(jwtProvider).generateToken(1L, "demo", List.of("ROLE_USER"));
    }

    @Test
    @DisplayName("用户不存在时登录失败")
    void loginFailsWhenUserMissing() {
        assertThatThrownBy(() -> authService.login("ghost", "x"))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("User not found");
    }

    @Test
    @DisplayName("密码错误时登录失败")
    void loginFailsWhenPasswordInvalid() {
        assertThatThrownBy(() -> authService.login("demo", "wrong"))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("Invalid password");
    }

    @Test
    @DisplayName("注册：加密密码并置为启用状态")
    void registerEncodesPasswordAndActivates() {
        when(passwordEncoder.encode("plain")).thenReturn("{bcrypt}encoded");
        User form = new User();
        form.setUsername("new");
        form.setPassword("plain");

        User saved = authService.register(form);

        assertThat(saved.getPassword()).isEqualTo("{bcrypt}encoded");
        assertThat(saved.getStatus()).isEqualTo(1);
        verify(userDao).insert(saved);
    }

    @Test
    @DisplayName("刷新 token：从旧 token 提取身份后重签")
    void refreshResignsToken() {
        when(jwtProvider.getUserIdFromToken("old")).thenReturn(1L);
        when(jwtProvider.getUsernameFromToken("old")).thenReturn("demo");
        when(jwtProvider.generateToken(eq(1L), eq("demo"), eq(List.of("ROLE_USER")))).thenReturn("new-token");

        assertThat(authService.refreshToken("old")).isEqualTo("new-token");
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
