package ai.businessintelligence.governance.entity;

import lombok.Data;

/** 行级安全规则：按 数据源+表+角色/用户 注入 WHERE 条件（对齐 Superset RLS）。 */
@Data
public class RowLevelRule {
    private Long id;
    private String name;
    private Long dataSourceId;
    private String tableName;
    /** 角色编码；为空表示不限角色（可与 userId 同时为空 = 基础过滤器，全员生效） */
    private String roleCode;
    /** 用户 ID；为空表示不限用户 */
    private Long userId;
    /** 过滤表达式，多个条件用 AND 连接；如 region = 'North' AND dept_id <= 3 */
    private String filterExpression;
    private Integer enabled;
    private String description;
    private String createdBy;
    private String createdAt;
    private String updatedAt;
    private Integer deleted;
}
