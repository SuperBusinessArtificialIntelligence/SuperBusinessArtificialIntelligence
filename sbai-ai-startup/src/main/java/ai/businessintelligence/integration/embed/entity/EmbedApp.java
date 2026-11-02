package ai.businessintelligence.integration.embed.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class EmbedApp {
    private Long id;
    private String name;
    private String description;
    private Long dashboardId;
    private String appKey;
    private String appSecret;
    private String allowedDomains;
    private Integer enabled;
    private String createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
