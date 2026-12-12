package ai.businessintelligence.olap.entity;

import java.time.LocalDateTime;
import lombok.Data;

/** SQL Lab 查询历史（服务端存储，可检索；按用户隔离，管理员可看全部） */
@Data
public class SqlHistory {
    private Long id;
    private Long userId;
    private String username;
    private Long datasourceId;
    private String sqlText;
    private String status;
    private Integer durationMs;
    private Integer rowCount;
    private LocalDateTime createdAt;
}
