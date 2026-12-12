package ai.businessintelligence.visual.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.businessintelligence.auth.dao.UserDao;
import ai.businessintelligence.visual.dao.DashboardAclDao;
import ai.businessintelligence.visual.dao.DashboardDao;
import ai.businessintelligence.visual.entity.Dashboard;
import ai.businessintelligence.visual.entity.DashboardAcl;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

class DashboardAccessServiceTest {

    private static final String JDBC_URL = "jdbc:h2:mem:acltest;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=FALSE";

    private DashboardAccessService service;
    private DashboardAclDao aclDao;
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(JDBC_URL, "sa", "");
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS t_visual_dashboard ("
            + "id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(255), description VARCHAR(512), "
            + "layout_json CLOB, auto_refresh_seconds INT, share_status INT, tags VARCHAR(255), "
            + "thumbnail_url VARCHAR(255), created_by VARCHAR(64), created_at TIMESTAMP, "
            + "updated_by VARCHAR(64), updated_at TIMESTAMP, deleted INT DEFAULT 0)");
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS t_visual_dashboard_acl ("
            + "id BIGINT AUTO_INCREMENT PRIMARY KEY, dashboard_id BIGINT, role_code VARCHAR(64), "
            + "user_id BIGINT, effect VARCHAR(16), created_by VARCHAR(64), created_at TIMESTAMP)");
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS t_user ("
            + "id BIGINT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(128), deleted INT DEFAULT 0)");
        jdbcTemplate.update("DELETE FROM t_visual_dashboard_acl");
        jdbcTemplate.update("DELETE FROM t_visual_dashboard");
        jdbcTemplate.update("DELETE FROM t_user");

        jdbcTemplate.update("INSERT INTO t_user(id, username, deleted) VALUES (1, 'admin', 0), (2, 'owner', 0), (3, 'guest', 0)");
        jdbcTemplate.update("INSERT INTO t_visual_dashboard(id, name, created_by, share_status, deleted) VALUES (10, 'D1', 'owner', 0, 0)");

        DashboardDao dashboardDao = new DashboardDao();
        ReflectionTestUtils.setField(dashboardDao, "jdbcTemplate", jdbcTemplate);
        ReflectionTestUtils.setField(aclDao = new DashboardAclDao(), "jdbcTemplate", jdbcTemplate);
        UserDao userDao = new UserDao();
        ReflectionTestUtils.setField(userDao, "jdbcTemplate", jdbcTemplate);

        service = new DashboardAccessService();
        ReflectionTestUtils.setField(service, "dashboardDao", dashboardDao);
        ReflectionTestUtils.setField(service, "dashboardAclDao", aclDao);
        ReflectionTestUtils.setField(service, "userDao", userDao);
    }

    @AfterEach
    void clearAuth() {
        SecurityContextHolder.clearContext();
    }

    private void login(Long userId, String... roles) {
        var authorities = java.util.Arrays.stream(roles).map(SimpleGrantedAuthority::new).toList();
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(userId, "n/a", authorities));
    }

    @Test
    @DisplayName("创建者可查看与编辑自己的看板")
    void ownerHasFullAccess() {
        login(2L, "ROLE_VIEWER");
        assertThatCode(() -> service.assertCanView(10L)).doesNotThrowAnyException();
        assertThatCode(() -> service.assertCanEdit(10L)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("无关用户：未分享时拒绝查看，分享后可看不可编辑")
    void shareOnlyGrantsView() {
        login(3L, "ROLE_VIEWER");
        assertThatThrownBy(() -> service.assertCanView(10L))
            .isInstanceOf(SecurityException.class)
            .hasMessageContaining("无权访问");

        jdbcTemplate.update("UPDATE t_visual_dashboard SET share_status=1 WHERE id=10");
        assertThatCode(() -> service.assertCanView(10L)).doesNotThrowAnyException();
        assertThatThrownBy(() -> service.assertCanEdit(10L))
            .isInstanceOf(SecurityException.class)
            .hasMessageContaining("无权编辑");
    }

    @Test
    @DisplayName("ACL：EDIT 授权可编辑，VIEW 授权仅可查看")
    void aclGrantsScopedAccess() {
        login(3L, "ROLE_VIEWER");
        DashboardAcl edit = new DashboardAcl();
        edit.setDashboardId(10L);
        edit.setUserId(3L);
        edit.setEffect(DashboardAcl.EFFECT_EDIT);
        aclDao.insert(edit);

        assertThatCode(() -> service.assertCanView(10L)).doesNotThrowAnyException();
        assertThatCode(() -> service.assertCanEdit(10L)).doesNotThrowAnyException();

        jdbcTemplate.update("DELETE FROM t_visual_dashboard_acl WHERE dashboard_id=10");
        DashboardAcl view = new DashboardAcl();
        view.setDashboardId(10L);
        view.setRoleCode("ROLE_VIEWER");
        view.setEffect(DashboardAcl.EFFECT_VIEW);
        aclDao.insert(view);

        assertThatCode(() -> service.assertCanView(10L)).doesNotThrowAnyException();
        assertThatThrownBy(() -> service.assertCanEdit(10L)).isInstanceOf(SecurityException.class);
    }

    @Test
    @DisplayName("管理员不受限制")
    void adminBypasses() {
        login(1L, "ROLE_ADMIN");
        assertThatCode(() -> service.assertCanView(10L)).doesNotThrowAnyException();
        assertThatCode(() -> service.assertCanEdit(10L)).doesNotThrowAnyException();
    }
}
