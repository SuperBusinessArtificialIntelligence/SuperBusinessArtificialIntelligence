package ai.businessintelligence.visual.dao;

import ai.businessintelligence.visual.entity.Chart;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class ChartDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<Chart> rowMapper = new BeanPropertyRowMapper<>(Chart.class);

    public List<Chart> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_visual_chart WHERE deleted=0", rowMapper);
    }

    public Chart findById(Long id) {
        List<Chart> list = jdbcTemplate.query("SELECT * FROM t_visual_chart WHERE id=? AND deleted=0", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Chart> findByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new ArrayList<>();
        }
        String placeholders = String.join(",", Collections.nCopies(ids.size(), "?"));
        return jdbcTemplate.query(
            "SELECT * FROM t_visual_chart WHERE deleted=0 AND id IN (" + placeholders + ")",
            rowMapper, ids.toArray());
    }

    public Long insert(Chart t) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO t_visual_chart(name,description,chart_type,data_source_id,dataset_config_json,chart_config_json,created_by,tenant_id) VALUES(?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);
            ps.setObject(1, t.getName());
            ps.setObject(2, t.getDescription());
            ps.setObject(3, t.getChartType());
            ps.setObject(4, t.getDataSourceId());
            ps.setObject(5, t.getDatasetConfigJson());
            ps.setObject(6, t.getChartConfigJson());
            ps.setObject(7, t.getCreatedBy());
            if (t.getTenantId() == null) ps.setNull(8, java.sql.Types.BIGINT); else ps.setLong(8, t.getTenantId());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public int update(Chart t) {
        return jdbcTemplate.update("UPDATE t_visual_chart SET name=?,description=?,chart_type=?,data_source_id=?,dataset_config_json=?,chart_config_json=?,updated_by=? WHERE id=?",
            t.getName(), t.getDescription(), t.getChartType(), t.getDataSourceId(), t.getDatasetConfigJson(), t.getChartConfigJson(), t.getUpdatedBy(), t.getId());
    }

    public int delete(Long id) {
        return jdbcTemplate.update("UPDATE t_visual_chart SET deleted=1 WHERE id=?", id);
    }

}
