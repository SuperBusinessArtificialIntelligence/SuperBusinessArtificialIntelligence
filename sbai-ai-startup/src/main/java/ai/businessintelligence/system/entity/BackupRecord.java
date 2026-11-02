package ai.businessintelligence.system.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class BackupRecord {
    private Long id;
    private String type;
    private Integer status;
    private String filePath;
    private Long fileSize;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private String createdBy;
    private LocalDateTime createdAt;
}
