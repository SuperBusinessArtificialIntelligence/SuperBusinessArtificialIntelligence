package ai.businessintelligence.etl.dao;

import ai.businessintelligence.etl.entity.EtlTaskRun;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class EtlTaskRunDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<EtlTaskRun> rowMapper = new BeanPropertyRowMapper<>(EtlTaskRun.class);

    public List<EtlTaskRun> findByPipelineId(Long pipelineId) {
        return jdbcTemplate.query("SELECT * FROM t_etl_task_run WHERE pipeline_id=? ORDER BY id DESC", rowMapper, pipelineId);
    }

    public EtlTaskRun findById(Long id) {
        List<EtlTaskRun> list = jdbcTemplate.query("SELECT * FROM t_etl_task_run WHERE id=?", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public Long insert(EtlTaskRun r) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO t_etl_task_run(pipeline_id,status,started_at) VALUES(?,?,?)",
                Statement.RETURN_GENERATED_KEYS);
            ps.setObject(1, r.getPipelineId());
            ps.setObject(2, r.getStatus());
            ps.setObject(3, r.getStartedAt());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public int update(EtlTaskRun r) {
        return jdbcTemplate.update("UPDATE t_etl_task_run SET status=?,finished_at=?,log=?,error_message=? WHERE id=?",
            r.getStatus(), r.getFinishedAt(), r.getLog(), r.getErrorMessage(), r.getId());
    }
}
