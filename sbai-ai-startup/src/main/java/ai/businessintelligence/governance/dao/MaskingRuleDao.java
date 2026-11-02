package ai.businessintelligence.governance.dao;

import ai.businessintelligence.governance.entity.MaskingRule;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class MaskingRuleDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<MaskingRule> rowMapper = new BeanPropertyRowMapper<>(MaskingRule.class);

    public List<MaskingRule> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_masking_rule WHERE deleted=0", rowMapper);
    }

    public MaskingRule findById(Long id) {
        java.util.List<MaskingRule> list = jdbcTemplate.query("SELECT * FROM t_masking_rule WHERE id=? AND deleted=0", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public int insert(MaskingRule t) {
        return jdbcTemplate.update("INSERT INTO t_masking_rule(name,data_type,replacement,target_fields,enabled) VALUES(?,?,?,?,?)",
            t.getName(), t.getDataType(), t.getReplacement(), t.getTargetFields(), t.getEnabled());
    }

    public int update(MaskingRule t) {
        return jdbcTemplate.update("UPDATE t_masking_rule SET name=?,data_type=?,replacement=?,target_fields=?,enabled=? WHERE id=?",
            t.getName(), t.getDataType(), t.getReplacement(), t.getTargetFields(), t.getEnabled(), t.getId());
    }

    public int delete(Long id) {
        return jdbcTemplate.update("UPDATE t_masking_rule SET deleted=1 WHERE id=?", id);
    }

}
