package ai.businessintelligence.ai.dao;

import ai.businessintelligence.ai.entity.AiModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class AiModelDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<AiModel> findAll() { return jdbcTemplate.query("SELECT * FROM t_ai_model", new BeanPropertyRowMapper<>(AiModel.class)); }
    public AiModel findById(Long id) { List<AiModel> list = jdbcTemplate.query("SELECT * FROM t_ai_model WHERE id=?", new BeanPropertyRowMapper<>(AiModel.class), id); return list.isEmpty() ? null : list.get(0); }
    public int insert(AiModel m) { return jdbcTemplate.update("INSERT INTO t_ai_model(name,provider,model_type,endpoint,api_key,max_tokens,temperature,enabled) VALUES(?,?,?,?,?,?,?,?)", m.getName(), m.getProvider(), m.getModelType(), m.getEndpoint(), m.getApiKey(), m.getMaxTokens(), m.getTemperature(), m.getEnabled()); }
    public int update(AiModel m) { return jdbcTemplate.update("UPDATE t_ai_model SET name=?,provider=?,model_type=?,endpoint=?,api_key=?,max_tokens=?,temperature=?,enabled=? WHERE id=?", m.getName(), m.getProvider(), m.getModelType(), m.getEndpoint(), m.getApiKey(), m.getMaxTokens(), m.getTemperature(), m.getEnabled(), m.getId()); }
    public int delete(Long id) { return jdbcTemplate.update("DELETE FROM t_ai_model WHERE id=?", id); }
}
