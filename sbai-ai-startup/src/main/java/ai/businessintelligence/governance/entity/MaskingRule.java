package ai.businessintelligence.governance.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class MaskingRule {
    private Long id;
    private String name;
    private String dataType;
    private String replacement;
    private String targetFields;
    private Integer enabled;
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
