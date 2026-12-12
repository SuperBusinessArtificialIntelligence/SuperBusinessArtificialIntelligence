package ai.businessintelligence.governance.service;

import ai.businessintelligence.governance.dao.RowLevelRuleDao;
import ai.businessintelligence.governance.entity.RowLevelRule;
import ai.businessintelligence.common.sql.SqlTokens;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 行级安全（RLS，对齐 Superset row_level_security_filters）：
 * 规则 = 数据源 + 表 + 角色/用户 + 过滤表达式。
 *
 * <p>查询链路（图表 {@code ChartService}、OLAP Cube）在拼 SQL 前调用
 * {@link #conditionsFor(Long, String)} 获取当前用户可见的行级条件，
 * 由调用方以 {@code AND (条件)} 方式并入 WHERE。
 * 表达式在保存时即通过 {@link SqlTokens#filter(String)} 逐条件白名单校验，杜绝注入。
 */
@Service
public class RowLevelSecurityService {

    public static final String ADMIN_ROLE = "ROLE_ADMIN";

    @Autowired private RowLevelRuleDao rowLevelRuleDao;

    public List<RowLevelRule> list() {
        return rowLevelRuleDao.findAll();
    }

    public RowLevelRule get(Long id) {
        RowLevelRule rule = rowLevelRuleDao.findById(id);
        if (rule == null) {
            throw new IllegalArgumentException("行级安全规则不存在：" + id);
        }
        return rule;
    }

    public RowLevelRule create(RowLevelRule rule) {
        validate(rule);
        Long id = rowLevelRuleDao.insert(rule);
        rule.setId(id);
        return rule;
    }

    public RowLevelRule update(Long id, RowLevelRule rule) {
        RowLevelRule existing = get(id);
        if (rule.getName() != null) existing.setName(rule.getName());
        if (rule.getDataSourceId() != null) existing.setDataSourceId(rule.getDataSourceId());
        if (rule.getTableName() != null) existing.setTableName(rule.getTableName());
        if (rule.getRoleCode() != null) existing.setRoleCode(rule.getRoleCode());
        if (rule.getUserId() != null) existing.setUserId(rule.getUserId());
        if (rule.getFilterExpression() != null) existing.setFilterExpression(rule.getFilterExpression());
        if (rule.getEnabled() != null) existing.setEnabled(rule.getEnabled());
        if (rule.getDescription() != null) existing.setDescription(rule.getDescription());
        validate(existing);
        rowLevelRuleDao.update(existing);
        return get(id);
    }

    public void delete(Long id) {
        get(id);
        rowLevelRuleDao.softDelete(id);
    }

    /**
     * 当前用户在指定数据源/表上应注入的行级条件（已白名单校验、AND 连接）。
     * ROLE_ADMIN 豁免；未认证用户仅命中"不限角色且不限用户"的基础过滤器。
     */
    public List<String> conditionsFor(Long dataSourceId, String tableName) {
        if (isAdmin()) {
            return List.of();
        }
        List<RowLevelRule> rules = rowLevelRuleDao.findEnabledByDataSource(dataSourceId);
        Set<String> roleCodes = currentRoleCodes();
        Long userId = currentUserId();
        List<String> conditions = new ArrayList<>();
        for (RowLevelRule rule : rules) {
            if (!matches(rule, tableName, roleCodes, userId)) {
                continue;
            }
            conditions.add(rule.getFilterExpression());
        }
        return conditions;
    }

    private boolean matches(RowLevelRule rule, String tableName, Set<String> roleCodes, Long userId) {
        if (rule.getRoleCode() == null && rule.getUserId() == null) {
            return matchesTable(rule, tableName); // 基础过滤器：全员生效
        }
        boolean roleMatch = rule.getRoleCode() != null && roleCodes.contains(rule.getRoleCode());
        boolean userMatch = rule.getUserId() != null && rule.getUserId().equals(userId);
        if (!roleMatch && !userMatch) {
            return false;
        }
        return matchesTable(rule, tableName);
    }

    private boolean matchesTable(RowLevelRule rule, String tableName) {
        return rule.getTableName() == null
            || tableName == null
            || rule.getTableName().equalsIgnoreCase(tableName);
    }

    /** 保存校验：表名必填；表达式按 AND 拆分后逐条件走 SqlTokens 白名单并归一化。 */
    private void validate(RowLevelRule rule) {
        if (rule == null) {
            throw new IllegalArgumentException("行级安全规则不能为空");
        }
        if (!StringUtils.hasText(rule.getTableName())) {
            throw new IllegalArgumentException("行级安全规则必须指定表名");
        }
        if (!StringUtils.hasText(rule.getFilterExpression())) {
            throw new IllegalArgumentException("行级安全规则必须指定过滤表达式");
        }
        rule.setTableName(rule.getTableName().trim());
        rule.setFilterExpression(normalizeExpression(rule.getFilterExpression()));
    }

    private String normalizeExpression(String raw) {
        String[] atoms = raw.split("(?i)\\s+AND\\s+");
        List<String> normalized = new ArrayList<>();
        for (String atom : atoms) {
            if (atom.isBlank()) {
                throw new IllegalArgumentException("非法行级条件：" + raw);
            }
            normalized.add(SqlTokens.filter(atom.trim()));
        }
        return String.join(" AND ", normalized);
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
