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
import ai.businessintelligence.dataentry.entity.ExcelImport;
import java.sql.PreparedStatement;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class ExcelImportDao {
    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<ExcelImport> rowMapper = (rs, rowNum) -> {
        ExcelImport e = new ExcelImport();
        e.setId(rs.getLong("id"));
        e.setFileName(rs.getString("file_name"));
        e.setOriginalFileName(rs.getString("original_file_name"));
        e.setRowCount(rs.getInt("row_count"));
        e.setStatus(rs.getString("status"));
        e.setErrorMessage(rs.getString("error_message"));
        e.setCreatedBy(rs.getString("created_by"));
        e.setCreatedAt(rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null);
        return e;
    };

    public ExcelImportDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public Long insert(ExcelImport excelImport) {
        DataSourceContextHolder.setDataSource("master");
        try {
            GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
            this.jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement("INSERT INTO t_excel_import (file_name, original_file_name, row_count, status, error_message, created_by, created_at) VALUES (?, ?, ?, ?, ?, ?, NOW())", 1);
                ps.setString(1, excelImport.getFileName());
                ps.setString(2, excelImport.getOriginalFileName());
                ps.setInt(3, excelImport.getRowCount() != null ? excelImport.getRowCount() : 0);
                ps.setString(4, excelImport.getStatus());
                ps.setString(5, excelImport.getErrorMessage());
                ps.setString(6, excelImport.getCreatedBy());
                return ps;
            }, (KeyHolder)keyHolder);
            Long l = keyHolder.getKey().longValue();
            return l;
        }
        finally {
            DataSourceContextHolder.clear();
        }
    }

    public ExcelImport findById(Long id) {
        DataSourceContextHolder.setDataSource("master");
        try {
            List list = this.jdbcTemplate.query("SELECT * FROM t_excel_import WHERE id = ?", this.rowMapper, new Object[]{id});
            return list.isEmpty() ? null : (ExcelImport) list.get(0);
        }
        finally {
            DataSourceContextHolder.clear();
        }
    }

    public List<ExcelImport> findAll() {
        DataSourceContextHolder.setDataSource("master");
        try {
            List list = this.jdbcTemplate.query("SELECT * FROM t_excel_import ORDER BY id DESC", this.rowMapper);
            return list;
        }
        finally {
            DataSourceContextHolder.clear();
        }
    }
}
