package ai.businessintelligence.system.service;

import ai.businessintelligence.system.entity.TenantUsage;
import ai.businessintelligence.system.dao.TenantUsageDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class TenantUsageService {
    @Autowired private TenantUsageDao tenantUsageDao;
    public List<TenantUsage> list() { return tenantUsageDao.findAll(); }
    public void increment(String resourceType, int delta) { tenantUsageDao.upsert(resourceType, delta); }
    public void decrement(String resourceType) { tenantUsageDao.upsert(resourceType, -1); }
}
