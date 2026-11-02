package ai.businessintelligence.notification.dao;

import ai.businessintelligence.notification.entity.NotificationTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class NotificationTemplateDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<NotificationTemplate> findAll() { return jdbcTemplate.query("SELECT * FROM t_notification_template WHERE deleted=0", new BeanPropertyRowMapper<>(NotificationTemplate.class)); }
    public NotificationTemplate findByCode(String code) { List<NotificationTemplate> list = jdbcTemplate.query("SELECT * FROM t_notification_template WHERE code=? AND deleted=0", new BeanPropertyRowMapper<>(NotificationTemplate.class), code); return list.isEmpty() ? null : list.get(0); }
}
