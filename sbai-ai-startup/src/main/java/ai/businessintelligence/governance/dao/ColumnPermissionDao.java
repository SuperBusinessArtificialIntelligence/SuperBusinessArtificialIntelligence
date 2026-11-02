package ai.businessintelligence.governance.dao;

import ai.businessintelligence.governance.entity.ColumnPermission;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class ColumnPermissionDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<ColumnPermission> rowMapper = new BeanPropertyRowMapper<>(ColumnPermission.class);

    public List<ColumnPermission> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_column_permission WHERE deleted=0 ORDER BY id DESC", rowMapper);
    }

    public List<ColumnPermission> findEnabledByDataSource(Long dataSourceId) {
        return jdbcTemplate.query(
            "SELECT * FROM t_column_permission WHERE deleted=0 AND enabled=1 AND (data_source_id=? OR data_source_id IS NULL)",
            rowMapper, dataSourceId);
    }

    public ColumnPermission findById(Long id) {
        List<ColumnPermission> list = jdbcTemplate.query(
            "SELECT * FROM t_column_permission WHERE id=? AND deleted=0", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public Long insert(ColumnPermission t) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var ps = connection.prepareStatement(
                "INSERT INTO t_column_permission(role_code,user_id,data_source_id,table_name,column_name,effect,mask_type,enabled,description,created_by) VALUES(?,?,?,?,?,?,?,?,?,?)",
                java.sql.Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, t.getRoleCode());
            if (t.getUserId() == null) ps.setObject(2, null); else ps.setLong(2, t.getUserId());
            if (t.getDataSourceId() == null) ps.setObject(3, null); else ps.setLong(3, t.getDataSourceId());
            ps.setString(4, t.getTableName());
            ps.setString(5, t.getColumnName());
            ps.setString(6, t.getEffect());
            ps.setString(7, t.getMaskType());
            ps.setInt(8, t.getEnabled() == null ? 1 : t.getEnabled());
            ps.setString(9, t.getDescription());
            ps.setString(10, t.getCreatedBy());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public int update(ColumnPermission t) {
        return jdbcTemplate.update(
            "UPDATE t_column_permission SET role_code=?,user_id=?,data_source_id=?,table_name=?,column_name=?,effect=?,mask_type=?,enabled=?,description=? WHERE id=?",
            t.getRoleCode(), t.getUserId(), t.getDataSourceId(), t.getTableName(), t.getColumnName(),
            t.getEffect(), t.getMaskType(), t.getEnabled(), t.getDescription(), t.getId());
    }

    public int softDelete(Long id) {
        return jdbcTemplate.update("UPDATE t_column_permission SET deleted=1 WHERE id=?", id);
    }
}
