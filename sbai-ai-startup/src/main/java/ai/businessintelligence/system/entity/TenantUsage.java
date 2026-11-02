package ai.businessintelligence.system.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class TenantUsage {
    private Long id;
    private String resourceType;
    private Long used;
    private LocalDateTime updatedAt;
}
