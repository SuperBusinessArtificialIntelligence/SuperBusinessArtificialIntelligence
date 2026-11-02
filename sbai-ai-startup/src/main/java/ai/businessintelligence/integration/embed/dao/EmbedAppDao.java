package ai.businessintelligence.integration.embed.dao;

import ai.businessintelligence.integration.embed.entity.EmbedApp;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class EmbedAppDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<EmbedApp> rowMapper = new BeanPropertyRowMapper<>(EmbedApp.class);

    public List<EmbedApp> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_embed_app", rowMapper);
    }

    public EmbedApp findById(Long id) {
        java.util.List<EmbedApp> list = jdbcTemplate.query("SELECT * FROM t_embed_app WHERE id=?", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public int insert(EmbedApp t) {
        return jdbcTemplate.update("INSERT INTO t_embed_app(name,description,dashboard_id,app_key,app_secret,allowed_domains,enabled,created_by) VALUES(?,?,?,?,?,?,?,?)",
            t.getName(), t.getDescription(), t.getDashboardId(), t.getAppKey(), t.getAppSecret(), t.getAllowedDomains(), t.getEnabled(), t.getCreatedBy());
    }

    public int update(EmbedApp t) {
        return jdbcTemplate.update("UPDATE t_embed_app SET name=?,description=?,dashboard_id=?,app_key=?,app_secret=?,allowed_domains=?,enabled=? WHERE id=?",
            t.getName(), t.getDescription(), t.getDashboardId(), t.getAppKey(), t.getAppSecret(), t.getAllowedDomains(), t.getEnabled(), t.getId());
    }

    public int delete(Long id) {
        return jdbcTemplate.update("DELETE FROM t_embed_app WHERE id=?", id);
    }

}
