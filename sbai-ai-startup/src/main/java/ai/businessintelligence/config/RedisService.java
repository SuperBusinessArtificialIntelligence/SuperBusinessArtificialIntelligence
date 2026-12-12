package ai.businessintelligence.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
public class RedisService {
    @Autowired private StringRedisTemplate redisTemplate;
    public void set(String key, String value) { redisTemplate.opsForValue().set(key, value); }
    public void set(String key, String value, long timeout, TimeUnit unit) { redisTemplate.opsForValue().set(key, value, timeout, unit); }
    public String get(String key) { return redisTemplate.opsForValue().get(key); }
    public void delete(String key) { redisTemplate.delete(key); }
    public Boolean hasKey(String key) { return redisTemplate.hasKey(key); }
    public Set<String> keys(String pattern) { return redisTemplate.keys(pattern); }

    /**
     * SETNX + TTL（不存在才写入）——调度租约的抢占原语。
     * @return true=抢到；false=已被其他节点持有；Redis 异常向上抛出（调用方决定降级策略）
     */
    public Boolean setIfAbsent(String key, String value, long timeout, TimeUnit unit) {
        return redisTemplate.opsForValue().setIfAbsent(key, value, timeout, unit);
    }

    private static final RedisScript<Long> DELETE_IF_VALUE = new DefaultRedisScript<>(
        "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
        Long.class);

    /**
     * 仅当 value 与持有者一致时删除（Lua 保证 compare-and-del 原子性），
     * 防止误删其他节点的租约。
     */
    public boolean deleteIfValue(String key, String value) {
        Long result = redisTemplate.execute(DELETE_IF_VALUE, List.of(key), value);
        return result != null && result > 0;
    }
}
