package ai.businessintelligence.datasource.entity;

import lombok.Data;

@Data
public class ConnectionTestResult {
    private boolean success;
    private String message;
    private long latencyMs;
    private String databaseProduct;
    private String databaseVersion;
    private String jdbcUrl;

    public ConnectionTestResult() {}

    public static ConnectionTestResult ok(long latencyMs, String product, String version, String jdbcUrl) {
        ConnectionTestResult r = new ConnectionTestResult();
        r.success = true;
        r.message = "连接成功";
        r.latencyMs = latencyMs;
        r.databaseProduct = product;
        r.databaseVersion = version;
        r.jdbcUrl = jdbcUrl;
        return r;
    }

    public static ConnectionTestResult fail(String message, long latencyMs, String jdbcUrl) {
        ConnectionTestResult r = new ConnectionTestResult();
        r.success = false;
        r.message = message;
        r.latencyMs = latencyMs;
        r.jdbcUrl = jdbcUrl;
        return r;
    }
}
