package ai.businessintelligence.report.dao;

import ai.businessintelligence.report.entity.ReportTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class ReportTemplateDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<ReportTemplate> findAll() { return jdbcTemplate.query("SELECT * FROM t_report_template WHERE deleted=0", new BeanPropertyRowMapper<>(ReportTemplate.class)); }
    public ReportTemplate findById(Long id) { List<ReportTemplate> list = jdbcTemplate.query("SELECT * FROM t_report_template WHERE id=? AND deleted=0", new BeanPropertyRowMapper<>(ReportTemplate.class), id); return list.isEmpty() ? null : list.get(0); }
    public int insert(ReportTemplate t) { return jdbcTemplate.update("INSERT INTO t_report_template(category,name_key,name,content_html,style_template,page_size,orientation,is_system,created_by) VALUES(?,?,?,?,?,?,?,?,?)", t.getCategory(), t.getNameKey(), t.getName(), t.getContentHtml(), t.getStyleTemplate(), t.getPageSize(), t.getOrientation(), t.getIsSystem(), t.getCreatedBy()); }
    public int delete(Long id) { return jdbcTemplate.update("UPDATE t_report_template SET deleted=1 WHERE id=?", id); }
}
