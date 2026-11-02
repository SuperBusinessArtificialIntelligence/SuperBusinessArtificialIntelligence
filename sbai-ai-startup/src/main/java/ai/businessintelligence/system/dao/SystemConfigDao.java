package ai.businessintelligence.system.dao;

import ai.businessintelligence.system.entity.SystemConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class SystemConfigDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<SystemConfig> rowMapper = new BeanPropertyRowMapper<>(SystemConfig.class);

    public List<SystemConfig> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_system_config", rowMapper);
    }

    public SystemConfig findByKey(String key) {
        List<SystemConfig> list = jdbcTemplate.query("SELECT * FROM t_system_config WHERE config_key=?", rowMapper, key);
        return list.isEmpty() ? null : list.get(0);
    }

    public int insert(SystemConfig t) {
        return jdbcTemplate.update("INSERT INTO t_system_config(config_key,config_value,config_group,description,created_by) VALUES(?,?,?,?,?)",
            t.getConfigKey(), t.getConfigValue(), t.getConfigGroup(), t.getDescription(), t.getCreatedBy());
    }

    public int update(SystemConfig t) {
        return jdbcTemplate.update("UPDATE t_system_config SET config_value=?,config_group=?,description=?,updated_by=? WHERE config_key=?",
            t.getConfigValue(), t.getConfigGroup(), t.getDescription(), t.getUpdatedBy(), t.getConfigKey());
    }

    public int upsert(SystemConfig t) {
        SystemConfig existing = findByKey(t.getConfigKey());
        if (existing != null) {
            return update(t);
        } else {
            return insert(t);
        }
    }

}
