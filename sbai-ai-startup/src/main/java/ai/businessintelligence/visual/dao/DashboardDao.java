package ai.businessintelligence.visual.dao;

import ai.businessintelligence.visual.entity.Dashboard;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class DashboardDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<Dashboard> rowMapper = new BeanPropertyRowMapper<>(Dashboard.class);

    public List<Dashboard> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_visual_dashboard WHERE deleted=0", rowMapper);
    }

    public Dashboard findById(Long id) {
        List<Dashboard> list = jdbcTemplate.query("SELECT * FROM t_visual_dashboard WHERE id=? AND deleted=0", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Dashboard> search(String keyword) {
        return jdbcTemplate.query("SELECT * FROM t_visual_dashboard WHERE deleted=0 AND (name LIKE ? OR description LIKE ? OR tags LIKE ?)", rowMapper, "%" + keyword + "%", "%" + keyword + "%", "%" + keyword + "%");
    }

    public Long insert(Dashboard t) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO t_visual_dashboard(name,description,layout_json,auto_refresh_seconds,share_status,tags,thumbnail_url,created_by,tenant_id) VALUES(?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);
            ps.setObject(1, t.getName());
            ps.setObject(2, t.getDescription());
            ps.setObject(3, t.getLayoutJson());
            ps.setObject(4, t.getAutoRefreshSeconds());
            ps.setObject(5, t.getShareStatus());
            ps.setObject(6, t.getTags());
            ps.setObject(7, t.getThumbnailUrl());
            ps.setObject(8, t.getCreatedBy());
            if (t.getTenantId() == null) ps.setNull(9, java.sql.Types.BIGINT); else ps.setLong(9, t.getTenantId());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public int update(Dashboard t) {
        return jdbcTemplate.update("UPDATE t_visual_dashboard SET name=?,description=?,layout_json=?,auto_refresh_seconds=?,share_status=?,tags=?,thumbnail_url=?,updated_by=? WHERE id=?",
            t.getName(), t.getDescription(), t.getLayoutJson(), t.getAutoRefreshSeconds(), t.getShareStatus(), t.getTags(), t.getThumbnailUrl(), t.getUpdatedBy(), t.getId());
    }

    public int delete(Long id) {
        return jdbcTemplate.update("UPDATE t_visual_dashboard SET deleted=1 WHERE id=?", id);
    }

}
