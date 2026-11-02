package ai.businessintelligence.ai.dao;

import ai.businessintelligence.ai.entity.AiSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class AiSessionDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<AiSession> findAll() { return jdbcTemplate.query("SELECT * FROM t_ai_agent_session WHERE deleted=0", new BeanPropertyRowMapper<>(AiSession.class)); }
    public AiSession findById(Long id) { List<AiSession> list = jdbcTemplate.query("SELECT * FROM t_ai_agent_session WHERE id=? AND deleted=0", new BeanPropertyRowMapper<>(AiSession.class), id); return list.isEmpty() ? null : list.get(0); }
    public int insert(AiSession s) { return jdbcTemplate.update("INSERT INTO t_ai_agent_session(user_id,title,agent_type,status,created_by) VALUES(?,?,?,?,?)", s.getUserId(), s.getTitle(), s.getAgentType(), s.getStatus(), s.getCreatedBy()); }
    public int update(AiSession s) { return jdbcTemplate.update("UPDATE t_ai_agent_session SET title=?,updated_by=? WHERE id=?", s.getTitle(), s.getUpdatedBy(), s.getId()); }
    public int delete(Long id) { return jdbcTemplate.update("UPDATE t_ai_agent_session SET deleted=1 WHERE id=?", id); }
}
