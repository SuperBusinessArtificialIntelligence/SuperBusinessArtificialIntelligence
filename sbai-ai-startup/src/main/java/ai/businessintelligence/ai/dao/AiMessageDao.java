package ai.businessintelligence.ai.dao;

import ai.businessintelligence.ai.entity.AiMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class AiMessageDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<AiMessage> findBySessionId(Long sessionId) { return jdbcTemplate.query("SELECT * FROM t_ai_agent_message WHERE session_id=? ORDER BY id", new BeanPropertyRowMapper<>(AiMessage.class), sessionId); }
    public int insert(AiMessage m) { return jdbcTemplate.update("INSERT INTO t_ai_agent_message(session_id,role,message_type,content,metadata_json,tokens_used) VALUES(?,?,?,?,?,?)", m.getSessionId(), m.getRole(), m.getMessageType(), m.getContent(), m.getMetadataJson(), m.getTokensUsed()); }
}
