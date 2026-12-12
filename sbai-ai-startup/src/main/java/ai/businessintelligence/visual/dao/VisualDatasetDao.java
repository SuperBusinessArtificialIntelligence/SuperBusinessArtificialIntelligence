package ai.businessintelligence.visual.dao;

import ai.businessintelligence.visual.entity.VisualDataset;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Types;
import java.util.List;

@Repository
public class VisualDatasetDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<VisualDataset> rowMapper = new BeanPropertyRowMapper<>(VisualDataset.class);

    public List<VisualDataset> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_visual_dataset WHERE deleted=0 ORDER BY id DESC", rowMapper);
    }

    public List<VisualDataset> findByDatasource(Long datasourceId) {
        return jdbcTemplate.query("SELECT * FROM t_visual_dataset WHERE datasource_id=? AND deleted=0 ORDER BY id DESC", rowMapper, datasourceId);
    }

    public VisualDataset findById(Long id) {
        List<VisualDataset> list = jdbcTemplate.query("SELECT * FROM t_visual_dataset WHERE id=? AND deleted=0", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public Long insert(VisualDataset t) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO t_visual_dataset(name,description,datasource_id,sql_text,columns_json,created_by,tenant_id) VALUES(?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, t.getName());
            ps.setString(2, t.getDescription());
            if (t.getDatasourceId() == null) ps.setNull(3, Types.BIGINT); else ps.setLong(3, t.getDatasourceId());
            ps.setString(4, t.getSqlText());
            ps.setString(5, t.getColumnsJson());
            ps.setString(6, t.getCreatedBy());
            if (t.getTenantId() == null) ps.setNull(7, Types.BIGINT); else ps.setLong(7, t.getTenantId());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key != null) {
            t.setId(key.longValue());
        }
        return key == null ? null : key.longValue();
    }

    public int update(VisualDataset t) {
        return jdbcTemplate.update(
            "UPDATE t_visual_dataset SET name=?,description=?,datasource_id=?,sql_text=?,columns_json=?,updated_by=? WHERE id=? AND deleted=0",
            t.getName(), t.getDescription(), t.getDatasourceId(), t.getSqlText(), t.getColumnsJson(), t.getUpdatedBy(), t.getId());
    }

    public int delete(Long id) {
        return jdbcTemplate.update("UPDATE t_visual_dataset SET deleted=1 WHERE id=?", id);
    }
}
