package ai.businessintelligence.monitor.dao;

import ai.businessintelligence.monitor.entity.AuditLog;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class AuditLogDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<AuditLog> findPage(int offset, int limit) { return jdbcTemplate.query("SELECT * FROM t_monitor_audit_log ORDER BY id DESC LIMIT ? OFFSET ?", new BeanPropertyRowMapper<>(AuditLog.class), limit, offset); }
    public int countAll() { return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM t_monitor_audit_log", Integer.class); }
    public int insert(AuditLog l) { return jdbcTemplate.update("INSERT INTO t_monitor_audit_log(user_id,username,action,resource_type,resource_id,detail_json,client_ip,user_agent,duration,status) VALUES(?,?,?,?,?,?,?,?,?,?)", l.getUserId(), l.getUsername(), l.getAction(), l.getResourceType(), l.getResourceId(), l.getDetailJson(), l.getClientIp(), l.getUserAgent(), l.getDuration(), l.getStatus()); }
}
