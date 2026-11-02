package ai.businessintelligence.ai.dao;

import ai.businessintelligence.ai.entity.AiEmbedding;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class AiEmbeddingDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<AiEmbedding> findBySourceType(String sourceType, Long sourceId) { return jdbcTemplate.query("SELECT * FROM t_ai_embedding WHERE source_type=? AND source_id=?", new BeanPropertyRowMapper<>(AiEmbedding.class), sourceType, sourceId); }
    public int insert(AiEmbedding e) { return jdbcTemplate.update("INSERT INTO t_ai_embedding(source_type,source_id,content,embedding) VALUES(?,?,?,?)", e.getSourceType(), e.getSourceId(), e.getContent(), e.getEmbedding()); }
    public int deleteBySource(String sourceType, Long sourceId) { return jdbcTemplate.update("DELETE FROM t_ai_embedding WHERE source_type=? AND source_id=?", sourceType, sourceId); }
}
