package ai.businessintelligence.governance.service;

import ai.businessintelligence.governance.entity.MetadataTable;
import ai.businessintelligence.governance.entity.MetadataColumn;
import ai.businessintelligence.governance.dao.MetadataDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class MetadataService {
    @Autowired private MetadataDao metadataDao;
    public List<MetadataTable> list() { return metadataDao.findAll(); }
    public MetadataTable getById(Long id) { return metadataDao.findById(id); }
    public List<MetadataTable> search(String keyword) { return metadataDao.search(keyword); }
    public void sync(Long id) { metadataDao.updateSyncStatus(id, 1); }
    public List<MetadataColumn> getColumns(Long tableId) { return metadataDao.findColumnsByTableId(tableId); }
}
