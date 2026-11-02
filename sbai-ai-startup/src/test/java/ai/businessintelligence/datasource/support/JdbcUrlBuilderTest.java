package ai.businessintelligence.datasource.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JdbcUrlBuilderTest {

    @Test
    @DisplayName("直接配置 jdbcUrl 时优先使用")
    void prefersDirectJdbcUrl() {
        Map<String, Object> config = new HashMap<>();
        config.put("jdbcUrl", "jdbc:mysql://custom-host:3306/other");
        config.put("host", "ignored");

        assertThat(JdbcUrlBuilder.build("jdbc:mysql://{host}:{port}/{database}", config))
            .isEqualTo("jdbc:mysql://custom-host:3306/other");
        assertThat(JdbcUrlBuilder.hasDirectUrl(config)).isTrue();
    }

    @Test
    @DisplayName("按模板替换 host/port/database/ssl 占位符")
    void fillsTemplatePlaceholders() {
        Map<String, Object> config = new HashMap<>();
        config.put("host", "10.0.0.5");
        config.put("port", 3306);
        config.put("database", "sbai_master");
        config.put("ssl", "false");

        assertThat(JdbcUrlBuilder.build("jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}", config))
            .isEqualTo("jdbc:mysql://10.0.0.5:3306/sbai_master?useSSL=false");
        assertThat(JdbcUrlBuilder.hasDirectUrl(config)).isFalse();
    }

    @Test
    @DisplayName("缺失 url_template 且无 jdbcUrl 时报错")
    void rejectsMissingTemplate() {
        assertThatThrownBy(() -> JdbcUrlBuilder.build(null, Map.of()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("url_template");
        assertThatThrownBy(() -> JdbcUrlBuilder.build("  ", Map.of()))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("缺失的占位符键替换为空串")
    void missingKeysBecomeEmpty() {
        Map<String, Object> config = new HashMap<>();
        config.put("host", "localhost");

        assertThat(JdbcUrlBuilder.build("jdbc:h2:mem:{database}", config))
            .isEqualTo("jdbc:h2:mem:");
    }

    @Test
    @DisplayName("username/password 读取自配置，缺失时为空串")
    void readsCredentials() {
        Map<String, Object> config = new HashMap<>();
        config.put("username", "sa");
        assertThat(JdbcUrlBuilder.username(config)).isEqualTo("sa");
        assertThat(JdbcUrlBuilder.password(config)).isEmpty();
    }
}
