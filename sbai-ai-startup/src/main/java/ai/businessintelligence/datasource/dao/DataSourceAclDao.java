package ai.businessintelligence.datasource.dao;

import ai.businessintelligence.datasource.entity.DataSourceAcl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class DataSourceAclDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<DataSourceAcl> rowMapper = new BeanPropertyRowMapper<>(DataSourceAcl.class);

    public List<DataSourceAcl> findByDatasource(Long datasourceId) {
        return jdbcTemplate.query("SELECT * FROM t_datasource_acl WHERE datasource_id=?", rowMapper, datasourceId);
    }

    public List<DataSourceAcl> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_datasource_acl ORDER BY datasource_id, id", rowMapper);
    }

    public int insert(DataSourceAcl acl) {
        return jdbcTemplate.update(
            "INSERT INTO t_datasource_acl(datasource_id,role_code,user_id,created_by) VALUES(?,?,?,?)",
            acl.getDatasourceId(), acl.getRoleCode(), acl.getUserId(), acl.getCreatedBy());
    }

    public int deleteById(Long id) {
        return jdbcTemplate.update("DELETE FROM t_datasource_acl WHERE id=?", id);
    }

    public int deleteByDatasource(Long datasourceId) {
        return jdbcTemplate.update("DELETE FROM t_datasource_acl WHERE datasource_id=?", datasourceId);
    }
}
