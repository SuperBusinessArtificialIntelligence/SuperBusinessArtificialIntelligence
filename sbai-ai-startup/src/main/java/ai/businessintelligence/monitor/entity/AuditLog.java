package ai.businessintelligence.monitor.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AuditLog {
    private Long id;
    private Long userId;
    private String username;
    private String action;
    private String resourceType;
    private String resourceId;
    private String detailJson;
    private String clientIp;
    private String userAgent;
    private Integer duration;
    private Integer status;
    private LocalDateTime createdAt;
}
