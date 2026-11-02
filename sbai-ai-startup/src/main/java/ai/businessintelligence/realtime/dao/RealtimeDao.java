package ai.businessintelligence.realtime.dao;

import ai.businessintelligence.realtime.entity.RealtimeSubscription;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class RealtimeDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<RealtimeSubscription> findAll() { return jdbcTemplate.query("SELECT * FROM t_realtime_subscription", new BeanPropertyRowMapper<>(RealtimeSubscription.class)); }
    public int insert(RealtimeSubscription s) { return jdbcTemplate.update("INSERT INTO t_realtime_subscription(user_id,datasource_id,topic,status) VALUES(?,?,?,?)", s.getUserId(), s.getDatasourceId(), s.getTopic(), s.getStatus()); }
    public int delete(Long id) { return jdbcTemplate.update("DELETE FROM t_realtime_subscription WHERE id=?", id); }
    public RealtimeSubscription findById(Long id) { List<RealtimeSubscription> list = jdbcTemplate.query("SELECT * FROM t_realtime_subscription WHERE id=?", new BeanPropertyRowMapper<>(RealtimeSubscription.class), id); return list.isEmpty() ? null : list.get(0); }
}
