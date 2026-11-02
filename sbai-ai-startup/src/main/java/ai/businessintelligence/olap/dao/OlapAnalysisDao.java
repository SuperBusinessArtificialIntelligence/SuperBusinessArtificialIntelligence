package ai.businessintelligence.olap.dao;

import ai.businessintelligence.olap.entity.OlapAnalysis;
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
public class OlapAnalysisDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<OlapAnalysis> rowMapper = new BeanPropertyRowMapper<>(OlapAnalysis.class);

    public List<OlapAnalysis> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_olap_analysis WHERE deleted=0 ORDER BY id DESC", rowMapper);
    }

    public OlapAnalysis findById(Long id) {
        List<OlapAnalysis> list = jdbcTemplate.query("SELECT * FROM t_olap_analysis WHERE id=? AND deleted=0", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<OlapAnalysis> findByCubeId(Long cubeId) {
        return jdbcTemplate.query("SELECT * FROM t_olap_analysis WHERE cube_id=? AND deleted=0 ORDER BY id DESC", rowMapper, cubeId);
    }

    public Long insert(OlapAnalysis t) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO t_olap_analysis(name,cube_id,query_config_json,description,shared,created_by) VALUES(?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, t.getName());
            ps.setObject(2, t.getCubeId());
            ps.setString(3, t.getQueryConfigJson());
            ps.setString(4, t.getDescription());
            ps.setInt(5, t.getShared() == null ? 0 : t.getShared());
            ps.setString(6, t.getCreatedBy());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public int update(OlapAnalysis t) {
        return jdbcTemplate.update(
            "UPDATE t_olap_analysis SET name=?,cube_id=?,query_config_json=?,description=?,shared=?,updated_by=? WHERE id=? AND deleted=0",
            t.getName(), t.getCubeId(), t.getQueryConfigJson(), t.getDescription(), t.getShared(), t.getUpdatedBy(), t.getId());
    }

    public int softDelete(Long id) {
        return jdbcTemplate.update("UPDATE t_olap_analysis SET deleted=1 WHERE id=?", id);
    }
}
