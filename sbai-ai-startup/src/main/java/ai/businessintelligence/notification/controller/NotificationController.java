package ai.businessintelligence.notification.controller;

import ai.businessintelligence.notification.entity.NotificationRecord;
import ai.businessintelligence.notification.service.NotificationService;
import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    @Autowired private NotificationService notificationService;

    @GetMapping
    public ApiResponse<?> list(@RequestParam(required = false) Long userId) {
        return ApiResponse.ok(userId == null ? notificationService.list()
            : notificationService.getUserNotifications(userId));
    }

    @PostMapping
    public ApiResponse<?> create(@RequestBody NotificationRecord record) {
        notificationService.sendNotification(record);
        return ApiResponse.ok(record);
    }

    @GetMapping("/unread/count")
    public ApiResponse<?> unreadCount(@RequestParam(required = false, defaultValue = "1") Long userId) {
        return ApiResponse.ok(notificationService.getUnreadCount(userId));
    }

    @PutMapping("/read-all")
    public ApiResponse<?> markAllRead(@RequestParam(required = false, defaultValue = "1") Long userId) {
        notificationService.markAllRead(userId);
        return ApiResponse.ok();
    }

    @PutMapping("/{id}/read")
    public ApiResponse<?> markRead(@PathVariable Long id) { notificationService.markRead(id); return ApiResponse.ok(); }

    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) { notificationService.delete(id); return ApiResponse.ok(); }
}
