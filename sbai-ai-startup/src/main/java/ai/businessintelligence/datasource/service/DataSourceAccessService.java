package ai.businessintelligence.datasource.service;

import ai.businessintelligence.auth.dao.UserDao;
import ai.businessintelligence.auth.entity.User;
import ai.businessintelligence.datasource.dao.DataSourceAclDao;
import ai.businessintelligence.datasource.entity.DataSourceAcl;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 数据源级访问控制（对齐 Superset database-level access control）：
 * <ul>
 *   <li>管理员：全部数据源；</li>
 *   <li>创建者：自己创建的数据源；</li>
 *   <li><b>限制模式</b>：某数据源配置了 ACL 规则后，仅规则命中（role_code ∈ 用户角色 或 user_id 匹配）
 *       的用户可查询；未配置规则的数据源默认对所有登录用户开放（保证开箱可用，规则作为收紧手段）。</li>
 * </ul>
 * 拒绝统一抛 {@link SecurityException} → 403（GlobalExceptionHandler）。
 */
@Service
public class DataSourceAccessService {

    public static final String ADMIN_ROLE = "ROLE_ADMIN";

    @Autowired private ai.businessintelligence.datasource.dao.DataSourceAclDao aclDao;
    @Autowired private UserDao userDao;

    public void assertCanQuery(DataSourceConfig ds) {
        if (!canQuery(ds)) {
            throw new SecurityException("无权访问该数据源：" + (ds == null ? "" : ds.getName()));
        }
    }

    public boolean canQuery(DataSourceConfig ds) {
        if (ds == null) {
            return false;
        }
        if (isAdmin() || isCreator(ds)) {
            return true;
        }
        // 多租户隔离：跨租户数据源拒绝（tenantId NULL 视为默认租户 1）
        if (!canAccessTenant(ds.getTenantId())) {
            return false;
        }
        List<DataSourceAcl> rules = aclDao.findByDatasource(ds.getId());
        // 未配置规则的数据源默认开放（配置规则即收紧，见类注释）
        if (rules == null || rules.isEmpty()) {
            return true;
        }
        Long userId = currentUserId();
        Set<String> roleCodes = currentRoleCodes();
        for (DataSourceAcl rule : rules) {
            if (rule.getUserId() != null && rule.getUserId().equals(userId)) {
                return true;
            }
            if (StringUtils.hasText(rule.getRoleCode()) && roleCodes.contains(rule.getRoleCode())) {
                return true;
            }
        }
        return false;
    }

    /** 列表过滤：管理员/创建者/规则命中/未配置规则的数据源可见 */
    public List<DataSourceConfig> filterAccessible(List<DataSourceConfig> configs) {
        return configs.stream().filter(this::canQuery).collect(Collectors.toList());
    }

    private boolean isCreator(DataSourceConfig ds) {
        Long userId = currentUserId();
        if (userId == null) {
            return false;
        }
        User user = userDao.findById(userId);
        String username = user == null ? null : user.getUsername();
        return username != null && username.equals(ds.getCreatedBy());
    }

    /** 跨租户访问拒绝（管理员豁免；任一方 tenantId 为 NULL 视为默认租户 1） */
    private boolean canAccessTenant(Long dsTenantId) {
        Long userId = currentUserId();
        if (userId == null) {
            return false;
        }
        User user = userDao.findById(userId);
        Long myTenant = user == null ? null : user.getTenantId();
        if (myTenant == null) {
            return true; // 未挂租户的用户按默认租户访问默认租户资产（历史数据兼容）
        }
        long mine = myTenant;
        long target = dsTenantId == null ? 1L : dsTenantId;
        return mine == target;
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
