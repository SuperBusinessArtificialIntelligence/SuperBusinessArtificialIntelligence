package ai.businessintelligence.auth.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class Role {
    private Long id;
    private String code;
    private String name;
    private String description;
    private Integer type;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
