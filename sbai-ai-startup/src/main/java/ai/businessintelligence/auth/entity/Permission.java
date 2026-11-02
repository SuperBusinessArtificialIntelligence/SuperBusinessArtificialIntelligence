package ai.businessintelligence.auth.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class Permission {
    private Long id;
    private String code;
    private String name;
    private String resourceType;
    private String resourceAction;
    private String description;
    private String createdBy;
    private LocalDateTime createdAt;
    private Integer deleted;
}
