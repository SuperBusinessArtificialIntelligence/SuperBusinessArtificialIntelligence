package ai.businessintelligence.datasource.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.config.RedisService;
import ai.businessintelligence.datasource.entity.QueryColumn;
import ai.businessintelligence.datasource.entity.QueryResult;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

class QueryResultCacheTest {

    private QueryResultCache cache;
    private RedisService redisService;
    private java.util.Map<String, String> store;

    @BeforeEach
    void setUp() {
        cache = new QueryResultCache();
        redisService = mock(RedisService.class);
        store = new java.util.HashMap<>();
        // 用内存 Map 模拟 Redis 行为
        when(redisService.get(anyString())).thenAnswer(inv -> store.get(inv.getArgument(0, String.class)));
        when(redisService.keys(anyString())).thenAnswer(inv -> store.keySet().stream()
            .filter(k -> k.startsWith(QueryResultCache.PREFIX)).collect(java.util.stream.Collectors.toSet()));
        org.mockito.Mockito.doAnswer(inv -> store.remove(inv.getArgument(0, String.class)))
            .when(redisService).delete(anyString());
        org.mockito.Mockito.doAnswer(inv -> {
            store.put(inv.getArgument(0, String.class), inv.getArgument(1, String.class));
            return null;
        }).when(redisService).set(anyString(), anyString(), anyLong(), org.mockito.ArgumentMatchers.any());

        ReflectionTestUtils.setField(cache, "redisService", redisService);
        ReflectionTestUtils.setField(cache, "enabled", true);
        ReflectionTestUtils.setField(cache, "ttlSeconds", 300L);

        // 以用户 7（ROLE_ANALYST）身份生成/校验缓存键
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
            7L, "n/a", List.of(new SimpleGrantedAuthority("ROLE_ANALYST"))));
    }

    @AfterEach
    void clearAuth() {
        SecurityContextHolder.clearContext();
    }

    private QueryResult sampleResult() {
        QueryResult result = new QueryResult();
        result.setColumns(List.of(new QueryColumn("Region", "Region", "VARCHAR")));
        result.setRows(List.<List<Object>>of(List.of("North"), List.of("South")));
        result.setRowCount(2);
        result.setSql("SELECT Region FROM sales");
        return result;
    }

    @Test
    @DisplayName("put→get 往返：JSON 序列化还原结果，并带 TTL 写入")
    void roundTrip() {
        cache.put(1L, "SELECT Region FROM sales", 100, sampleResult());
        assertThat(store).hasSize(1);

        QueryResult hit = cache.get(1L, "SELECT Region FROM sales", 100);
        assertThat(hit).isNotNull();
        assertThat(hit.getRowCount()).isEqualTo(2);
        assertThat(hit.getRows().get(0)).containsExactly("North");

        String key = store.keySet().iterator().next();
        verify(redisService).set(eq(key), anyString(), eq(300L), eq(TimeUnit.SECONDS));
    }

    @Test
    @DisplayName("缓存键包含用户身份与角色：不同用户/角色互不命中")
    void keysAreUserScoped() {
        cache.put(1L, "SELECT Region FROM sales", 100, sampleResult());

        // 换用户 → 未命中
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
            8L, "n/a", List.of(new SimpleGrantedAuthority("ROLE_ANALYST"))));
        assertThat(cache.get(1L, "SELECT Region FROM sales", 100)).isNull();

        // 换角色 → 未命中
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
            7L, "n/a", List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        assertThat(cache.get(1L, "SELECT Region FROM sales", 100)).isNull();
    }

    @Test
    @DisplayName("SQL/maxRows 不同则分键")
    void keysDifferBySqlAndLimit() {
        cache.put(1L, "SELECT Region FROM sales", 100, sampleResult());
        assertThat(cache.get(1L, "SELECT Region FROM sales", 100)).isNotNull();
        assertThat(cache.get(1L, "SELECT Region FROM sales", 50)).isNull();
        assertThat(cache.get(1L, "SELECT Region, Amount FROM sales", 100)).isNull();
    }

    @Test
    @DisplayName("禁用缓存时不读写")
    void disabledSkips() {
        ReflectionTestUtils.setField(cache, "enabled", false);
        cache.put(1L, "SELECT 1", 100, sampleResult());
        assertThat(store).isEmpty();
        assertThat(cache.get(1L, "SELECT 1", 100)).isNull();
        verify(redisService, never()).set(anyString(), anyString(), anyLong(), any());
    }

    @Test
    @DisplayName("Redis 异常时降级：视为未命中且不影响调用方")
    void redisFailureDegrades() {
        when(redisService.get(anyString())).thenThrow(new RuntimeException("redis down"));
        assertThat(cache.get(1L, "SELECT 1", 100)).isNull();

        org.mockito.Mockito.doThrow(new RuntimeException("redis down"))
            .when(redisService).set(anyString(), anyString(), anyLong(), any());
        org.assertj.core.api.Assertions.assertThatCode(
                () -> cache.put(1L, "SELECT 1", 100, sampleResult())).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("flush 清空前缀内全部键")
    void flushRemovesOnlyPrefixKeys() {
        cache.put(1L, "SELECT 1", 100, sampleResult());
        store.put("sbai:other:key", "keep");

        int removed = cache.flush();

        assertThat(removed).isEqualTo(1);
        assertThat(store).containsKey("sbai:other:key");
        assertThat(store.keySet()).noneMatch(k -> k.startsWith(QueryResultCache.PREFIX));
    }
}
