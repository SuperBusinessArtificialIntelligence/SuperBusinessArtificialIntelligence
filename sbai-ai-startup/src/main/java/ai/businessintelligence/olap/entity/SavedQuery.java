package ai.businessintelligence.olap.entity;

import java.time.LocalDateTime;
import lombok.Data;

/** SQL Lab 保存查询（服务端、按用户隔离、同名覆盖） */
@Data
public class SavedQuery {
    private Long id;
    private Long userId;
    private String name;
    private Long datasourceId;
    private String sqlText;
    private LocalDateTime createdAt;
}
