package ai.businessintelligence.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class JwtProviderTest {

    private JwtProvider jwtProvider;

    @BeforeEach
    void setUp() {
        jwtProvider = new JwtProvider();
        ReflectionTestUtils.setField(jwtProvider, "secret", "unit-test-secret-unit-test-secret-1234");
        ReflectionTestUtils.setField(jwtProvider, "expiration", 3600_000L);
        jwtProvider.init();
    }

    @Test
    @DisplayName("签发后可解析出用户身份与角色")
    void generatesAndParsesToken() {
        String token = jwtProvider.generateToken(42L, "alice", List.of("ROLE_ADMIN", "ROLE_USER"));

        assertThat(jwtProvider.validateToken(token)).isTrue();
        assertThat(jwtProvider.getUserIdFromToken(token)).isEqualTo(42L);
        assertThat(jwtProvider.getUsernameFromToken(token)).isEqualTo("alice");
        assertThat(jwtProvider.getRolesFromToken(token)).containsExactly("ROLE_ADMIN", "ROLE_USER");
        assertThat(jwtProvider.isEphemeralKey()).isFalse();
    }

    @Test
    @DisplayName("角色为 null 时按空列表处理")
    void nullRolesBecomeEmptyList() {
        String token = jwtProvider.generateToken(1L, "bob", null);
        assertThat(jwtProvider.getRolesFromToken(token)).isEmpty();
    }

    @Test
    @DisplayName("篡改或伪造 token 校验失败")
    void rejectsInvalidToken() {
        assertThat(jwtProvider.validateToken("not-a-jwt")).isFalse();
        assertThat(jwtProvider.parseClaims("bad")).isNull();
    }

    @Test
    @DisplayName("解析无效 token 时抛业务异常")
    void getClaimsThrowsOnInvalidToken() {
        assertThatThrownBy(() -> jwtProvider.getUsernameFromToken("bad"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("无效的 JWT token");
    }

    @Test
    @DisplayName("未配置密钥时生成一次性随机密钥")
    void ephemeralKeyWhenSecretMissing() {
        JwtProvider ephemeral = new JwtProvider();
        ReflectionTestUtils.setField(ephemeral, "secret", "");
        ReflectionTestUtils.setField(ephemeral, "expiration", 60_000L);
        ephemeral.init();

        assertThat(ephemeral.isEphemeralKey()).isTrue();
        String token = ephemeral.generateToken(1L, "c", List.of());
        assertThat(ephemeral.validateToken(token)).isTrue();
    }
}
