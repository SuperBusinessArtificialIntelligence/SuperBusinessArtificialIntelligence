package ai.businessintelligence.metric.dao;

import ai.businessintelligence.metric.entity.MetricDefinition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class MetricDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<MetricDefinition> rowMapper = new BeanPropertyRowMapper<>(MetricDefinition.class);

    public List<MetricDefinition> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_metric_definition WHERE deleted=0", rowMapper);
    }

    public MetricDefinition findById(Long id) {
        java.util.List<MetricDefinition> list = jdbcTemplate.query("SELECT * FROM t_metric_definition WHERE id=? AND deleted=0", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public int insert(MetricDefinition t) {
        return jdbcTemplate.update("INSERT INTO t_metric_definition(code,name,description,expression,aggregation_type,data_source_id,source_table,dimension_fields,filter_condition,unit,refresh_interval,created_by) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
            t.getCode(), t.getName(), t.getDescription(), t.getExpression(), t.getAggregationType(), t.getDataSourceId(), t.getSourceTable(), t.getDimensionFields(), t.getFilterCondition(), t.getUnit(), t.getRefreshInterval(), t.getCreatedBy());
    }

    public int update(MetricDefinition t) {
        return jdbcTemplate.update("UPDATE t_metric_definition SET name=?,description=?,expression=?,aggregation_type=?,source_table=?,unit=?,updated_by=? WHERE id=?",
            t.getName(), t.getDescription(), t.getExpression(), t.getAggregationType(), t.getSourceTable(), t.getUnit(), t.getUpdatedBy(), t.getId());
    }

    public int delete(Long id) {
        return jdbcTemplate.update("UPDATE t_metric_definition SET deleted=1 WHERE id=?", id);
    }

}
