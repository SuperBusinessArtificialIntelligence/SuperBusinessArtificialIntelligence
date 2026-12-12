package ai.businessintelligence.visual.entity;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 看板注释层（对齐 Superset Annotations 的基础能力）：
 * 在图表 x 轴上标注事件/节点/发布窗口——单点（timeValue）或区间（timeValue ~ endValue）。
 * 作用域：chartId 为空 = 看板级注释（作用于看板内全部图表）；否则仅作用于该图表。
 */
@Data
public class Annotation {
    private Long id;
    private Long dashboardId;
    private Long chartId;
    /** x 轴匹配值（类目轴=类目字符串，时间轴=时间字符串） */
    private String timeValue;
    /** 区间注释右端点（可选） */
    private String endValue;
    private String label;
    private String color;
    private String createdBy;
    private Long tenantId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
