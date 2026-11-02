package ai.businessintelligence.notification.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class NotificationRecord {
    private Long id;
    private Long userId;
    private String type;
    private String title;
    private String content;
    private String channel;
    private Integer status;
    private Integer readFlag;
    private LocalDateTime sentAt;
    private LocalDateTime readAt;
    private LocalDateTime createdAt;
}
