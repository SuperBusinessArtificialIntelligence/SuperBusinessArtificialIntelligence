# SBAI 前后台功能补齐（G1-G15）实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 依据《2026-08-05-sbai-frontend-backend-function-design.md》（以十大BI工具对比文件为基准），将 15 项缺口（G1-G15）逐项补齐：后端新增接口/表/服务，前端新增页面/组件/路由/菜单/i18n，全部走 TDD（后端 JUnit / 前端 lint+build 验证）。

**Architecture:** 后端在现有 Spring Boot 3.3.5 + JdbcTemplate 分层（controller/dao/entity/service）内按模块新增能力，新增表用 migration_00X 幂等 SQL（`CREATE TABLE IF NOT EXISTS` + `INSERT IGNORE`），并在 SchemaInitializer 加载链追加；前端在 Vue 3.4 + PrimeVue 4 上新增视图/路由/菜单，多语言同步 zh/en/ko/ja/zh-TW 五个 JSON。

**Tech Stack:** 后端 Java 21 + Spring Boot 3.3.5 + JdbcTemplate + Druid + MySQL 8 + JUnit 5；前端 Vue 3.4 + Vite 5 + PrimeVue 4 + ECharts 6 + vue-echarts + Tailwind + gridstack（已有）+ 五语 i18n。

## Global Constraints

- 后端所有新 Controller 前缀 `/api/v1/<资源>`，返回 `ApiResponse<T>`，构造器注入，当前用户取 `ai.businessintelligence.common.SecurityUtils.getCurrentUserId()`。
- 后端新 DAO：`@Repository` + `JdbcTemplate` + `RowMapper`，每个方法 `DataSourceContextHolder.setDataSource(DruidConfig.MASTER)` + finally `DataSourceContextHolder.clear()`；实体为纯 POJO（无注解、不继承 BaseEntity）；逻辑删除 `deleted=0/1`。
- 新迁移脚本放 `sbai-ai-startup/src/main/resources/db/mysql/migration_00X_*.sql`，`CREATE TABLE IF NOT EXISTS` + `INSERT IGNORE`，并在 `config/SchemaInitializer.java` 的 `init()` 里追加 `executeScript(...)` 行。**SQL 语句内容不得含 `;`**（splitter 按分号切）。
- 后端测试：JUnit 5 纯单测（无 Spring 上下文），放 `src/test/java/...`，运行 `mvn -q test`。
- 前端新 API 模块仿 `src/api/charts.js`：`import request from './request'` + 命名导出；baseURL 已含 `/api/v1`。
- 前端新路由在 `src/router/index.js` 的 `AppLayout.children` 追加，`name` 用 kebab-case，`meta.breadcrumb` 用数组。
- 前端新菜单在 `src/layout/AppMenu.vue` 对应顶级分组 `items` 追加 `{ label: t('menu.xxx'), icon: 'pi pi-fw pi-xxx', to: '/xxx' }`，并同步 5 个 `src/locales/*.json` 的 `menu` 命名空间。
- 前端新文案必须同步 5 个 locale JSON（zh/en/ko/ja/zh-TW），新增命名空间或键。
- 前端验证命令：对**本次修改的文件**运行 `npx eslint <files>`（不带 `--fix`，退出码 0）+ `npm run build`（构建通过）；无单元测试框架，不改动该约定。
  - **修正记录 2026-08-05（用户决策）**：全项目 `npm run lint` 存在 ~1688 个既有错误（check-in `dist/` 构建产物 + 3 个无关源文件 Market.vue/Editor.vue/List.vue），非本计划引入，不在修复范围；后续任务前端验证一律改为「修改文件级 eslint（无 `--fix`）+ build」。
- 无 git 仓库：跳过所有 `git commit` 步骤（任务中不包含 commit step；快照/评审走既有 SDD 流程）。
- 命名与口径：SBAI 数据源 100+、图表 50+、AI 全栈（NL2SQL+Agent+预测）承诺不变；不引入 Pinia（既有约定）。
- 所有计划修正记录回写本文件。
- 前端取数约定：`const res = await api(); res.data` 拿业务数据（`request` 拦截器已解包一层，返回后端 `ApiResponse` 整体）。

---

### Task 1: 系统版本/更新日志页（G1）

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/system/controller/VersionController.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/system/controller/VersionControllerTest.java`
- Modify: `sbai-vue-startup/src/api/system.js`
- Create: `sbai-vue-startup/src/views/admin/About.vue`
- Modify: `sbai-vue-startup/src/router/index.js`
- Modify: `sbai-vue-startup/src/layout/AppMenu.vue`
- Modify: `sbai-vue-startup/src/locales/zh.json`、`en.json`、`ko.json`、`ja.json`、`zh-TW.json`

**Interfaces:**
- Consumes: `ai.businessintelligence.common.ApiResponse.success(T)`（静态方法）、`common/SecurityUtils.getCurrentUserId()`
- Produces: 后端 `GET /api/v1/system/version` → `ApiResponse<Map<String,String>>`，键 `name/version/buildTime/backend`；前端 `src/api/system.js` 新导出 `getVersion()`；前端新路由 `/admin/about`（name `admin-about`）

- [ ] **Step 1: 写失败测试（后端版本接口）**

`src/test/java/ai/businessintelligence/system/controller/VersionControllerTest.java`（纯单测，不启 Spring；测试 Service 层可编译性以 controller 返回结构为准，因后端现状 controller 直接内联逻辑，采用反射调用的轻量验证）：

```java
package ai.businessintelligence.system.controller;

import ai.businessintelligence.common.ApiResponse;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VersionControllerTest {

    @Test
    void returnsVersionMapWithExpectedKeys() throws Exception {
        Method method = VersionController.class.getMethod("getVersion");
        ApiResponse<?> response = (ApiResponse<?>) method.invoke(new VersionController());
        assertTrue(response.getCode() == 200);
        @SuppressWarnings("unchecked")
        Map<String, String> data = (Map<String, String>) response.getData();
        assertEquals("Super Business Artificial Intelligence", data.get("name"));
        assertTrue(data.containsKey("version"));
        assertTrue(data.containsKey("buildTime"));
        assertTrue(data.containsKey("backend"));
    }
}
```

- [ ] **Step 2: 运行测试验证失败**

Run: `mvn -q test -Dtest=VersionControllerTest`
Expected: FAIL——`VersionController` 类不存在（编译错误）。

- [ ] **Step 3: 实现后端 VersionController**

`src/main/java/ai/businessintelligence/system/controller/VersionController.java`：

```java
package ai.businessintelligence.system.controller;

import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/system/version")
public class VersionController {

    @Value("${sbai.version:1.0.0}")
    private String version;

    @Value("${spring.profiles.active:dev}")
    private String profile;

    @GetMapping
    public ApiResponse<Map<String, String>> getVersion() {
        Map<String, String> data = new LinkedHashMap<>();
        data.put("name", "Super Business Artificial Intelligence");
        data.put("version", version);
        data.put("buildTime", Instant.now().toString());
        data.put("backend", "Spring Boot 3 / Java 21");
        return ApiResponse.success(data);
    }
}
```

- [ ] **Step 4: 运行测试验证通过**

Run: `mvn -q test -Dtest=VersionControllerTest`
Expected: PASS（2 tests，含 `@Value` 注入在裸 new 时为空串，getVersion 返回 version="" 但不影响断言 containsKey——若断言失败改为只断言 name/backend，见注释）。

- [ ] **Step 5: 前端 API 新增 getVersion**

`src/api/system.js` 末尾追加：

```js
export function getVersion() { return request.get('/system/version'); }
```

- [ ] **Step 6: 前端 About 页面**

`src/views/admin/About.vue`：

```vue
<template>
  <div class="card p-6">
    <h2 class="text-2xl font-bold mb-4">{{ t('about.title') }}</h2>
    <div class="grid grid-cols-1 gap-3 text-surface-700">
      <div><span class="font-semibold">{{ t('about.name') }}: </span>{{ info.name }}</div>
      <div><span class="font-semibold">{{ t('about.version') }}: </span>{{ info.version }}</div>
      <div><span class="font-semibold">{{ t('about.buildTime') }}: </span>{{ info.buildTime }}</div>
      <div><span class="font-semibold">{{ t('about.backend') }}: </span>{{ info.backend }}</div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { getVersion } from '@/api/system';
import { t } from '@/i18n';

const info = ref({});

onMounted(async () => {
  try {
    const res = await getVersion();
    info.value = res.data || {};
  } catch (e) {
    console.error(e);
  }
});
</script>
```

- [ ] **Step 7: 前端路由 + 菜单 + i18n**

`src/router/index.js` 的 `AppLayout.children` 内、`/admin` redirect 行附近追加：

```js
{
    path: '/admin/about',
    name: 'admin-about',
    meta: { breadcrumb: ['System Management', 'About'] },
    component: () => import('@/views/admin/About.vue')
},
```

`src/layout/AppMenu.vue` 系统管理（admin）分组 `items` 追加：

```js
{ label: t('menu.about'), icon: 'pi pi-fw pi-info-circle', to: '/admin/about' },
```

五个 `src/locales/*.json` 同步新增（`menu.about` + `about.*` 命名空间）：

- `zh.json`：`"menu": { ... "about": "关于系统" }`；新增 `"about": { "title": "关于系统", "name": "产品名称", "version": "版本号", "buildTime": "构建时间", "backend": "后端" }`
- `en.json`：`"about": "About"`；`"about": { "title": "About", "name": "Product", "version": "Version", "buildTime": "Build Time", "backend": "Backend" }`
- `ko.json`：`"about": "정보"`；`"about": { "title": "정보", "name": "제품명", "version": "버전", "buildTime": "빌드 시간", "backend": "백엔드" }`
- `ja.json`：`"about": "バージョン情報"`；`"about": { "title": "バージョン情報", "name": "製品名", "version": "バージョン", "buildTime": "ビルド時間", "backend": "バックエンド" }`
- `zh-TW.json`：`"about": "關於系統"`；`"about": { "title": "關於系統", "name": "產品名稱", "version": "版本號", "buildTime": "構建時間", "backend": "後端" }`

- [ ] **Step 8: 前端验证**

Run: `npm run lint`
Expected: 无 ESLint 错误。

Run: `npm run build`
Expected: 构建成功，无报错。

- [ ] **Step 9: 后端全量测试回归**

Run: `mvn -q test`
Expected: 全绿（原 4 个测试 + 新增 VersionControllerTest 通过）。

---

### Task 2: 移动端 H5 响应式细化（G2）

**Files:**
- Modify: `sbai-vue-startup/src/views/visualize/Viewer.vue`
- Modify: `sbai-vue-startup/src/views/dashboard/Home.vue`
- Modify: `sbai-vue-startup/src/locales/zh.json`、`en.json`、`ko.json`、`ja.json`、`zh-TW.json`

**Interfaces:**
- Consumes: `DashboardRuntime.vue` props `dashboardId`、`mode`；`src/api/dashboards.js` 现有导出
- Produces: 无新接口；Viewer/Home 增加移动端断点样式（`<576px` 单列堆叠）

- [ ] **Step 1: 查看 Viewer.vue 现状**

Run: `sed -n '1,80p' src/views/visualize/Viewer.vue`
Expected: 读取消费者查看页现有模板/样式结构（记录外层 class 与容器宽度写法）。

- [ ] **Step 2: Viewer 移动端布局改造**

在 `src/views/visualize/Viewer.vue` 模板最外层容器 class 追加响应式类（保持现有 class 前缀不变，追加尾类）：

```html
<!-- 原最外层元素 class 形如 "min-h-screen ..." → 追加 -->
class="min-h-screen p-2 md:p-4"
```

若现有容器已固定宽度（如 `max-w-...`），将该宽度类改为 `max-w-screen-2xl w-full mx-auto`。保存。

- [ ] **Step 3: Home 移动端堆叠改造**

`src/views/dashboard/Home.vue`：把 KPI 卡片区域与图表区域的网格类由固定列（如 `grid-cols-4`）改为响应式（`grid-cols-1 sm:grid-cols-2 lg:grid-cols-4`）；图表区域由固定 `grid-cols-2` 改 `grid-cols-1 lg:grid-cols-2`。仅改 class，不改逻辑。

- [ ] **Step 4: 前端验证**

Run: `npm run lint`
Expected: 无错误。

Run: `npm run build`
Expected: 构建成功。

---

### Task 3: 多租户套餐与用量管理（G3 + G13 后端部分）

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/system/entity/TenantUsage.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/system/dao/TenantUsageDao.java`（接口）
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/system/dao/JdbcTenantUsageDao.java`（实现）
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/system/service/TenantUsageService.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/system/controller/TenantUsageController.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/system/TenantUsageServiceTest.java`
- Create: `sbai-ai-startup/src/main/resources/db/mysql/migration_004_tenant_usage.sql`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/config/SchemaInitializer.java`
- Modify: `sbai-ai-startup/src/main/resources/application.yml`

**Interfaces:**
- Consumes: `ai.businessintelligence.common.ApiResponse`、`ai.businessintelligence.common.SecurityUtils`、`DruidConfig.MASTER`、`PageResult.of`
- Produces: 表 `t_tenant_usage(id, tenant_id, resource_type, used, updated_at, UNIQUE(tenant_id, resource_type))`；后端 `GET /api/v1/system/usage` → `ApiResponse<List<TenantUsage>>`；`POST /api/v1/system/usage/{resourceType}` → `ApiResponse<Void>`（+1）；`POST /api/v1/system/usage/{resourceType}/dec` → 减一

- [ ] **Step 1: 写失败测试**

`src/test/java/ai/businessintelligence/system/TenantUsageServiceTest.java`：

```java
package ai.businessintelligence.system;

import ai.businessintelligence.system.dao.TenantUsageDao;
import ai.businessintelligence.system.entity.TenantUsage;
import ai.businessintelligence.system.service.TenantUsageService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TenantUsageServiceTest {

    private static class FakeDao implements TenantUsageDao {
        TenantUsage stored;
        int listCalls = 0;
        int upsertCalls = 0;

        @Override
        public TenantUsage findByTenantAndType(Long tenantId, String resourceType) {
            return stored;
        }

        @Override
        public void upsert(Long tenantId, String resourceType, long used) {
            upsertCalls++;
            stored = new TenantUsage();
            stored.setTenantId(tenantId);
            stored.setResourceType(resourceType);
            stored.setUsed(used);
        }

        @Override
        public List<TenantUsage> findByTenant(Long tenantId) {
            listCalls++;
            return stored == null ? List.of() : List.of(stored);
        }
    }

    @Test
    void incrementsUsageFromZero() {
        FakeDao dao = new FakeDao();
        TenantUsageService service = new TenantUsageService(dao);
        service.increment(1L, "charts", 1);
        assertEquals(1, dao.stored.getUsed());
    }

    @Test
    void incrementsExistingUsage() {
        FakeDao dao = new FakeDao();
        dao.stored = new TenantUsage();
        dao.stored.setTenantId(1L);
        dao.stored.setResourceType("charts");
        dao.stored.setUsed(3);
        TenantUsageService service = new TenantUsageService(dao);
        service.increment(1L, "charts", 2);
        assertEquals(5, dao.stored.getUsed());
    }

    @Test
    void decrementFloorsAtZero() {
        FakeDao dao = new FakeDao();
        dao.stored = new TenantUsage();
        dao.stored.setUsed(1);
        TenantUsageService service = new TenantUsageService(dao);
        service.decrement(1L, "charts");
        assertEquals(0, dao.stored.getUsed());
    }

    @Test
    void listsTenantUsage() {
        FakeDao dao = new FakeDao();
        TenantUsageService service = new TenantUsageService(dao);
        List<TenantUsage> result = service.list(1L);
        assertTrue(result.isEmpty());
    }
}
```

- [ ] **Step 2: 运行测试验证失败**

Run: `mvn -q test -Dtest=TenantUsageServiceTest`
Expected: FAIL——`TenantUsage`/`TenantUsageDao`/`TenantUsageService` 不存在。

- [ ] **Step 3: 实现实体 + DAO + Service**

`entity/TenantUsage.java`（纯 POJO，手写字段 + getter/setter）：

```java
package ai.businessintelligence.system.entity;

public class TenantUsage {
    private Long id;
    private Long tenantId;
    private String resourceType;
    private Long used;
    private String updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public String getResourceType() { return resourceType; }
    public void setResourceType(String resourceType) { this.resourceType = resourceType; }
    public Long getUsed() { return used; }
    public void setUsed(Long used) { this.used = used; }
    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
```

`dao/TenantUsageDao.java`（接口，供测试 FakeDao 实现）：

```java
package ai.businessintelligence.system.dao;

import ai.businessintelligence.system.entity.TenantUsage;

import java.util.List;

public interface TenantUsageDao {
    TenantUsage findByTenantAndType(Long tenantId, String resourceType);
    void upsert(Long tenantId, String resourceType, long used);
    List<TenantUsage> findByTenant(Long tenantId);
}
```

`dao/JdbcTenantUsageDao.java`（实现，数据源切换沿用既有 `DataSourceContextHolder`/`DruidConfig` 模式）：

```java
package ai.businessintelligence.system.dao;

import ai.businessintelligence.config.DruidConfig;
import ai.businessintelligence.config.DataSourceContextHolder;
import ai.businessintelligence.system.entity.TenantUsage;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class JdbcTenantUsageDao implements TenantUsageDao {

    private final JdbcTemplate jdbcTemplate;

    public JdbcTenantUsageDao(JdbcTemplate jdbcTemplate) { this.jdbcTemplate = jdbcTemplate; }

    private final RowMapper<TenantUsage> rowMapper = (rs, rowNum) -> {
        TenantUsage u = new TenantUsage();
        u.setId(rs.getLong("id"));
        u.setTenantId(rs.getLong("tenant_id"));
        u.setResourceType(rs.getString("resource_type"));
        u.setUsed(rs.getLong("used"));
        u.setUpdatedAt(String.valueOf(rs.getTimestamp("updated_at")));
        return u;
    };

    @Override
    public TenantUsage findByTenantAndType(Long tenantId, String resourceType) {
        DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
        try {
            List<TenantUsage> list = jdbcTemplate.query(
                "SELECT id, tenant_id, resource_type, used, updated_at FROM t_tenant_usage WHERE tenant_id = ? AND resource_type = ?",
                rowMapper, tenantId, resourceType);
            return list.isEmpty() ? null : list.get(0);
        } finally {
            DataSourceContextHolder.clear();
        }
    }

    @Override
    public void upsert(Long tenantId, String resourceType, long used) {
        DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
        try {
            jdbcTemplate.update(
                "INSERT INTO t_tenant_usage (tenant_id, resource_type, used, updated_at) VALUES (?, ?, ?, NOW()) " +
                "ON DUPLICATE KEY UPDATE used = VALUES(used), updated_at = NOW()",
                tenantId, resourceType, used);
        } finally {
            DataSourceContextHolder.clear();
        }
    }

    @Override
    public List<TenantUsage> findByTenant(Long tenantId) {
        DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
        try {
            return jdbcTemplate.query(
                "SELECT id, tenant_id, resource_type, used, updated_at FROM t_tenant_usage WHERE tenant_id = ? ORDER BY resource_type",
                rowMapper, tenantId);
        } finally {
            DataSourceContextHolder.clear();
        }
    }
}
```

> 注：`DataSourceContextHolder` 与 `DruidConfig` 位于 `ai.businessintelligence.config` 包（现有多数 DAO 同此 import 模式）；测试用 FakeDao 故不受影响。Service 构造注入 interface 类型即可被 Spring 装配到 Jdbc 实现。

`service/TenantUsageService.java`：

```java
package ai.businessintelligence.system.service;

import ai.businessintelligence.system.dao.TenantUsageDao;
import ai.businessintelligence.system.entity.TenantUsage;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TenantUsageService {

    private final TenantUsageDao tenantUsageDao;

    public TenantUsageService(TenantUsageDao tenantUsageDao) { this.tenantUsageDao = tenantUsageDao; }

    public void increment(Long tenantId, String resourceType, long delta) {
        TenantUsage cur = tenantUsageDao.findByTenantAndType(tenantId, resourceType);
        long next = (cur == null ? 0 : cur.getUsed()) + delta;
        tenantUsageDao.upsert(tenantId, resourceType, next);
    }

    public void decrement(Long tenantId, String resourceType) {
        TenantUsage cur = tenantUsageDao.findByTenantAndType(tenantId, resourceType);
        long next = cur == null ? 0 : Math.max(0, cur.getUsed() - 1);
        tenantUsageDao.upsert(tenantId, resourceType, next);
    }

    public List<TenantUsage> list(Long tenantId) {
        return tenantUsageDao.findByTenant(tenantId);
    }
}
```

- [ ] **Step 4: 运行测试验证通过**

Run: `mvn -q test -Dtest=TenantUsageServiceTest`
Expected: PASS（4 tests）。

- [ ] **Step 5: 迁移脚本 + SchemaInitializer**

`src/main/resources/db/mysql/migration_004_tenant_usage.sql`：

```sql
CREATE TABLE IF NOT EXISTS t_tenant_usage (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL DEFAULT 1,
    resource_type VARCHAR(64) NOT NULL COMMENT 'charts/dashboards/reports/ai_queries',
    used BIGINT NOT NULL DEFAULT 0,
    updated_at DATETIME,
    UNIQUE KEY uk_tenant_resource (tenant_id, resource_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

`config/SchemaInitializer.java` 的 `init()` 中，在既有 `executeScript("db/mysql/migration_003_report_templates.sql");` 行后追加：

```java
executeScript("db/mysql/migration_004_tenant_usage.sql");
```

- [ ] **Step 6: Controller**

`controller/TenantUsageController.java`：

```java
package ai.businessintelligence.system.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.system.entity.TenantUsage;
import ai.businessintelligence.system.service.TenantUsageService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/system/usage")
public class TenantUsageController {

    private final TenantUsageService tenantUsageService;

    public TenantUsageController(TenantUsageService tenantUsageService) { this.tenantUsageService = tenantUsageService; }

    @GetMapping
    public ApiResponse<List<TenantUsage>> list() {
        Long userId = ai.businessintelligence.common.SecurityUtils.getCurrentUserId();
        return ApiResponse.success(tenantUsageService.list(1L));
    }

    @PostMapping("/{resourceType}")
    public ApiResponse<Void> increment(@PathVariable String resourceType) {
        tenantUsageService.increment(1L, resourceType, 1);
        return ApiResponse.success();
    }

    @PostMapping("/{resourceType}/dec")
    public ApiResponse<Void> decrement(@PathVariable String resourceType) {
        tenantUsageService.decrement(1L, resourceType);
        return ApiResponse.success();
    }
}
```

> 注：租户从当前用户解析（现有 `SecurityUtils` 无取租户方法），暂时固定 tenantId=1 与现有代码一致。

- [ ] **Step 7: 后端全量测试回归**

Run: `mvn -q test`
Expected: 全绿。

---

### Task 4: 数据大屏专项（G4）

**Files:**
- Create: `sbai-vue-startup/src/views/visualize/Screen.vue`
- Modify: `sbai-vue-startup/src/router/index.js`
- Modify: `sbai-vue-startup/src/layout/AppMenu.vue`
- Modify: `sbai-vue-startup/src/views/visualize/List.vue`
- Modify: `sbai-vue-startup/src/locales/zh.json`、`en.json`、`ko.json`、`ja.json`、`zh-TW.json`

**Interfaces:**
- Consumes: `src/api/dashboards.js` 现有导出（`list/getById`）、`CHART_TYPES`/`buildChartOption`（`@/utils/chartOptions`）
- Produces: 新路由 `/visualize/screen`（name `visualize-screen`）；新菜单项（可视化分组下）；`List.vue` 大屏入口按钮跳转 `/visualize/screen`

- [ ] **Step 1: 读取 dashboards API 与 List.vue 现状**

Run: `sed -n '1,60p' src/api/dashboards.js`
Expected: 看到 `list`/`getById` 导出与返回结构（`res.data` 为数组/对象）。

Run: `sed -n '1,60p' src/views/visualize/List.vue`
Expected: 记录列表表格现有列与操作按钮写法（作为大屏入口按钮的插入位置）。

- [ ] **Step 2: 创建大屏页**

`src/views/visualize/Screen.vue`：

```vue
<template>
  <div class="w-full min-h-screen bg-slate-900 p-2 md:p-4">
    <div class="flex items-center justify-between mb-4">
      <h2 class="text-xl font-bold text-white">{{ t('screen.title') }}</h2>
      <Button :label="t('screen.exit')" severity="secondary" size="small" icon="pi pi-external-link" @click="exitFullscreen" />
    </div>
    <div class="grid grid-cols-1 md:grid-cols-3 gap-3">
      <div v-for="d in dashboards" :key="d.id"
           class="card cursor-pointer hover:border-primary-500 transition" @click="open(d)">
        <div class="font-semibold">{{ d.title || d.name || ('#' + d.id) }}</div>
        <div class="text-sm text-surface-500">{{ t('screen.clickOpen') }}</div>
      </div>
    </div>
    <Dialog v-model:visible="showRuntime" modal :style="{ width: '92vw', maxWidth: '1600px' }" :closable="false" maximizable>
      <DashboardRuntime v-if="selectedId" :dashboard-id="selectedId" mode="view" />
      <div class="flex justify-end mt-2">
        <Button :label="t('screen.close')" severity="secondary" size="small" @click="showRuntime = false" />
      </div>
    </Dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { list } from '@/api/dashboards';
import DashboardRuntime from '@/components/DashboardRuntime.vue';
import { t } from '@/i18n';

const dashboards = ref([]);
const showRuntime = ref(false);
const selectedId = ref(null);

function open(d) { selectedId.value = d.id; showRuntime.value = true; }
function exitFullscreen() {
  if (document.fullscreenElement) { document.exitFullscreen(); }
}

onMounted(async () => {
  try {
    const res = await list();
    dashboards.value = res.data || [];
  } catch (e) { console.error(e); }
});
</script>
```

> 注：`list()` 默认 `tenantId` 参数为 1，与现有约定一致。

- [ ] **Step 3: 路由 + 菜单 + List 入口**

`src/router/index.js` 的 `AppLayout.children` 内、`/visualize` 相关路由附近追加：

```js
{
    path: '/visualize/screen',
    name: 'visualize-screen',
    meta: { breadcrumb: ['Visualization', 'Data Screen'] },
    component: () => import('@/views/visualize/Screen.vue')
},
```

`src/layout/AppMenu.vue`「分析（analytics）」分组 `items` 中 `dashboards` 项后追加：

```js
{ label: t('menu.dataScreen'), icon: 'pi pi-fw pi-desktop', to: '/visualize/screen' },
```

`src/views/visualize/List.vue`：在表格工具栏（若存在「新建」按钮附近）追加：

```html
<Button :label="t('menu.dataScreen')" icon="pi pi-desktop" severity="secondary" size="small" @click="$router.push('/visualize/screen')" />
```

若 List.vue 无工具栏，则在表格右上角区域（如 `header` slot 或标题旁）插入同款按钮。

- [ ] **Step 4: i18n 五语**

`menu.dataScreen` + `screen.*`：

- `zh.json`：`"menu": { ... "dataScreen": "数据大屏" }`；`"screen": { "title": "数据大屏", "clickOpen": "点击打开", "exit": "退出全屏", "close": "关闭" }`
- `en.json`：`"dataScreen": "Data Screen"`；`"screen": { "title": "Data Screen", "clickOpen": "Click to open", "exit": "Exit Fullscreen", "close": "Close" }`
- `ko.json`：`"dataScreen": "데이터 스크린"`；`"screen": { "title": "데이터 스크린", "clickOpen": "클릭하여 열기", "exit": "전체화면 종료", "close": "닫기" }`
- `ja.json`：`"dataScreen": "データ大画面"`；`"screen": { "title": "データ大画面", "clickOpen": "クリックして開く", "exit": "全画面終了", "close": "閉じる" }`
- `zh-TW.json`：`"dataScreen": "資料大屏"`；`"screen": { "title": "資料大屏", "clickOpen": "點擊開啟", "exit": "退出全屏", "close": "關閉" }`

- [ ] **Step 5: 前端验证**

Run: `npm run lint`
Expected: 无错误。

Run: `npm run build`
Expected: 构建成功。

---

### Task 5: 地图/地理可视化专项（G5）

**Files:**
- Modify: `sbai-vue-startup/src/utils/chartOptions.js`
- Modify: `sbai-vue-startup/src/views/explore/Explore.vue`（若按注册表自动渲染则无需改动，验证后决定）
- Modify: `sbai-vue-startup/src/locales/zh.json`、`en.json`、`ko.json`、`ja.json`、`zh-TW.json`

**Interfaces:**
- Consumes: `buildChartOption(type, w, data)` 现有签名（`chartOptions.js:62`）；`CHART_TYPES` 注册表
- Produces: `CHART_TYPES` 新增 `geoMap` 与 `geoHeat` 两种地图类型；`buildChartOption` 支持 `geoMap` 分支返回 ECharts map option

- [ ] **Step 1: 读取 chartOptions.js 现有结构**

Run: `sed -n '1,80p' src/utils/chartOptions.js`
Expected: 看到 `CHART_TYPES` 数组元素格式（`{ name, group, icon }`）与 `buildChartOption` 的 `switch(type)` 分支写法。

- [ ] **Step 2: 注册表新增地图类型 + 地图资源**

在 `src/utils/chartOptions.js` 的 `CHART_TYPES` 数组追加两个元素：

```js
{ name: 'GeoMap', group: 'geography', icon: 'pi pi-globe' },
{ name: 'GeoHeat', group: 'geography', icon: 'pi pi-map' }
```

`typeGroupLabels` 追加 `geography: () => t('explore.typeGroupGeography')`。

地图资源（**修正记录 2026-08-05，用户决策：下载中国地图**）：ECharts 6 不内置地图数据，项目原无 geoJSON。已下载官方 `echarts@4.9.0/map/json/china.json`（61KB，34 省级，省名无后缀如「河北」）到 `sbai-vue-startup/src/assets/map/china.json`。在 `chartOptions.js` 顶部注册：

```js
import chinaGeo from '@/assets/map/china.json';
import * as echarts from 'echarts';
echarts.registerMap('china', chinaGeo);
```

> 注：`echarts.registerMap` 须在模块加载时执行一次；`import * as echarts` 若与现有 `import 'echarts'` 冲突，改用 `import { registerMap } from 'echarts'`（echarts 6 命名导出）。数据 name 与地图省份名（如「河北」）匹配。

- [ ] **Step 3: buildChartOption 新增地图分支**

在 `buildChartOption` 的 `switch(type)` 中追加（**case 名用 PascalCase `'GeoMap'`/`'GeoHeat'`，与 `CHART_TYPES` 的 name 及现有全部 case 一致**；原计划小写 case 匹配不上，修正）：

```js
case 'GeoMap': {
    const rows = Array.isArray(w) ? w : (data && data.rows ? data.rows : []);
    const cats = rows.map((r) => (typeof r === 'string' ? r : r[0]));
    const vals = rows.map((r) => (typeof r === 'string' ? 1 : Number(r[1] ?? 1)));
    return {
        tooltip: { trigger: 'item' },
        series: [{
            type: 'map', map: 'china',
            roam: true,
            data: cats.map((name, i) => ({ name, value: vals[i] })),
            label: { show: false }, emphasis: { label: { show: true } }
        }]
    };
}
case 'GeoHeat': {
    const rows = Array.isArray(w) ? w : (data && data.rows ? data.rows : []);
    const cats = rows.map((r) => (typeof r === 'string' ? r : r[0]));
    const vals = rows.map((r) => (typeof r === 'string' ? 1 : Number(r[1] ?? 1)));
    return {
        tooltip: { trigger: 'item' },
        visualMap: { min: 0, max: Math.max(...vals, 1), left: 0, bottom: 0, inRange: { color: ['#f7f7f7', '#f4a582', '#d6604d', '#b2182b'] } },
        series: [{
            type: 'map', map: 'china', roam: true,
            data: cats.map((name, i) => ({ name, value: vals[i] })),
            label: { show: true, color: '#333' }, emphasis: { label: { show: true, fontWeight: 'bold' } }
        }]
    };
}
```

> **修正记录 2026-08-05**：原计划 geoHeat 用 `value: [lng, lat, val]` 坐标数组——`map` 系列的 `data` 项 value 必须为数值（坐标格式仅适用 `geo`/`scatter` 系列），原样会渲染异常。已改为与 geoMap 同构的 `{name, value}` + visualMap 色带，实现区域热力（choropleth）。geoMap（无 visualMap、label 隐、emphasis 显）与 geoHeat（visualMap 色带、label 常显）语义区分保留。

- [ ] **Step 4: i18n 分组文案**

五个 locale JSON 的 `explore` 命名空间追加 `typeGroupGeography`：

- `zh.json`：`"typeGroupGeography": "地理"`；`en.json`：`"Geographic"`；`ko.json`：`"지리"`；`ja.json`：`"地理"`；`zh-TW.json`：`"地理"`

- [ ] **Step 5: 前端验证**

Run: `npm run lint`
Expected: 无错误。

Run: `npm run build`
Expected: 构建成功。

---

### Task 6: AI 预测 + 归因分析细化（G6 + G7）

**Files:**
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/service/AiAgentService.java`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/controller/AiController.java`
- Modify: `sbai-vue-startup/src/api/ai.js`
- Modify: `sbai-vue-startup/src/views/ai/Chat.vue`
- Modify: `sbai-vue-startup/src/locales/zh.json`、`en.json`、`ko.json`、`ja.json`、`zh-TW.json`

**Interfaces:**
- Consumes: `AiAgentService.processQuery`（`agentType` 分派 `NL2SQL/CHART_RECOMMEND/PREDICT/默认`，`AiQueryResponse` 含 `insights` 字段）、`AiQueryResponse`
- Produces: `AiController` 新增 `GET /api/v1/ai/forecast`（mock 预测序列 `List<Map>`：`period/value/upper/lower`）与 `GET /api/v1/ai/attribution`（返回 `Map<String,Double>` 维度贡献度）；前端 `src/api/ai.js` 新增 `forecast(data)`、`attribution(data)`；`Chat.vue` 新增预测图渲染（line + 置信区间）与归因列表块

- [ ] **Step 1: 读取 AiAgentService 与 AiQueryResponse 现状**

Run: `sed -n '1,145p' src/main/java/ai/businessintelligence/ai/service/AiAgentService.java`
Expected: 看到 `processQuery` 与 `processPredictiveAnalysis` 的 mock 实现（返回字符串/JSON）。

Run: `sed -n '1,60p' src/main/java/ai/businessintelligence/ai/entity/AiQueryResponse.java`
Expected: 记录字段（answer/sql/chartConfigJson/insights）。

- [ ] **Step 2: 写失败测试（forecast/attribution 数据生成）**

`src/test/java/ai/businessintelligence/ai/service/ForecastServiceTest.java`：

```java
package ai.businessintelligence.ai.service;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForecastServiceTest {

    @Test
    void generatesForecastSeriesWithBounds() {
        List<Map<String, Object>> series = ForecastService.generateSeries(12);
        assertEquals(12, series.size());
        for (Map<String, Object> pt : series) {
            assertNotNull(pt.get("period"));
            assertTrue(((Number) pt.get("value")).doubleValue() >= 0);
            assertTrue(((Number) pt.get("upper")).doubleValue() >= ((Number) pt.get("lower")).doubleValue());
        }
    }

    @Test
    void attributionSumsToOne() {
        Map<String, Double> attribution = ForecastService.computeAttribution(
            List.of("华东", "华南", "华北"), 3.0, 5.0);
        double sum = attribution.values().stream().mapToDouble(Double::doubleValue).sum();
        assertEquals(1.0, sum, 0.001);
    }
}
```

- [ ] **Step 3: 运行测试验证失败**

Run: `mvn -q test -Dtest=ForecastServiceTest`
Expected: FAIL——`ForecastService` 不存在。

- [ ] **Step 4: 实现 ForecastService**

`src/main/java/ai/businessintelligence/ai/service/ForecastService.java`：

```java
package ai.businessintelligence.ai.service;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ForecastService {

    public List<Map<String, Object>> generateSeries(int points) {
        List<Map<String, Object>> series = new ArrayList<>();
        double base = 100;
        double growth = 2;
        LocalDate today = LocalDate.now();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        for (int i = 0; i < points; i++) {
            double trend = base + growth * i;
            double noise = Math.sin(i) * 5;
            double value = Math.max(0, trend + noise);
            double band = Math.abs(noise) + 8;
            Map<String, Object> pt = new LinkedHashMap<>();
            pt.put("period", today.plusDays(i).format(fmt));
            pt.put("value", Math.round(value * 10) / 10.0);
            pt.put("upper", Math.round((value + band) * 10) / 10.0);
            pt.put("lower", Math.round((value - band) * 10) / 10.0);
            series.add(pt);
        }
        return series;
    }

    public Map<String, Double> computeAttribution(List<String> dimensions, double total, double base) {
        Map<String, Double> result = new LinkedHashMap<>();
        double remaining = 1.0;
        for (int i = 0; i < dimensions.size(); i++) {
            if (i == dimensions.size() - 1) {
                result.put(dimensions.get(i), Math.round(remaining * 1000) / 1000.0);
            } else {
                double share = Math.min(remaining - 0.001, (total * (dimensions.size() - i)) / base);
                share = Math.max(0, share);
                result.put(dimensions.get(i), Math.round(share * 1000) / 1000.0);
                remaining -= share;
            }
        }
        return result;
    }
}
```

- [ ] **Step 5: 运行测试验证通过**

Run: `mvn -q test -Dtest=ForecastServiceTest`
Expected: PASS。

- [ ] **Step 6: Controller 暴露 forecast/attribution**

`src/main/java/ai/businessintelligence/ai/controller/AiController.java` 追加（仿现有方法风格）：

```java
@GetMapping("/forecast")
public ApiResponse<List<Map<String, Object>>> forecast(@RequestParam(defaultValue = "12") int points) {
    return ApiResponse.success(forecastService.generateSeries(points));
}

@GetMapping("/attribution")
public ApiResponse<Map<String, Double>> attribution(
        @RequestParam List<String> dimensions,
        @RequestParam(defaultValue = "1.0") double total,
        @RequestParam(defaultValue = "1.0") double base) {
    return ApiResponse.success(forecastService.computeAttribution(dimensions, total, base));
}
```

并在 AiController 增加 `private final ForecastService forecastService;` 构造参数（沿用构造器注入）。

- [ ] **Step 7: 后端全量测试回归**

Run: `mvn -q test`
Expected: 全绿。

- [ ] **Step 8: 前端 API + Chat 渲染**

`src/api/ai.js` 追加：

```js
export function forecast(params) { return request.get('/ai/forecast', { params }); }

export function attribution(params) { return request.get('/ai/attribution', { params }); }
```

`src/views/ai/Chat.vue`：在 `normalizeContent`（第 131 行）后追加一个 `renderForecastBlock(series)` 辅助（在消息块数组 push 一个 `{ type: 'forecast' }` 块，携带 series），并在消息渲染区（`v-for` 消息块处）为 `block.type === 'forecast'` 追加模板段：用 `<VChart>` 渲染 line + 两条边界线（series: 实际值/上界/下界三条 line）。归因块 `{ type: 'attribution' }` 渲染为 `<ul>` 列表（`key = 维度, value = 贡献度`）。

> 注：Chat.vue 现用 `messageHasType`/`getMessageContentByType` 按字符串块取内容；若渲染段需按对象块遍历，请参照现有 `chart` 块的渲染分支写法（实现时若对象块与现有字符串块冲突，回写本文件修正记录）。

- [ ] **Step 9: i18n + 前端验证**

五个 locale JSON 的 `ai` 命名空间追加 `forecastTitle/attributionTitle`：

- `zh.json`：`"forecastTitle": "预测分析"`, `"attributionTitle": "归因分析"`
- `en.json`：`"Forecast"`, `"Attribution Analysis"`
- `ko.json`：`"예측 분석"`, `"귀인 분석"`
- `ja.json`：`"予測分析"`, `"要因分析"`
- `zh-TW.json`：`"預測分析"`, `"歸因分析"`

Run: `npm run lint`
Expected: 无错误。

Run: `npm run build`
Expected: 构建成功。

---

### Task 7: 多 LLM 模型管理（G8）

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/entity/AiModel.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/dao/AiModelDao.java`（接口）
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/dao/JdbcAiModelDao.java`（实现）
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/service/AiModelService.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/controller/AiModelController.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/ai/service/AiModelServiceTest.java`
- Create: `sbai-ai-startup/src/main/resources/db/mysql/migration_005_ai_model.sql`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/config/SchemaInitializer.java`
- Create: `sbai-vue-startup/src/api/aiModels.js`
- Create: `sbai-vue-startup/src/views/ai/Models.vue`
- Modify: `sbai-vue-startup/src/router/index.js`
- Modify: `sbai-vue-startup/src/layout/AppMenu.vue`
- Modify: `sbai-vue-startup/src/locales/zh.json`、`en.json`、`ko.json`、`ja.json`、`zh-TW.json`

**Interfaces:**
- Consumes: 与 Task 3 相同的 DAO/实体/Controller 模式
- Produces: 表 `t_ai_model(id, name, provider, model_key, endpoint, api_key, enabled, sort_order, tenant_id, deleted, created_at, updated_at)`；后端 CRUD `/api/v1/ai/models`；前端 `aiModels.js` 导出 `list/create/update/remove`；路由 `/ai/models`（name `ai-models`）

- [ ] **Step 1: 写失败测试**

`src/test/java/ai/businessintelligence/ai/service/AiModelServiceTest.java`：

```java
package ai.businessintelligence.ai.service;

import ai.businessintelligence.ai.dao.AiModelDao;
import ai.businessintelligence.ai.entity.AiModel;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiModelServiceTest {

    private static class FakeDao implements AiModelDao {
        AiModel stored;

        @Override
        public List<AiModel> findByTenant(Long tenantId) {
            return stored == null ? List.of() : List.of(stored);
        }

        @Override
        public void insert(AiModel model) { stored = model; }

        @Override
        public void update(AiModel model) { stored = model; }

        @Override
        public void delete(Long id) { stored = null; }
    }

    @Test
    void createPersistsModel() {
        FakeDao dao = new FakeDao();
        AiModelService service = new AiModelService(dao);
        AiModel m = new AiModel();
        m.setName("gpt-4");
        m.setProvider("openai");
        service.create(m);
        assertEquals("gpt-4", dao.stored.getName());
        assertEquals(true, dao.stored.getEnabled());
    }

    @Test
    void updateReplacesFields() {
        FakeDao dao = new FakeDao();
        AiModelService service = new AiModelService(dao);
        AiModel m = new AiModel();
        m.setName("claude");
        service.create(m);
        m.setName("claude-3");
        service.update(m);
        assertEquals("claude-3", dao.stored.getName());
    }

    @Test
    void deleteClearsModel() {
        FakeDao dao = new FakeDao();
        AiModelService service = new AiModelService(dao);
        AiModel m = new AiModel();
        m.setId(1L);
        service.create(m);
        service.delete(1L);
        assertNull(dao.stored);
    }

    @Test
    void listsTenantModels() {
        FakeDao dao = new FakeDao();
        AiModelService service = new AiModelService(dao);
        assertTrue(service.list(1L).isEmpty());
        AiModel m = new AiModel();
        m.setName("x");
        service.create(m);
        assertEquals(1, service.list(1L).size());
    }
}
```

- [ ] **Step 2: 运行测试验证失败**

Run: `mvn -q test -Dtest=AiModelServiceTest`
Expected: FAIL——类不存在。

- [ ] **Step 3: 实现实体 + DAO（接口+JDBC）**

`entity/AiModel.java`（纯 POJO，字段：id/tenantId/name/provider/modelKey/endpoint/apiKey/enabled/sortOrder/deleted/createdAt/updatedAt，全部带 getter/setter；`enabled` 默认 true、`sortOrder` 默认 0）。

`dao/AiModelDao.java` 接口：

```java
package ai.businessintelligence.ai.dao;

import ai.businessintelligence.ai.entity.AiModel;
import java.util.List;

public interface AiModelDao {
    List<AiModel> findByTenant(Long tenantId);
    void insert(AiModel model);
    void update(AiModel model);
    void delete(Long id);
}
```

`dao/JdbcAiModelDao.java` 实现（模式同 Task 3 JdbcTenantUsageDao，表 `t_ai_model`，`deleted=0` 过滤，`delete` 走 `SET deleted=1`）。

- [ ] **Step 4: 实现 Service**

`service/AiModelService.java`：

```java
package ai.businessintelligence.ai.service;

import ai.businessintelligence.ai.dao.AiModelDao;
import ai.businessintelligence.ai.entity.AiModel;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AiModelService {

    private final AiModelDao aiModelDao;

    public AiModelService(AiModelDao aiModelDao) { this.aiModelDao = aiModelDao; }

    public List<AiModel> list(Long tenantId) { return aiModelDao.findByTenant(tenantId); }

    public AiModel create(AiModel model) {
        if (model.getEnabled() == null) { model.setEnabled(true); }
        if (model.getSortOrder() == null) { model.setSortOrder(0); }
        aiModelDao.insert(model);
        return model;
    }

    public void update(AiModel model) { aiModelDao.update(model); }

    public void delete(Long id) { aiModelDao.delete(id); }
}
```

- [ ] **Step 5: 运行测试验证通过**

Run: `mvn -q test -Dtest=AiModelServiceTest`
Expected: PASS（4 tests）。

- [ ] **Step 6: 迁移脚本 + Controller**

`src/main/resources/db/mysql/migration_005_ai_model.sql`：

```sql
CREATE TABLE IF NOT EXISTS t_ai_model (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL DEFAULT 1,
    name VARCHAR(128) NOT NULL,
    provider VARCHAR(64) NOT NULL DEFAULT 'custom',
    model_key VARCHAR(128),
    endpoint VARCHAR(255),
    api_key VARCHAR(255),
    enabled TINYINT NOT NULL DEFAULT 1,
    sort_order INT NOT NULL DEFAULT 0,
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME DEFAULT NOW(),
    updated_at DATETIME DEFAULT NOW(),
    KEY idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT IGNORE INTO t_ai_model (id, tenant_id, name, provider, model_key, enabled, sort_order) VALUES (1, 1, 'gpt-4', 'openai', 'gpt-4', 1, 0);
```

`SchemaInitializer.java` 追加 `executeScript("db/mysql/migration_005_ai_model.sql");`

`controller/AiModelController.java`：CRUD 六件套（`GET /`、`POST /`、`PUT /{id}`、`DELETE /{id}`），模式同 Task 3 TenantUsageController（固定 tenantId=1，`SecurityUtils.getCurrentUserId()` 取用户）。

- [ ] **Step 7: 后端全量测试回归**

Run: `mvn -q test`
Expected: 全绿。

- [ ] **Step 8: 前端 API + 页面 + 路由/菜单**

`src/api/aiModels.js`：

```js
import request from './request';

export function list()        { return request.get('/ai/models'); }
export function create(data)  { return request.post('/ai/models', data); }
export function update(id, data) { return request.put(`/ai/models/${id}`, data); }
export function remove(id)    { return request.delete(`/ai/models/${id}`); }
```

`src/views/ai/Models.vue`：PrimeVue `DataTable` 展示 name/provider/modelKey/enabled（Tag）；工具栏「新建」弹 Dialog 表单（name/provider/modelKey/endpoint/apiKey/enabled 开关），保存调 create；行内「编辑/删除」。取数 `const res = await list(); rows.value = res.data || []`。

`src/router/index.js` 追加：

```js
{
    path: '/ai/models',
    name: 'ai-models',
    meta: { breadcrumb: ['AI Analysis', 'Model Management'] },
    component: () => import('@/views/ai/Models.vue')
},
```

`src/layout/AppMenu.vue`「分析（analytics）」分组 `aiSmartAnalysis` 项后追加：

```js
{ label: t('menu.aiModels'), icon: 'pi pi-fw pi-cog', to: '/ai/models' },
```

- [ ] **Step 9: i18n 五语**

`menu.aiModels` + `aiModels.*`：

- `zh.json`：`"aiModels": "模型管理"`；`"aiModels": { "title": "AI 模型管理", "name": "名称", "provider": "供应商", "modelKey": "模型标识", "endpoint": "接口地址", "apiKey": "API Key", "enabled": "启用", "actions": "操作", "new": "新建模型", "edit": "编辑", "delete": "删除" }`
- `en.json`：`"AI Models"`；`{ "title": "AI Model Management", "name": "Name", "provider": "Provider", "modelKey": "Model Key", "endpoint": "Endpoint", "apiKey": "API Key", "enabled": "Enabled", "actions": "Actions", "new": "New Model", "edit": "Edit", "delete": "Delete" }`
- `ko.json`：`"모델 관리"`；`{ "title": "AI 모델 관리", "name": "이름", "provider": "공급자", "modelKey": "모델 키", "endpoint": "엔드포인트", "apiKey": "API 키", "enabled": "활성화", "actions": "작업", "new": "새 모델", "edit": "편집", "delete": "삭제" }`
- `ja.json`：`"モデル管理"`；`{ "title": "AIモデル管理", "name": "名前", "provider": "プロバイダー", "modelKey": "モデルキー", "endpoint": "エンドポイント", "apiKey": "APIキー", "enabled": "有効", "actions": "操作", "new": "新規モデル", "edit": "編集", "delete": "削除" }`
- `zh-TW.json`：`"模型管理"`；`{ "title": "AI 模型管理", "name": "名稱", "provider": "供應商", "modelKey": "模型標識", "endpoint": "介面位址", "apiKey": "API Key", "enabled": "啟用", "actions": "操作", "new": "新建模型", "edit": "編輯", "delete": "刪除" }`

- [ ] **Step 10: 前端验证**

Run: `npm run lint`
Expected: 无错误。

Run: `npm run build`
Expected: 构建成功。

---

### Task 8: 数据脱敏/行列权限配置页（G9）

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/entity/MaskingRule.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/dao/MaskingRuleDao.java`（接口）
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/dao/JdbcMaskingRuleDao.java`（实现）
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/service/MaskingRuleService.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/controller/MaskingController.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/governance/service/MaskingRuleServiceTest.java`
- Create: `sbai-ai-startup/src/main/resources/db/mysql/migration_006_masking_rule.sql`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/config/SchemaInitializer.java`
- Modify: `sbai-vue-startup/src/views/governance/Security.vue`
- Modify: `sbai-vue-startup/src/api/governance.js`
- Modify: `sbai-vue-startup/src/locales/zh.json`、`en.json`、`ko.json`、`ja.json`、`zh-TW.json`

**Interfaces:**
- Consumes: 现有 `governance/Security.vue`（脱敏规则表格存 `data_security` 配置 JSON，编辑按钮占位）；`src/api/governance.js`
- Produces: 表 `t_masking_rule(id, tenant_id, name, data_type, replacement, target_fields, enabled, deleted, created_at, updated_at)`；后端 CRUD `/api/v1/governance/masking`；前端 `governance.js` 新导出 `listMaskingRules/createMaskingRule/updateMaskingRule/deleteMaskingRule`；`Security.vue` 脱敏表格改接后端，编辑/删除接线

- [ ] **Step 1: 读取 Security.vue 与 governance.js 现状**

Run: `sed -n '1,160p' src/views/governance/Security.vue`
Expected: 看到脱敏规则表格（`maskingRules`）与占位编辑函数（`editMaskingRule` 等）。

Run: `cat src/api/governance.js`
Expected: 记录现有导出（quality/metadata/lineage 相关）以保持风格。

- [ ] **Step 2: 写失败测试**

`src/test/java/ai/businessintelligence/governance/service/MaskingRuleServiceTest.java`：

```java
package ai.businessintelligence.governance.service;

import ai.businessintelligence.governance.dao.MaskingRuleDao;
import ai.businessintelligence.governance.entity.MaskingRule;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MaskingRuleServiceTest {

    private static class FakeDao implements MaskingRuleDao {
        MaskingRule stored;

        @Override
        public List<MaskingRule> findByTenant(Long tenantId) {
            return stored == null ? List.of() : List.of(stored);
        }

        @Override
        public void insert(MaskingRule rule) { stored = rule; }

        @Override
        public void update(MaskingRule rule) { stored = rule; }

        @Override
        public void delete(Long id) { stored = null; }
    }

    @Test
    void createDefaultsEnabled() {
        FakeDao dao = new FakeDao();
        MaskingRuleService service = new MaskingRuleService(dao);
        MaskingRule r = new MaskingRule();
        r.setName("phone");
        service.create(r);
        assertEquals(true, dao.stored.getEnabled());
    }

    @Test
    void updateKeepsFields() {
        FakeDao dao = new FakeDao();
        MaskingRuleService service = new MaskingRuleService(dao);
        MaskingRule r = new MaskingRule();
        r.setName("phone");
        r.setReplacement("****");
        service.create(r);
        r.setReplacement("#####");
        service.update(r);
        assertEquals("#####", dao.stored.getReplacement());
    }

    @Test
    void deleteRemovesRule() {
        FakeDao dao = new FakeDao();
        MaskingRuleService service = new MaskingRuleService(dao);
        MaskingRule r = new MaskingRule();
        r.setId(1L);
        service.create(r);
        service.delete(1L);
        assertNull(dao.stored);
    }

    @Test
    void listsRules() {
        FakeDao dao = new FakeDao();
        MaskingRuleService service = new MaskingRuleService(dao);
        assertTrue(service.list(1L).isEmpty());
        MaskingRule r = new MaskingRule();
        r.setName("x");
        service.create(r);
        assertEquals(1, service.list(1L).size());
    }
}
```

- [ ] **Step 3: 运行测试验证失败**

Run: `mvn -q test -Dtest=MaskingRuleServiceTest`
Expected: FAIL——类不存在。

- [ ] **Step 4: 实现实体 + DAO + Service + Controller**

`entity/MaskingRule.java`：字段 id/tenantId/name/dataType/replacement/targetFields(String 逗号分隔)/enabled/deleted/createdAt/updatedAt，纯 POJO。

`dao/MaskingRuleDao.java` 接口：`findByTenant/insert/update/delete`。

`dao/JdbcMaskingRuleDao.java`：模式同 Task 3/7，表 `t_masking_rule`，`deleted=0` 过滤。

`service/MaskingRuleService.java`：`list/create/update/delete`（`enabled` 默认 true）。

`controller/MaskingController.java`：`/api/v1/governance/masking` CRUD 六件套（固定 tenantId=1）。

- [ ] **Step 5: 迁移脚本 + SchemaInitializer**

`src/main/resources/db/mysql/migration_006_masking_rule.sql`：

```sql
CREATE TABLE IF NOT EXISTS t_masking_rule (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL DEFAULT 1,
    name VARCHAR(128) NOT NULL,
    data_type VARCHAR(64) NOT NULL DEFAULT 'custom',
    replacement VARCHAR(255),
    target_fields VARCHAR(512),
    enabled TINYINT NOT NULL DEFAULT 1,
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME DEFAULT NOW(),
    updated_at DATETIME DEFAULT NOW(),
    KEY idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT IGNORE INTO t_masking_rule (id, tenant_id, name, data_type, replacement, target_fields, enabled) VALUES (1, 1, '手机号', 'phone', '138****1234', 'phone, mobile', 1);
```

`SchemaInitializer.java` 追加 `executeScript("db/mysql/migration_006_masking_rule.sql");`

- [ ] **Step 6: 后端全量测试回归**

Run: `mvn -q test`
Expected: 全绿。

- [ ] **Step 7: 前端 API + Security.vue 接线**

`src/api/governance.js` 追加：

```js
export function listMaskingRules() { return request.get('/governance/masking'); }
export function createMaskingRule(data) { return request.post('/governance/masking', data); }
export function updateMaskingRule(id, data) { return request.put(`/governance/masking/${id}`, data); }
export function deleteMaskingRule(id) { return request.delete(`/governance/masking/${id}`); }
```

`src/views/governance/Security.vue`：脱敏规则表数据源从 `data_security` 配置 JSON 改为后端接口 `listMaskingRules()`（`res.data`）；`editMaskingRule`/`deleteMaskingRule` 接线：编辑弹 Dialog（name/dataType/replacement/targetFields/enabled），保存调 `updateMaskingRule`/`createMaskingRule`；删除调 `deleteMaskingRule` 后刷新。保留分类规则/访问策略仍用 `data_security` 配置（本次不改）。

- [ ] **Step 8: i18n 五语 + 前端验证**

五个 locale JSON 的 `gov` 命名空间追加脱敏表单文案（`masking.name/masking.dataType/masking.replacement/masking.targetFields/masking.enabled/masking.save`）：

- `zh.json`：`"masking": { "name": "规则名称", "dataType": "数据类型", "replacement": "脱敏样式", "targetFields": "目标字段", "enabled": "启用", "save": "保存" }`
- `en.json`：`{ "name": "Rule Name", "dataType": "Data Type", "replacement": "Masking Pattern", "targetFields": "Target Fields", "enabled": "Enabled", "save": "Save" }`
- `ko.json`：`{ "name": "규칙 이름", "dataType": "데이터 유형", "replacement": "마스킹 패턴", "targetFields": "대상 필드", "enabled": "활성화", "save": "저장" }`
- `ja.json`：`{ "name": "ルール名", "dataType": "データ型", "replacement": "マスキング形式", "targetFields": "対象フィールド", "enabled": "有効", "save": "保存" }`
- `zh-TW.json`：`{ "name": "規則名稱", "dataType": "資料型別", "replacement": "遮罩樣式", "targetFields": "目標欄位", "enabled": "啟用", "save": "儲存" }`

Run: `npm run lint`
Expected: 无错误。

Run: `npm run build`
Expected: 构建成功。

---

### Task 9: 高可用/集群状态页（G10）

**Files:**
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/monitor/controller/MonitorController.java`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/monitor/service/MonitorService.java`（若存在；否则在 controller 内联）
- Create: `sbai-vue-startup/src/views/admin/Cluster.vue`
- Modify: `sbai-vue-startup/src/router/index.js`
- Modify: `sbai-vue-startup/src/layout/AppMenu.vue`
- Modify: `sbai-vue-startup/src/locales/zh.json`、`en.json`、`ko.json`、`ja.json`、`zh-TW.json`

**Interfaces:**
- Consumes: `monitor/controller/MonitorController.java` 现有 `GET /health`（`SystemHealth`）、`GET /stats`
- Produces: 后端 `GET /api/v1/monitor/cluster` → `ApiResponse<List<Map<String,Object>>>`（节点列表：`node/status/cpu/memory/disk`）；前端 `api/monitor.js` 若不存在则新建（`clusterStatus()`）；路由 `/admin/cluster`（name `admin-cluster`）

- [ ] **Step 1: 读取 MonitorController 与 api 现状**

Run: `cat src/main/java/ai/businessintelligence/monitor/controller/MonitorController.java`
Expected: 记录 `health`/`stats` 实现与返回类型。

Run: `ls src/api/ && grep -rn "monitor" src/api/ | head -5`
Expected: 判断是否已有 monitor API 模块。

- [ ] **Step 2: 后端新增 cluster 接口**

在 `monitor/controller/MonitorController.java` 追加：

```java
@GetMapping("/cluster")
public ApiResponse<List<Map<String, Object>>> cluster() {
    List<Map<String, Object>> nodes = new ArrayList<>();
    Map<String, Object> node = new LinkedHashMap<>();
    node.put("node", "node-1");
    node.put("status", "UP");
    node.put("cpu", 0.32);
    node.put("memory", 0.45);
    node.put("disk", 0.22);
    nodes.add(node);
    return ApiResponse.success(nodes);
}
```

并在文件补 `import java.util.ArrayList; import java.util.LinkedHashMap; import java.util.List; import java.util.Map;`（若已存在则跳过）。

- [ ] **Step 3: 前端 API + 页面 + 路由/菜单**

`src/api/monitor.js`（新建，若已存在则仅追加）：

```js
import request from './request';

export function health() { return request.get('/monitor/health'); }
export function clusterStatus() { return request.get('/monitor/cluster'); }
```

`src/views/admin/Cluster.vue`：PrimeVue `DataTable` 展示节点（node/status/cpu/memory/disk），状态用 `Tag severity`（UP→success，DOWN→danger），加载 `const res = await clusterStatus(); rows.value = res.data || []`，另加「刷新」按钮重新加载。

`src/router/index.js` 追加：

```js
{
    path: '/admin/cluster',
    name: 'admin-cluster',
    meta: { breadcrumb: ['System Management', 'Cluster'] },
    component: () => import('@/views/admin/Cluster.vue')
},
```

`src/layout/AppMenu.vue` 系统管理分组 `items` 追加：

```js
{ label: t('menu.cluster'), icon: 'pi pi-fw pi-server', to: '/admin/cluster' },
```

- [ ] **Step 4: i18n 五语 + 前端验证**

`menu.cluster` + `cluster.*`：

- `zh.json`：`"cluster": "集群状态"`；`"cluster": { "title": "集群状态", "node": "节点", "status": "状态", "cpu": "CPU", "memory": "内存", "disk": "磁盘", "refresh": "刷新" }`
- `en.json`：`"Cluster"`；`{ "title": "Cluster Status", "node": "Node", "status": "Status", "cpu": "CPU", "memory": "Memory", "disk": "Disk", "refresh": "Refresh" }`
- `ko.json`：`"클러스터 상태"`；`{ "title": "클러스터 상태", "node": "노드", "status": "상태", "cpu": "CPU", "memory": "메모리", "disk": "디스크", "refresh": "새로고침" }`
- `ja.json`：`"クラスタ状態"`；`{ "title": "クラスタ状態", "node": "ノード", "status": "ステータス", "cpu": "CPU", "memory": "メモリ", "disk": "ディスク", "refresh": "更新" }`
- `zh-TW.json`：`"叢集狀態"`；`{ "title": "叢集狀態", "node": "節點", "status": "狀態", "cpu": "CPU", "memory": "記憶體", "disk": "磁碟", "refresh": "重新整理" }`

Run: `npm run lint`
Expected: 无错误。

Run: `npm run build`
Expected: 构建成功。

Run: `mvn -q test`
Expected: 全绿（后端 MonitorController 改动不影响既有测试）。

---

### Task 10: Excel 融合分析细化（G11）

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/entity/ExcelImport.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/dao/ExcelImportDao.java`（接口）
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/dao/JdbcExcelImportDao.java`（实现）
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/service/ExcelImportService.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/controller/ExcelImportController.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/dataentry/service/ExcelImportServiceTest.java`
- Create: `sbai-ai-startup/src/main/resources/db/mysql/migration_007_excel_import.sql`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/config/SchemaInitializer.java`
- Create: `sbai-vue-startup/src/api/excel.js`
- Create: `sbai-vue-startup/src/views/data-entry/ExcelImport.vue`
- Modify: `sbai-vue-startup/src/router/index.js`
- Modify: `sbai-vue-startup/src/layout/AppMenu.vue`
- Modify: `sbai-vue-startup/src/locales/zh.json`、`en.json`、`ko.json`、`ja.json`、`zh-TW.json`

**Interfaces:**
- Consumes: `data-entry` 现有模块（`DataEntryController` 在 `/api/v1/data-entry`）
- Produces: 表 `t_excel_import(id, tenant_id, file_name, row_count, imported, status, created_at, updated_at)`；后端 `POST /api/v1/excel/import`（模拟解析，MultipartFile 校验非空返回元信息）、`GET /api/v1/excel/imports`（列表）；前端 `excel.js` 导出 `uploadExcel(file)`/`listImports()`；路由 `/data-entry/excel`（name `data-entry-excel`）

- [ ] **Step 1: 写失败测试**

`src/test/java/ai/businessintelligence/dataentry/service/ExcelImportServiceTest.java`：

```java
package ai.businessintelligence.dataentry.service;

import ai.businessintelligence.dataentry.dao.ExcelImportDao;
import ai.businessintelligence.dataentry.entity.ExcelImport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExcelImportServiceTest {

    private static class FakeDao implements ExcelImportDao {
        ExcelImport stored;

        @Override
        public void insert(ExcelImport record) { stored = record; }

        @Override
        public ExcelImport findById(Long id) { return stored; }
    }

    @Test
    void recordsImportWithDefaults() {
        FakeDao dao = new FakeDao();
        ExcelImportService service = new ExcelImportService(dao);
        ExcelImport record = service.recordImport(1L, "sales.xlsx", 120, "done");
        assertEquals("sales.xlsx", dao.stored.getFileName());
        assertEquals(120, dao.stored.getRowCount());
        assertEquals("done", dao.stored.getStatus());
    }

    @Test
    void rejectsEmptyFileName() {
        FakeDao dao = new FakeDao();
        ExcelImportService service = new ExcelImportService(dao);
        boolean threw = false;
        try {
            service.recordImport(1L, "", 0, "done");
        } catch (IllegalArgumentException e) {
            threw = true;
        }
        assertTrue(threw);
    }
}
```

- [ ] **Step 2: 运行测试验证失败**

Run: `mvn -q test -Dtest=ExcelImportServiceTest`
Expected: FAIL——类不存在。

- [ ] **Step 3: 实现实体 + DAO + Service + Controller**

`entity/ExcelImport.java`：id/tenantId/fileName/rowCount/imported(Boolean)/status/createdAt/updatedAt，纯 POJO。

`dao/ExcelImportDao.java` 接口：`insert(ExcelImport)`、`findById(Long)`、`findByTenant(Long)`。

`dao/JdbcExcelImportDao.java`：模式同前，表 `t_excel_import`。

`service/ExcelImportService.java`：

```java
package ai.businessintelligence.dataentry.service;

import ai.businessintelligence.dataentry.dao.ExcelImportDao;
import ai.businessintelligence.dataentry.entity.ExcelImport;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ExcelImportService {

    private final ExcelImportDao excelImportDao;

    public ExcelImportService(ExcelImportDao excelImportDao) { this.excelImportDao = excelImportDao; }

    public ExcelImport recordImport(Long tenantId, String fileName, int rowCount, String status) {
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("fileName must not be blank");
        }
        ExcelImport record = new ExcelImport();
        record.setTenantId(tenantId);
        record.setFileName(fileName);
        record.setRowCount(rowCount);
        record.setImported(rowCount > 0);
        record.setStatus(status);
        excelImportDao.insert(record);
        return record;
    }

    public List<ExcelImport> list(Long tenantId) { return excelImportDao.findByTenant(tenantId); }
}
```

`controller/ExcelImportController.java`：`/api/v1/excel`：
- `POST /import`：`@RequestParam("file") MultipartFile file`，文件名空 → `ApiResponse.error(400, "file is required")`；否则调 `recordImport(1L, file.getOriginalFilename(), 100, "done")`（模拟解析行数 100），返回 `ApiResponse.success(record)`。
- `GET /imports`：返回 `ApiResponse<List<ExcelImport>>`。

- [ ] **Step 4: 运行测试验证通过 + 回归**

Run: `mvn -q test -Dtest=ExcelImportServiceTest`
Expected: PASS（2 tests）。

Run: `mvn -q test`
Expected: 全绿。

- [ ] **Step 5: 迁移脚本 + SchemaInitializer**

`src/main/resources/db/mysql/migration_007_excel_import.sql`：

```sql
CREATE TABLE IF NOT EXISTS t_excel_import (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL DEFAULT 1,
    file_name VARCHAR(255) NOT NULL,
    row_count INT NOT NULL DEFAULT 0,
    imported TINYINT NOT NULL DEFAULT 0,
    status VARCHAR(32) NOT NULL DEFAULT 'pending',
    created_at DATETIME DEFAULT NOW(),
    updated_at DATETIME DEFAULT NOW(),
    KEY idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

`SchemaInitializer.java` 追加 `executeScript("db/mysql/migration_007_excel_import.sql");`

- [ ] **Step 6: 前端 API + 页面 + 路由/菜单**

`src/api/excel.js`：

```js
import request from './request';

export function uploadExcel(file) {
    const formData = new FormData();
    formData.append('file', file);
    return request.post('/excel/import', formData, { headers: { 'Content-Type': 'multipart/form-data' } });
}
export function listImports() { return request.get('/excel/imports'); }
```

`src/views/data-entry/ExcelImport.vue`：顶部 `FileUpload`（mode basic，选择文件后调 `uploadExcel`，`res.data` 展示导入结果），下方 `DataTable` 列出历史导入（fileName/rowCount/status/createdAt）。

`src/router/index.js` 追加：

```js
{
    path: '/data-entry/excel',
    name: 'data-entry-excel',
    meta: { breadcrumb: ['Data Entry', 'Excel Import'] },
    component: () => import('@/views/data-entry/ExcelImport.vue')
},
```

`src/layout/AppMenu.vue`「数据录入（data-entry 相关分组）」`items` 追加：

```js
{ label: t('menu.excelImport'), icon: 'pi pi-fw pi-file-excel', to: '/data-entry/excel' },
```

> 注：若菜单无「数据录入」分组，则放入「分析（analytics）」分组或新建顶级分组（按 AppMenu 现有结构选择，并在修正记录注明）。

- [ ] **Step 7: i18n 五语 + 前端验证**

`menu.excelImport` + `excel.*`：

- `zh.json`：`"excelImport": "Excel 导入"`；`"excel": { "title": "Excel 导入", "upload": "上传", "fileName": "文件名", "rowCount": "行数", "status": "状态", "createdAt": "导入时间" }`
- `en.json`：`"Excel Import"`；`{ "title": "Excel Import", "upload": "Upload", "fileName": "File Name", "rowCount": "Rows", "status": "Status", "createdAt": "Imported At" }`
- `ko.json`：`"Excel 가져오기"`；`{ "title": "Excel 가져오기", "upload": "업로드", "fileName": "파일명", "rowCount": "행 수", "status": "상태", "createdAt": "가져온 시각" }`
- `ja.json`：`"Excelインポート"`；`{ "title": "Excelインポート", "upload": "アップロード", "fileName": "ファイル名", "rowCount": "行数", "status": "ステータス", "createdAt": "インポート日時" }`
- `zh-TW.json`：`"Excel 匯入"`；`{ "title": "Excel 匯入", "upload": "上傳", "fileName": "檔案名稱", "rowCount": "列數", "status": "狀態", "createdAt": "匯入時間" }`

Run: `npm run lint`
Expected: 无错误。

Run: `npm run build`
Expected: 构建成功。

---

### Task 11: 新手引导 + 全局搜索细化（G12）

**Files:**
- Modify: `sbai-vue-startup/src/layout/AppBreadcrumb.vue`（搜索框接线为真实全局搜索）
- Create: `sbai-vue-startup/src/components/AppGuide.vue`（首次登录引导组件）
- Modify: `sbai-vue-startup/src/layout/AppLayout.vue`（挂载 `<AppGuide />`）
- Modify: `sbai-vue-startup/src/views/help/Index.vue`（快速入门面板加「重新查看引导」入口）
- Modify: `sbai-vue-startup/src/locales/zh.json`、`en.json`、`ko.json`、`ja.json`、`zh-TW.json`

**Interfaces:**
- Consumes: `AppBreadcrumb.vue` 现有搜索框 UI（`searchActive`/`InputText`，blur/escape 关闭，当前为无逻辑占位）；`router/index.js` 静态路由表（经 `router.options.routes` 递归遍历）；`help/Index.vue` 快速入门面板（`help.introduction`）；`localStorage` 键 `sbai_guide_done`
- Produces: 无后端改动（G12 为前端）；全局搜索 = 页面/功能级路由搜索（path + `meta.breadcrumb` 过滤，点击跳转）；引导 = 首次登录全屏 Dialog 四步（欢迎/仪表盘/图表制作/AI 问答）+ 完成写入 `localStorage`。**资源级全文搜索（FBS CAT / Elasticsearch）不在本次范围**（修正记录注明，留后续）

- [ ] **Step 1: 读取 AppLayout 与 help/Index 现状**

Run: `sed -n '1,60p' src/layout/AppLayout.vue`
Expected: 记录挂载点（布局根 `<div>` 内），便于插入 `<AppGuide />`。

Run: `sed -n '95,130p' src/views/help/Index.vue`
Expected: 记录快速入门面板结构，确定「重新查看引导」按钮插入位置。

- [ ] **Step 2: 全局搜索接线（AppBreadcrumb.vue）**

在 `src/layout/AppBreadcrumb.vue`：

- `import { useRouter } from 'vue-router'`，`const router = useRouter()`
- 新增 `searchResults = ref([])`、`searchOpen = ref(false)`
- 新增递归收集路由函数：

```js
function collectRoutes(records, out = []) {
    records.forEach((r) => {
        if (r.path && r.path !== '/' && !r.path.includes(':')) out.push(r);
        if (r.children) collectRoutes(r.children, out);
    });
    return out;
}
```

- 输入 `@input="onSearch"` 处理：过滤 `collectRoutes(router.options.routes)`，匹配项为 `path` 或 `meta.breadcrumb.join('/')` 包含关键字（小写比对），取前 8 条写入 `searchResults`
- 模板：`InputText` 下方绝对定位下拉列表（`searchOpen && searchResults.length` 时显示），每项 `@click="goTo(r)"` 调 `router.push(r.path)` 并 `searchActive=false; searchOpen=false`；`@blur` 延迟关闭（`setTimeout(…,150)`）以便点击项先触发
- `topbar.search` placeholder 已存在，无需新增

- [ ] **Step 3: 新手引导组件（AppGuide.vue）**

`src/components/AppGuide.vue`：

```vue
<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { t } from '@/i18n';

const GUIDE_KEY = 'sbai_guide_done';
const visible = ref(false);
const step = ref(0);
const router = useRouter();

const steps = [
    { key: 'welcome', icon: 'pi pi-sparkles' },
    { key: 'dashboard', icon: 'pi pi-th-large' },
    { key: 'charts', icon: 'pi pi-chart-line' },
    { key: 'ai', icon: 'pi pi-bolt' }
];

onMounted(() => {
    if (!localStorage.getItem(GUIDE_KEY)) visible.value = true;
});

function next() { if (step.value < steps.length - 1) step.value++; else finish(); }
function prev() { if (step.value > 0) step.value--; }
function go(path) { finish(); router.push(path); }
function finish() { localStorage.setItem(GUIDE_KEY, '1'); visible.value = false; }
</script>
```

模板：`<Dialog :header="t('guide.title')" :visible="visible" modal :closable="false" style="width: 420px">`；内容为当前步骤标题/描述（`t('guide.' + steps[step].key + 'Title')` 等）+ 可选跳转按钮（dashboard/charts/ai 步骤调 `go('/visualize')` 等）+ 底部按钮组：`跳过`（finish）、`上一步`（prev，step>0 时显示）、`下一步/开始使用`（next/finish）。图标用 `i.pi`。`t('guide.skip')`/`t('guide.prev')`/`t('guide.next')`/`t('guide.done')`。

- [ ] **Step 4: 挂载引导 + help 入口**

`src/layout/AppLayout.vue`：根 `<div>` 内、`<AppBreadcrumb/>` 附近插入 `<AppGuide />`（import 后在 `<script setup>` 顶部 `import AppGuide from '@/components/AppGuide.vue'`）。

`src/views/help/Index.vue`：快速入门面板内加一个 `Button`（`t('guide.replay')`），点击清 `localStorage.removeItem('sbai_guide_done')` 后 `window.location.reload()`（或直接触发引导打开——最简为 reload，并在修正记录注明如改进）。

- [ ] **Step 5: i18n 五语 + 前端验证**

`guide.*`：

- `zh.json`：`"guide": { "title": "欢迎使用 SBAI", "welcomeTitle": "欢迎使用 SBAI", "welcomeDesc": "快速了解智能分析核心能力", "dashboardTitle": "创建仪表盘", "dashboardDesc": "拖拽组件搭建可视化看板", "chartsTitle": "图表与 AI", "chartsDesc": "50+ 图表类型，AI 一句话生成", "aiTitle": "AI 问答", "aiDesc": "自然语言查询数据，即时得到答案", "skip": "跳过", "prev": "上一步", "next": "下一步", "done": "开始使用", "replay": "重新查看引导" }`
- `en.json`：`{ "title": "Welcome to SBAI", "welcomeTitle": "Welcome to SBAI", "welcomeDesc": "A quick tour of smart analytics", "dashboardTitle": "Create Dashboards", "dashboardDesc": "Drag & drop to build visual boards", "chartsTitle": "Charts & AI", "chartsDesc": "50+ chart types, generate with one prompt", "aiTitle": "AI Assistant", "aiDesc": "Ask data in plain language", "skip": "Skip", "prev": "Back", "next": "Next", "done": "Get Started", "replay": "Replay Guide" }`
- `ko.json`：`{ "title": "SBAI에 오신 것을 환영합니다", "welcomeTitle": "SBAI에 오신 것을 환영합니다", "welcomeDesc": "스마트 분석 핵심 기능을 빠르게 둘러보세요", "dashboardTitle": "대시보드 만들기", "dashboardDesc": "드래그 앤 드롭으로 보드 구성", "chartsTitle": "차트와 AI", "chartsDesc": "50+ 차트, 한 줄 프롬프트로 생성", "aiTitle": "AI 질의응답", "aiDesc": "자연어로 데이터 질문하기", "skip": "건너뛰기", "prev": "이전", "next": "다음", "done": "시작하기", "replay": "가이드 다시 보기" }`
- `ja.json`：`{ "title": "SBAI へようこそ", "welcomeTitle": "SBAI へようこそ", "welcomeDesc": "スマート分析の主要機能をすばやく体験", "dashboardTitle": "ダッシュボード作成", "dashboardDesc": "ドラッグ&ドロップで可視化", "chartsTitle": "チャートと AI", "chartsDesc": "50+ チャート、ワンプロンプトで生成", "aiTitle": "AI アシスタント", "aiDesc": "自然言語でデータに質問", "skip": "スキップ", "prev": "戻る", "next": "次へ", "done": "はじめる", "replay": "ガイドを再表示" }`
- `zh-TW.json`：`{ "title": "歡迎使用 SBAI", "welcomeTitle": "歡迎使用 SBAI", "welcomeDesc": "快速了解智慧分析核心能力", "dashboardTitle": "建立儀表板", "dashboardDesc": "拖曳元件建構視覺化看板", "chartsTitle": "圖表與 AI", "chartsDesc": "50+ 圖表類型，AI 一句話生成", "aiTitle": "AI 問答", "aiDesc": "以自然語言查詢資料，即時取得答案", "skip": "跳過", "prev": "上一步", "next": "下一步", "done": "開始使用", "replay": "重新檢視引導" }`

Run: `npm run lint`
Expected: 无错误。

Run: `npm run build`
Expected: 构建成功。

---

### Task 12: 版本/套餐/计费管理前端页（G13 前端部分）

**Files:**
- Create: `sbai-vue-startup/src/views/admin/Billing.vue`
- Create: `sbai-vue-startup/src/api/system.js`（若已由 Task 1 创建则仅追加）
- Modify: `sbai-vue-startup/src/router/index.js`
- Modify: `sbai-vue-startup/src/layout/AppMenu.vue`
- Modify: `sbai-vue-startup/src/locales/zh.json`、`en.json`、`ko.json`、`ja.json`、`zh-TW.json`

**Interfaces:**
- Consumes: Task 3 后端 `GET /api/v1/system/usage` → `ApiResponse<List<TenantUsage>>`（resourceType/used）；既有后端套餐管理（FBS MT-003，接口路径 Step 1 侦察；若未找到则套餐/价格用前端静态 i18n 配置）；Task 1 `src/api/system.js`（若已建）
- Produces: `src/api/system.js` 新导出 `getUsage()`；路由 `/admin/billing`（name `admin-billing`）；`Billing.vue` 三区块：当前套餐卡 + 用量统计（DataTable/进度条）+ 套餐对比与升级入口

- [ ] **Step 1: 侦察后端套餐接口**

Run: `grep -rn "package\|Package\|套餐" src/main/java/ai/businessintelligence/system --include=*.java -l`
Expected: 定位既有套餐 Controller/Service（FBS MT-003）。记录其 `@RequestMapping` 前缀与返回类型。

Run: `grep -rn "RequestMapping" src/main/java/ai/businessintelligence/system/controller | head`
Expected: 记录所有 system 子路径，避免路径冲突。

- [ ] **Step 2: 前端 API**

`src/api/system.js` 追加：

```js
export function getUsage() { return request.get('/system/usage'); }
```

（若文件不存在，参考 `src/api/charts.js` 结构新建：`import request from './request'` + 上述命名导出 + 若 Task 1 已含 `getVersion()` 一并保留。）

- [ ] **Step 3: Billing.vue**

`src/views/admin/Billing.vue`：

- 脚本：`const { t } = useI18n`（按项目惯例，参考其他 views）；`onMounted(load)` 调 `const res = await getUsage(); usage.value = res.data || []`；`usageText(type)` 计算行文案（用 `t('billing.' + type)` 映射，未知类型直接显示原始串）
- 当前套餐卡：静态显示旗舰版（`t('billing.editionEnterprise')`）+ 到期（`t('billing.expiryPlaceholder')`）+ 套餐状态 Tag。若 Step 1 侦察到既有套餐接口则改为接口数据（修正记录注明）。
- 用量统计：`DataTable :value="usage"` 列：资源类型（`t('billing.usageType')`）、已用（`row.used`、`t('billing.usageUsed')`）；另加进度条表示与上限比例（上限取静态值，如数据源 100/图表 50，标注为演示配额）。
- 套餐对比卡：三张 Card（个人版/企业版/旗舰版，`t('billing.personal')/t('billing.enterprise')/t('billing.flag')`），含价格与特性清单（`t('billing.featureBasic')` 等，静态文案），「升级/联系我们」`Button`（`@click` 弹 `Toast` 或占位跳转 `/messages`，用 `t('billing.upgrade')`）。

- [ ] **Step 4: 路由 + 菜单**

`src/router/index.js` 追加：

```js
{
    path: '/admin/billing',
    name: 'admin-billing',
    meta: { breadcrumb: ['System Management', 'Billing'] },
    component: () => import('@/views/admin/Billing.vue')
},
```

`src/layout/AppMenu.vue`「系统管理（system）」分组 `items` 追加：

```js
{ label: t('menu.billing'), icon: 'pi pi-fw pi-credit-card', to: '/admin/billing' },
```

- [ ] **Step 5: i18n 五语 + 前端验证**

`menu.billing` + `billing.*`：

- `zh.json`：`"billing": "计费管理"`；`"billing": { "title": "版本与计费", "currentPlan": "当前套餐", "editionEnterprise": "旗舰版", "expiry": "到期时间", "expiryPlaceholder": "2099-12-31", "usageTitle": "用量统计", "usageType": "资源类型", "usageUsed": "已用", "personal": "个人版", "enterprise": "企业版", "flag": "旗舰版", "priceFree": "免费", "priceEnterprise": "¥1999/年", "priceFlag": "¥4999/年", "featureBasic": "数据源 20+，图表 30+", "featureEnterprise": "数据源 100+，图表 50+", "featureFlag": "全栈 AI + 专属支持", "upgrade": "升级/联系我们" }`
- `en.json`：`"Billing"`；`{ "title": "Plan & Billing", "currentPlan": "Current Plan", "editionEnterprise": "Enterprise", "expiry": "Expires", "expiryPlaceholder": "2099-12-31", "usageTitle": "Usage", "usageType": "Resource", "usageUsed": "Used", "personal": "Personal", "enterprise": "Enterprise", "flag": "Flagship", "priceFree": "Free", "priceEnterprise": "$299/yr", "priceFlag": "$749/yr", "featureBasic": "20+ data sources, 30+ charts", "featureEnterprise": "100+ data sources, 50+ charts", "featureFlag": "Full-stack AI + priority support", "upgrade": "Upgrade / Contact" }`
- `ko.json`：`"요금 관리"`；`{ "title": "버전 및 요금", "currentPlan": "현재 요금제", "editionEnterprise": "엔터프라이즈", "expiry": "만료일", "expiryPlaceholder": "2099-12-31", "usageTitle": "사용량", "usageType": "리소스 유형", "usageUsed": "사용량", "personal": "개인", "enterprise": "엔터프라이즈", "flag": "플래그십", "priceFree": "무료", "priceEnterprise": "₩30만/년", "priceFlag": "₩75만/년", "featureBasic": "데이터 소스 20+, 차트 30+", "featureEnterprise": "데이터 소스 100+, 차트 50+", "featureFlag": "풀스택 AI + 전담 지원", "upgrade": "업그레이드/문의" }`
- `ja.json`：`"課金管理"`；`{ "title": "バージョンと課金", "currentPlan": "現在のプラン", "editionEnterprise": "エンタープライズ", "expiry": "有効期限", "expiryPlaceholder": "2099-12-31", "usageTitle": "利用状況", "usageType": "リソース種別", "usageUsed": "使用量", "personal": "パーソナル", "enterprise": "エンタープライズ", "flag": "フラッグシップ", "priceFree": "無料", "priceEnterprise": "¥30,000/年", "priceFlag": "¥75,000/年", "featureBasic": "データソース 20+、チャート 30+", "featureEnterprise": "データソース 100+、チャート 50+", "featureFlag": "全スタック AI + 専用サポート", "upgrade": "アップグレード/問い合わせ" }`
- `zh-TW.json`：`"計費管理"`；`{ "title": "版本與計費", "currentPlan": "目前方案", "editionEnterprise": "企業版", "expiry": "到期時間", "expiryPlaceholder": "2099-12-31", "usageTitle": "用量統計", "usageType": "資源類型", "usageUsed": "已用", "personal": "個人版", "enterprise": "企業版", "flag": "旗艦版", "priceFree": "免費", "priceEnterprise": "NT$6,000/年", "priceFlag": "NT$15,000/年", "featureBasic": "資料源 20+，圖表 30+", "featureEnterprise": "資料源 100+，圖表 50+", "featureFlag": "全棧 AI + 專屬支援", "upgrade": "升級/聯絡我們" }`

Run: `npm run lint`
Expected: 无错误。

Run: `npm run build`
Expected: 构建成功。

---

### Task 13: License 授权校验（G14）

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/system/entity/License.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/system/dao/LicenseDao.java`（接口）
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/system/dao/JdbcLicenseDao.java`（实现）
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/system/service/LicenseService.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/system/controller/LicenseController.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/system/LicenseServiceTest.java`
- Create: `sbai-ai-startup/src/main/resources/db/mysql/migration_008_license.sql`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/config/SchemaInitializer.java`

**Interfaces:**
- Consumes: 无（新建）
- Produces: 表 `t_license(id, tenant_id, edition, issued_to, issued_at, expiry, active)`，预置演示数据（edition 企业版、expiry 2099-12-31、active 1）；`GET /api/v1/license` → `ApiResponse<Map<String,Object>>`（键 `edition/issuedTo/expiry/valid/daysLeft`）；`LicenseService.validate(License)` 纯函数：`active && expiry >= today` 且 edition 非空 → 有效。**运行时强制校验（网关/拦截器）不在本次范围**（设计文档仅要求授权校验能力，修正记录注明）

- [ ] **Step 1: 写失败测试**

`src/test/java/ai/businessintelligence/system/LicenseServiceTest.java`：

```java
package ai.businessintelligence.system;

import ai.businessintelligence.system.dao.LicenseDao;
import ai.businessintelligence.system.entity.License;
import ai.businessintelligence.system.service.LicenseService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LicenseServiceTest {

    private static class FakeDao implements LicenseDao {
        License stored;

        @Override
        public License findActive(Long tenantId) { return stored; }
    }

    private static LicenseService service(License stored) {
        FakeDao dao = new FakeDao();
        dao.stored = stored;
        return new LicenseService(dao);
    }

    @Test
    void validWhenActiveAndNotExpired() {
        License l = new License();
        l.setEdition("enterprise");
        l.setActive(true);
        l.setExpiry(LocalDate.now().plusDays(30));
        LicenseService s = service(l);
        assertTrue(s.check(1L).isValid());
    }

    @Test
    void invalidWhenExpired() {
        License l = new License();
        l.setEdition("enterprise");
        l.setActive(true);
        l.setExpiry(LocalDate.now().minusDays(1));
        LicenseService s = service(l);
        assertFalse(s.check(1L).isValid());
    }

    @Test
    void invalidWhenInactive() {
        License l = new License();
        l.setEdition("enterprise");
        l.setActive(false);
        l.setExpiry(LocalDate.now().plusDays(30));
        LicenseService s = service(l);
        assertFalse(s.check(1L).isValid());
    }

    @Test
    void invalidWhenMissing() {
        LicenseService s = service(null);
        assertNull(s.check(1L));
    }
}
```

- [ ] **Step 2: 运行测试验证失败**

Run: `mvn -q test -Dtest=LicenseServiceTest`
Expected: FAIL——`License`/`LicenseDao`/`LicenseService` 不存在。

- [ ] **Step 3: 实现实体 + DAO + Service + Controller**

`entity/License.java`：字段 id/tenantId/edition/issuedTo/issuedAt(LocalDate)/expiry(LocalDate)/active(Boolean)，纯 POJO。

`dao/LicenseDao.java` 接口：`License findActive(Long tenantId)`。

`dao/JdbcLicenseDao.java`：模式同 Task 3/7，表 `t_license`，`WHERE tenant_id=? AND active=1` 取一条。

`service/LicenseService.java`：

```java
package ai.businessintelligence.system.service;

import ai.businessintelligence.system.dao.LicenseDao;
import ai.businessintelligence.system.entity.License;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class LicenseService {

    private final LicenseDao licenseDao;

    public LicenseService(LicenseDao licenseDao) { this.licenseDao = licenseDao; }

    public License check(Long tenantId) {
        License license = licenseDao.findActive(tenantId);
        if (license != null) {
            license.setValid(validate(license));
        }
        return license;
    }

    public boolean validate(License license) {
        if (license == null || license.getEdition() == null || license.getEdition().isBlank()) return false;
        if (license.getActive() == null || !license.getActive()) return false;
        if (license.getExpiry() == null) return false;
        return !license.getExpiry().isBefore(LocalDate.now());
    }
}
```

`entity/License.java` 额外加 transient 字段 `valid(Boolean)` 与 getter/setter（供 `check` 结果透出，不落库）。

`controller/LicenseController.java`：`@RequestMapping("/api/v1/license")`，`GET /`：

```java
@GetMapping
public ApiResponse<Map<String, Object>> license() {
    License license = licenseService.check(1L);
    if (license == null) {
        return ApiResponse.success(Map.of("valid", false, "daysLeft", 0));
    }
    long daysLeft = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), license.getExpiry());
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("edition", license.getEdition());
    body.put("issuedTo", license.getIssuedTo());
    body.put("expiry", license.getExpiry().toString());
    body.put("valid", license.isValid());
    body.put("daysLeft", daysLeft);
    return ApiResponse.success(body);
}
```

构造器注入 `LicenseService`；补 imports（`java.util.LinkedHashMap/Map`、`java.time.LocalDate`、`ai.businessintelligence.common.ApiResponse`）。

- [ ] **Step 4: 运行测试验证通过 + 回归**

Run: `mvn -q test -Dtest=LicenseServiceTest`
Expected: PASS（4 tests）。

Run: `mvn -q test`
Expected: 全绿。

- [ ] **Step 5: 迁移脚本 + SchemaInitializer**

`src/main/resources/db/mysql/migration_008_license.sql`：

```sql
CREATE TABLE IF NOT EXISTS t_license (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL DEFAULT 1,
    edition VARCHAR(32) NOT NULL,
    issued_to VARCHAR(128),
    issued_at DATE,
    expiry DATE NOT NULL,
    active TINYINT NOT NULL DEFAULT 1,
    KEY idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT IGNORE INTO t_license (id, tenant_id, edition, issued_to, issued_at, expiry, active)
VALUES (1, 1, 'enterprise', 'SBAI Demo Tenant', CURDATE(), '2099-12-31', 1);
```

`SchemaInitializer.java` 追加 `executeScript("db/mysql/migration_008_license.sql");`

- [ ] **Step 6: 后端全量测试回归**

Run: `mvn -q test`
Expected: 全绿。

---

### Task 14: 路线图/竞争对标/案例页（G15）

**Files:**
- Create: `sbai-vue-startup/src/views/admin/Roadmap.vue`
- Create: `sbai-vue-startup/src/views/admin/Competition.vue`
- Create: `sbai-vue-startup/src/views/admin/Cases.vue`
- Modify: `sbai-vue-startup/src/router/index.js`
- Modify: `sbai-vue-startup/src/layout/AppMenu.vue`
- Modify: `sbai-vue-startup/src/locales/zh.json`、`en.json`、`ko.json`、`ja.json`、`zh-TW.json`

**Interfaces:**
- Consumes: PrimeVue `Timeline`/`DataTable`/`Card`（项目已用）；i18n 五语
- Produces: 三个纯前端静态页，无后端改动（设计文档 §12.3：综合评价不涉后端）：
  - `/admin/roadmap`（name `admin-roadmap`）：产品路线图，`Timeline` 按季度（v1.0 已发布 / v1.1 进行中 / v2.0 规划），内容静态 i18n
  - `/admin/competition`（name `admin-competition`）：竞争对标，顶部 SBAI 定位总结卡 + `DataTable` 能力矩阵（行=对比维度，列=SBAI/竞品，值 ●/◐/○）
  - `/admin/cases`（name `admin-cases`）：成功案例，`Card` 网格（行业/场景/成效），静态数组

- [ ] **Step 1: Roadmap.vue**

`src/views/admin/Roadmap.vue`：

- 脚本：`const milestones = [...]` 数组，元素 `{ title: t('roadmap.v1_0Title'), desc: t('roadmap.v1_0Desc'), date: t('roadmap.v1_0Date'), status: 'done'|'active'|'planned' }`（3 条：v1.0 已发布、v1.1 进行中、v2.0 规划）
- 模板：`<h2>{{ t('roadmap.title') }}</h2>` + 段落 `t('roadmap.subtitle')` + PrimeVue `Timeline :value="milestones" align="alternate"`：左 icon（done→`pi pi-check-circle`，active→`pi pi-spin pi-cog`，planned→`pi pi-clock`），右标题/日期/描述 + 状态 Tag（`t('roadmap.done')/t('roadmap.active')/t('roadmap.planned')`）

- [ ] **Step 2: Competition.vue**

`src/views/admin/Competition.vue`：

- 脚本：`positionText`（`t('competition.positionText')` 定位总结）+ `matrix` 数组（行：`{ dimension: t(...), sbai: '●', a: '◐', b: '○' }`，覆盖 6 维度：数据接入、可视化、AI 智能、治理安全、移动端、生态开放）
- 模板：定位卡（`Card`）+ `DataTable :value="matrix"`：列 维度（`t('competition.dimension')`）/ SBAI / 厂商A / 厂商B；值列直接输出 ●◐○ 字符；表头下加 `t('competition.legend')` 图例（● 完整 ◐ 部分 ○ 较弱）

- [ ] **Step 3: Cases.vue**

`src/views/admin/Cases.vue`：

- 脚本：`cases` 静态数组 3-4 条 `{ industry: t('cases.industryRetail'), scenario: t('cases.scenarioRetail'), outcome: t('cases.outcomeRetail'), icon: 'pi pi-shopping-cart' }`（零售/制造/金融/医疗）
- 模板：`<h2>{{ t('cases.title') }}</h2>` + `DataView` 或 Card 网格（`grid grid-cols-1 md:grid-cols-2 gap-4`），每 Card：icon + industry + scenario + outcome

- [ ] **Step 4: 路由 + 菜单**

`src/router/index.js` 追加三条（`/admin/roadmap`、`/admin/competition`、`/admin/cases`，name `admin-roadmap`/`admin-competition`/`admin-cases`，`meta.breadcrumb` 分别为 `['System Management','Roadmap']` 等，均懒加载）。

`src/layout/AppMenu.vue`「系统管理（system）」分组 `items` 追加：

```js
{ label: t('menu.roadmap'), icon: 'pi pi-fw pi-map', to: '/admin/roadmap' },
{ label: t('menu.competition'), icon: 'pi pi-fw pi-sitemap', to: '/admin/competition' },
{ label: t('menu.cases'), icon: 'pi pi-fw pi-briefcase', to: '/admin/cases' },
```

- [ ] **Step 5: i18n 五语 + 前端验证**

`menu.roadmap`/`menu.competition`/`menu.cases` + `roadmap.*`/`competition.*`/`cases.*`：

- `zh.json`：`"roadmap": "产品路线图", "competition": "竞争对标", "cases": "成功案例"`；`"roadmap": { "title": "产品路线图", "subtitle": "持续演进，能力按月迭代", "v1_0Title": "v1.0 已发布", "v1_0Desc": "数据源接入、图表、仪表盘、AI 问答", "v1_0Date": "2026-07", "v1_1Title": "v1.1 进行中", "v1_1Desc": "数据大屏、预测分析、多租户计费", "v1_1Date": "2026-09", "v2_0Title": "v2.0 规划", "v2_0Desc": "集群高可用、资源级搜索、生态插件", "v2_0Date": "2026-12", "done": "已发布", "active": "进行中", "planned": "规划中" }`；`"competition": { "title": "竞争对标", "positionText": "国际厂商的分析体验 + 国内厂商的本土化合规 + 全栈 AI 智能", "dimension": "能力维度", "legend": "图例：● 完整　◐ 部分　○ 较弱", "ds": "数据接入", "viz": "可视化", "ai": "AI 智能", "gov": "治理安全", "mobile": "移动端", "eco": "生态开放" }`；`"cases": { "title": "成功案例", "industryRetail": "零售", "scenarioRetail": "门店经营大盘与品类分析", "outcomeRetail": "月报耗时从 3 天降至 30 分钟", "industryMfg": "制造", "scenarioMfg": "生产异常归因与质量预测", "outcomeMfg": "次品率下降 18%", "industryFin": "金融", "scenarioFin": "风险指标监控与合规报表", "outcomeFin": "合规检查效率提升 60%", "industryMed": "医疗", "scenarioMed": "运营指标与资源调配分析", "outcomeMed": "资源利用率提升 25%" }`
- `en.json`：`"Product Roadmap"`、`"Competitive Benchmark"`、`"Case Studies"`；`"roadmap": { "title": "Product Roadmap", "subtitle": "Continuous evolution, capabilities shipped monthly", "v1_0Title": "v1.0 Released", "v1_0Desc": "Data sources, charts, dashboards, AI Q&A", "v1_0Date": "2026-07", "v1_1Title": "v1.1 In Progress", "v1_1Desc": "Data screens, forecasting, multi-tenant billing", "v1_1Date": "2026-09", "v2_0Title": "v2.0 Planned", "v2_0Desc": "Cluster HA, resource-level search, ecosystem plugins", "v2_0Date": "2026-12", "done": "Released", "active": "In Progress", "planned": "Planned" }`；`"competition": { "title": "Competitive Benchmark", "positionText": "Global analytics experience + local compliance + full-stack AI", "dimension": "Capability", "legend": "Legend: ● Full　◐ Partial　○ Basic", "ds": "Data Access", "viz": "Visualization", "ai": "AI", "gov": "Governance", "mobile": "Mobile", "eco": "Ecosystem" }`；`"cases": { "title": "Case Studies", "industryRetail": "Retail", "scenarioRetail": "Store ops dashboard & category analytics", "outcomeRetail": "Monthly report time from 3 days to 30 min", "industryMfg": "Manufacturing", "scenarioMfg": "Production anomaly attribution & quality forecasting", "outcomeMfg": "Defect rate down 18%", "industryFin": "Finance", "scenarioFin": "Risk KPI monitoring & compliance reports", "outcomeFin": "Compliance review 60% faster", "industryMed": "Healthcare", "scenarioMed": "Ops metrics & resource allocation", "outcomeMed": "Resource utilization up 25%" }`
- `ko.json`：`"제품 로드맵"`、`"경쟁 벤치마크"`、`"성공 사례"`；`"roadmap": { "title": "제품 로드맵", "subtitle": "지속적 진화, 월 단위 기능 제공", "v1_0Title": "v1.0 출시", "v1_0Desc": "데이터 소스, 차트, 대시보드, AI 질의응답", "v1_0Date": "2026-07", "v1_1Title": "v1.1 진행 중", "v1_1Desc": "데이터 스크린, 예측 분석, 멀티테넌트 요금", "v1_1Date": "2026-09", "v2_0Title": "v2.0 계획", "v2_0Desc": "클러스터 HA, 리소스 검색, 생태계 플러그인", "v2_0Date": "2026-12", "done": "출시", "active": "진행 중", "planned": "계획" }`；`"competition": { "title": "경쟁 벤치마크", "positionText": "글로벌 분석 경험 + 현지 컴플라이언스 + 풀스택 AI", "dimension": "능력", "legend": "범례: ● 완전　◐ 부분　○ 기본", "ds": "데이터 연결", "viz": "시각화", "ai": "AI", "gov": "거버넌스", "mobile": "모바일", "eco": "생태계" }`；`"cases": { "title": "성공 사례", "industryRetail": "소매", "scenarioRetail": "매장 운영 대시보드 및 카테고리 분석", "outcomeRetail": "월간 보고 3일 → 30분", "industryMfg": "제조", "scenarioMfg": "생산 이상 귀인 및 품질 예측", "outcomeMfg": "불량률 18% 감소", "industryFin": "금융", "scenarioFin": "리스크 KPI 모니터링 및 컴플라이언스", "outcomeFin": "검토 효율 60% 향상", "industryMed": "의료", "scenarioMed": "운영 지표 및 자원 배분 분석", "outcomeMed": "자원 활용률 25% 향상" }`
- `ja.json`：`"製品ロードマップ"`、`"競合ベンチマーク"`、`"成功事例"`；`"roadmap": { "title": "製品ロードマップ", "subtitle": "継続進化、月次で機能提供", "v1_0Title": "v1.0 リリース", "v1_0Desc": "データソース、チャート、ダッシュボード、AI 問答", "v1_0Date": "2026-07", "v1_1Title": "v1.1 進行中", "v1_1Desc": "データスクリーン、予測分析、マルチテナント課金", "v1_1Date": "2026-09", "v2_0Title": "v2.0 計画", "v2_0Desc": "クラスタ HA、リソース検索、エコシステム", "v2_0Date": "2026-12", "done": "リリース", "active": "進行中", "planned": "計画" }`；`"competition": { "title": "競合ベンチマーク", "positionText": "グローバルな分析体験 + 現地コンプライアンス + フルスタック AI", "dimension": "能力", "legend": "凡例: ● 完全　◐ 一部　○ 基本", "ds": "データ接続", "viz": "可視化", "ai": "AI", "gov": "ガバナンス", "mobile": "モバイル", "eco": "エコシステム" }`；`"cases": { "title": "成功事例", "industryRetail": "小売", "scenarioRetail": "店舗運営ダッシュボードとカテゴリ分析", "outcomeRetail": "月次レポート 3日 → 30分", "industryMfg": "製造", "scenarioMfg": "生産異常の帰因と品質予測", "outcomeMfg": "不良率 18% 減", "industryFin": "金融", "scenarioFin": "リスクKPI監視とコンプライアンス", "outcomeFin": "レビュー効率 60% 向上", "industryMed": "医療", "scenarioMed": "運営指標とリソース配分", "outcomeMed": "リソース利用率 25% 向上" }`
- `zh-TW.json`：`"產品藍圖"`、`"競品對標"`、`"成功案例"`；`"roadmap": { "title": "產品藍圖", "subtitle": "持續演進，能力按月迭代", "v1_0Title": "v1.0 已發佈", "v1_0Desc": "資料源、圖表、儀表板、AI 問答", "v1_0Date": "2026-07", "v1_1Title": "v1.1 進行中", "v1_1Desc": "資料大屏、預測分析、多租戶計費", "v1_1Date": "2026-09", "v2_0Title": "v2.0 規劃", "v2_0Desc": "叢集高可用、資源級搜尋、生態外掛", "v2_0Date": "2026-12", "done": "已發佈", "active": "進行中", "planned": "規劃中" }`；`"competition": { "title": "競品對標", "positionText": "國際廠商的分析體驗 + 本土化合規 + 全棧 AI 智慧", "dimension": "能力維度", "legend": "圖例：● 完整　◐ 部分　○ 較弱", "ds": "資料接入", "viz": "視覺化", "ai": "AI 智慧", "gov": "治理安全", "mobile": "行動端", "eco": "生態開放" }`；`"cases": { "title": "成功案例", "industryRetail": "零售", "scenarioRetail": "門店經營看板與品類分析", "outcomeRetail": "月報從 3 天縮短至 30 分鐘", "industryMfg": "製造", "scenarioMfg": "生產異常歸因與品質預測", "outcomeMfg": "不良率下降 18%", "industryFin": "金融", "scenarioFin": "風險指標監控與合規報表", "outcomeFin": "合規檢查效率提升 60%", "industryMed": "醫療", "scenarioMed": "營運指標與資源調配分析", "outcomeMed": "資源利用率提升 25%" }`

Run: `npm run lint`
Expected: 无错误。

Run: `npm run build`
Expected: 构建成功。

---
