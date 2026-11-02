package ai.businessintelligence.governance.service;

import ai.businessintelligence.common.SecurityUtils;
import ai.businessintelligence.datasource.entity.QueryColumn;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.governance.dao.ColumnPermissionDao;
import ai.businessintelligence.governance.entity.ColumnPermission;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * 列级权限：在 SQL 结果集返回前，按当前用户角色对列做 DENY（剔除）或 MASK（掩码）。
 * ROLE_ADMIN 默认豁免；规则粒度 = 数据源 + 表 + 列 + 角色。
 */
@Service
public class ColumnPermissionService {

    @Autowired private ColumnPermissionDao columnPermissionDao;

    public List<ColumnPermission> list() {
        return columnPermissionDao.findAll();
    }

    public ColumnPermission get(Long id) {
        ColumnPermission rule = columnPermissionDao.findById(id);
        if (rule == null) {
            throw new IllegalArgumentException("列权限规则不存在：" + id);
        }
        return rule;
    }

    public ColumnPermission create(ColumnPermission rule) {
        validate(rule);
        Long id = columnPermissionDao.insert(rule);
        rule.setId(id);
        return rule;
    }

    public ColumnPermission update(ColumnPermission rule) {
        if (rule.getId() == null) {
            throw new IllegalArgumentException("缺少列权限规则 ID");
        }
        ColumnPermission existing = get(rule.getId());
        if (rule.getRoleCode() != null) existing.setRoleCode(rule.getRoleCode());
        if (rule.getUserId() != null) existing.setUserId(rule.getUserId());
        if (rule.getDataSourceId() != null) existing.setDataSourceId(rule.getDataSourceId());
        if (rule.getTableName() != null) existing.setTableName(rule.getTableName());
        if (rule.getColumnName() != null) existing.setColumnName(rule.getColumnName());
        if (rule.getEffect() != null) existing.setEffect(rule.getEffect());
        if (rule.getMaskType() != null) existing.setMaskType(rule.getMaskType());
        if (rule.getEnabled() != null) existing.setEnabled(rule.getEnabled());
        if (rule.getDescription() != null) existing.setDescription(rule.getDescription());
        validate(existing);
        columnPermissionDao.update(existing);
        return get(rule.getId());
    }

    public void delete(Long id) {
        get(id);
        columnPermissionDao.softDelete(id);
    }

    /** 对查询结果应用列级策略（查询路径调用） */
    public QueryResult applyToResult(QueryResult result, Long dataSourceId) {
        if (result == null || result.getColumns() == null || result.getColumns().isEmpty()) {
            return result;
        }
        if (isAdmin()) {
            return result;
        }
        List<ColumnPermission> rules = columnPermissionDao.findEnabledByDataSource(dataSourceId);
        if (rules.isEmpty()) {
            return result;
        }
        Set<String> roleCodes = currentRoleCodes();
        Long userId = SecurityUtils.isAuthenticated() ? SecurityUtils.getCurrentUserId() : null;

        List<QueryColumn> columns = result.getColumns();
        int columnCount = columns.size();

        boolean[] deny = new boolean[columnCount];
        String[] maskTypes = new String[columnCount];
        boolean[] masked = new boolean[columnCount];

        for (ColumnPermission rule : rules) {
            if (!matchesRole(rule, roleCodes, userId)) {
                continue;
            }
            for (int i = 0; i < columnCount; i++) {
                if (!matchesColumn(rule, columns.get(i))) {
                    continue;
                }
                String effect = rule.getEffect() == null ? "DENY" : rule.getEffect().toUpperCase(Locale.ROOT);
                if ("DENY".equals(effect)) {
                    deny[i] = true;
                } else if ("MASK".equals(effect)) {
                    masked[i] = true;
                    maskTypes[i] = rule.getMaskType() == null ? "FULL" : rule.getMaskType().toUpperCase(Locale.ROOT);
                }
            }
        }

        boolean hasDeny = false;
        boolean hasMask = false;
        for (int i = 0; i < columnCount; i++) {
            if (deny[i]) hasDeny = true;
            if (masked[i] && !deny[i]) hasMask = true;
        }
        if (!hasDeny && !hasMask) {
            return result;
        }

        List<QueryColumn> newColumns = new ArrayList<>();
        List<Integer> keepIndex = new ArrayList<>();
        for (int i = 0; i < columnCount; i++) {
            if (deny[i]) {
                continue;
            }
            newColumns.add(columns.get(i));
            keepIndex.add(i);
        }

        List<List<Object>> newRows = new ArrayList<>();
        if (result.getRows() != null) {
            for (List<Object> row : result.getRows()) {
                List<Object> newRow = new ArrayList<>(keepIndex.size());
                for (int idx = 0; idx < keepIndex.size(); idx++) {
                    int source = keepIndex.get(idx);
                    Object value = row == null || source >= row.size() ? null : row.get(source);
                    newRow.add(masked[source] ? maskValue(value, maskTypes[source]) : value);
                }
                newRows.add(newRow);
            }
        }

        return new QueryResult(newColumns, newRows, newRows.size(), result.isTruncated(),
            result.getElapsedMs(), result.getSql());
    }

    Object maskValue(Object value, String maskType) {
        if (value == null) {
            return null;
        }
        String type = maskType == null ? "FULL" : maskType.toUpperCase(Locale.ROOT);
        if ("NULL".equals(type)) {
            return null;
        }
        String text = String.valueOf(value);
        if (text.isEmpty()) {
            return text;
        }
        if ("PARTIAL".equals(type)) {
            if (text.length() <= 2) {
                return "*".repeat(text.length());
            }
            return text.charAt(0) + "*".repeat(Math.max(text.length() - 2, 1)) + text.charAt(text.length() - 1);
        }
        return "******";
    }

    boolean matchesRole(ColumnPermission rule, Set<String> roleCodes, Long userId) {
        if (rule.getUserId() != null) {
            return rule.getUserId().equals(userId);
        }
        if (rule.getRoleCode() == null || rule.getRoleCode().isBlank()) {
            return true;
        }
        return roleCodes.contains(rule.getRoleCode());
    }

    boolean matchesColumn(ColumnPermission rule, QueryColumn column) {
        if (rule.getColumnName() == null || rule.getColumnName().isBlank() || "*".equals(rule.getColumnName().trim())) {
            return true;
        }
        String want = rule.getColumnName().trim().toLowerCase(Locale.ROOT);
        String name = column.getName() == null ? "" : column.getName().toLowerCase(Locale.ROOT);
        String label = column.getLabel() == null ? "" : column.getLabel().toLowerCase(Locale.ROOT);
        return want.equals(name) || want.equals(label);
    }

    private boolean isAdmin() {
        return currentRoleCodes().contains("ROLE_ADMIN");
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

    private void validate(ColumnPermission rule) {
        if (rule.getColumnName() == null || rule.getColumnName().isBlank()) {
            throw new IllegalArgumentException("列名不能为空（可用 * 表示匹配查询全部输出列）");
        }
        if (rule.getDataSourceId() == null) {
            throw new IllegalArgumentException("数据源 ID 不能为空");
        }
        String effect = rule.getEffect() == null ? "DENY" : rule.getEffect().toUpperCase(Locale.ROOT);
        if (!"DENY".equals(effect) && !"MASK".equals(effect)) {
            throw new IllegalArgumentException("effect 仅支持 DENY / MASK");
        }
        rule.setEffect(effect);
        if (rule.getMaskType() != null) {
            String mask = rule.getMaskType().toUpperCase(Locale.ROOT);
            if (!"FULL".equals(mask) && !"PARTIAL".equals(mask) && !"NULL".equals(mask)) {
                throw new IllegalArgumentException("maskType 仅支持 FULL / PARTIAL / NULL");
            }
            rule.setMaskType(mask);
        }
        if (rule.getTableName() != null && rule.getTableName().isBlank()) {
            rule.setTableName(null);
        }
        if (rule.getEnabled() == null) {
            rule.setEnabled(1);
        }
    }
}
