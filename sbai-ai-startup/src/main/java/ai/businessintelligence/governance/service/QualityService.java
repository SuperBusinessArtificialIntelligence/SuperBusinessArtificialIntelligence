package ai.businessintelligence.governance.service;

import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.datasource.service.DataSourceService;
import ai.businessintelligence.governance.entity.QualityRule;
import ai.businessintelligence.governance.entity.QualityResult;
import ai.businessintelligence.governance.dao.QualityDao;
import ai.businessintelligence.scheduler.CronSupport;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 数据质量：支持 customSql / not_null / range 等规则在目标数据源上真实执行。
 * 依赖 SqlGuard 只读通道，禁止写操作。
 */
@Service
public class QualityService {

    @Autowired private QualityDao qualityDao;
    @Autowired private DataSourceService dataSourceService;

    public List<QualityRule> list() { return qualityDao.findAllRules(); }
    public List<QualityRule> listRules() { return qualityDao.findAllRules(); }
    public QualityRule createRule(QualityRule r) { qualityDao.insertRule(r); return r; }

    public QualityResult executeRule(Long ruleId) {
        QualityRule rule = qualityDao.findRuleById(ruleId);
        QualityResult result = new QualityResult();
        result.setRuleId(ruleId);
        result.setCheckedAt(LocalDateTime.now());
        if (rule == null) {
            result.setStatus("error");
            result.setPassRate(0.0);
            qualityDao.insertResult(result);
            return result;
        }
        if (rule.getStatus() != null && rule.getStatus() == 0) {
            result.setStatus("skip");
            result.setPassRate(0.0);
            qualityDao.insertResult(result);
            return result;
        }
        try {
            evaluate(rule, result);
        } catch (Exception e) {
            result.setStatus("error");
            result.setPassRate(0.0);
            result.setActualValue(truncate(e.getMessage(), 240));
        }
        qualityDao.insertResult(result);
        markScheduledRun(ruleId, LocalDateTime.now());
        return result;
    }

    void evaluate(QualityRule rule, QualityResult result) {
        String type = rule.getRuleType() == null ? "" : rule.getRuleType().toLowerCase();
        Long dataSourceId = rule.getTargetTableId() != null ? rule.getTargetTableId() : null;
        if (dataSourceId == null) {
            // 兼容：targetTableId 语义扩展为 dataSourceId；也可用 ruleConfigJson {"dataSourceId":1}
            dataSourceId = extractDataSourceId(rule);
        }
        if (dataSourceId == null) {
            result.setStatus("error");
            result.setPassRate(0.0);
            result.setActualValue("未配置 dataSourceId（targetTableId 或 ruleConfigJson.dataSourceId）");
            return;
        }
        String sql = buildCheckSql(rule, type);
        if (sql == null) {
            result.setStatus("error");
            result.setPassRate(0.0);
            result.setActualValue("不支持的规则类型或缺少表/列配置：" + rule.getRuleType());
            return;
        }
        SqlExecuteRequest request = new SqlExecuteRequest();
        request.setDataSourceId(dataSourceId);
        request.setSql(sql);
        request.setMaxRows(50);
        QueryResult queryResult = dataSourceService.query(request);
        double passRate = extractPassRate(queryResult);
        result.setTotalCount((int) queryResult.getRowCount());
        result.setPassRate(passRate);
        result.setStatus(passRate >= 100.0 ? "pass" : (passRate > 0 ? "fail" : "fail"));
        result.setActualValue("passRate=" + passRate + "% rows=" + queryResult.getRowCount());
        if (queryResult.getRows() != null && !queryResult.getRows().isEmpty()) {
            result.setExpectedValue(String.valueOf(queryResult.getRows().get(0)));
        }
    }

    String buildCheckSql(QualityRule rule, String type) {
        if (StringUtils.hasText(rule.getCustomSql())) {
            return rule.getCustomSql().trim();
        }
        String table = rule.getTargetTable();
        String column = rule.getTargetColumn();
        if (!StringUtils.hasText(table)) {
            return null;
        }
        return switch (type) {
            case "custom_sql", "customsql" -> null;
            case "not_null", "notnull" -> StringUtils.hasText(column)
                ? "SELECT COUNT(*) AS null_count FROM " + quote(table) + " WHERE " + quote(column) + " IS NULL"
                : null;
            case "uniqueness", "unique" -> StringUtils.hasText(column)
                ? "SELECT COUNT(*) AS dup_count FROM (SELECT " + quote(column) + " FROM " + quote(table)
                    + " GROUP BY " + quote(column) + " HAVING COUNT(*)>1) t"
                : null;
            case "range" -> StringUtils.hasText(column)
                ? "SELECT COUNT(*) AS out_of_range FROM " + quote(table)
                    + " WHERE " + quote(column) + " < " + number(rule.getMinValue(), "0")
                    + " OR " + quote(column) + " > " + number(rule.getMaxValue(), "999999999999")
                : null;
            case "row_count" -> "SELECT COUNT(*) AS total FROM " + quote(table);
            default -> null;
        };
    }

    private String quote(String identifier) {
        // 仅允许简单标识符，防注入
        if (identifier == null || !identifier.matches("[A-Za-z0-9_\\.\u4e00-\u9fa5]+")) {
            throw new IllegalArgumentException("非法表/列标识符：" + identifier);
        }
        return identifier;
    }

    private String number(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value.trim();
    }

    private double extractPassRate(QueryResult queryResult) {
        if (queryResult.getRows() == null || queryResult.getRows().isEmpty()) {
            return 100.0;
        }
        List<Object> first = queryResult.getRows().get(0);
        if (first == null || first.isEmpty()) {
            return 100.0;
        }
        Object v = first.get(0);
        double n;
        try {
            n = Double.parseDouble(String.valueOf(v));
        } catch (Exception e) {
            return 100.0;
        }
        // not_null/range 等查询返回的是“问题行数”，0 为完美
        if (n <= 0) {
            return 100.0;
        }
        // row_count 返回总数：有数据即视为通过基础可用性
        return Math.max(0.0, 100.0 - Math.min(n, 100.0));
    }

    private Long extractDataSourceId(QualityRule rule) {
        String json = rule.getRuleConfigJson();
        if (!StringUtils.hasText(json)) {
            return null;
        }
        try {
            var node = new com.fasterxml.jackson.databind.ObjectMapper().readTree(json);
            if (node.has("dataSourceId")) {
                return node.get("dataSourceId").asLong();
            }
        } catch (Exception ignored) {
            // ignore
        }
        return null;
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    public void markScheduledRun(Long ruleId, LocalDateTime at) {
        QualityRule rule = qualityDao.findRuleById(ruleId);
        if (rule == null) {
            return;
        }
        rule.setLastRunAt(at);
        qualityDao.updateRule(rule);
    }

    public QualityRule updateRuleSchedule(Long id, QualityRule patch) {
        QualityRule existing = qualityDao.findRuleById(id);
        if (existing == null) {
            throw new IllegalArgumentException("质量规则不存在：" + id);
        }
        if (patch.getScheduleCron() != null) {
            existing.setScheduleCron(patch.getScheduleCron());
        }
        if (patch.getNotifyOnFail() != null) {
            existing.setNotifyOnFail(patch.getNotifyOnFail());
        }
        existing.setUpdatedBy("api");
        qualityDao.updateRule(existing);
        return qualityDao.findRuleById(id);
    }

    public Map<String, Object> scheduleInfo(Long ruleId) {
        QualityRule rule = qualityDao.findRuleById(ruleId);
        Map<String, Object> out = new HashMap<>();
        if (rule == null) {
            out.put("exists", false);
            return out;
        }
        out.put("exists", true);
        out.put("id", rule.getId());
        out.put("scheduleCron", rule.getScheduleCron());
        out.put("lastRunAt", rule.getLastRunAt());
        out.put("cronValid", CronSupport.isValid(rule.getScheduleCron()));
        out.put("nextFireHint", CronSupport.describe(rule.getScheduleCron()));
        return out;
    }

    public Map<String, Object> periodicSummary() {
        List<QualityRule> rules = listRules();
        List<QualityResult> recent = getAlerts();
        long pass = recent.stream().filter(r -> "pass".equals(r.getStatus())).count();
        Map<String, Object> summary = new HashMap<>();
        summary.put("ruleCount", rules.size());
        summary.put("recentChecks", recent.size());
        summary.put("recentPass", pass);
        summary.put("recentFail", recent.size() - pass);
        summary.put("generatedAt", LocalDateTime.now().toString());
        return summary;
    }

    public List<QualityResult> getResults(Long ruleId) { return qualityDao.findResultsByRuleId(ruleId); }
    public List<QualityResult> getAlerts() { return qualityDao.findRecentResults(10); }
}
