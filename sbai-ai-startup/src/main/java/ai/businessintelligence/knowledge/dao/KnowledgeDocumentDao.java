package ai.businessintelligence.knowledge.dao;

import ai.businessintelligence.knowledge.entity.KnowledgeDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class KnowledgeDocumentDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<KnowledgeDocument> rowMapper = new BeanPropertyRowMapper<>(KnowledgeDocument.class);

    public List<KnowledgeDocument> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_knowledge_document WHERE deleted=0", rowMapper);
    }

    public KnowledgeDocument findById(Long id) {
        java.util.List<KnowledgeDocument> list = jdbcTemplate.query("SELECT * FROM t_knowledge_document WHERE id=? AND deleted=0", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public int insert(KnowledgeDocument t) {
        return jdbcTemplate.update("INSERT INTO t_knowledge_document(name,type,size,status,chunk_count,file_path,created_by) VALUES(?,?,?,?,?,?,?)",
            t.getName(), t.getType(), t.getSize(), t.getStatus(), t.getChunkCount(), t.getFilePath(), t.getCreatedBy());
    }

    public int update(KnowledgeDocument t) {
        return jdbcTemplate.update("UPDATE t_knowledge_document SET name=?,status=?,chunk_count=?,updated_by=? WHERE id=?",
            t.getName(), t.getStatus(), t.getChunkCount(), t.getUpdatedBy(), t.getId());
    }

    public int delete(Long id) {
        return jdbcTemplate.update("UPDATE t_knowledge_document SET deleted=1 WHERE id=?", id);
    }

}
