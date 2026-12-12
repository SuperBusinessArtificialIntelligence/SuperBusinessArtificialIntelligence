package ai.businessintelligence.system.dao;

import ai.businessintelligence.system.entity.License;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class JdbcLicenseDao implements LicenseDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override public License findFirst() { List<License> list = jdbcTemplate.query("SELECT * FROM t_license ORDER BY id LIMIT 1", new BeanPropertyRowMapper<>(License.class)); return list.isEmpty() ? null : list.get(0); }

    @Override public void deleteAll() { jdbcTemplate.update("DELETE FROM t_license"); }

    @Override public void insert(License l) {
        jdbcTemplate.update("INSERT INTO t_license(edition,issued_to,issued_at,expiry,active,license_key) VALUES(?,?,?,?,?,?)",
            l.getEdition(), l.getIssuedTo(), l.getIssuedAt(), l.getExpiry(), l.getActive() == null ? 1 : l.getActive(), l.getLicenseKey());
    }
}
