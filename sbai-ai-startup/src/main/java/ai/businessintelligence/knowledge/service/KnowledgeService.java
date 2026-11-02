package ai.businessintelligence.knowledge.service;

import ai.businessintelligence.knowledge.entity.KnowledgeDocument;
import ai.businessintelligence.knowledge.entity.SearchResult;
import ai.businessintelligence.knowledge.dao.KnowledgeDocumentDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.Collections;
import java.util.List;

@Service
public class KnowledgeService {
    @Autowired private KnowledgeDocumentDao documentDao;
    public KnowledgeDocument upload(KnowledgeDocument doc) { documentDao.insert(doc); return doc; }
    public List<KnowledgeDocument> list() { return documentDao.findAll(); }
    public List<KnowledgeDocument> listDocuments() { return documentDao.findAll(); }
    public void delete(Long id) { documentDao.delete(id); }
    public void reindex(Long id) {}
    public List<SearchResult> search(String query) { return Collections.emptyList(); }
    public Object getSettings() { return new Object(); }
    public void updateSettings(Object s) {}
}
