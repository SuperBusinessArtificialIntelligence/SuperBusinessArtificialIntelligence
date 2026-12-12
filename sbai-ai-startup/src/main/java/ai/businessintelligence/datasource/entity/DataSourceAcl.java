package ai.businessintelligence.datasource.entity;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 数据源访问控制规则（对齐 Superset database-level access）：
 * 数据源 × (role_code 或 user_id)。某数据源存在规则时，仅规则命中的用户/角色
 * （及管理员、创建者）可查询访问；无规则的数据源默认对所有登录用户开放。
 */
@Data
public class DataSourceAcl {
    private Long id;
    private Long datasourceId;
    /** 角色编码；与 userId 至少一项 */
    private String roleCode;
    private Long userId;
    private String createdBy;
    private LocalDateTime createdAt;
}
