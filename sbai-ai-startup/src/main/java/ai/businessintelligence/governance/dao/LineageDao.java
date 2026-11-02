package ai.businessintelligence.governance.dao;

import ai.businessintelligence.governance.entity.LineageEdge;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class LineageDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<LineageEdge> rowMapper = new BeanPropertyRowMapper<>(LineageEdge.class);

    public List<LineageEdge> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_governance_lineage WHERE deleted=0", rowMapper);
    }

    public List<LineageEdge> findByTableId(Long tableId) {
        return jdbcTemplate.query("SELECT * FROM t_governance_lineage WHERE (source_table_id=? OR target_table_id=?) AND deleted=0", rowMapper, tableId, tableId);
    }

    public LineageEdge findById(Long id) {
        java.util.List<LineageEdge> list = jdbcTemplate.query("SELECT * FROM t_governance_lineage WHERE id=? AND deleted=0", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public int delete(Long id) {
        return jdbcTemplate.update("UPDATE t_governance_lineage SET deleted=1 WHERE source_table_id=? OR target_table_id=?", id, id);
    }

}
