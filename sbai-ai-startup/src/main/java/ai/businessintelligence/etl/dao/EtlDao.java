package ai.businessintelligence.etl.dao;

import ai.businessintelligence.etl.entity.EtlPipeline;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class EtlDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<EtlPipeline> rowMapper = new BeanPropertyRowMapper<>(EtlPipeline.class);

    public List<EtlPipeline> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_etl_pipeline WHERE deleted=0", rowMapper);
    }

    public EtlPipeline findById(Long id) {
        java.util.List<EtlPipeline> list = jdbcTemplate.query("SELECT * FROM t_etl_pipeline WHERE id=? AND deleted=0", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public Long insert(EtlPipeline t) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO t_etl_pipeline(name,description,dag_definition_json,schedule_cron,run_mode,created_by) VALUES(?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);
            ps.setObject(1, t.getName());
            ps.setObject(2, t.getDescription());
            ps.setObject(3, t.getDagDefinitionJson());
            ps.setObject(4, t.getScheduleCron());
            ps.setObject(5, t.getRunMode());
            ps.setObject(6, t.getCreatedBy());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public int update(EtlPipeline t) {
        return jdbcTemplate.update("UPDATE t_etl_pipeline SET name=?,description=?,dag_definition_json=?,schedule_cron=?,run_mode=?,updated_by=? WHERE id=?",
            t.getName(), t.getDescription(), t.getDagDefinitionJson(), t.getScheduleCron(), t.getRunMode(), t.getUpdatedBy(), t.getId());
    }

    public int updateRunState(Long id, Integer status, LocalDateTime lastRunAt) {
        return jdbcTemplate.update("UPDATE t_etl_pipeline SET status=?,last_run_at=? WHERE id=?",
            status, lastRunAt, id);
    }

    public int delete(Long id) {
        return jdbcTemplate.update("UPDATE t_etl_pipeline SET deleted=1 WHERE id=?", id);
    }

}
