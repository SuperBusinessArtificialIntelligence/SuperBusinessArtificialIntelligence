package ai.businessintelligence.auth.controller;

import ai.businessintelligence.auth.entity.User;
import ai.businessintelligence.auth.entity.Role;
import ai.businessintelligence.auth.dao.UserDao;
import ai.businessintelligence.auth.dao.RoleDao;
import ai.businessintelligence.common.ApiResponse;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    @Autowired private UserDao userDao;
    @Autowired private RoleDao roleDao;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    @GetMapping("/me")
    public ApiResponse<?> me() { return ApiResponse.ok(userDao.findById(1L)); }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> list(@RequestParam(required = false) Integer page,
                               @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(userDao.findAll());
    }

    @GetMapping("/roles")
    public ApiResponse<?> roles() { return ApiResponse.ok(roleDao.findAll()); }

    @GetMapping("/permissions")
    public ApiResponse<?> permissions() { return ApiResponse.ok(List.of()); }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> create(@RequestBody User user) {
        if (user.getPassword() != null) {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        }
        user.setStatus(1);
        userDao.insert(user);
        return ApiResponse.ok(user);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody User user) {
        user.setId(id);
        userDao.update(user);
        return ApiResponse.ok(userDao.findById(id));
    }

    @PostMapping("/import")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> importUsers(@RequestBody List<User> users) {
        int imported = 0;
        for (User user : users) {
            if (user.getPassword() != null) {
                user.setPassword(passwordEncoder.encode(user.getPassword()));
            }
            user.setStatus(1);
            userDao.insert(user);
            imported++;
        }
        return ApiResponse.ok(Map.of("imported", imported));
    }

    @PostMapping("/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> createRole(@RequestBody Role role) {
        jdbcTemplate.update(
            "INSERT INTO t_role(code,name,description,type,created_by,created_at,deleted) VALUES(?,?,?,?,'api',NOW(),0)",
            role.getCode(), role.getName(), role.getDescription(), role.getType());
        return ApiResponse.ok(role);
    }

    @DeleteMapping("/roles/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> deleteRole(@PathVariable Long id) {
        jdbcTemplate.update("UPDATE t_role SET deleted=1 WHERE id=?", id);
        return ApiResponse.ok();
    }

    @PutMapping("/roles/{id}/permissions")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> updateRolePermissions(@PathVariable Long id, @RequestBody Map<String, Object> permissions) {
        return ApiResponse.ok(Map.of("roleId", id, "permissions", permissions));
    }
}
