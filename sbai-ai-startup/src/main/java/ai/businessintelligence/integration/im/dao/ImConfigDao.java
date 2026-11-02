package ai.businessintelligence.integration.im.dao;

import ai.businessintelligence.integration.im.entity.ImConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class ImConfigDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<ImConfig> list() { return jdbcTemplate.query("SELECT * FROM t_im_config", new BeanPropertyRowMapper<>(ImConfig.class)); }
    public List<ImConfig> findAll() { return jdbcTemplate.query("SELECT * FROM t_im_config", new BeanPropertyRowMapper<>(ImConfig.class)); }
    public ImConfig findByPlatform(String platform) { List<ImConfig> list = jdbcTemplate.query("SELECT * FROM t_im_config WHERE platform=?", new BeanPropertyRowMapper<>(ImConfig.class), platform); return list.isEmpty() ? null : list.get(0); }
    public int insert(ImConfig c) { return jdbcTemplate.update("INSERT INTO t_im_config(platform,webhook_url,secret,enabled,created_by) VALUES(?,?,?,?,?)", c.getPlatform(), c.getWebhookUrl(), c.getSecret(), c.getEnabled(), c.getCreatedBy()); }
    public int update(ImConfig c) { return jdbcTemplate.update("UPDATE t_im_config SET webhook_url=?,secret=?,enabled=? WHERE platform=?", c.getWebhookUrl(), c.getSecret(), c.getEnabled(), c.getPlatform()); }
}
