package ai.businessintelligence.system.dao;

import ai.businessintelligence.system.entity.TenantUsage;
import java.util.List;

public interface TenantUsageDao {
    TenantUsage findByType(String resourceType);
    void upsert(String resourceType, long delta);
    List<TenantUsage> findAll();
}
