package ai.businessintelligence.auth.dao;

import ai.businessintelligence.auth.entity.Role;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class RoleDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<Role> rowMapper = new BeanPropertyRowMapper<>(Role.class);

    public List<Role> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_role WHERE deleted=0", rowMapper);
    }

    public List<Role> findByUserId(Long userId) {
        return jdbcTemplate.query("SELECT r.* FROM t_role r JOIN t_user_role ur ON r.id=ur.role_id WHERE ur.user_id=? AND r.deleted=0", rowMapper, userId);
    }

    public Role findById(Long id) {
        java.util.List<Role> list = jdbcTemplate.query("SELECT * FROM t_role WHERE id=? AND deleted=0", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

}
