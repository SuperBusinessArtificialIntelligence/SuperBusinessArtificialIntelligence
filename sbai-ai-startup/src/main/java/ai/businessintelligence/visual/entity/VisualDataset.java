package ai.businessintelligence.visual.entity;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 虚拟数据集（对齐 Superset Virtual Dataset）：以 SQL 查询作为数据集来源，
 * 图表可基于虚拟数据集建图（ChartSqlBuilder 以子查询包装 FROM）。
 * columnsJson 结构：{"columns":[{"name","type"}],"computed":[{"name","expression"}]}
 */
@Data
public class VisualDataset {
    private Long id;
    private String name;
    private String description;
    /** 物理数据源 ID */
    private Long datasourceId;
    /** 数据集 SQL（只读 SELECT，保存与执行均过 SqlGuard） */
    private String sqlText;
    /** 列元数据与计算列（JSON） */
    private String columnsJson;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
    /** 所属租户（NULL 视为默认租户 1） */
    private Long tenantId;
}
