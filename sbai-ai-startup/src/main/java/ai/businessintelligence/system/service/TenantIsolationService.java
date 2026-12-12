package ai.businessintelligence.system.service;

import ai.businessintelligence.auth.dao.UserDao;
import ai.businessintelligence.auth.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * 多租户请求级隔离（关闭"租户只有台账、无请求级隔离"）：
 * <ul>
 *   <li>用户与核心资产（数据源/看板/图表/报表）挂载 tenant_id（migration_019，存量归默认租户 1）；</li>
 *   <li>资产创建时自动带上创建者所属租户；</li>
 *   <li>列表查询按当前用户租户过滤（管理员跨租户可见）；</li>
 *   <li>跨租户数据访问由 {@code DataSourceAccessService} 拒绝（fail-closed）。</li>
 * </ul>
 * tenant_id 为 NULL 的历史数据视为默认租户（兼容升级）。
 */
@Service
public class TenantIsolationService {

    public static final long DEFAULT_TENANT_ID = 1L;
    private static final Set<String> GLOBAL_ROLES = Set.of("ROLE_ADMIN");

    @Autowired private UserDao userDao;

    /** 当前用户所属租户（未认证/无记录回退默认租户；NULL 视为默认租户） */
    public long currentTenantId() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof Long userId) {
                User user = userDao.findById(userId);
                if (user != null && user.getTenantId() != null) {
                    return user.getTenantId();
                }
            }
        } catch (Exception ignored) {
            // 未认证场景按默认租户处理
        }
        return DEFAULT_TENANT_ID;
    }

    /** 管理员跨租户可见全部资产 */
    public boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getAuthorities() == null) {
            return false;
        }
        return authentication.getAuthorities().stream().anyMatch(a -> GLOBAL_ROLES.contains(a.getAuthority()));
    }

    /** 当前用户是否可查看该租户的资产（管理员跨租户；NULL 归默认租户） */
    public boolean canAccessTenant(Long tenantId) {
        if (isAdmin()) {
            return true;
        }
        long mine = currentTenantId();
        long target = tenantId == null ? DEFAULT_TENANT_ID : tenantId;
        return mine == target;
    }
}
