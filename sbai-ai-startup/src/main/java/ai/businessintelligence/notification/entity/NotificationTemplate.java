package ai.businessintelligence.notification.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class NotificationTemplate {
    private Long id;
    private String code;
    private String name;
    private String channel;
    private String subjectTemplate;
    private String contentTemplate;
    private String paramsSchemaJson;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
