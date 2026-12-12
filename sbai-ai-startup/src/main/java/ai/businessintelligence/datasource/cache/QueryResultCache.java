package ai.businessintelligence.datasource.cache;

import ai.businessintelligence.config.RedisService;
import ai.businessintelligence.common.SecurityUtils;
import ai.businessintelligence.datasource.entity.QueryResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 查询结果缓存（Redis，对齐 Superset result cache）：
 *
 * <ul>
 *   <li><b>按用户身份隔离</b>：缓存键包含 userId + 角色集合。结果在列级权限
 *       （DENY/MASK）应用之后写入，绝不允许 A 用户命中 B 用户的缓存数据；</li>
 *   <li><b>行级安全随 SQL 生效</b>：RLS 条件在 ChartService/CubeSqlBuilder 拼 SQL 时已注入，
 *       不同用户生成不同 SQL → 自然分键；</li>
 *   <li><b>容错降级</b>：Redis 不可用/序列化失败一律视为未命中，绝不影响查询主链路；</li>
 *   <li><b>默认关闭</b>：{@code query.cache.enabled=false}，由配置显式开启，TTL 默认 300s。</li>
 * </ul>
 */
@Service
public class QueryResultCache {

    private static final Logger log = LoggerFactory.getLogger(QueryResultCache.class);
    public static final String PREFIX = "sbai:qcache:v1:";

    @Autowired(required = false)
    private RedisService redisService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${query.cache.enabled:false}")
    private boolean enabled;

    @Value("${query.cache.ttl-seconds:300}")
    private long ttlSeconds;

    public boolean isEnabled() {
        return enabled && redisService != null;
    }

    /** 未命中/禁用/任何异常均返回 null（调用方直接回源查询）。 */
    public QueryResult get(Long dataSourceId, String sql, int maxRows) {
        if (!isEnabled()) {
            return null;
        }
        try {
            String json = redisService.get(key(dataSourceId, sql, maxRows));
            if (json == null) {
                return null;
            }
            QueryResult result = objectMapper.readValue(json, QueryResult.class);
            log.debug("查询缓存命中 ds={} rows={}", dataSourceId, result.getRowCount());
            return result;
        } catch (Exception e) {
            log.debug("查询缓存读取失败（视为未命中）：{}", e.getMessage());
            return null;
        }
    }

    /** 写入失败仅记日志（缓存是锦上添花，不是关键路径）。 */
    public void put(Long dataSourceId, String sql, int maxRows, QueryResult result) {
        if (!isEnabled() || result == null || result.getRows() == null) {
            return;
        }
        try {
            String json = objectMapper.writeValueAsString(result);
            redisService.set(key(dataSourceId, sql, maxRows), json, ttlSeconds, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.debug("查询缓存写入失败：{}", e.getMessage());
        }
    }

    /** 缓存键：sha256(数据源|行数|SQL|用户ID|角色集合)。 */
    public String key(Long dataSourceId, String sql, int maxRows) {
        String identity = currentUserId() + ":" + String.join(",", new TreeSet<>(currentRoleCodes()));
        String canonical = dataSourceId + "|" + maxRows + "|" + sql + "|" + identity;
        return PREFIX + sha256Hex(canonical);
    }

    /** 清空本服务全部查询缓存，返回删除的键数量；Redis 不可用时返回 0。 */
    public int flush() {
        if (redisService == null) {
            return 0;
        }
        try {
            Set<String> keys = redisService.keys(PREFIX + "*");
            if (keys == null || keys.isEmpty()) {
                return 0;
            }
            for (String key : keys) {
                redisService.delete(key);
            }
            return keys.size();
        } catch (Exception e) {
            log.debug("查询缓存清空失败：{}", e.getMessage());
            return 0;
        }
    }

    public String sha256Hex(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder out = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                out.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
            }
            return out.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 计算失败", e);
        }
    }

    private Long currentUserId() {
        try {
            return SecurityUtils.getCurrentUserId();
        } catch (Exception e) {
            return null;
        }
    }

    private List<String> currentRoleCodes() {
        List<String> roles = new ArrayList<>();
        try {
            var authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getAuthorities() != null) {
                authentication.getAuthorities().forEach(a -> roles.add(a.getAuthority()));
            }
        } catch (Exception ignored) {
            // 未认证按空角色集合处理
        }
        return roles;
    }
}
