package ai.businessintelligence.monitor.entity;

import java.time.LocalDateTime;
import java.util.Map;
import lombok.Data;

@Data
public class SystemHealth {
    private String status;
    private LocalDateTime timestamp;
    private Map<String,Object> components;
}
