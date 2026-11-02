package ai.businessintelligence.realtime.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class RealtimeSubscription {
    private Long id;
    private Long userId;
    private Long datasourceId;
    private String topic;
    private String status;
    private LocalDateTime createdAt;
}
