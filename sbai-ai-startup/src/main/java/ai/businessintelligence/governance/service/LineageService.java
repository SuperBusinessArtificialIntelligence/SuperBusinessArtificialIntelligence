package ai.businessintelligence.governance.service;

import ai.businessintelligence.governance.entity.LineageEdge;
import ai.businessintelligence.governance.dao.LineageDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class LineageService {
    @Autowired private LineageDao lineageDao;
    public List<LineageEdge> list() { return lineageDao.findAll(); }
    public List<LineageEdge> getLineage(Long tableId) { return lineageDao.findByTableId(tableId); }
    public List<LineageEdge> getUpstream(Long tableId) { return lineageDao.findByTableId(tableId); }
    public List<LineageEdge> getDownstream(Long tableId) { return lineageDao.findByTableId(tableId); }
}
