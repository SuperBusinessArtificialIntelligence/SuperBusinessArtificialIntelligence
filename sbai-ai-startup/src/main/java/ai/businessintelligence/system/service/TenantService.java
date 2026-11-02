package ai.businessintelligence.system.service;

import ai.businessintelligence.system.entity.Tenant;
import ai.businessintelligence.system.dao.TenantDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class TenantService {
    @Autowired private TenantDao tenantDao;
    public List<Tenant> list() { return tenantDao.findAll(); }
    public Tenant get(Long id) { return tenantDao.findById(id); }
    public Tenant create(Tenant t) { tenantDao.insert(t); return t; }
    public Tenant update(Tenant t) { tenantDao.update(t); return tenantDao.findById(t.getId()); }
    public void delete(Long id) { tenantDao.update(new Tenant(){{setId(id);setDeleted(1);}}); }
}
