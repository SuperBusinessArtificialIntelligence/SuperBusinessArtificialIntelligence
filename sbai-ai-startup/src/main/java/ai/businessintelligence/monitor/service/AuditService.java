package ai.businessintelligence.monitor.service;

import ai.businessintelligence.monitor.entity.AuditLog;
import ai.businessintelligence.monitor.dao.AuditLogDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class AuditService {
    @Autowired private AuditLogDao auditLogDao;
    public List<AuditLog> list() { return auditLogDao.findPage(0, 100); }
    public List<AuditLog> list(int page, int size) { return auditLogDao.findPage((page-1)*size, size); }
    public int getStats() { return auditLogDao.countAll(); }
    public void insert(AuditLog l) { auditLogDao.insert(l); }
}
