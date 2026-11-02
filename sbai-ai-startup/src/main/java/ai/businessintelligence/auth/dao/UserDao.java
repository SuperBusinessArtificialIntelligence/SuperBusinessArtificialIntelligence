package ai.businessintelligence.auth.dao;

import ai.businessintelligence.auth.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class UserDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<User> rowMapper = new BeanPropertyRowMapper<>(User.class);

    public User findByUsername(String username) {
        List<User> list = jdbcTemplate.query("SELECT * FROM t_user WHERE username=? AND deleted=0", rowMapper, username);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<User> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_user WHERE deleted=0", rowMapper);
    }

    public User findById(Long id) {
        List<User> list = jdbcTemplate.query("SELECT * FROM t_user WHERE id=? AND deleted=0", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public int insert(User t) {
        return jdbcTemplate.update("INSERT INTO t_user(username,password,display_name,email,phone,avatar,status,mfa_enabled,created_by) VALUES(?,?,?,?,?,?,?,?,?)",
            t.getUsername(), t.getPassword(), t.getDisplayName(), t.getEmail(), t.getPhone(), t.getAvatar(), t.getStatus(), t.getMfaEnabled(), t.getCreatedBy());
    }

    public int update(User t) {
        return jdbcTemplate.update("UPDATE t_user SET display_name=?,email=?,phone=?,avatar=?,status=?,updated_by=? WHERE id=?",
            t.getDisplayName(), t.getEmail(), t.getPhone(), t.getAvatar(), t.getStatus(), t.getUpdatedBy(), t.getId());
    }

    public int delete(Long id) {
        return jdbcTemplate.update("UPDATE t_user SET deleted=1 WHERE id=?", id);
    }

}
