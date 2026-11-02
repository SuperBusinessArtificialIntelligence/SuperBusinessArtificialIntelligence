package ai.businessintelligence.datasource.dao;

import ai.businessintelligence.datasource.entity.DataSourceType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class DataSourceTypeDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<DataSourceType> rowMapper = new BeanPropertyRowMapper<>(DataSourceType.class);

    public List<DataSourceType> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_connector_type WHERE deleted=0", rowMapper);
    }

    public DataSourceType findByCode(String code) {
        List<DataSourceType> list = jdbcTemplate.query(
            "SELECT * FROM t_connector_type WHERE code=? AND deleted=0 LIMIT 1", rowMapper, code);
        return list.isEmpty() ? null : list.get(0);
    }

}
