package ai.businessintelligence.datasource.support;

import java.util.Map;

public final class JdbcUrlBuilder {

    private JdbcUrlBuilder() {}

    public static String build(String urlTemplate, Map<String, Object> config) {
        Object direct = config.get("jdbcUrl");
        if (direct != null && !String.valueOf(direct).isBlank()) {
            return String.valueOf(direct).trim();
        }
        if (urlTemplate == null || urlTemplate.isBlank()) {
            throw new IllegalArgumentException("该数据源类型未配置 url_template，且未提供 jdbcUrl");
        }
        return urlTemplate
                .replace("{host}", value(config, "host"))
                .replace("{port}", value(config, "port"))
                .replace("{database}", value(config, "database"))
                .replace("{ssl}", value(config, "ssl"));
    }

    public static String username(Map<String, Object> config) {
        return value(config, "username");
    }

    public static String password(Map<String, Object> config) {
        return value(config, "password");
    }

    public static boolean hasDirectUrl(Map<String, Object> config) {
        Object direct = config.get("jdbcUrl");
        return direct != null && !String.valueOf(direct).isBlank();
    }

    private static String value(Map<String, Object> config, String key) {
        Object v = config.get(key);
        return v == null ? "" : String.valueOf(v);
    }
}
