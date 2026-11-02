package ai.businessintelligence.system.service;

import ai.businessintelligence.system.entity.SystemConfig;
import ai.businessintelligence.system.dao.SystemConfigDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class SystemConfigService {
    @Autowired private SystemConfigDao systemConfigDao;
    public List<SystemConfig> list() { return systemConfigDao.findAll(); }
    public List<SystemConfig> findAll() { return systemConfigDao.findAll(); }
    public SystemConfig findByKey(String key) { return systemConfigDao.findByKey(key); }
    public SystemConfig upsert(SystemConfig c) { systemConfigDao.upsert(c); return c; }
}
