# Form Management 模块集成 — 设计

> 将大风机（dafengqi）的「表单管理（Form Management）」完整功能集成进 SBAI：后端 `dafengqi-formdata-seed` 整体复制为本工程独立子工程 `formdata-backend/`；前端从 `dafengqi-vue-seed` 提取 Form Management 全部页面/组件/服务，集成进 `sbai-vue-startup/`；配套完成开发代理、生产 nginx 与 docker-compose 部署改造。

## 1. 目标与范围

### 1.1 目标

- 后端：`formdata-backend/` 独立 Spring Boot 子工程（保留 `site.yunxiang` 包、8083 端口、context `/api`、dynamic-datasource 双数据源），与 `sbai-ai-startup/` 同级并存，`sbai-ai-startup` 零改动。
- 前端：完整 Form Management 模块（7 视图 + 6 组件 + 2 service），路由 `/forms/*`，与现有 data-entry 并存；菜单新增「表单管理」顶级分组；页面级文案接入五语 i18n。
- 部署：开发 Vite proxy `/api → 8083`；生产 nginx 按路径前缀分流（`/api/v1/`→8080、`/api/`→8083）；docker-compose 增 formdata 容器服务。

### 1.2 范围（明确不做）

- **不集成**种子工程的 BI 控制器（BiChartController / BiQueryController / BiTableDefController / BiAggregationController / BiDataScreenController）及其前端页面——不在 Form Management 范围内。
- 不翻译业务文案：字段类型标签、表单模板内容（formTemplates.js）、校验消息、动态表单字段标题等保留中文；仅菜单/按钮/标题/提示/面包屑等页面级文案入 i18n。
- 不重构 data-entry，不合并两套表单体系，不做 i18n 之外的 UI 定制。
- 不改动 `sbai-ai-startup/`、权威源 `docs/` 三交付物、三套文档体系（信创文档同步已单独完成）。

## 2. 现状核对（改动依据）

### 2.1 后端种子（`dafengqi-formdata-seed`）

- Spring Boot 3.2.10 / Java 17 / Maven；包根 `site.yunxiang`；`server.port 8083` + `servlet.context-path /api`；应用名 `dafengqi-formdata-seed`；jar `dafengqi-formdata-seed-1.0.3.jar`。
- dynamic-datasource：`primary: master`、`strict: false`、`lazy: true`，HikariCP；数据源 `master`（MySQL `jdbc:mysql://localhost:3306/dafengqi`，root/`${DB_PASSWORD:password}`）+ `analysis`（PostgreSQL `jdbc:postgresql://localhost:5432/iot_analysis?sslmode=disable`，postgres/`${PG_PASSWORD:postgres}`）。
- Caffeine cache（cache-names 含 forms/formTypes 及 BI 系）；Hutool；**无 Spring Security**（JWT 由前端注入 Bearer，后端 CORS 全放通 `custom.cors.allowed-origins: "*"`）。
- 表单相关 controller：`FormController`（`/form`：list / get byKey / create / update / delete / `/{id}/generate-tables` / `generate-config/{code}`）、`DynamicFormController`（`/{tableName}`：list 分页 / get / save / update / delete，动态建表）、`FormTypeController`（`/lab/form-type`：all / create / update / delete）。
- 表：`lowcode_form`（表单元数据）、`lab_form_type`（表单类型）；动态表单表按 `{formCode}` 生成。种子工程**无 .sql 脚本**。

### 2.2 前端种子（`dafengqi-vue-seed`）

- Form Management 视图 7 个：`src/views/forms/` `FormList.vue`、`FormTemplateList.vue`、`FormDashboard.vue`、`FormDesigner.vue`、`FormPreview.vue`、`FormSettings.vue`、`FormDataList.vue`。
- 组件 6 个：`src/components/forms/` `FormCanvas.vue`、`FormConditionEditor.vue`、`FormFieldConfig.vue`、`FormFieldPalette.vue`、`FormFieldRenderer.vue`、`FormPreviewRenderer.vue`。
- 服务 2 个：`src/service/FormService.js`（~19KB，407 中文行；唯一外部依赖 `import { get, post, put, del } from '@/utils/request'`）、`src/service/formTemplates.js`（~33KB，480 中文行；依赖 FormService）。
- 路由 `/forms/*`：`form-list`、`form-templates`、`form-dashboard`、`form-designer/:id`、`form-preview/:id`、`form-settings/:id`、`form-data/:id`。
- **无 i18n**（页面文案硬编码中文）；请求封装 `@/utils/request` 为 fetch、baseURL `/api`、JWT Bearer、401 跳登录。
- 依赖核对：仅需 `@/utils/request`（适配点）、`@/service/FormService`、`@/service/formTemplates`、`@primevue/core/api`（FilterMatchMode/FilterOperator）、`primevue/usetoast`、`vue-router`——PrimeVue 版本两工程一致（4.3.1），组件按需导入机制一致，**无需其它依赖**。

### 2.3 SBAI 现状

- 后端 `sbai-ai-startup/`（ai.businessintelligence、8080、JWT Security、Druid、sbai_master）含基础 `dataentry` 包（`/api/v1/data-entry` forms/records CRUD）——保持不动。
- 前端 `sbai-vue-startup/src/`：
  - `api/request.js`：axios 实例 baseURL `http://localhost:8080/api/v1`（绝对地址，**不经过 Vite proxy**，故新增 `/api` proxy 不与其冲突）、token 注入 + 401 跳登录。
  - 已有 `views/data-entry/`（List/FormEditor/DataEntry）、`api/dataEntry.js`。
  - i18n：`src/i18n/index.js` + `src/locales/{zh,en,ja,ko,zh-TW}.json`；菜单 `src/layout/AppMenu.vue` 用 `t('menu.*')` 键。
  - `src/main.js` 已注册 `ToastService`（Form 视图依赖 `primevue/usetoast`，无需新增）。
  - `vite.config.mjs` 当前无 proxy。
  - 路由守卫基于 `localStorage.getItem('token')`。
- 生产部署 `xinchuang/deploy/`：
  - `nginx/nginx.conf`（宿主机版）与 `nginx/nginx.container.conf`（容器版）均为单 `location /api/ → {127.0.0.1|backend}:8080`。
  - `docker/docker-compose.yml`：`backend`（`backend.Dockerfile` 预构建 jar + temurin:21-jre + HEALTHCHECK，环境变量 `SPRING_DATASOURCE_DRUID_*`，`extra_hosts: host.docker.internal:host-gateway`）+ `frontend`（nginx 容器，`frontend.Dockerfile`）。
  - `docker/backend.Dockerfile` 模式：COPY 预构建 jar → 安装 curl → EXPOSE → HEALTHCHECK → ENTRYPOINT java。

## 3. 设计决策（已与用户确认）

| # | 决策点 | 结论 |
|---|--------|------|
| D1 | 后端集成方式 | 独立子工程**整体复制**为 `formdata-backend/`（保留 site.yunxiang 包/8083/双数据源），补建表 SQL |
| D2 | 前端范围 | **完整 Form Management 模块**（7 视图 + 6 组件 + 2 service，路径 `/forms/*`） |
| D3 | 与 data-entry 关系 | 两套**并存**，互不干扰 |
| D4 | 菜单与 i18n | 新增**顶级菜单**「表单管理」+ **五语 i18n**（页面级文案翻译，业务文案中文） |
| D5 | 前端访问后端 | 开发 **Vite proxy** / 生产 **nginx 反代** |
| D6 | formRequest baseURL | `/api` + Vite proxy `/api → 8083` |
| D7 | 生产 nginx 分流 | `location ^~ /api/v1/ → 8080`（SBAI 专属前缀）、`location /api/ → 8083`（其余走 formdata） |

## 4. 改动规格

### 4.1 后端：`formdata-backend/`（新建，整体复制）

| 步骤 | 操作 |
|------|------|
| 4.1.1 | 复制 `dafengqi-formdata-seed/` → 根目录 `formdata-backend/`（含 pom、src 全部 controller/service/mapper/entity/dto/config/aspect/common/util） |
| 4.1.2 | 清理 `.DS_Store`、`target/`、IDE 文件；**不改任何源码** |
| 4.1.3 | 新增 `src/main/resources/db/mysql/schema.sql`：`lowcode_form` + `lab_form_type` 建表（DDL 由 DAO 实际 SQL 推导，见下方规格）；PG 侧 `iot_analysis` 仅被 BI 系引用，本次不建表 |
| 4.1.4 | 验证：`mvn -q -DskipTests package`（exit 0）→ `mvn spring-boot:run`（8083）→ `curl http://localhost:8083/api/form/list` 返回 JSON |

**schema.sql 内容规格**（以源系统 `dafengqi` 库真实表 DDL 为权威——本机 `lowcode_form` 61 行、`lab_form_type` 6 行已有数据；与 `FormDao`/`FormTypeDao` SQL 一致）：

```sql
CREATE TABLE IF NOT EXISTS `lowcode_form` (
  `id`            bigint NOT NULL AUTO_INCREMENT,
  `form_code`     varchar(255) DEFAULT NULL,
  `form_name`     varchar(255) DEFAULT NULL,
  `form_desc`     varchar(500) DEFAULT NULL,
  `form_config`   text,
  `form_schema`   text,
  `status`        int DEFAULT '1',
  `create_by`     varchar(255) DEFAULT NULL,
  `create_time`   datetime DEFAULT NULL,
  `update_by`     varchar(255) DEFAULT NULL,
  `update_time`   datetime DEFAULT NULL,
  `deleted`       int DEFAULT '0',
  `menu_code`     varchar(255) DEFAULT NULL,
  `menu_name`     varchar(255) DEFAULT NULL,
  `form_type_id`  bigint DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='表单表';

CREATE TABLE IF NOT EXISTS `lab_form_type` (
  `id`          bigint NOT NULL AUTO_INCREMENT,
  `name`        varchar(100) NOT NULL,
  `status`      int DEFAULT '1',
  `description` varchar(500) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='表单类型表';
```

- 说明：`deleted` 逻辑删除由 DAO 显式维护（`deleted = 1`），`lab_form_type` 为物理删除（DELETE FROM），与 DAO 行为一致。
- 动态表单数据表 `{formCode}` 由「生成表」动作经 `FormTableService.generateTables` 按需创建（含 `form_status/create_by/ip/create_time/update_time/deleted` 固定列），不在 schema.sql 内预建。
- 本机开发环境 `dafengqi` 库**已存在**上述两表（含数据 61+6），formdata-backend 直接连接即可工作，无需执行 schema.sql；schema.sql 供信创全新环境初始化使用。

### 4.2 前端：新增文件（原样复制）

| 文件 | 来源 |
|------|------|
| `src/views/forms/{FormList,FormTemplateList,FormDashboard,FormDesigner,FormPreview,FormSettings,FormDataList}.vue` | dafengqi `src/views/forms/` |
| `src/components/forms/{FormCanvas,FormConditionEditor,FormFieldConfig,FormFieldPalette,FormFieldRenderer,FormPreviewRenderer}.vue` | dafengqi `src/components/forms/` |
| `src/service/FormService.js`、`src/service/formTemplates.js` | dafengqi `src/service/` |

### 4.3 前端：适配点（最小侵入）

1. **新建 `src/api/formRequest.js`**：axios 实例 `baseURL: '/api'`，拦截器逻辑与现有 `src/api/request.js` 一致（`localStorage` token 注入 Authorization Bearer、401 跳 `/auth/login`）。导出 `get/post/put/del`。
2. **`src/service/FormService.js`**：仅改首行 `import { get, post, put, del } from '@/utils/request';` → `from '@/api/formRequest';`。其余零改动。
3. **i18n**：`src/locales/{zh,en,ja,ko,zh-TW}.json` 各加 `form.*` 键（`menu.form` 顶级分组与子项、`form.{list,templates,dashboard,designer,preview,settings,data}.title`、按钮/空态/确认/提示等页面级文案）；模板内容、字段类型标签、校验消息等业务文案不翻译。
4. **路由 `src/router/index.js`**：在 `path: '/'` + `component: AppLayout` 的现有 `children` 内新增 `/forms` 块 7 条（SBAI 路由为扁平 children，无需 dafengqi 的 `formlayout` 包裹）；**保留 dafengqi 命名路由名**（`form-list`/`form-templates`/`form-dashboard`/`form-designer`/`form-preview`/`form-settings`/`form-data`），使各视图 `router.push({ name: 'form-*' })` 调用零改动；`/forms`、`/forms/templates`、`/forms/dashboard` 为可见路由，`/forms/designer/:id`、`/forms/preview/:id`、`/forms/settings/:id`、`/forms/data/:id` 为隐藏路由（不显示于菜单）；meta 配面包屑 `['表单管理', 子项]`。
5. **菜单 `src/layout/AppMenu.vue`**：新增顶级「表单管理」分组 → 子项 表单列表（`/forms`）/ 模板库（`/forms/templates`）/ 运营仪表盘（`/forms/dashboard`），label 用 `t('form.menu.*')`。
6. **Vite `vite.config.mjs`**：加 `server.proxy = { '/api': { target: 'http://localhost:8083', changeOrigin: true } }`（现有 SBAI axios 绝对地址不受影响）。

### 4.4 生产部署：nginx 前缀分流

**`xinchuang/deploy/nginx/nginx.conf`（宿主机版）** server 块内：

```nginx
location ^~ /api/v1/ { proxy_pass http://127.0.0.1:8080; ...原转发头... }
location /api/       { proxy_pass http://127.0.0.1:8083; ...原转发头... }
```

**`xinchuang/deploy/nginx/nginx.container.conf`（容器版）** 同理：

```nginx
location ^~ /api/v1/ { proxy_pass http://backend:8080; ... }
location /api/       { proxy_pass http://formdata:8083; ... }
```

`^~` 前缀使 `/api/v1/*` 精确命中 SBAI 后端，其余 `/api/*`（`/api/form/*`、`/api/lab/form-type/*`、`/api/{formCode}/*`）进入 formdata。

### 4.5 生产部署：docker-compose + Dockerfile

- **新增 `xinchuang/deploy/docker/formdata.Dockerfile`**：镜像模式镜像 `backend.Dockerfile`（temurin:21-jre + curl + HEALTHCHECK）；COPY 预构建 jar `formdata/dafengqi-formdata-seed-1.0.3.jar`；`EXPOSE 8083`；HEALTHCHECK `curl -fsS http://127.0.0.1:8083/api/form/list`；ENTRYPOINT java。
- **新增 `xinchuang/deploy/formdata/`**：放置构建产物 jar（`mvn package` 产物，命名 `dafengqi-formdata-seed-1.0.3.jar`）。
- **`docker-compose.yml`** 增 `formdata` 服务：
  - build `../docker/formdata.Dockerfile`；`container_name: sbai-formdata`；`ports: "8083:8083"`。
  - 环境变量（relaxed binding，覆盖 application.yml 的 `localhost`）：
    - `SPRING_DATASOURCE_DYNAMIC_DATASOURCE_MASTER_URL=jdbc:mysql://${DB_HOST:-host.docker.internal}:${DB_PORT:-3306}/dafengqi?...`（复用 backend 的 DB_HOST/DB_PORT/DB_USERNAME/DB_PASSWORD 变量族，连接库改为 `dafengqi`）
    - `SPRING_DATASOURCE_DYNAMIC_DATASOURCE_MASTER_USERNAME`、`..._PASSWORD`
    - `SPRING_DATASOURCE_DYNAMIC_DATASOURCE_ANALYSIS_URL=jdbc:postgresql://${PG_HOST:-host.docker.internal}:${PG_PORT:-5432}/iot_analysis?sslmode=disable`、`..._USERNAME=postgres`、`..._PASSWORD=${PG_PASSWORD:-postgres}`
    - `TZ=Asia/Shanghai`
  - `extra_hosts: host.docker.internal:host-gateway`；`restart: unless-stopped`。
- **前端镜像不变**（Form 与 SBAI 共用同一 dist），nginx 容器内前缀分流由 4.4 处理。

### 4.6 后端启动注意

- formdata 后端依赖 MySQL 库 `dafengqi`（`lowcode_form`/`lab_form_type` 由源系统预置或 schema.sql 初始化）。种子工程 `spring.sql.init.mode: never` 不自动建表；动态表由表单设计器「生成表」动作按需创建（`/form/{id}/generate-tables`）。
- 本机 `dafengqi` 库两表已存在（61 表单 + 6 类型），8083 可直接启动联调；信创全新环境需先执行 schema.sql。
- PG `iot_analysis`（analysis 数据源）仅 BI 系功能使用，Form Management 不触达；`dynamic.lazy: true` 下未使用不初始化，PG 不通不影响表单功能。

## 5. 验证计划（验证门）

| # | 门 | 判据 |
|---|----|------|
| G1 | 后端构建 | `mvn -q -DskipTests package` exit 0，产物 jar 生成 |
| G2 | 后端启动 | 8083 启动成功；`curl /api/form/list`、`curl /api/lab/form-type/all` 返回 200 JSON（数据库就绪前提） |
| G3 | 前端构建 | `npx vite build` exit 0（路由/组件/import 全解析） |
| G4 | 开发联调 | Vite dev 下 `/forms` 菜单可达；表单列表→设计器→预览→数据管理 主链路走通（proxy→8083） |
| G5 | 与 data-entry 并存 | `/data-entry/*` 原功能正常；8080 后端原接口回归正常 |
| G6 | 生产配置 | `nginx -t`（若宿主机有 nginx）两配置语法通过；compose `docker compose config` 通过 |
| G7 | 只读约束 | 权威源 `docs/` 三交付物、`sbai-ai-startup/` 源码、三套文档体系（信创同步成果）hash/状态不变 |

## 6. 风险与决策记录

- **R1 生产部署库**：formdata 依赖 `dafengqi`（MySQL）与 `iot_analysis`（PG）两库，信创交付环境需具备对应数据库与建表脚本；schema.sql 落位 4.1.3 并写进部署说明。
- **R2 双系统并存入口**：D7 前缀分流依赖 SBAI 请求必须带 `/api/v1/` 前缀（现状 data-entry 是），formdata 请求必须不带 `/api/v1`（现状 FormService 均不带）——已验证，冲突概率低；若未来 SBAI 新接口走裸 `/api/` 需重审分流规则。
- **R3 无后端鉴权**：formdata 后端无 Spring Security，接口仅靠前端 JWT；安全策略后续独立专项（不入本次范围）。
- **R4 版本差异**：两工程 PrimeVue/vue/vite 版本一致，适配仅 `formRequest` 一层，风险可控。
- **决策记录**：本设计基于 brainstorming 问答（D1-D7）与用户对 nginx 前缀分流的确认；`formdata-backend/` 落位、compose 增服务均为按既有部署模式（backend.Dockerfile/compose backend 服务）的镜像式复制。

## 7. 涉及文件清单（变更/新增）

| 动作 | 路径 |
|------|------|
| 新增 | 根目录 `formdata-backend/`（整体复制 + `src/main/resources/db/mysql/schema.sql`） |
| 新增 | `sbai-vue-startup/src/api/formRequest.js` |
| 新增 | `.../src/views/forms/*.vue`（7）、`.../src/components/forms/*.vue`（6）、`.../src/service/{FormService,formTemplates}.js` |
| 修改 | `.../src/service/FormService.js`（首行 import） |
| 修改 | `.../src/locales/{zh,en,ja,ko,zh-TW}.json`（`form.*` 键） |
| 修改 | `.../src/router/index.js`（`/forms` 块） |
| 修改 | `.../src/layout/AppMenu.vue`（顶级菜单） |
| 修改 | `.../vite.config.mjs`（proxy） |
| 修改 | `xinchuang/deploy/nginx/nginx.conf`、`nginx.container.conf`（前缀分流） |
| 新增 | `xinchuang/deploy/docker/formdata.Dockerfile`、`xinchuang/deploy/formdata/dafengqi-formdata-seed-1.0.3.jar` |
| 修改 | `xinchuang/deploy/docker/docker-compose.yml`（formdata 服务） |
