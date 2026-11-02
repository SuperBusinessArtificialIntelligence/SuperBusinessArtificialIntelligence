package ai.businessintelligence.dataentry.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ExcelImport {
    private Long id;
    private String fileName;
    private String originalFileName;
    private Integer rowCount;
    private String status;
    private String errorMessage;
    private String createdBy;
    private LocalDateTime createdAt;
}
