package ai.businessintelligence.notification.service;

import ai.businessintelligence.common.SecurityUtils;
import ai.businessintelligence.auth.dao.UserDao;
import ai.businessintelligence.integration.im.ImWebhookService;
import ai.businessintelligence.notification.dao.NotificationDao;
import ai.businessintelligence.notification.entity.NotificationRecord;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 通知发送：站内信必达；EMAIL/IM 按配置尽力而为。
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    @Autowired private NotificationDao notificationDao;
    @Autowired private MailService mailService;
    @Autowired private ImWebhookService imWebhookService;
    @Autowired private UserDao userDao;

    public List<NotificationRecord> list() { return notificationDao.findAll(); }

    public void sendNotification(NotificationRecord n) {
        String channel = n.getChannel() == null ? "IN_APP" : n.getChannel().toUpperCase();
        n.setChannel(channel);
        n.setStatus(n.getStatus() == null ? 1 : n.getStatus());
        notificationDao.insert(n);
        if ("EMAIL".equals(channel) || "ALL".equals(channel)) {
            dispatchEmail(n);
        }
        if ("IM".equals(channel) || "ALL".equals(channel) || "DINGTALK".equals(channel)
            || "WECOM".equals(channel) || "FEISHU".equals(channel)) {
            dispatchIm(n, channel);
        }
    }

    public Map<String, Object> notifyUser(Long userId, String type, String title, String content, String channel) {
        NotificationRecord record = new NotificationRecord();
        record.setUserId(userId);
        record.setType(type);
        record.setTitle(title);
        record.setContent(content);
        record.setChannel(channel == null ? "IN_APP" : channel);
        sendNotification(record);
        Map<String, Object> out = new HashMap<>();
        out.put("userId", userId);
        out.put("channel", record.getChannel());
        out.put("title", title);
        return out;
    }

    public List<NotificationRecord> getUserNotifications(Long userId) { return notificationDao.findByUser(userId); }
    public int getUnreadCount(Long userId) { return notificationDao.countUnread(userId); }
    public void markRead(Long id) { notificationDao.markRead(id, LocalDateTime.now()); }
    public void markAllRead(Long userId) { notificationDao.markAllRead(userId, LocalDateTime.now()); }
    public void delete(Long id) { notificationDao.delete(id); }

    private void dispatchEmail(NotificationRecord n) {
        try {
            String email = resolveEmail(n.getUserId());
            if (email == null) {
                log.info("邮件跳过：userId={} 无邮箱", n.getUserId());
                return;
            }
            Map<String, Object> result = mailService.send(email, n.getTitle(), n.getContent());
            log.info("邮件派发结果 userId={} ok={}", n.getUserId(), result.get("ok"));
        } catch (Exception e) {
            log.warn("邮件派发异常 userId={} : {}", n.getUserId(), e.getMessage());
        }
    }

    private void dispatchIm(NotificationRecord n, String channel) {
        try {
            String platform = switch (channel) {
                case "DINGTALK" -> "dingtalk";
                case "WECOM" -> "wecom";
                case "FEISHU" -> "feishu";
                default -> "dingtalk";
            };
            imWebhookService.send(platform, n.getTitle() + "\n" + n.getContent());
        } catch (Exception e) {
            log.warn("IM 派发异常: {}", e.getMessage());
        }
    }

    private String resolveEmail(Long userId) {
        if (userId == null) {
            return null;
        }
        try {
            var user = userDao.findById(userId);
            return user == null ? null : user.getEmail();
        } catch (Exception e) {
            return null;
        }
    }

    /** 当前认证用户（供订阅 API） */
    public Long currentUserIdOrOne() {
        return SecurityUtils.isAuthenticated() ? SecurityUtils.getCurrentUserId() : 1L;
    }
}
