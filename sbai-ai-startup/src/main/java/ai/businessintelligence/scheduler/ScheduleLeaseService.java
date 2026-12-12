package ai.businessintelligence.scheduler;

import ai.businessintelligence.config.RedisService;
import java.net.InetAddress;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * 调度租约（多节点防重复执行）：{@link SchedulerTick} 每轮扫描前先抢租约，抢不到的节点跳过本轮。
 *
 * <ul>
 *   <li><b>redis</b>：{@code SETNX + TTL}（value=节点标识）；释放前用 Lua 校验持有者，
 *       防止误删其他节点的租约；</li>
 *   <li><b>db</b>：{@code t_schedule_lease} 行级租约，{@code expire_at} 过期即可抢占；
 *       释放把 expire_at 置空，下次走 UPDATE 路径；</li>
 *   <li><b>auto</b>（默认）：Redis 可用走 Redis；Redis 异常才降级 DB；
 *       Redis 明确返回"已被持有"时<b>不</b>降级 DB（否则租约形同虚设）；</li>
 *   <li><b>off</b>：单机部署显式关闭，等价于直接执行；</li>
 *   <li><b>fail-closed</b>：auto/db 模式下连 DB 都失败 → 本节点跳过本轮。宁可少跑一轮
 *       （下轮 cron 仍会判定到期），不可多节点重复执行/重复通知。</li>
 * </ul>
 */
@Service
public class ScheduleLeaseService {

    private static final Logger log = LoggerFactory.getLogger(ScheduleLeaseService.class);
    public static final String KEY_PREFIX = "sbai:sched:lease:";
    public static final String TICK_LEASE = "scheduler-tick";
    public static final String CACHE_WARM_LEASE = "cache-warm";

    @Autowired(required = false)
    private RedisService redisService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${sbai.schedule.lease.mode:auto}")
    private String mode = "auto";

    @Value("${sbai.schedule.lease.ttl-seconds:55}")
    private int ttlSeconds = 55;

    private final String holder = initHolder();

    private static String initHolder() {
        try {
            return InetAddress.getLocalHost().getHostName() + "-" + ProcessHandle.current().pid();
        } catch (Exception e) {
            return "node-" + UUID.randomUUID();
        }
    }

    public String getHolder() {
        return holder;
    }

    public boolean tryAcquire(String leaseName) {
        String normalized = normalizedMode();
        if ("off".equals(normalized)) {
            return true;
        }
        if ("db".equals(normalized)) {
            return tryDb(leaseName);
        }
        if ("redis".equals(normalized)) {
            return tryRedis(leaseName);
        }
        // auto：Redis 优先，Redis 异常才降级 DB；Redis 明确说"被持有"不降级
        if (redisService != null) {
            try {
                Boolean acquired = redisService.setIfAbsent(KEY_PREFIX + leaseName, holder, ttlSeconds, TimeUnit.SECONDS);
                if (Boolean.TRUE.equals(acquired)) {
                    return true;
                }
                log.debug("调度租约被其他节点持有 lease={} holder={}", leaseName, redisService.get(KEY_PREFIX + leaseName));
                return false;
            } catch (Exception e) {
                log.warn("Redis 调度租约不可用，降级 DB 租约 lease={} : {}", leaseName, e.getMessage());
            }
        }
        return tryDb(leaseName);
    }

    public void release(String leaseName) {
        String normalized = normalizedMode();
        if ("off".equals(normalized)) {
            return;
        }
        if (redisService != null) {
            try {
                redisService.deleteIfValue(KEY_PREFIX + leaseName, holder);
            } catch (Exception e) {
                log.debug("Redis 调度租约释放失败（TTL 兜底）lease={} : {}", leaseName, e.getMessage());
            }
        }
        if (!"redis".equals(normalized)) {
            try {
                jdbcTemplate.update(
                    "UPDATE t_schedule_lease SET holder=NULL, expire_at=NULL, updated_at=CURRENT_TIMESTAMP WHERE lease_name=? AND holder=?",
                    leaseName, holder);
            } catch (Exception e) {
                log.debug("DB 调度租约释放失败（expire_at TTL 兜底）lease={} : {}", leaseName, e.getMessage());
            }
        }
    }

    private boolean tryRedis(String leaseName) {
        try {
            if (redisService == null) {
                log.warn("redis 模式但 RedisService 不可用，跳过本轮 lease={}", leaseName);
                return false;
            }
            return Boolean.TRUE.equals(redisService.setIfAbsent(KEY_PREFIX + leaseName, holder, ttlSeconds, TimeUnit.SECONDS));
        } catch (Exception e) {
            log.warn("Redis 调度租约异常（redis 模式不降级，跳过本轮）lease={} : {}", leaseName, e.getMessage());
            return false;
        }
    }

    private boolean tryDb(String leaseName) {
        try {
            LocalDateTime expiry = LocalDateTime.now().plusSeconds(ttlSeconds);
            int updated = jdbcTemplate.update(
                "UPDATE t_schedule_lease SET holder=?, expire_at=?, updated_at=CURRENT_TIMESTAMP"
                    + " WHERE lease_name=? AND (expire_at IS NULL OR expire_at < ?)",
                holder, expiry, leaseName, expiry);
            if (updated > 0) {
                return true;
            }
            // 首次抢占：行不存在则插入（并发插入冲突即视为被其他节点抢占）
            try {
                jdbcTemplate.update(
                    "INSERT INTO t_schedule_lease(lease_name, holder, expire_at, updated_at) VALUES(?,?,?,CURRENT_TIMESTAMP)",
                    leaseName, holder, expiry);
                return true;
            } catch (DataAccessException race) {
                log.debug("调度租约插入冲突（被其他节点抢占）lease={}", leaseName);
                return false;
            }
        } catch (Exception e) {
            log.warn("DB 调度租约不可用（fail-closed，跳过本轮）lease={} : {}", leaseName, e.getMessage());
            return false;
        }
    }

    private String normalizedMode() {
        String m = mode == null ? "auto" : mode.trim().toLowerCase();
        return switch (m) {
            case "redis", "db", "off" -> m;
            default -> "auto";
        };
    }
}
