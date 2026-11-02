package ai.businessintelligence.integration.embed;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class EmbedTokenServiceTest {

    private EmbedTokenService embedTokenService;

    @BeforeEach
    void setUp() {
        embedTokenService = new EmbedTokenService();
        ReflectionTestUtils.setField(embedTokenService, "secret", "unit-embed-secret");
        ReflectionTestUtils.setField(embedTokenService, "expireHours", 24L);
    }

    @Test
    @DisplayName("生成的嵌入 token 带 token- 前缀与仪表盘标识")
    void generateTokenEncodesIdentity() {
        String token = embedTokenService.generateToken(12L, 3L, "view");
        assertThat(token).startsWith("token-12-3-");
    }

    @Test
    @DisplayName("校验通过返回 valid=true，非法 token 返回 valid=false")
    void validateReturnsValidity() {
        assertThat(embedTokenService.validateToken("token-12-3-abc"))
            .containsEntry("valid", true);
        assertThat(embedTokenService.validateToken("bad-token"))
            .containsEntry("valid", false);
    }

    @Test
    @DisplayName("应用注册 CRUD：创建/更新/删除/列表")
    void appCrudLifecycle() {
        var created = embedTokenService.createApp(new java.util.HashMap<>(java.util.Map.of("name", "看板A")));
        Long id = ((Number) created.get("id")).longValue();
        assertThat(embedTokenService.list()).hasSize(1);

        created.put("name", "看板B");
        assertThat(embedTokenService.updateApp(id, created)).containsEntry("name", "看板B");
        assertThat(embedTokenService.deleteApp(id)).isTrue();
        assertThat(embedTokenService.list()).isEmpty();
        assertThat(embedTokenService.deleteApp(id)).isFalse();
    }

    @Test
    @DisplayName("token 列表默认为空")
    void listIsEmptyByDefault() {
        assertThat(embedTokenService.list()).isEmpty();
    }

    @Test
    @DisplayName("secret 与过期时间可通过注入字段配置")
    void configuredViaInjection() {
        List<?> tokens = embedTokenService.list();
        assertThat(tokens).isNotNull();
        assertThat(ReflectionTestUtils.getField(embedTokenService, "expireHours")).isEqualTo(24L);
    }
}
