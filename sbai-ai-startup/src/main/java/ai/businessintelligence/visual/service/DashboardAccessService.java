package ai.businessintelligence.visual.service;

import ai.businessintelligence.auth.dao.UserDao;
import ai.businessintelligence.auth.entity.User;
import ai.businessintelligence.governance.service.RowLevelSecurityService;
import ai.businessintelligence.visual.dao.DashboardAclDao;
import ai.businessintelligence.visual.dao.DashboardDao;
import ai.businessintelligence.visual.entity.Dashboard;
import ai.businessintelligence.visual.entity.DashboardAcl;
import java.util.HashSet;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 看板资源级访问控制（对齐 Superset dashboard RBAC）：
 * <ul>
 *   <li>查看：管理员 / 创建者 / share_status=1 公开 / ACL VIEW 或 EDIT；</li>
 *   <li>编辑（含更新、删除、发布、克隆、图表挂接）：管理员 / 创建者 / ACL EDIT。</li>
 * </ul>
 * 未认证（如匿名公开链接）仅在 share_status=1 时允许查看。
 */
@Service
public class DashboardAccessService {

    public static final String ADMIN_ROLE = "ROLE_ADMIN";

    @Autowired private DashboardDao dashboardDao;
    @Autowired private DashboardAclDao dashboardAclDao;
    @Autowired private UserDao userDao;

    public void assertCanView(Long dashboardId) {
        Dashboard dashboard = dashboardDao.findById(dashboardId);
        if (dashboard == null) {
            throw new IllegalArgumentException("仪表盘不存在：" + dashboardId);
        }
        if (!canView(dashboard)) {
            throw new SecurityException("无权访问该仪表盘：" + dashboardId);
        }
    }

    public void assertCanEdit(Long dashboardId) {
        Dashboard dashboard = dashboardDao.findById(dashboardId);
        if (dashboard == null) {
            throw new IllegalArgumentException("仪表盘不存在：" + dashboardId);
        }
        if (!canEdit(dashboard)) {
            throw new SecurityException("无权编辑该仪表盘：" + dashboardId);
        }
    }

    public boolean canView(Dashboard dashboard) {
        if (isAdmin() || isOwner(dashboard)) return true;
        if (dashboard.getShareStatus() != null && dashboard.getShareStatus() == 1) return true;
        return hasAcl(dashboard.getId(), DashboardAcl.EFFECT_VIEW) || hasAcl(dashboard.getId(), DashboardAcl.EFFECT_EDIT);
    }

    public boolean canEdit(Dashboard dashboard) {
        if (isAdmin() || isOwner(dashboard)) return true;
        return hasAcl(dashboard.getId(), DashboardAcl.EFFECT_EDIT);
    }

    private boolean isOwner(Dashboard dashboard) {
        Long userId = currentUserId();
        if (userId == null) return false;
        User user = userDao.findById(userId);
        String username = user == null ? null : user.getUsername();
        return username != null && username.equals(dashboard.getCreatedBy());
    }

    private boolean hasAcl(Long dashboardId, String effect) {
        Long userId = currentUserId();
        Set<String> roleCodes = currentRoleCodes();
        for (DashboardAcl acl : dashboardAclDao.findByDashboard(dashboardId)) {
            if (!StringUtils.hasText(acl.getEffect()) || !acl.getEffect().equalsIgnoreCase(effect)) {
                continue;
            }
            if (acl.getUserId() != null && acl.getUserId().equals(userId)) return true;
            if (StringUtils.hasText(acl.getRoleCode()) && roleCodes.contains(acl.getRoleCode())) return true;
        }
        return false;
    }

    private boolean isAdmin() {
        return currentRoleCodes().contains(ADMIN_ROLE);
    }

    private Set<String> currentRoleCodes() {
        Set<String> roles = new HashSet<>();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getAuthorities() != null) {
            authentication.getAuthorities().forEach(a -> {
                String code = a.getAuthority();
                if (code != null && code.startsWith("ROLE_")) {
                    roles.add(code);
                }
            });
        }
        return roles;
    }

    private Long currentUserId() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof Long userId) {
                return userId;
            }
        } catch (Exception ignored) {
            // 未认证场景按无用户处理
        }
        return null;
    }
}
