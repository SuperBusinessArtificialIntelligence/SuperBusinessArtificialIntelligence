package ai.businessintelligence.integration.im.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ImConfig {
    private Long id;
    private String platform;
    private String webhookUrl;
    private String secret;
    private Integer enabled;
    private String createdBy;
    private LocalDateTime createdAt;
}
