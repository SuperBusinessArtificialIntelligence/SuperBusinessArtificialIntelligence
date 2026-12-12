package ai.businessintelligence.datasource.dao;

import ai.businessintelligence.datasource.entity.DataSourceConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class DataSourceDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<DataSourceConfig> rowMapper = new BeanPropertyRowMapper<>(DataSourceConfig.class);

    public List<DataSourceConfig> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_connector_datasource WHERE deleted=0", rowMapper);
    }

    public DataSourceConfig findById(Long id) {
        java.util.List<DataSourceConfig> list = jdbcTemplate.query("SELECT * FROM t_connector_datasource WHERE id=? AND deleted=0", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public Long insert(DataSourceConfig t) {
        org.springframework.jdbc.support.GeneratedKeyHolder keyHolder =
            new org.springframework.jdbc.support.GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            java.sql.PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO t_connector_datasource(name,type_code,conn_config_json,description,created_by,tenant_id) VALUES(?,?,?,?,?,?)",
                java.sql.Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, t.getName());
            ps.setString(2, t.getTypeCode());
            ps.setString(3, t.getConnConfigJson());
            ps.setString(4, t.getDescription());
            ps.setString(5, t.getCreatedBy());
            if (t.getTenantId() == null) ps.setNull(6, java.sql.Types.BIGINT); else ps.setLong(6, t.getTenantId());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key != null) {
            t.setId(key.longValue());
        }
        return key == null ? null : key.longValue();
    }

    public int update(DataSourceConfig t) {
        return jdbcTemplate.update("UPDATE t_connector_datasource SET name=?,type_code=?,conn_config_json=?,description=?,updated_by=? WHERE id=?",
            t.getName(), t.getTypeCode(), t.getConnConfigJson(), t.getDescription(), t.getUpdatedBy(), t.getId());
    }

    public int delete(Long id) {
        return jdbcTemplate.update("UPDATE t_connector_datasource SET deleted=1 WHERE id=?", id);
    }

    public int updateHealth(Long id, Integer healthStatus, java.time.LocalDateTime heartbeat) {
        return jdbcTemplate.update("UPDATE t_connector_datasource SET health_status=?, last_heartbeat_at=? WHERE id=?",
            healthStatus, heartbeat, id);
    }

}
