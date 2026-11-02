package ai.businessintelligence.governance.dao;

import ai.businessintelligence.governance.entity.QualityRule;
import ai.businessintelligence.governance.entity.QualityResult;
import ai.businessintelligence.governance.entity.QualityScore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class QualityDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<QualityRule> findAllRules() { return jdbcTemplate.query("SELECT * FROM t_governance_quality_rule WHERE deleted=0", new BeanPropertyRowMapper<>(QualityRule.class)); }
    public QualityRule findRuleById(Long id) { List<QualityRule> list = jdbcTemplate.query("SELECT * FROM t_governance_quality_rule WHERE id=? AND deleted=0", new BeanPropertyRowMapper<>(QualityRule.class), id); return list.isEmpty() ? null : list.get(0); }
    public int insertRule(QualityRule r) { return jdbcTemplate.update("INSERT INTO t_governance_quality_rule(name,description,rule_type,target_table_id,target_column,target_table,severity,created_by) VALUES(?,?,?,?,?,?,?,?)", r.getName(), r.getDescription(), r.getRuleType(), r.getTargetTableId(), r.getTargetColumn(), r.getTargetTable(), r.getSeverity(), r.getCreatedBy()); }
    public int updateRule(QualityRule r) { return jdbcTemplate.update("UPDATE t_governance_quality_rule SET name=?,description=?,rule_type=?,target_column=?,severity=?,schedule_cron=?,last_run_at=?,notify_on_fail=?,updated_by=? WHERE id=?", r.getName(), r.getDescription(), r.getRuleType(), r.getTargetColumn(), r.getSeverity(), r.getScheduleCron(), r.getLastRunAt(), r.getNotifyOnFail(), r.getUpdatedBy(), r.getId()); }
    public int deleteRule(Long id) { return jdbcTemplate.update("UPDATE t_governance_quality_rule SET deleted=1 WHERE id=?", id); }
    public int insertResult(QualityResult r) { return jdbcTemplate.update("INSERT INTO t_governance_quality_result(rule_id,run_id,status,actual_value,expected_value,error_count,total_count,pass_rate,checked_at) VALUES(?,?,?,?,?,?,?,?,?)", r.getRuleId(), r.getRunId(), r.getStatus(), r.getActualValue(), r.getExpectedValue(), r.getErrorCount(), r.getTotalCount(), r.getPassRate(), r.getCheckedAt()); }
    public List<QualityResult> findResultsByRuleId(Long ruleId) { return jdbcTemplate.query("SELECT * FROM t_governance_quality_result WHERE rule_id=? ORDER BY id DESC", new BeanPropertyRowMapper<>(QualityResult.class), ruleId); }
    public List<QualityResult> findRecentResults(int limit) { return jdbcTemplate.query("SELECT * FROM t_governance_quality_result ORDER BY id DESC LIMIT ?", new BeanPropertyRowMapper<>(QualityResult.class), limit); }
    public int insertScore(QualityScore s) { return jdbcTemplate.update("INSERT INTO t_governance_quality_score(source_type,source_id,score,rule_count,pass_count,checked_at) VALUES(?,?,?,?,?,?)", s.getSourceType(), s.getSourceId(), s.getScore(), s.getRuleCount(), s.getPassCount(), s.getCheckedAt()); }
    public QualityScore findLatestScore(String st, Long sid) { List<QualityScore> list = jdbcTemplate.query("SELECT * FROM t_governance_quality_score WHERE source_type=? AND source_id=? ORDER BY id DESC LIMIT 1", new BeanPropertyRowMapper<>(QualityScore.class), st, sid); return list.isEmpty() ? null : list.get(0); }
    public List<QualityScore> findAlertScores(Double th) { return jdbcTemplate.query("SELECT * FROM t_governance_quality_score WHERE score<? ORDER BY score ASC", new BeanPropertyRowMapper<>(QualityScore.class), th); }
}
