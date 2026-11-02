package ai.businessintelligence.dataentry.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class DataEntryRecord {
    private Long id;
    private Long formId;
    private String dataJson;
    private Integer status;
    private String createdBy;
    private LocalDateTime createdAt;
}
