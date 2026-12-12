package ai.businessintelligence.report.dao;

import ai.businessintelligence.report.entity.ReportDefinition;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class ReportDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<ReportDefinition> rowMapper = new BeanPropertyRowMapper<>(ReportDefinition.class);

    public List<ReportDefinition> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_report_definition WHERE deleted=0 ORDER BY id DESC", rowMapper);
    }

    public ReportDefinition findById(Long id) {
        List<ReportDefinition> list = jdbcTemplate.query("SELECT * FROM t_report_definition WHERE id=? AND deleted=0", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<ReportDefinition> search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return findAll();
        }
        String like = "%" + keyword.trim() + "%";
        return jdbcTemplate.query("SELECT * FROM t_report_definition WHERE deleted=0 AND (name LIKE ? OR description LIKE ?) ORDER BY id DESC", rowMapper, like, like);
    }

    public Long insert(ReportDefinition t) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO t_report_definition(name,description,report_type,data_source_id,template_config_json,schedule_cron,schedule_enabled,created_by_user_id,export_format,status,created_by,tenant_id) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);
            ps.setObject(1, t.getName());
            ps.setObject(2, t.getDescription());
            ps.setObject(3, t.getReportType());
            ps.setObject(4, t.getDataSourceId());
            ps.setObject(5, t.getTemplateConfigJson());
            ps.setObject(6, t.getScheduleCron());
            ps.setObject(7, t.getScheduleEnabled() == null ? 0 : t.getScheduleEnabled());
            ps.setObject(8, t.getCreatedByUserId());
            ps.setObject(9, t.getExportFormat());
            ps.setObject(10, t.getStatus());
            ps.setObject(11, t.getCreatedBy());
            if (t.getTenantId() == null) ps.setNull(12, java.sql.Types.BIGINT); else ps.setLong(12, t.getTenantId());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public int update(ReportDefinition t) {
        return jdbcTemplate.update("UPDATE t_report_definition SET name=?,description=?,report_type=?,data_source_id=?,template_config_json=?,schedule_cron=?,schedule_enabled=?,last_run_at=?,created_by_user_id=?,export_format=?,status=?,updated_by=? WHERE id=? AND deleted=0",
            t.getName(), t.getDescription(), t.getReportType(), t.getDataSourceId(), t.getTemplateConfigJson(),
            t.getScheduleCron(), t.getScheduleEnabled(), t.getLastRunAt(), t.getCreatedByUserId(),
            t.getExportFormat(), t.getStatus(), t.getUpdatedBy(), t.getId());
    }

    public int delete(Long id) {
        return jdbcTemplate.update("UPDATE t_report_definition SET deleted=1 WHERE id=?", id);
    }
}
