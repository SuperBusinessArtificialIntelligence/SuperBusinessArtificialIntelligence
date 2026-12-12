package ai.businessintelligence.report.service;

import ai.businessintelligence.common.SecurityUtils;
import ai.businessintelligence.notification.service.NotificationService;
import ai.businessintelligence.report.dao.ReportSubscriptionDao;
import ai.businessintelligence.report.entity.ReportSubscription;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class ReportSubscriptionService {

    @Autowired private ReportSubscriptionDao subscriptionDao;
    @Autowired private ReportService reportService;
    @Autowired private NotificationService notificationService;

    public List<ReportSubscription> listByReport(Long reportId) {
        return subscriptionDao.findByReportId(reportId);
    }

    public Map<String, Object> subscribe(Long reportId, String channel, Long userId) {
        reportService.get(reportId);
        Long uid = userId != null ? userId : currentUserId();
        String ch = normalizeChannel(channel);
        ReportSubscription existing = subscriptionDao.findByReportAndUser(reportId, uid);
        if (existing != null) {
            return Map.of("ok", true, "id", existing.getId(), "channel", existing.getChannel(), "message", "已订阅");
        }
        ReportSubscription sub = new ReportSubscription();
        sub.setReportId(reportId);
        sub.setUserId(uid);
        sub.setChannel(ch);
        sub.setEnabled(1);
        subscriptionDao.insert(sub);
        return Map.of("ok", true, "channel", ch, "userId", uid);
    }

    public Map<String, Object> unsubscribe(Long reportId, Long userId) {
        Long uid = userId != null ? userId : currentUserId();
        int n = subscriptionDao.disable(reportId, uid);
        return Map.of("ok", true, "removed", n);
    }

    /** 定时报表完成后向订阅者推送 */
    public int notifySubscribers(Long reportId, String title, String content) {
        return notifySubscribersWithAttachment(reportId, title, content, null, null);
    }

    /**
     * 带附件推送：EMAIL 渠道订阅者收到附件（PDF 截图或 xlsx 数据）；
     * IM/站内渠道无文件通道，附件信息由调用方并入正文文案。
     */
    public int notifySubscribersWithAttachment(Long reportId, String title, String content, String attachmentName, byte[] attachmentBytes) {
        List<ReportSubscription> subs = subscriptionDao.findByReportId(reportId);
        boolean hasAttachment = attachmentBytes != null && attachmentBytes.length > 0 && attachmentName != null;
        int count = 0;
        for (ReportSubscription sub : subs) {
            try {
                if (hasAttachment) {
                    notificationService.notifyUserWithAttachment(sub.getUserId(), "REPORT", title, content, sub.getChannel(), attachmentName, attachmentBytes);
                } else {
                    notificationService.notifyUser(sub.getUserId(), "REPORT", title, content, sub.getChannel());
                }
                count++;
            } catch (Exception ignored) {
                // 单个订阅失败不影响其他订阅者
            }
        }
        return count;
    }

    private Long currentUserId() {
        return SecurityUtils.isAuthenticated() ? SecurityUtils.getCurrentUserId() : 1L;
    }

    private String normalizeChannel(String channel) {
        if (!StringUtils.hasText(channel)) {
            return "IN_APP";
        }
        String ch = channel.trim().toUpperCase();
        return switch (ch) {
            case "EMAIL", "IM", "IN_APP" -> ch;
            default -> "IN_APP";
        };
    }
}
