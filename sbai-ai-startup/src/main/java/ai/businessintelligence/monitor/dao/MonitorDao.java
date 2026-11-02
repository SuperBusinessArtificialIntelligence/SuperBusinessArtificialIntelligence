package ai.businessintelligence.monitor.dao;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.HashMap;
import java.util.Map;

@Repository
public class MonitorDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public Map<String,Object> getHealth() { Map<String,Object> h = new HashMap<>(); h.put("status", "UP"); return h; }
}
