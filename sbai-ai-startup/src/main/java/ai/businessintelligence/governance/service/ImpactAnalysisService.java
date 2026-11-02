package ai.businessintelligence.governance.service;

import ai.businessintelligence.governance.dao.LineageDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.Map;

@Service
public class ImpactAnalysisService {
    @Autowired private LineageDao lineageDao;
    public Map<String,Object> analyze(Long tableId) { Map<String,Object> result = new HashMap<>(); result.put("upstream", lineageDao.findByTableId(tableId)); return result; }
}
