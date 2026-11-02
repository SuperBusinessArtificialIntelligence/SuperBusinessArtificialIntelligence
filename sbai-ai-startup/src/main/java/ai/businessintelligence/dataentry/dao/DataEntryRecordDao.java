/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.springframework.jdbc.core.JdbcTemplate
 *  org.springframework.jdbc.core.RowMapper
 *  org.springframework.stereotype.Repository
 */
package ai.businessintelligence.dataentry.dao;

import ai.businessintelligence.config.DataSourceContextHolder;
import ai.businessintelligence.dataentry.dao.DataEntryRecordDaoInterface;
import ai.businessintelligence.dataentry.entity.DataEntryRecord;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class DataEntryRecordDao
implements DataEntryRecordDaoInterface {
    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<DataEntryRecord> rowMapper = (rs, rowNum) -> {
        DataEntryRecord r = new DataEntryRecord();
        r.setId(rs.getLong("id"));
        r.setFormId(rs.getLong("form_id"));
        r.setDataJson(rs.getString("data_json"));
        r.setStatus(rs.getInt("status"));
        r.setCreatedBy(rs.getString("created_by"));
        r.setCreatedAt(rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null);
        return r;
    };

    public DataEntryRecordDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void insert(DataEntryRecord record) {
        DataSourceContextHolder.setDataSource("master");
        try {
            this.jdbcTemplate.update("INSERT INTO t_data_entry_record (form_id, data_json, status, created_by, created_at) VALUES (?, ?, 1, ?, NOW())", new Object[]{record.getFormId(), record.getDataJson(), record.getCreatedBy()});
        }
        finally {
            DataSourceContextHolder.clear();
        }
    }

    @Override
    public List<DataEntryRecord> findByFormId(Long formId) {
        DataSourceContextHolder.setDataSource("master");
        try {
            List list = this.jdbcTemplate.query("SELECT * FROM t_data_entry_record WHERE form_id = ? ORDER BY id DESC", this.rowMapper, new Object[]{formId});
            return list;
        }
        finally {
            DataSourceContextHolder.clear();
        }
    }
}
