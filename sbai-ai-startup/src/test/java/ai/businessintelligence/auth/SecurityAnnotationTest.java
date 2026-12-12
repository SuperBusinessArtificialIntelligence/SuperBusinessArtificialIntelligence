package ai.businessintelligence.auth;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

import ai.businessintelligence.ai.controller.AiModelController;
import ai.businessintelligence.auth.controller.UserController;
import ai.businessintelligence.datasource.controller.DataSourceController;
import ai.businessintelligence.integration.embed.controller.EmbedController;
import ai.businessintelligence.monitor.controller.AuditController;
import ai.businessintelligence.monitor.controller.CacheController;
import ai.businessintelligence.system.controller.ConfigController;
import ai.businessintelligence.system.controller.LicenseController;
import ai.businessintelligence.system.controller.TenantController;
import ai.businessintelligence.system.controller.TenantUsageController;
import ai.businessintelligence.visual.controller.DashboardController;

/**
 * 接口级 RBAC 回归：敏感端点必须带 @PreAuthorize（hasRole('ADMIN')），
 * 防止后续新增/重构时权限注解被悄悄移除（原"全仓 0 个 @PreAuthorize"缺口的回归防线）。
 */
class SecurityAnnotationTest {

    @Test
    @DisplayName("用户管理：列表/新增/导入/更新/角色管理必须 ADMIN")
    void userManagementIsProtected() {
        assertAdmin(UserController.class, "list", "create", "importUsers", "update",
                "createRole", "deleteRole", "updateRolePermissions");
        // /users/me、/users/roles、/users/permissions 保持普通登录用户可用（不强制 ADMIN）
        assertNoPreAuthorize(UserController.class, "me", "roles", "permissions");
    }

    @Test
    @DisplayName("系统域（租户/用量/许可/系统配置）与审计：类级 ADMIN")
    void systemDomainIsProtected() {
        for (Class<?> controller : List.of(TenantController.class, TenantUsageController.class,
                LicenseController.class, ConfigController.class, AuditController.class, AiModelController.class)) {
            PreAuthorize annotation = controller.getAnnotation(PreAuthorize.class);
            assertThat(annotation).as(controller.getSimpleName() + " 缺少类级 @PreAuthorize").isNotNull();
            assertThat(annotation.value()).isEqualTo("hasRole('ADMIN')");
        }
    }

    @Test
    @DisplayName("数据源变更（创建/更新/删除/测试连接）与访问规则管理：必须 ADMIN")
    void datasourceMutationsAreProtected() {
        assertAdmin(DataSourceController.class, "create", "update", "delete", "test",
                "listAcl", "addAcl", "deleteAcl");
        // 查询/元数据浏览保持登录用户可用
        assertNoPreAuthorize(DataSourceController.class, "list", "get", "query", "queryById");
    }

    @Test
    @DisplayName("嵌入应用管理必须 ADMIN；token 签发/校验保持登录用户可用")
    void embedAppManagementIsProtected() {
        assertAdmin(EmbedController.class, "listApps", "createApp", "updateApp",
                "deleteApp", "generateCode", "sdkSnippet");
        assertNoPreAuthorize(EmbedController.class, "generateToken", "validate");
    }

    @Test
    @DisplayName("缓存管理（status/flush）必须 ADMIN")
    void cacheManagementIsProtected() {
        assertAdmin(CacheController.class, "status", "flush");
    }

    @Test
    @DisplayName("看板 ACL 管理与 License 导入必须 ADMIN")
    void dashboardAclAndLicenseImportAreProtected() {
        assertAdmin(DashboardController.class, "listAcl", "addAcl", "deleteAcl");
        assertAdmin(LicenseController.class, "importLicense");
        // 看板业务操作走资源级 ACL 校验（assertCanView/Edit），不强制 ADMIN
        assertNoPreAuthorize(DashboardController.class, "list", "get", "charts", "create", "update", "delete");
    }

    /** 断言每个指定方法都存在且带 hasRole('ADMIN') 注解（方法不存在也判失败，防改名漂移） */
    private static void assertAdmin(Class<?> controller, String... names) {
        for (String name : names) {
            Method method = find(controller, name);
            assertThat(method).as(controller.getSimpleName() + "." + name + " 不存在").isNotNull();
            PreAuthorize annotation = method.getAnnotation(PreAuthorize.class);
            assertThat(annotation)
                .as(controller.getSimpleName() + "." + name + " 缺少 @PreAuthorize")
                .isNotNull();
            assertThat(annotation.value()).isEqualTo("hasRole('ADMIN')");
        }
    }

    private static void assertNoPreAuthorize(Class<?> controller, String... names) {
        for (String name : names) {
            Method method = find(controller, name);
            if (method != null) {
                assertThat(method.isAnnotationPresent(PreAuthorize.class))
                    .as(controller.getSimpleName() + "." + name + " 不应强制 ADMIN")
                    .isFalse();
            }
        }
    }

    private static Method find(Class<?> controller, String name) {
        for (Method method : controller.getDeclaredMethods()) {
            if (method.getName().equals(name)) {
                return method;
            }
        }
        return null;
    }
}
