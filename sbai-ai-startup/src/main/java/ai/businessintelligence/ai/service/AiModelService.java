package ai.businessintelligence.ai.service;

import ai.businessintelligence.ai.entity.AiModel;
import ai.businessintelligence.ai.dao.AiModelDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class AiModelService {
    @Autowired private AiModelDao aiModelDao;
    public List<AiModel> list() { return aiModelDao.findAll(); }
    public AiModel create(AiModel m) { aiModelDao.insert(m); return m; }
    public AiModel update(AiModel m) { aiModelDao.update(m); return m; }
    public void delete(Long id) { aiModelDao.delete(id); }
}
