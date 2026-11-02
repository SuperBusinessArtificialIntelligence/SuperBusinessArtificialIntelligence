package ai.businessintelligence.report.dao;

import ai.businessintelligence.report.entity.ReportSubscription;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ReportSubscriptionDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final BeanPropertyRowMapper<ReportSubscription> mapper = new BeanPropertyRowMapper<>(ReportSubscription.class);

    public List<ReportSubscription> findByReportId(Long reportId) {
        return jdbcTemplate.query(
            "SELECT * FROM t_report_subscription WHERE report_id=? AND enabled=1", mapper, reportId);
    }

    public List<ReportSubscription> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_report_subscription WHERE enabled=1", mapper);
    }

    public ReportSubscription findByReportAndUser(Long reportId, Long userId) {
        List<ReportSubscription> list = jdbcTemplate.query(
            "SELECT * FROM t_report_subscription WHERE report_id=? AND user_id=? AND enabled=1",
            mapper, reportId, userId);
        return list.isEmpty() ? null : list.get(0);
    }

    public int insert(ReportSubscription s) {
        return jdbcTemplate.update(
            "INSERT INTO t_report_subscription(report_id,user_id,channel,enabled) VALUES(?,?,?,?)",
            s.getReportId(), s.getUserId(), s.getChannel(), s.getEnabled() == null ? 1 : s.getEnabled());
    }

    public int disable(Long reportId, Long userId) {
        return jdbcTemplate.update(
            "UPDATE t_report_subscription SET enabled=0 WHERE report_id=? AND user_id=?",
            reportId, userId);
    }
}
