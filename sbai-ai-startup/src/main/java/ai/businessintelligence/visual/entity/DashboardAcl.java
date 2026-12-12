package ai.businessintelligence.visual.entity;

import lombok.Data;

/** 看板访问控制（ACL）：角色/用户 × VIEW/EDIT，对齐 Superset dashboard RBAC。 */
@Data
public class DashboardAcl {
    public static final String EFFECT_VIEW = "VIEW";
    public static final String EFFECT_EDIT = "EDIT";

    private Long id;
    private Long dashboardId;
    private String roleCode;
    private Long userId;
    private String effect;
    private String createdBy;
    private String createdAt;
}
