package ai.businessintelligence.governance.service;

import ai.businessintelligence.governance.entity.LineageEdge;
import ai.businessintelligence.governance.dao.LineageDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class LineageDiscoveryService {
    @Autowired private LineageDao lineageDao;
    public List<LineageEdge> discover(Long datasourceId) { return java.util.Collections.emptyList(); }
}
