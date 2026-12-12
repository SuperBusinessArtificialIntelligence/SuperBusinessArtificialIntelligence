package ai.businessintelligence.governance.dao;

import ai.businessintelligence.governance.entity.RowLevelRule;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class RowLevelRuleDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<RowLevelRule> rowMapper = new BeanPropertyRowMapper<>(RowLevelRule.class);

    public List<RowLevelRule> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_row_level_rule WHERE deleted=0 ORDER BY id DESC", rowMapper);
    }

    public List<RowLevelRule> findEnabledByDataSource(Long dataSourceId) {
        return jdbcTemplate.query(
            "SELECT * FROM t_row_level_rule WHERE deleted=0 AND enabled=1 AND (data_source_id=? OR data_source_id IS NULL)",
            rowMapper, dataSourceId);
    }

    public RowLevelRule findById(Long id) {
        List<RowLevelRule> list = jdbcTemplate.query(
            "SELECT * FROM t_row_level_rule WHERE id=? AND deleted=0", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public Long insert(RowLevelRule t) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var ps = connection.prepareStatement(
                "INSERT INTO t_row_level_rule(name,data_source_id,table_name,role_code,user_id,filter_expression,enabled,description,created_by) VALUES(?,?,?,?,?,?,?,?,?)",
                java.sql.Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, t.getName());
            if (t.getDataSourceId() == null) ps.setObject(2, null); else ps.setLong(2, t.getDataSourceId());
            ps.setString(3, t.getTableName());
            ps.setString(4, t.getRoleCode());
            if (t.getUserId() == null) ps.setObject(5, null); else ps.setLong(5, t.getUserId());
            ps.setString(6, t.getFilterExpression());
            ps.setInt(7, t.getEnabled() == null ? 1 : t.getEnabled());
            ps.setString(8, t.getDescription());
            ps.setString(9, t.getCreatedBy());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public int update(RowLevelRule t) {
        return jdbcTemplate.update(
            "UPDATE t_row_level_rule SET name=?,data_source_id=?,table_name=?,role_code=?,user_id=?,filter_expression=?,enabled=?,description=? WHERE id=? AND deleted=0",
            t.getName(), t.getDataSourceId(), t.getTableName(), t.getRoleCode(), t.getUserId(),
            t.getFilterExpression(), t.getEnabled() == null ? 1 : t.getEnabled(), t.getDescription(), t.getId());
    }

    public int softDelete(Long id) {
        return jdbcTemplate.update("UPDATE t_row_level_rule SET deleted=1 WHERE id=?", id);
    }
}
