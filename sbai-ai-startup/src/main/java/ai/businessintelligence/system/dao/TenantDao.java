package ai.businessintelligence.system.dao;

import ai.businessintelligence.system.entity.Tenant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class TenantDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<Tenant> rowMapper = new BeanPropertyRowMapper<>(Tenant.class);

    public List<Tenant> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_tenant WHERE deleted=0", rowMapper);
    }

    public Tenant findById(Long id) {
        java.util.List<Tenant> list = jdbcTemplate.query("SELECT * FROM t_tenant WHERE id=? AND deleted=0", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public int insert(Tenant t) {
        return jdbcTemplate.update("INSERT INTO t_tenant(tenant_code,tenant_name,package_id,status,max_users,max_datasources,max_storage_gb,contact_name,contact_phone,contact_email,created_by) VALUES(?,?,?,?,?,?,?,?,?,?,?)",
            t.getTenantCode(), t.getTenantName(), t.getPackageId(), t.getStatus(), t.getMaxUsers(), t.getMaxDatasources(), t.getMaxStorageGb(), t.getContactName(), t.getContactPhone(), t.getContactEmail(), t.getCreatedBy());
    }

    public int update(Tenant t) {
        return jdbcTemplate.update("UPDATE t_tenant SET tenant_name=?,package_id=?,status=?,max_users=?,max_datasources=?,max_storage_gb=?,contact_name=?,contact_phone=?,contact_email=?,updated_by=? WHERE id=?",
            t.getTenantName(), t.getPackageId(), t.getStatus(), t.getMaxUsers(), t.getMaxDatasources(), t.getMaxStorageGb(), t.getContactName(), t.getContactPhone(), t.getContactEmail(), t.getUpdatedBy(), t.getId());
    }

    public int delete(Long id) {
        return jdbcTemplate.update("UPDATE t_tenant SET deleted=1 WHERE id=?", id);
    }

}
