/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.springframework.jdbc.core.JdbcTemplate
 *  org.springframework.jdbc.core.RowMapper
 *  org.springframework.jdbc.support.GeneratedKeyHolder
 *  org.springframework.jdbc.support.KeyHolder
 *  org.springframework.stereotype.Repository
 */
package ai.businessintelligence.dataentry.dao;

import ai.businessintelligence.config.DataSourceContextHolder;
import ai.businessintelligence.dataentry.dao.DataEntryFormDaoInterface;
import ai.businessintelligence.dataentry.entity.DataEntryForm;
import java.sql.PreparedStatement;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class DataEntryFormDao
implements DataEntryFormDaoInterface {
    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<DataEntryForm> rowMapper = (rs, rowNum) -> {
        DataEntryForm f = new DataEntryForm();
        f.setId(rs.getLong("id"));
        f.setName(rs.getString("name"));
        f.setDescription(rs.getString("description"));
        f.setDatasourceId(rs.getLong("datasource_id"));
        f.setTargetTable(rs.getString("target_table"));
        f.setSchemaJson(rs.getString("schema_json"));
        f.setStatus(rs.getInt("status"));
        f.setCreatedBy(rs.getString("created_by"));
        f.setCreatedAt(rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null);
        f.setUpdatedAt(rs.getTimestamp("updated_at") != null ? rs.getTimestamp("updated_at").toLocalDateTime() : null);
        f.setDeleted(rs.getInt("deleted"));
        return f;
    };

    public DataEntryFormDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @Override
    public Long insert(DataEntryForm form) {
        DataSourceContextHolder.setDataSource("master");
        try {
            GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
            this.jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement("INSERT INTO t_data_entry_form (name, description, datasource_id, target_table, schema_json, status, created_by, created_at, deleted) VALUES (?, ?, ?, ?, ?, 0, ?, NOW(), 0)", 1);
                ps.setString(1, form.getName());
                ps.setString(2, form.getDescription());
                ps.setLong(3, form.getDatasourceId());
                ps.setString(4, form.getTargetTable());
                ps.setString(5, form.getSchemaJson());
                ps.setString(6, form.getCreatedBy());
                return ps;
            }, (KeyHolder)keyHolder);
            Long l = keyHolder.getKey().longValue();
            return l;
        }
        finally {
            DataSourceContextHolder.clear();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @Override
    public Optional<DataEntryForm> findById(Long id) {
        DataSourceContextHolder.setDataSource("master");
        try {
            List list = this.jdbcTemplate.query("SELECT * FROM t_data_entry_form WHERE id = ? AND deleted = 0", this.rowMapper, new Object[]{id});
            Optional<DataEntryForm> optional = list.isEmpty() ? Optional.empty() : Optional.of((DataEntryForm)list.get(0));
            return optional;
        }
        finally {
            DataSourceContextHolder.clear();
        }
    }

    @Override
    public List<DataEntryForm> findAll() {
        DataSourceContextHolder.setDataSource("master");
        try {
            List list = this.jdbcTemplate.query("SELECT * FROM t_data_entry_form WHERE deleted = 0 ORDER BY id DESC", this.rowMapper);
            return list;
        }
        finally {
            DataSourceContextHolder.clear();
        }
    }

    @Override
    public void delete(Long id) {
        DataSourceContextHolder.setDataSource("master");
        try {
            this.jdbcTemplate.update("UPDATE t_data_entry_form SET deleted=1, updated_at=NOW() WHERE id=?", new Object[]{id});
        }
        finally {
            DataSourceContextHolder.clear();
        }
    }
}
