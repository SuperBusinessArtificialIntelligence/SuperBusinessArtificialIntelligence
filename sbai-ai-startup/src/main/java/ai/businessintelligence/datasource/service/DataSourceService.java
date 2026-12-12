package ai.businessintelligence.datasource.service;

import ai.businessintelligence.datasource.dao.DataSourceDao;
import ai.businessintelligence.datasource.dao.DataSourceTypeDao;
import ai.businessintelligence.datasource.cache.QueryResultCache;
import ai.businessintelligence.datasource.entity.ConnectionTestResult;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import ai.businessintelligence.datasource.entity.DataSourceType;
import ai.businessintelligence.datasource.entity.QueryColumn;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.support.CredentialCipher;
import ai.businessintelligence.datasource.support.JdbcUrlBuilder;
import ai.businessintelligence.datasource.support.SqlGuard;
import ai.businessintelligence.governance.service.ColumnPermissionService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class DataSourceService {

    private static final Logger log = LoggerFactory.getLogger(DataSourceService.class);

    private static final int DEFAULT_MAX_ROWS = 500;
    private static final int HARD_MAX_ROWS = 5000;
    private static final int DEFAULT_TIMEOUT_SECONDS = 30;
    private static final int HARD_TIMEOUT_SECONDS = 120;
    private static final int MAX_POOL_SIZE = 4;
    private static final int CONNECTION_TIMEOUT_MS = 10_000;
    private static final int VALIDATION_TIMEOUT_MS = 5_000;
    private static final int IDLE_TIMEOUT_MS = 300_000;
    private static final int MAX_LIFETIME_MS = 600_000;
    private static final int BLOB_INLINE_MAX_BYTES = 1024;

    @Autowired private DataSourceDao dataSourceDao;
    @Autowired private DataSourceTypeDao dataSourceTypeDao;
    @Autowired private ColumnPermissionService columnPermissionService;
    // 单元测试手动构造时可为 null：跳过缓存
    @Autowired(required = false)
    private QueryResultCache queryResultCache;
    // 凭据加密器：未配置加密密钥或单元测试手动构造时可为 null（透传，不做加解密/掩码）
    @Autowired(required = false)
    private CredentialCipher credentialCipher;
    // 数据源访问控制：单元测试手动构造时可为 null（跳过 ACL 校验）
    @Autowired(required = false)
    private DataSourceAccessService dataSourceAccessService;
    // 多租户隔离：单元测试手动构造时可为 null（不过滤租户）
    @Autowired(required = false)
    private ai.businessintelligence.system.service.TenantIsolationService tenantIsolationService;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Map<Long, HikariDataSource> pools = new ConcurrentHashMap<>();

    public List<DataSourceConfig> list() {
        List<DataSourceConfig> configs = dataSourceDao.findAll();
        configs.forEach(this::maskSecrets);
        // 访问控制：过滤掉当前用户无权访问的数据源（无接入 access service 时不过滤，单元测试兼容）
        if (dataSourceAccessService != null) {
            configs = dataSourceAccessService.filterAccessible(configs);
        }
        // 多租户隔离：非管理员仅见本租户数据源（tenantId 为 NULL 视为默认租户）
        if (tenantIsolationService != null) {
            configs = configs.stream()
                .filter(ds -> tenantIsolationService.canAccessTenant(ds.getTenantId()))
                .collect(java.util.stream.Collectors.toList());
        }
        return configs;
    }

    public List<DataSourceType> listTypes() {
        return dataSourceTypeDao.findAll();
    }

    public DataSourceConfig get(Long id) {
        return maskedCopy(require(id));
    }

    public DataSourceConfig create(DataSourceConfig request) {
        validate(request);
        // 敏感字段（password/apiKey 等）落库前加密；响应返回副本并掩码，凭据/密文不回传
        request.setConnConfigJson(encryptForStorage(request.getConnConfigJson()));
        // 多租户：新数据源归属创建者所在租户
        if (tenantIsolationService != null) {
            request.setTenantId(tenantIsolationService.currentTenantId());
        }
        Long id = dataSourceDao.insert(request);
        if (id != null) {
            request.setId(id);
        }
        return maskedCopy(request);
    }

    public DataSourceConfig update(DataSourceConfig request) {
        if (request.getId() == null) {
            throw new IllegalArgumentException("缺少数据源 ID");
        }
        DataSourceConfig existing = require(request.getId());
        if (request.getName() != null) existing.setName(request.getName());
        if (request.getTypeCode() != null) existing.setTypeCode(request.getTypeCode());
        if (request.getConnConfigJson() != null) {
            // 前端编辑会把掩码 ****** 原样回传：哨兵字段保留库里密文，避免"改个名字就把密码改成 ******"
            request.setConnConfigJson(preserveMaskedSecrets(request.getConnConfigJson(), existing.getConnConfigJson()));
            existing.setConnConfigJson(request.getConnConfigJson());
        }
        if (request.getDescription() != null) existing.setDescription(request.getDescription());
        validate(existing);
        existing.setConnConfigJson(encryptForStorage(existing.getConnConfigJson()));
        dataSourceDao.update(existing);
        evict(request.getId());
        return maskedCopy(existing);
    }

    public void delete(Long id) {
        require(id);
        dataSourceDao.delete(id);
        evict(id);
    }

    public ConnectionTestResult test(Long id) {
        DataSourceConfig ds = require(id);
        long start = System.currentTimeMillis();
        String jdbcUrl = null;
        try (Connection connection = pool(ds).getConnection()) {
            jdbcUrl = connection.getMetaData().getURL();
            if (connection.isValid(VALIDATION_TIMEOUT_MS / 1000)) {
                long cost = System.currentTimeMillis() - start;
                dataSourceDao.updateHealth(id, 1, LocalDateTime.now());
                return ConnectionTestResult.ok(cost,
                    connection.getMetaData().getDatabaseProductName(),
                    connection.getMetaData().getDatabaseProductVersion(), jdbcUrl);
            }
            long cost = System.currentTimeMillis() - start;
            dataSourceDao.updateHealth(id, 0, LocalDateTime.now());
            return ConnectionTestResult.fail("连接校验未通过", cost, jdbcUrl);
        } catch (Exception e) {
            long cost = System.currentTimeMillis() - start;
            evict(id);
            dataSourceDao.updateHealth(id, 0, LocalDateTime.now());
            return ConnectionTestResult.fail(rootMessage(e), cost, jdbcUrl);
        }
    }

    public QueryResult query(SqlExecuteRequest request) {
        if (request == null || request.getDataSourceId() == null) {
            throw new IllegalArgumentException("缺少 dataSourceId");
        }
        SqlGuard.validate(request.getSql(), Boolean.TRUE.equals(request.getAllowDml()));
        int maxRows = clamp(request.getMaxRows(), DEFAULT_MAX_ROWS, 1, HARD_MAX_ROWS);
        int timeout = clamp(request.getTimeoutSeconds(), DEFAULT_TIMEOUT_SECONDS, 1, HARD_TIMEOUT_SECONDS);
        String sql = request.getSql().trim();
        DataSourceConfig ds = require(request.getDataSourceId());
        // 数据源级访问控制：管理员/创建者/规则命中；拒绝统一 403（先于缓存命中，杜绝越权读缓存）
        if (dataSourceAccessService != null) {
            dataSourceAccessService.assertCanQuery(ds);
        }

        // 查询结果缓存：默认关闭（query.cache.enabled）；DML/强制刷新(cacheable=false)不缓存
        boolean cacheable = queryResultCache != null && queryResultCache.isEnabled()
            && !Boolean.TRUE.equals(request.getAllowDml())
            && !Boolean.FALSE.equals(request.getCacheable());
        if (cacheable) {
            QueryResult cached = queryResultCache.get(request.getDataSourceId(), sql, maxRows);
            if (cached != null) {
                cached.setElapsedMs(0);
                return cached;
            }
        }

        long start = System.currentTimeMillis();
        try (Connection connection = pool(ds).getConnection();
             Statement statement = connection.createStatement()) {
            statement.setQueryTimeout(timeout);
            statement.setMaxRows(maxRows + 1);
            boolean hasResult = statement.execute(sql);
            if (!hasResult) {
                throw new IllegalArgumentException("该语句未返回结果集，请使用 SELECT/WITH 等查询语句");
            }
            try (ResultSet rs = statement.getResultSet()) {
                QueryResult result = readRows(rs, maxRows, sql);
                result.setElapsedMs(System.currentTimeMillis() - start);
                QueryResult permitted = columnPermissionService == null
                    ? result
                    : columnPermissionService.applyToResult(result, request.getDataSourceId());
                // 缓存写入发生在列级权限之后，且键含用户身份，避免跨用户数据泄漏
                if (cacheable) {
                    queryResultCache.put(request.getDataSourceId(), sql, maxRows, permitted);
                }
                return permitted;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("SQL 执行失败：" + rootMessage(e), e);
        }
    }

    public void evict(Long id) {
        HikariDataSource removed = pools.remove(id);
        if (removed != null) {
            try {
                removed.close();
            } catch (Exception e) {
                log.warn("关闭数据源连接池失败 id={} : {}", id, rootMessage(e));
            }
        }
    }

    public void evictAll() {
        new ArrayList<>(pools.keySet()).forEach(this::evict);
    }

    private QueryResult readRows(ResultSet rs, int maxRows, String sql) throws SQLException {
        ResultSetMetaData meta = rs.getMetaData();
        int columnCount = meta.getColumnCount();
        List<QueryColumn> columns = new ArrayList<>(columnCount);
        for (int i = 1; i <= columnCount; i++) {
            columns.add(new QueryColumn(meta.getColumnName(i), meta.getColumnLabel(i), meta.getColumnTypeName(i)));
        }
        List<List<Object>> rows = new ArrayList<>();
        boolean truncated = false;
        while (rs.next()) {
            if (rows.size() == maxRows) {
                truncated = true;
                break;
            }
            List<Object> row = new ArrayList<>(columnCount);
            for (int i = 1; i <= columnCount; i++) {
                row.add(normalize(rs.getObject(i)));
            }
            rows.add(row);
        }
        return new QueryResult(columns, rows, rows.size(), truncated, 0, sql);
    }

    private Object normalize(Object value) throws SQLException {
        if (value == null) {
            return null;
        }
        if (value instanceof Blob blob) {
            long length = blob.length();
            if (length > BLOB_INLINE_MAX_BYTES) {
                return "[BLOB " + length + " bytes]";
            }
            return new String(blob.getBytes(1, (int) length), StandardCharsets.UTF_8);
        }
        if (value instanceof Clob clob) {
            long length = clob.length();
            if (length > BLOB_INLINE_MAX_BYTES) {
                return "[CLOB " + length + " chars]";
            }
            return clob.getSubString(1, (int) length);
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime().toString();
        }
        if (value instanceof BigDecimal decimal) {
            return decimal.toPlainString();
        }
        if (value instanceof byte[] bytes) {
            return bytes.length > BLOB_INLINE_MAX_BYTES
                ? "[BINARY " + bytes.length + " bytes]"
                : java.util.Base64.getEncoder().encodeToString(bytes);
        }
        return value;
    }

    private HikariDataSource pool(DataSourceConfig ds) {
        return pools.computeIfAbsent(ds.getId(), ignored -> buildPool(ds));
    }

    private HikariDataSource buildPool(DataSourceConfig ds) {
        Map<String, Object> config = parseConfig(ds);
        DataSourceType type = dataSourceTypeDao.findByCode(ds.getTypeCode());
        if (!JdbcUrlBuilder.hasDirectUrl(config) && type == null) {
            throw new IllegalArgumentException("未知的数据源类型：" + ds.getTypeCode()
                + "，且未在连接配置中提供 jdbcUrl");
        }
        String jdbcUrl = JdbcUrlBuilder.build(type == null ? null : type.getUrlTemplate(), config);
        HikariConfig hikari = new HikariConfig();
        hikari.setPoolName("sbai-ds-" + ds.getId());
        hikari.setJdbcUrl(jdbcUrl);
        hikari.setUsername(JdbcUrlBuilder.username(config));
        hikari.setPassword(JdbcUrlBuilder.password(config));
        if (type != null && type.getDriverClass() != null && !type.getDriverClass().isBlank()) {
            hikari.setDriverClassName(type.getDriverClass());
        }
        hikari.setMaximumPoolSize(MAX_POOL_SIZE);
        hikari.setMinimumIdle(0);
        hikari.setConnectionTimeout(CONNECTION_TIMEOUT_MS);
        hikari.setValidationTimeout(VALIDATION_TIMEOUT_MS);
        hikari.setIdleTimeout(IDLE_TIMEOUT_MS);
        hikari.setMaxLifetime(MAX_LIFETIME_MS);
        hikari.setReadOnly(true);
        hikari.setAutoCommit(true);
        return new HikariDataSource(hikari);
    }

    private Map<String, Object> parseConfig(DataSourceConfig ds) {
        if (ds.getConnConfigJson() == null || ds.getConnConfigJson().isBlank()) {
            return Map.of();
        }
        try {
            // 用时解密：库里存的是 enc:v1: 密文（未配置加密密钥时为明文，原样解析）
            String json = ds.getConnConfigJson();
            if (credentialCipher != null) {
                json = credentialCipher.decryptConfigJson(json);
            }
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("连接配置不是合法 JSON：" + e.getOriginalMessage());
        }
    }

    private void validate(DataSourceConfig ds) {
        if (ds.getName() == null || ds.getName().isBlank()) {
            throw new IllegalArgumentException("数据源名称不能为空");
        }
        if (ds.getTypeCode() == null || ds.getTypeCode().isBlank()) {
            throw new IllegalArgumentException("数据源类型不能为空");
        }
        parseConfig(ds);
    }

    private DataSourceConfig require(Long id) {
        DataSourceConfig ds = dataSourceDao.findById(id);
        if (ds == null) {
            throw new IllegalArgumentException("数据源不存在：" + id);
        }
        return ds;
    }

    /** 保存前加密（cipher 未接线时透传，单元测试兼容） */
    private String encryptForStorage(String json) {
        return credentialCipher == null ? json : credentialCipher.encryptConfigJson(json);
    }

    /** 出参掩码：敏感字段替换为 ******，凭据永不回传前端 */
    private DataSourceConfig maskSecrets(DataSourceConfig ds) {
        if (ds != null && credentialCipher != null) {
            ds.setConnConfigJson(credentialCipher.maskConfigJson(ds.getConnConfigJson()));
        }
        return ds;
    }

    /** 响应副本：掩码作用于副本，避免变更 DAO 实体（该实体可能被调用方继续使用） */
    private DataSourceConfig maskedCopy(DataSourceConfig ds) {
        if (ds == null) {
            return null;
        }
        DataSourceConfig copy = new DataSourceConfig();
        copy.setId(ds.getId());
        copy.setName(ds.getName());
        copy.setTypeCode(ds.getTypeCode());
        copy.setConnConfigJson(ds.getConnConfigJson());
        copy.setDescription(ds.getDescription());
        copy.setHealthStatus(ds.getHealthStatus());
        copy.setLastHeartbeatAt(ds.getLastHeartbeatAt());
        copy.setCreatedBy(ds.getCreatedBy());
        copy.setCreatedAt(ds.getCreatedAt());
        copy.setUpdatedBy(ds.getUpdatedBy());
        copy.setUpdatedAt(ds.getUpdatedAt());
        copy.setDeleted(ds.getDeleted());
        return maskSecrets(copy);
    }

    /**
     * 编辑回传保真：前端把掩码 ****** 的敏感字段原样回传时，保留库里的原值（密文），
     * 避免把真实凭据覆盖为占位符。
     */
    private String preserveMaskedSecrets(String incomingJson, String storedJson) {
        if (incomingJson == null || incomingJson.isBlank() || storedJson == null || storedJson.isBlank()) {
            return incomingJson;
        }
        try {
            Map<String, Object> incoming = objectMapper.readValue(incomingJson, new TypeReference<Map<String, Object>>() {});
            Map<String, Object> stored = objectMapper.readValue(storedJson, new TypeReference<Map<String, Object>>() {});
            boolean changed = false;
            for (Map.Entry<String, Object> entry : incoming.entrySet()) {
                if (!(entry.getValue() instanceof String value)
                        || !CredentialCipher.SENSITIVE_KEYS.contains(entry.getKey())
                        || !CredentialCipher.isMasked(value)) {
                    continue;
                }
                Object storedValue = stored.get(entry.getKey());
                if (storedValue != null) {
                    entry.setValue(storedValue);
                    changed = true;
                }
            }
            return changed ? objectMapper.writeValueAsString(incoming) : incomingJson;
        } catch (Exception e) {
            // 非法 JSON 交给 validate 报错，这里不吞配置
            return incomingJson;
        }
    }

    private String rootMessage(Throwable e) {
        Throwable current = e;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return message == null || message.isBlank() ? current.getClass().getSimpleName() : message;
    }

    private int clamp(Integer value, int defaultValue, int min, int max) {
        int resolved = value == null ? defaultValue : value;
        return Math.min(Math.max(resolved, min), max);
    }
}
