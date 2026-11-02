package ai.businessintelligence.realtime.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.realtime.dao.RealtimeDao;
import ai.businessintelligence.realtime.entity.RealtimeSubscription;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class RealtimeServiceTest {

    @Mock private RealtimeDao realtimeDao;
    @InjectMocks private RealtimeService realtimeService;

    private void bind() {
        ReflectionTestUtils.setField(realtimeService, "realtimeDao", realtimeDao);
    }

    @Test
    @DisplayName("订阅落库并回传实体")
    void subscribePersists() {
        bind();
        RealtimeSubscription sub = new RealtimeSubscription();
        sub.setUserId(1L);
        sub.setTopic("sales.realtime");
        sub.setStatus("active");

        assertThat(realtimeService.subscribe(sub)).isSameAs(sub);
        verify(realtimeDao).insert(sub);
    }

    @Test
    @DisplayName("退订委托 DAO 删除")
    void unsubscribeDelegates() {
        bind();
        realtimeService.unsubscribe(5L);
        verify(realtimeDao).delete(5L);
    }

    @Test
    @DisplayName("订阅列表：list 与 listAllSubscriptions 均透传")
    void listsDelegate() {
        bind();
        RealtimeSubscription sub = new RealtimeSubscription();
        sub.setId(1L);
        when(realtimeDao.findAll()).thenReturn(List.of(sub));

        assertThat(realtimeService.list()).containsExactly(sub);
        assertThat(realtimeService.listAllSubscriptions()).containsExactly(sub);
    }

    @Test
    @DisplayName("暂停/恢复/发布/广播为占位：不抛异常")
    void lifecycleNoOps() {
        bind();
        realtimeService.pause(1L);
        realtimeService.resume(1L);
        realtimeService.publish("sales.realtime", Map.of("value", 1));
        realtimeService.broadcast(Map.of("event", "tick"));
    }
}
