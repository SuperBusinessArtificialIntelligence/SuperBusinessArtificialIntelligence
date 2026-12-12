package ai.businessintelligence.integration.embed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.businessintelligence.integration.embed.dao.EmbedAppDao;
import ai.businessintelligence.integration.embed.entity.EmbedApp;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.util.ReflectionTestUtils;

class EmbedTokenServiceTest {

    private static final String JDBC_URL = "jdbc:h2:mem:embedtest;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=FALSE";

    private EmbedTokenService service;
    private EmbedAppDao appDao;
    private JdbcTemplate jdbcTemplate;
    private Long appId;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(JDBC_URL, "sa", "");
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS t_embed_app ("
            + "id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(128), description VARCHAR(512), "
            + "dashboard_id BIGINT, app_key VARCHAR(128), app_secret VARCHAR(256), "
            + "allowed_domains VARCHAR(1024), enabled TINYINT DEFAULT 1, created_by VARCHAR(64), "
            + "created_at DATETIME, updated_at DATETIME)");
        jdbcTemplate.update("DELETE FROM t_embed_app");
        ReflectionTestUtils.setField(appDao = new EmbedAppDao(), "jdbcTemplate", jdbcTemplate);

        service = new EmbedTokenService();
        ReflectionTestUtils.setField(service, "embedAppDao", appDao);

        Map<String, Object> app = new HashMap<>();
        app.put("name", "演示应用");
        app.put("dashboardId", 42L);
        app.put("enabled", 1);
        Map<String, Object> created = service.createApp(app);
        appId = ((Number) created.get("id")).longValue();
    }

    @Test
    @DisplayName("按应用签名：生成可校验的 HMAC 令牌")
    void generatesAndValidatesSignedToken() {
        String token = service.generateToken(appId, 42L, 9L, "view");
        assertThat(token).startsWith("v1.");

        Map<String, Object> result = service.validateToken(token, 42L);
        assertThat(result.get("valid")).isEqualTo(true);
        assertThat(result.get("dashboardId")).isEqualTo(42L);
        assertThat(result.get("userId")).isEqualTo(9L);
        assertThat(result.get("permissions")).isEqualTo("view");
        assertThat(result.get("appId")).isEqualTo(appId);
    }

    @Test
    @DisplayName("payload 被篡改即校验失败（防伪造）")
    void rejectsTamperedToken() {
        String token = service.generateToken(appId, 42L, 9L, "view");
        String[] parts = token.split("\\.");
        String tampered = parts[0] + "." + parts[1] + ".AAAA" + parts[2].substring(4);

        Map<String, Object> result = service.validateToken(tampered, 42L);
        assertThat(result.get("valid")).isEqualTo(false);
        assertThat(String.valueOf(result.get("reason"))).contains("签名");
    }

    @Test
    @DisplayName("令牌与目标看板不匹配时拒绝")
    void rejectsWrongDashboard() {
        String token = service.generateToken(appId, 42L, 9L, "view");

        Map<String, Object> result = service.validateToken(token, 43L);
        assertThat(result.get("valid")).isEqualTo(false);
    }

    @Test
    @DisplayName("过期令牌被拒绝")
    void rejectsExpiredToken() {
        ReflectionTestUtils.setField(service, "expireHours", -1);
        String token = service.generateToken(appId, 42L, 9L, "view");

        Map<String, Object> result = service.validateToken(token, 42L);
        assertThat(result.get("valid")).isEqualTo(false);
        assertThat(result.get("expired")).isEqualTo(true);
    }

    @Test
    @DisplayName("停用的应用不能签发令牌")
    void rejectsDisabledApp() {
        Map<String, Object> patch = new HashMap<>();
        patch.put("enabled", 0);
        service.updateApp(appId, patch);

        assertThatThrownBy(() -> service.generateToken(appId, 42L, 9L, "view"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("停用");
    }
}
