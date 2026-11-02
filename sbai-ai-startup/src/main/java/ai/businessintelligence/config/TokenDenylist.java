package ai.businessintelligence.config;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * JWT 登出吊销名单。
 *
 * <p>内存实现（零外部依赖）：以 token 本身为键、以签发时的过期时间为值，过期条目自动清理，
 * 因此占用上限 ≈ 有效期内的登出次数。
 *
 * <p>单实例有效；多节点部署时各节点内存独立，登出只在本节点生效，
 * 届时应替换为 Redis 等共享存储（项目已引入 spring-data-redis，可平滑切换）。
 */
@Component
public class TokenDenylist {

    private final Map<String, Long> revokedAt = new ConcurrentHashMap<>();
    private volatile long lastSweepMillis = 0L;

    /** 吊销一个 token，expireAtMillis 为该 token 自身的过期时间（到期自动失效，无需删除） */
    public void revoke(String token, long expireAtMillis) {
        if (token == null || token.isEmpty()) {
            return;
        }
        revokedAt.put(token, Math.max(expireAtMillis, System.currentTimeMillis()));
        sweep(false);
    }

    /** 该 token 是否已被登出吊销（过期条目按未吊销处理，反正解析阶段就会失败） */
    public boolean isRevoked(String token) {
        if (token == null || token.isEmpty()) {
            return false;
        }
        Long exp = revokedAt.get(token);
        if (exp == null) {
            return false;
        }
        if (exp < System.currentTimeMillis()) {
            revokedAt.remove(token);
            return false;
        }
        sweep(false);
        return true;
    }

    public int size() {
        return revokedAt.size();
    }

    /** 至多每分钟全量清理一次，避免高频请求下的重复扫描 */
    private void sweep(boolean force) {
        long now = System.currentTimeMillis();
        if (!force && now - lastSweepMillis < 60_000L) {
            return;
        }
        synchronized (this) {
            if (!force && now - lastSweepMillis < 60_000L) {
                return;
            }
            lastSweepMillis = now;
            Iterator<Map.Entry<String, Long>> it = revokedAt.entrySet().iterator();
            while (it.hasNext()) {
                if (it.next().getValue() < now) {
                    it.remove();
                }
            }
        }
    }
}
