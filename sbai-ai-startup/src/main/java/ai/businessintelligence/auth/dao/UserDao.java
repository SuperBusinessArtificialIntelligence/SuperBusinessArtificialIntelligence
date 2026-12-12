package ai.businessintelligence.auth.dao;

import ai.businessintelligence.auth.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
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

    public Long insert(User t) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                "INSERT INTO t_user(username,password,display_name,email,phone,avatar,status,mfa_enabled,created_by,tenant_id) VALUES(?,?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, t.getUsername());
            ps.setString(2, t.getPassword());
            ps.setString(3, t.getDisplayName());
            ps.setString(4, t.getEmail());
            ps.setString(5, t.getPhone());
            ps.setString(6, t.getAvatar());
            ps.setInt(7, t.getStatus() == null ? 1 : t.getStatus());
            if (t.getMfaEnabled() == null) {
                ps.setNull(8, Types.INTEGER);
            } else {
                ps.setInt(8, t.getMfaEnabled());
            }
            ps.setString(9, t.getCreatedBy());
            if (t.getTenantId() == null) {
                ps.setLong(10, 1L); // 默认租户
            } else {
                ps.setLong(10, t.getTenantId());
            }
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key != null) {
            t.setId(key.longValue());
        }
        return t.getId();
    }

    public int update(User t) {
        return jdbcTemplate.update("UPDATE t_user SET display_name=?,email=?,phone=?,avatar=?,status=?,updated_by=? WHERE id=?",
            t.getDisplayName(), t.getEmail(), t.getPhone(), t.getAvatar(), t.getStatus(), t.getUpdatedBy(), t.getId());
    }

    public int delete(Long id) {
        return jdbcTemplate.update("UPDATE t_user SET deleted=1 WHERE id=?", id);
    }

    /** 记录登录失败次数（防爆破计数） */
    public int updateLoginFailCount(Long id, int count) {
        return jdbcTemplate.update("UPDATE t_user SET login_fail_count=? WHERE id=?", count, id);
    }

    /** 达到失败阈值后锁定账号至截止时间 */
    public int lock(Long id, LocalDateTime until) {
        return jdbcTemplate.update("UPDATE t_user SET locked_until=? WHERE id=?", until == null ? null : Timestamp.valueOf(until), id);
    }

    /** 登录成功：清零失败计数、解除锁定并记录最后登录时间 */
    public int recordLoginSuccess(Long id) {
        return jdbcTemplate.update("UPDATE t_user SET login_fail_count=0, locked_until=NULL, last_login_at=NOW() WHERE id=?", id);
    }

    /** 注册用户赋予默认角色（角色不存在时静默跳过：INSERT...SELECT 无匹配行） */
    public int assignDefaultRole(Long userId, String roleCode) {
        return jdbcTemplate.update(
            "INSERT INTO t_user_role(user_id, role_id) SELECT ?, id FROM t_role WHERE code=? AND deleted=0",
            userId, roleCode);
    }

}
