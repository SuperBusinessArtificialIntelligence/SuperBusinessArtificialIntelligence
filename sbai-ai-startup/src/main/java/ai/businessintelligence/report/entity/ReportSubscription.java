package ai.businessintelligence.report.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ReportSubscription {
    private Long id;
    private Long reportId;
    private Long userId;
    /** IN_APP / EMAIL / IM */
    private String channel;
    private Integer enabled;
    private String createdAt;
    private LocalDateTime updatedAt;
}
