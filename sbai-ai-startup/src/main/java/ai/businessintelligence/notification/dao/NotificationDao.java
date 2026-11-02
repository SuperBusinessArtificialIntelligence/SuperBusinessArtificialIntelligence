package ai.businessintelligence.notification.dao;

import ai.businessintelligence.notification.entity.NotificationRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class NotificationDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<NotificationRecord> findAll() { return jdbcTemplate.query("SELECT * FROM t_notification_record ORDER BY id DESC", new BeanPropertyRowMapper<>(NotificationRecord.class)); }
    public List<NotificationRecord> findByUser(Long userId) { return jdbcTemplate.query("SELECT * FROM t_notification_record WHERE user_id=? ORDER BY id DESC", new BeanPropertyRowMapper<>(NotificationRecord.class), userId); }
    public int countUnread(Long userId) { return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM t_notification_record WHERE user_id=? AND read_flag=0", Integer.class, userId); }
    public int insert(NotificationRecord n) { return jdbcTemplate.update("INSERT INTO t_notification_record(user_id,type,title,content,channel,status) VALUES(?,?,?,?,?,?)", n.getUserId(), n.getType(), n.getTitle(), n.getContent(), n.getChannel(), n.getStatus()); }
    public int delete(Long id) { return jdbcTemplate.update("DELETE FROM t_notification_record WHERE id=?", id); }
    public int markRead(Long id, java.time.LocalDateTime readAt) {
        return jdbcTemplate.update("UPDATE t_notification_record SET read_flag=1, read_at=? WHERE id=?", readAt, id);
    }
    public int markAllRead(Long userId, java.time.LocalDateTime readAt) {
        return jdbcTemplate.update("UPDATE t_notification_record SET read_flag=1, read_at=? WHERE user_id=? AND read_flag=0", readAt, userId);
    }
}
