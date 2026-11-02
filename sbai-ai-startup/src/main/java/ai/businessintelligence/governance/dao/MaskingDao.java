package ai.businessintelligence.governance.dao;

import ai.businessintelligence.governance.entity.MaskingRule;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class MaskingDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<MaskingRule> findAllRules() { return jdbcTemplate.query("SELECT * FROM t_masking_rule WHERE deleted=0 AND enabled=1", new BeanPropertyRowMapper<>(MaskingRule.class)); }
}
