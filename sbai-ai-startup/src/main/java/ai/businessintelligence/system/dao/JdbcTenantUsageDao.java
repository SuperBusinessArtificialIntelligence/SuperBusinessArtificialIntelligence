package ai.businessintelligence.system.dao;

import ai.businessintelligence.system.entity.TenantUsage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class JdbcTenantUsageDao implements TenantUsageDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override public TenantUsage findByType(String resourceType) { List<TenantUsage> list = jdbcTemplate.query("SELECT * FROM t_tenant_usage WHERE resource_type=?", new BeanPropertyRowMapper<>(TenantUsage.class), resourceType); return list.isEmpty() ? null : list.get(0); }
    @Override public void upsert(String resourceType, long delta) { int u = jdbcTemplate.update("UPDATE t_tenant_usage SET used=used+?, updated_at=NOW() WHERE resource_type=?", delta, resourceType); if (u == 0) jdbcTemplate.update("INSERT INTO t_tenant_usage(resource_type, used, updated_at) VALUES(?,?,NOW())", resourceType, delta); }
    @Override public List<TenantUsage> findAll() { return jdbcTemplate.query("SELECT * FROM t_tenant_usage", new BeanPropertyRowMapper<>(TenantUsage.class)); }
}
