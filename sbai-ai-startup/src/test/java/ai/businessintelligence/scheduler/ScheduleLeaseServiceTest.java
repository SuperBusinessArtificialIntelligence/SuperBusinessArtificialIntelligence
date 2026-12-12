package ai.businessintelligence.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ai.businessintelligence.config.RedisService;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ScheduleLeaseServiceTest {

    @Mock
    private RedisService redisService;

    @Mock
    private JdbcTemplate jdbcTemplate;

    private ScheduleLeaseService service;

    @BeforeEach
    void setUp() {
        service = new ScheduleLeaseService();
        ReflectionTestUtils.setField(service, "redisService", redisService);
        ReflectionTestUtils.setField(service, "jdbcTemplate", jdbcTemplate);
        ReflectionTestUtils.setField(service, "ttlSeconds", 55);
    }

    @Test
    @DisplayName("off 模式：直接放行，不触碰 Redis 与 DB")
    void offModeAlwaysAcquires() {
        ReflectionTestUtils.setField(service, "mode", "off");

        assertThat(service.tryAcquire("scheduler-tick")).isTrue();
        verifyNoInteractions(redisService, jdbcTemplate);
    }

    @Test
    @DisplayName("redis 模式：SETNX 抢到/未抢到分别返回 true/false")
    void redisModeAcquire() {
        ReflectionTestUtils.setField(service, "mode", "redis");
        when(redisService.setIfAbsent(eq(ScheduleLeaseService.KEY_PREFIX + "scheduler-tick"), anyString(), eq(55L), eq(TimeUnit.SECONDS)))
            .thenReturn(true, false);

        assertThat(service.tryAcquire("scheduler-tick")).isTrue();
        assertThat(service.tryAcquire("scheduler-tick")).isFalse();
        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    @DisplayName("redis 模式：Redis 异常不降级 DB，fail-closed 跳过本轮")
    void redisModeFailsClosedOnRedisError() {
        ReflectionTestUtils.setField(service, "mode", "redis");
        when(redisService.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class)))
            .thenThrow(new IllegalStateException("redis down"));

        assertThat(service.tryAcquire("scheduler-tick")).isFalse();
        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    @DisplayName("auto 模式：Redis 可用且未被持有 → 跳过本轮，不降级 DB（否则锁失效）")
    void autoModeHeldByOtherDoesNotFallBackToDb() {
        when(redisService.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class))).thenReturn(false);

        assertThat(service.tryAcquire("scheduler-tick")).isFalse();
        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    @DisplayName("auto 模式：Redis 异常降级 DB，UPDATE 命中空闲/过期行即获得租约")
    void autoModeDegradesToDbOnRedisError() {
        when(redisService.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class)))
            .thenThrow(new IllegalStateException("redis down"));
        when(jdbcTemplate.update(anyString(), any(Object[].class))).thenReturn(1);

        assertThat(service.tryAcquire("scheduler-tick")).isTrue();
    }

    @Test
    @DisplayName("db 模式：无空闲行则 INSERT 首次抢占；插入冲突视为被其他节点抢占")
    void dbModeInsertOnFirstAcquire() {
        ReflectionTestUtils.setField(service, "mode", "db");
        when(jdbcTemplate.update(anyString(), any(Object[].class))).thenReturn(0);

        // 第一次：INSERT 成功
        assertThat(service.tryAcquire("scheduler-tick")).isTrue();
        // 第二次：UPDATE 0 行 + INSERT 唯一键冲突 → 失败
        when(jdbcTemplate.update(anyString(), any(Object[].class)))
            .thenReturn(0)
            .thenThrow(new DuplicateKeyException("uk_schedule_lease_name"));
        assertThat(service.tryAcquire("scheduler-tick")).isFalse();
    }

    @Test
    @DisplayName("db 模式：DB 不可用 fail-closed，跳过本轮（宁可少跑不重复执行）")
    void dbModeFailsClosedOnDbError() {
        ReflectionTestUtils.setField(service, "mode", "db");
        when(jdbcTemplate.update(anyString(), any(Object[].class))).thenThrow(new RuntimeException("db down"));

        assertThat(service.tryAcquire("scheduler-tick")).isFalse();
    }

    @Test
    @DisplayName("release：校验持有者删除 Redis 键 + 置空 DB 行（按模式）")
    void releaseClearsBothBackends() {
        ReflectionTestUtils.setField(service, "mode", "auto");
        lenient().when(redisService.deleteIfValue(anyString(), anyString())).thenReturn(true);
        when(jdbcTemplate.update(anyString(), any(Object[].class))).thenReturn(1);

        service.release("scheduler-tick");

        verify(redisService).deleteIfValue(eq(ScheduleLeaseService.KEY_PREFIX + "scheduler-tick"), eq(service.getHolder()));
        verify(jdbcTemplate).update(anyString(), any(Object[].class));
    }

    @Test
    @DisplayName("release：redis 专属模式不触碰 DB；异常静默（TTL 兜底）")
    void releaseRedisOnlyMode() {
        ReflectionTestUtils.setField(service, "mode", "redis");
        when(redisService.deleteIfValue(anyString(), anyString())).thenReturn(true);

        service.release("cache-warm");

        verify(redisService).deleteIfValue(eq(ScheduleLeaseService.KEY_PREFIX + "cache-warm"), anyString());
        verify(jdbcTemplate, never()).update(anyString(), any(Object[].class));
    }

    private static long anyLong() {
        return org.mockito.ArgumentMatchers.anyLong();
    }
}
