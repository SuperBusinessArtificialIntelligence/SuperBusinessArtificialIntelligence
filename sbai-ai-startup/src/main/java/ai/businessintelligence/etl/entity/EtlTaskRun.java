package ai.businessintelligence.etl.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class EtlTaskRun {
    private Long id;
    private Long pipelineId;
    private Integer status;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private String log;
    private String errorMessage;
}
