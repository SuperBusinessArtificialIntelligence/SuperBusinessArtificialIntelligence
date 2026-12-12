package ai.businessintelligence.integration.embed.dao;

import ai.businessintelligence.integration.embed.entity.EmbedApp;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class EmbedAppDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<EmbedApp> rowMapper = new BeanPropertyRowMapper<>(EmbedApp.class);

    public List<EmbedApp> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_embed_app ORDER BY id DESC", rowMapper);
    }

    public EmbedApp findById(Long id) {
        List<EmbedApp> list = jdbcTemplate.query("SELECT * FROM t_embed_app WHERE id=?", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public EmbedApp findByAppKey(String appKey) {
        List<EmbedApp> list = jdbcTemplate.query("SELECT * FROM t_embed_app WHERE app_key=?", rowMapper, appKey);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<EmbedApp> findEnabledByDashboardId(Long dashboardId) {
        return jdbcTemplate.query(
            "SELECT * FROM t_embed_app WHERE dashboard_id=? AND enabled=1 ORDER BY id LIMIT 1", rowMapper, dashboardId);
    }

    public Long insert(EmbedApp t) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var ps = connection.prepareStatement(
                "INSERT INTO t_embed_app(name,description,dashboard_id,app_key,app_secret,allowed_domains,enabled,created_by) VALUES(?,?,?,?,?,?,?,?)",
                java.sql.Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, t.getName());
            ps.setString(2, t.getDescription());
            if (t.getDashboardId() == null) ps.setObject(3, null); else ps.setLong(3, t.getDashboardId());
            ps.setString(4, t.getAppKey());
            ps.setString(5, t.getAppSecret());
            ps.setString(6, t.getAllowedDomains());
            ps.setInt(7, t.getEnabled() == null ? 1 : t.getEnabled());
            ps.setString(8, t.getCreatedBy());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public int update(EmbedApp t) {
        return jdbcTemplate.update(
            "UPDATE t_embed_app SET name=?,description=?,dashboard_id=?,app_key=?,app_secret=?,allowed_domains=?,enabled=? WHERE id=?",
            t.getName(), t.getDescription(), t.getDashboardId(), t.getAppKey(), t.getAppSecret(),
            t.getAllowedDomains(), t.getEnabled() == null ? 1 : t.getEnabled(), t.getId());
    }

    public int delete(Long id) {
        return jdbcTemplate.update("DELETE FROM t_embed_app WHERE id=?", id);
    }
}
