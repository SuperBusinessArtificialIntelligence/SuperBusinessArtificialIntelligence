package ai.businessintelligence.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.notification.dao.NotificationDao;
import ai.businessintelligence.notification.entity.NotificationRecord;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private NotificationDao notificationDao;
    @InjectMocks private NotificationService notificationService;

    private void bind() {
        ReflectionTestUtils.setField(notificationService, "notificationDao", notificationDao);
    }

    @Test
    @DisplayName("发送通知落库")
    void sendPersists() {
        bind();
        NotificationRecord record = new NotificationRecord();
        record.setUserId(1L);
        record.setTitle("质量告警");
        record.setStatus(0);

        notificationService.sendNotification(record);

        verify(notificationDao).insert(record);
    }

    @Test
    @DisplayName("通知列表透传 DAO")
    void listDelegates() {
        bind();
        NotificationRecord record = new NotificationRecord();
        record.setId(1L);
        when(notificationDao.findAll()).thenReturn(List.of(record));

        assertThat(notificationService.list()).containsExactly(record);
    }

    @Test
    @DisplayName("按用户查询通知")
    void userNotificationsDelegate() {
        bind();
        NotificationRecord record = new NotificationRecord();
        when(notificationDao.findByUser(7L)).thenReturn(List.of(record));

        assertThat(notificationService.getUserNotifications(7L)).containsExactly(record);
    }

    @Test
    @DisplayName("未读数透传 DAO 计数")
    void unreadCountDelegates() {
        bind();
        when(notificationDao.countUnread(7L)).thenReturn(3);

        assertThat(notificationService.getUnreadCount(7L)).isEqualTo(3);
    }

    @Test
    @DisplayName("删除通知委托 DAO；已读标记为占位不抛异常")
    void deleteAndMarkRead() {
        bind();
        notificationService.delete(9L);
        verify(notificationDao).delete(9L);

        notificationService.markRead(9L);
        notificationService.markAllRead(7L);
    }
}
