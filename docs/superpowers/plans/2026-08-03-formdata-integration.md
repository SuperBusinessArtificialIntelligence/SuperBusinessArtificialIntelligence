# Form Management 模块集成 — 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 把大风机（dafengqi）Form Management 完整集成进 SBAI：后端独立子工程 `formdata-backend/`（8083 + context `/api` + 双数据源），前端完整模块（7 视图 + 6 组件 + 2 service + 路由 `/forms/*` + 顶级菜单 + 五语 i18n），开发 Vite proxy 与生产 nginx/compose 部署改造。

**Architecture:** 后端从 `dafengqi-formdata-seed` 整体复制为根目录 `formdata-backend/`（不改源码，仅补 schema.sql），与 `sbai-ai-startup` 并存。前端从 `dafengqi-vue-seed` 复制 13 个文件，请求封装改走新建的 `formRequest.js`（axios baseURL `/api`）。开发经 Vite proxy `/api→8083`；生产 nginx 按前缀分流 `^~ /api/v1/→8080`、`/api/→8083`。页面级文案入五语 i18n（`form.*`），字段类型/模板/校验等业务文案保留中文。

**Tech Stack:** 后端 Spring Boot 3.2.10 / Java 17 / Maven / dynamic-datasource / Caffeine；前端 Vue 3 + Vite 5 + PrimeVue 4.3.1 + axios + 自定义 i18n（`src/i18n`）；部署 nginx + docker compose。

## Global Constraints

- **无 git 仓库**：本工程（根目录及所有子目录）均非 git 仓库。本计划各任务末尾的「提交」步骤一律改为「验证」步骤；如用户另行初始化 git 再按需提交。
- 后端 `formdata-backend/` 为**整体复制**：不得修改任何源码（仅可新增 `src/main/resources/db/mysql/schema.sql` 与清理 `.DS_Store`/`target/`）。
- `sbai-ai-startup/`（8080）**零改动**；现有 data-entry 前端/后端**零改动**；权威源 `docs/` 三交付物与三套文档体系（软件工程/项目管理/CMMI5_Documents）**零改动**。
- 不集成种子工程 BI 控制器与 BI 前端页面；不做 i18n 之外的 UI 定制。
- 前端模块仅改动：`src/api/formRequest.js`（新增）、`src/service/FormService.js`（仅首行 import）、`src/router/index.js`（新增 `/forms` 块）、`src/layout/AppMenu.vue`（新增菜单分组）、`src/locales/{zh,en,ja,ko,zh-TW}.json`（新增 `form` 对象）、`vite.config.mjs`（新增 proxy）。其余 13 个 form 文件**原样复制不改**。
- 命名路由名必须保留 dafengqi 原名：`form-list`/`form-templates`/`form-dashboard`/`form-designer`/`form-preview`/`form-settings`/`form-data`（视图内 `router.push({ name })` 依赖）。
- 业务文案保留中文：字段类型标签（FormFieldConfig/FormFieldPalette/FormFieldRenderer/FormConditionEditor/FormCanvas）、表单模板内容（formTemplates.js 与 FormDesigner 示例表单）、校验消息、动态表单字段组件占位符（请选择/选择日期/上传文件/签名区域等）。
- 本地环境事实：Java 17.0.19、Maven 3.9.16、MySQL 3306（root/password，`dafengqi` 库已含 `lowcode_form` 61 行 + `lab_form_type` 6 行）、PG 5432 开启、Docker daemon 未运行（`docker compose config` 无需 daemon，`docker compose up` 不可验证）。mysql 客户端路径 `/usr/local/mysql/bin/mysql`（不在 PATH）。
- 所有路径以工作目录 `/Users/caosunliu/Documents/Super Business Artificial Intelligence/` 为根。

---

### Task 1: 复制后端子工程 `formdata-backend/`

**Files:**
- Create: `formdata-backend/`（整体复制自 `/Users/caosunliu/Documents/dafengqi/dafengqi-formdata-seed/`）
- Create: `formdata-backend/src/main/resources/db/mysql/schema.sql`
- Verify: `formdata-backend/pom.xml`、`formdata-backend/src/main/resources/application.yml`

**Interfaces:**
- Consumes: 源工程 `/Users/caosunliu/Documents/dafengqi/dafengqi-formdata-seed/`
- Produces: `formdata-backend/` 完整可构建工程；`schema.sql`（供信创全新环境初始化，本机已建表无需执行）

- [ ] **Step 1: 复制源工程**

```bash
cp -R "/Users/caosunliu/Documents/dafengqi/dafengqi-formdata-seed" formdata-backend
rm -f formdata-backend/.DS_Store
rm -rf formdata-backend/target
```

- [ ] **Step 2: 校验复制完整性（不差文件）**

```bash
diff -r --brief "/Users/caosunliu/Documents/dafengqi/dafengqi-formdata-seed/src" formdata-backend/src
```
Expected: 无输出（两目录完全一致）。注意先删掉 `.DS_Store`（若 diff 因 .DS_Store 报差异属正常清理项，确认仅该文件差异）。

- [ ] **Step 3: 新增建表脚本**

创建 `formdata-backend/src/main/resources/db/mysql/schema.sql`，内容以源系统 `dafengqi` 库真实 DDL 为准：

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

- [ ] **Step 4: Maven 构建验证**

```bash
mvn -q -DskipTests package
```
Expected: exit 0，`target/dafengqi-formdata-seed-1.0.3.jar` 生成。

- [ ] **Step 5: 验证门（替代提交）**

```bash
ls formdata-backend/target/dafengqi-formdata-seed-1.0.3.jar
ls formdata-backend/src/main/resources/db/mysql/schema.sql
```
Expected: 两文件均存在。

---

### Task 2: 启动 8083 并验证表单接口

**Files:**
- Verify: `formdata-backend` 启动 + 接口

**Interfaces:**
- Consumes: Task 1 产物
- Produces: 后端可运行的事实基线（`/api/form/list`、`/api/lab/form-type/all` 返回 200 JSON）

- [ ] **Step 1: 后台启动**

```bash
nohup mvn -q spring-boot:run > /tmp/formdata-boot.log 2>&1 &
sleep 25
tail -20 /tmp/formdata-boot.log
```
Expected: `Tomcat started on port 8083`，无启动异常。

- [ ] **Step 2: 验证表单接口**

```bash
curl -s http://localhost:8083/api/form/list | head -c 400; echo
curl -s http://localhost:8083/api/lab/form-type/all | head -c 400; echo
```
Expected: 均返回含 `"code":200` 的 JSON（`form/list` 数据来自 `lowcode_form` 61 行）。

- [ ] **Step 3: 验证动态表数据接口（取一个 formCode）**

```bash
CODE=$(curl -s http://localhost:8083/api/form/list | python3 -c "import sys,json;d=json.load(sys.stdin);rows=d.get('data') or [];print(rows[0]['formCode'] if rows else '')")
echo "formCode=$CODE"
curl -s "http://localhost:8083/api/${CODE}/list?pageNum=1&pageSize=5" | head -c 300; echo
```
Expected: `/api/{code}/list` 返回 200 JSON（可能为空列表，属正常）。注意后端 `/form/list` 返回的是原始 `FormEntity`（`formCode` 驼峰字段），非前端 FormService 映射后的 `code`。

- [ ] **Step 4: 验证门**

```bash
curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8083/api/form/list
```
Expected: `200`。验证完成后保持 8083 运行（后续 G4 联调使用）。

---

### Task 3: 前端复制 13 个 Form 模块文件

**Files:**
- Create: `sbai-vue-startup/src/views/forms/`（7 个 .vue）
- Create: `sbai-vue-startup/src/components/forms/`（6 个 .vue）
- Create: `sbai-vue-startup/src/service/FormService.js`、`.../service/formTemplates.js`

**Interfaces:**
- Consumes: 源 `/Users/caosunliu/Documents/dafengqi/dafengqi-vue-seed/src/`
- Produces: SBAI 前端的 `@/views/forms/*`、`@/components/forms/*`、`@/service/{FormService,formTemplates}.js`（Task 5 路由与 Task 7-10 i18n 依赖）

- [ ] **Step 1: 复制视图**

```bash
cd sbai-vue-startup
mkdir -p src/views/forms
for f in FormList FormTemplateList FormDashboard FormDesigner FormPreview FormSettings FormDataList; do
  cp "/Users/caosunliu/Documents/dafengqi/dafengqi-vue-seed/src/views/forms/${f}.vue" "src/views/forms/${f}.vue"
done
```

- [ ] **Step 2: 复制组件**

```bash
mkdir -p src/components/forms
for f in FormCanvas FormConditionEditor FormFieldConfig FormFieldPalette FormFieldRenderer FormPreviewRenderer; do
  cp "/Users/caosunliu/Documents/dafengqi/dafengqi-vue-seed/src/components/forms/${f}.vue" "src/components/forms/${f}.vue"
done
```

- [ ] **Step 3: 复制服务**

```bash
mkdir -p src/service
cp "/Users/caosunliu/Documents/dafengqi/dafengqi-vue-seed/src/service/FormService.js" src/service/FormService.js
cp "/Users/caosunliu/Documents/dafengqi/dafengqi-vue-seed/src/service/formTemplates.js" src/service/formTemplates.js
```

- [ ] **Step 4: 核对文件数**

```bash
ls src/views/forms | wc -l   # 7
ls src/components/forms | wc -l  # 6
ls src/service | wc -l  # 2
```

- [ ] **Step 5: 验证门**

```bash
node -e "const s=require('fs').readFileSync('src/service/formTemplates.js','utf8'); if(!s.includes('FormService')) process.exit(1); console.log('formTemplates 依赖 OK')"
node -e "const s=require('fs').readFileSync('src/service/FormService.js','utf8'); if(!s.includes(\"@/utils/request\")) process.exit(1); console.log('FormService 原 import 在（Task 4 将替换）')"
```
Expected: 两行均打印 OK。

---

### Task 4: `formRequest.js` + FormService import 适配

**Files:**
- Create: `sbai-vue-startup/src/api/formRequest.js`
- Modify: `sbai-vue-startup/src/service/FormService.js:1`（仅首行 import）

**Interfaces:**
- Consumes: 现有 `src/api/request.js` 的拦截器模式（token 注入 / 401 跳登录）
- Produces: `@/api/formRequest` 具名导出 `{ get, post, put, del }`；FormService 全部请求走 baseURL `/api` → proxy → 8083

- [ ] **Step 1: 新建 formRequest.js**

创建 `src/api/formRequest.js`（镜像 `request.js` 逻辑，仅 baseURL 不同，导出具名函数）：

```js
import axios from 'axios';

const formRequest = axios.create({
    baseURL: '/api'
});

formRequest.interceptors.request.use(
    (config) => {
        const token = localStorage.getItem('token');
        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
        }
        return config;
    },
    (error) => Promise.reject(error)
);

formRequest.interceptors.response.use(
    (response) => response.data,
    (error) => {
        if (error.response && error.response.status === 401) {
            localStorage.removeItem('token');
            localStorage.removeItem('refreshToken');
            localStorage.removeItem('user');
            window.location.href = '/auth/login';
        }
        return Promise.reject(error);
    }
);

export function get(url, params) {
    return formRequest.get(url, { params });
}

export function post(url, data) {
    return formRequest.post(url, data);
}

export function put(url, data) {
    return formRequest.put(url, data);
}

export function del(url) {
    return formRequest.delete(url);
}
```

- [ ] **Step 2: 修改 FormService.js 首行 import**

把 `src/service/FormService.js` 第 1 行
`import { get, post, put, del } from '@/utils/request';`
改为
`import { get, post, put, del } from '@/api/formRequest';`

- [ ] **Step 3: 验证门**

```bash
node -e "const s=require('fs').readFileSync('src/service/FormService.js','utf8'); if(!s.includes(\"@/api/formRequest\")) process.exit(1); if(s.includes('@/utils/request')) process.exit(1); console.log('FormService import 适配 OK')"
node --check <(sed -n '1,40p' src/api/formRequest.js) && echo "formRequest.js 语法 OK"
```
Expected: 两行均 OK。

---

### Task 5: 路由 `/forms` 块

**Files:**
- Modify: `sbai-vue-startup/src/router/index.js`（`path: '/'` + `AppLayout` 的 `children` 内新增）

**Interfaces:**
- Consumes: Task 3 的 7 个视图组件
- Produces: 命名路由 `form-list`/`form-templates`/`form-dashboard`/`form-designer`/`form-preview`/`form-settings`/`form-data`（视图内 `router.push({ name })` 依赖），面包屑 meta 静态中文（沿用 SBAI 现有 meta 非 i18n 惯例）

- [ ] **Step 1: 定位 children 结尾**

在 `src/router/index.js` 中 `path: '/'`、`component: AppLayout` 的 `children` 数组末尾（`/data-entry` 相关路由之后、`]` 之前）插入：

```js
            {
                path: '/forms',
                name: 'form-list',
                meta: { breadcrumb: ['表单管理', '表单列表'] },
                component: () => import('@/views/forms/FormList.vue')
            },
            {
                path: '/forms/templates',
                name: 'form-templates',
                meta: { breadcrumb: ['表单管理', '模板库'] },
                component: () => import('@/views/forms/FormTemplateList.vue')
            },
            {
                path: '/forms/dashboard',
                name: 'form-dashboard',
                meta: { breadcrumb: ['表单管理', '运营仪表盘'] },
                component: () => import('@/views/forms/FormDashboard.vue')
            },
            {
                path: '/forms/designer/:id',
                name: 'form-designer',
                meta: { breadcrumb: ['表单管理', '表单设计器'] },
                component: () => import('@/views/forms/FormDesigner.vue')
            },
            {
                path: '/forms/preview/:id',
                name: 'form-preview',
                meta: { breadcrumb: ['表单管理', '表单预览'] },
                component: () => import('@/views/forms/FormPreview.vue')
            },
            {
                path: '/forms/settings/:id',
                name: 'form-settings',
                meta: { breadcrumb: ['表单管理', '表单设置'] },
                component: () => import('@/views/forms/FormSettings.vue')
            },
            {
                path: '/forms/data/:id',
                name: 'form-data',
                meta: { breadcrumb: ['表单管理', '数据管理'] },
                component: () => import('@/views/forms/FormDataList.vue')
            },
```

注意缩进与现有 `children` 项一致（4 空格 + 项内对齐）。

- [ ] **Step 2: 验证门**

```bash
node -e "
const fs=require('fs');
const s=fs.readFileSync('src/router/index.js','utf8');
['form-list','form-templates','form-dashboard','form-designer','form-preview','form-settings','form-data'].forEach(n=>{ if(!s.includes(\"name: '\"+n+\"'\")) { console.error('missing',n); process.exit(1); } });
console.log('7 个命名路由存在 OK');
"
```
Expected: `7 个命名路由存在 OK`。

---

### Task 6: 菜单顶级分组 + i18n 基础键（5 语）

**Files:**
- Modify: `sbai-vue-startup/src/layout/AppMenu.vue`
- Modify: `sbai-vue-startup/src/locales/{zh,en,ja,ko,zh-TW}.json`

**Interfaces:**
- Consumes: SBAI `t()`（`@/i18n`，点路径查找，params 支持 `{key}` 替换）
- Produces: `menu.formGroup` 顶级分组键（5 语）与 AppMenu「表单管理」分组（表单列表/模板库/运营仪表盘）

- [ ] **Step 1: 5 语 locales 增加 menu.formGroup**

在 `src/locales/{zh,en,ja,ko,zh-TW}.json` 的 `"menu"` 对象内各加 4 个键（注意 JSON 逗号合法性）：

| locale | formGroup | formList | formTemplates | formDashboard |
|--------|-----------|----------|---------------|---------------|
| zh | 表单管理 | 表单列表 | 模板库 | 运营仪表盘 |
| en | Form Management | Forms | Templates | Dashboard |
| ja | フォーム管理 | フォーム一覧 | テンプレート | 運用ダッシュボード |
| ko | 양식 관리 | 양식 목록 | 템플릿 | 운영 대시보드 |
| zh-TW | 表單管理 | 表單列表 | 範本庫 | 營運儀表板 |

- [ ] **Step 2: AppMenu.vue 增加顶级分组**

在 `src/layout/AppMenu.vue` 的 `model` computed 中（`menu.data` 分组之后、`menu.analytics` 之前）插入：

```js
    { separator: true },
    {
        label: t('menu.formGroup'),
        icon: 'pi pi-list',
        items: [
            { label: t('menu.formList'), icon: 'pi pi-fw pi-list', to: '/forms' },
            { label: t('menu.formTemplates'), icon: 'pi pi-fw pi-copy', to: '/forms/templates' },
            { label: t('menu.formDashboard'), icon: 'pi pi-fw pi-th-large', to: '/forms/dashboard' }
        ]
    },
```

- [ ] **Step 3: 验证 JSON 合法 + 菜单键存在**

```bash
for l in zh en ja ko zh-TW; do
  node -e "const j=require('./src/locales/$l.json'); if(!j.menu || !j.menu.formGroup) process.exit(1); console.log('$l OK');"
done
node --check src/layout/AppMenu.vue 2>/dev/null || echo "(vue SFC 不适用 node --check，交由 Task 13 build 校验)"
```
Expected: 5 行 `OK`（vue 文件由 build 校验）。

---

### Task 7: i18n 全量目录（5 语 `form` 对象）

**Files:**
- Modify: `sbai-vue-startup/src/locales/{zh,en,ja,ko,zh-TW}.json`（各加顶层 `"form": {...}`）

**Interfaces:**
- Consumes: SBAI `t()` 点路径查找 + `{param}` 替换
- Produces: 全部 `form.*` 键（Task 8-10 视图替换用）；键名以本目录为唯一事实来源

- [ ] **Step 1: 在 5 个 locale 文件顶层增加 `form` 对象**

给每个 `src/locales/{zh,en,ja,ko,zh-TW}.json` 增加顶层 `form` 键。各语言完整 JSON 如下（先 zh，再按表翻译其余四语）。注意与既有顶层键并列，保持 JSON 合法（首键前/末键后逗号处理）。

**zh.json（基准，键即内容）：**

```json
"form": {
  "common": {
    "all": "全部", "draft": "草稿", "developing": "开发中", "testing": "测试中",
    "published": "已发布", "archived": "已归档", "uncategorized": "未分类",
    "actions": "操作", "search": "搜索", "clear": "清除", "cancel": "取消", "save": "保存",
    "delete": "删除", "edit": "编辑", "view": "查看", "back": "返回", "backDesigner": "返回设计器",
    "export": "导出", "add": "新增", "design": "设计", "data": "数据", "preview": "预览",
    "copy": "复制", "generateTable": "生成表", "fromTable": "从表生成",
    "status": "状态", "version": "版本", "fieldCount": "字段数", "updateTime": "更新时间",
    "formName": "表单名称", "formCode": "表单编码", "category": "分类",
    "submitter": "提交人", "submitTime": "提交时间",
    "loadFailed": "加载失败", "loadFailedMsg": "无法加载表单，请稍后重试",
    "formNotFound": "表单不存在", "unnamed": "未命名表单",
    "total": "共 {count} 条", "selectPlaceholder": "请选择",
    "confirmDeleteTitle": "确认删除", "confirmDeleteMsg": "确定要删除吗？此操作不可恢复。",
    "deletedSuccess": "删除成功", "globalSearch": "全局搜索", "newForm": "新表单",
    "submitSuccess": "提交成功", "validateFailed": "校验失败"
  },
  "menu": {
    "group": "表单管理", "list": "表单列表", "templates": "模板库", "dashboard": "运营仪表盘",
    "designer": "表单设计器", "preview": "表单预览", "settings": "表单设置", "data": "数据管理"
  },
  "list": {
    "title": "表单列表", "subtitle": "管理您的业务表单",
    "createNew": "新建表单", "fromTemplate": "从模板创建", "searchPlaceholder": "搜索表单名称/编码",
    "deletedDetail": "表单 {name} 已删除", "copiedTitle": "复制成功", "copiedDetail": "表单副本已创建",
    "genSuccess": "成功", "genSuccessDetail": "数据库表生成成功",
    "genFailed": "失败", "genFailedDetail": "生成失败",
    "genConfigSuccessDetail": "表单配置已从数据库表更新", "genConfigFailedDetail": "生成配置失败",
    "categoryValue": "分类 {name}", "genTableTitle": "生成数据库表",
    "genTableConfirm": "确认根据表单 {name} 生成数据库表？"
  },
  "templates": {
    "title": "表单模板库", "subtitle": "从预置模板快速创建表单",
    "search": "搜索模板", "hot": "热门", "fieldCountSuffix": "个字段",
    "useThis": "使用此模板", "notFound": "未找到匹配的模板",
    "createdFrom": "已从模板 {name} 创建新表单，共 {count} 个字段"
  },
  "dashboard": {
    "title": "表单运营仪表盘", "totalForms": "表单总数", "totalFields": "字段总数",
    "statusDist": "状态分布", "categoryDist": "分类分布",
    "recentUpdated": "最近更新的表单", "name": "名称"
  },
  "designer": {
    "exportSuccess": "导出成功", "exportDetail": "表单JSON已下载",
    "importSuccess": "导入成功", "importDetail": "已导入 {count} 个字段",
    "importFailed": "导入失败", "importFailedDetail": "解析错误: {msg}",
    "clearSuccess": "已清空", "clearDetail": "所有字段已清除",
    "saveSuccess": "保存成功", "saveDetail": "表单已保存", "saveFailed": "保存失败",
    "submitDetail": "表单数据: {data}",
    "validateDetail": "请检查表单填写",
    "loadFailed": "表单加载失败", "backList": "返回列表",
    "importJson": "导入JSON", "exportJson": "导出JSON", "clearFields": "清空字段",
    "editMode": "编辑模式", "previewMode": "预览模式", "saveAndBack": "保存并返回",
    "importJsonTitle": "导入JSON", "importJsonMsg": "粘贴表单Schema JSON，将替换当前所有字段",
    "import": "导入", "fieldCountSuffix": "个字段", "testSubmit": "测试提交", "formName": "表单名称"
  },
  "preview": {
    "currentUser": "当前用户", "submitDetail": "数据已保存",
    "validateDetail": "请修正表单中的错误",
    "detail": "详情", "back": "返回", "yes": "是", "no": "否", "star": "星",
    "refill": "重新填写", "submit": "提交"
  },
  "settings": {
    "title": "设置", "saveSettings": "保存设置",
    "saveSuccess": "保存成功", "saveDetail": "表单设置已更新", "saveFailed": "保存失败",
    "tabBasic": "基本设置", "tabFlow": "流程配置", "tabIntegration": "集成配置", "tabPermission": "权限配置",
    "desc": "表单描述", "layoutCols": "布局列数", "labelPos": "标签位置",
    "labelTop": "上方", "labelLeft": "左侧", "labelRight": "右侧",
    "flowEnabled": "启用流程审批", "flowNodes": "流程节点 (简化配置)",
    "flowNodesHint": "目前为简化模式，支持节点级联配置", "flowDesignerLater": "完整流程设计器将在后续版本中提供",
    "integrationType": "集成类型", "apiUrl": "接口地址", "apiMethod": "请求方法",
    "apiHeaders": "请求头", "fieldMapping": "字段映射 (JSON)",
    "rolesHint": "输入角色名后回车", "roles": "允许的角色"
  },
  "data": {
    "title": "数据管理", "subtitle": "共 {count} 条提交记录",
    "newData": "新增数据", "editData": "编辑数据",
    "deleteConfirm": "确定要删除这条数据吗？", "deletedDetail": "数据已删除",
    "close": "关闭", "title": "标题"
  }
}
```

**其余四语翻译**（结构与 zh 完全一致，仅值替换；含 `{name}`/`{count}`/`{data}`/`{msg}` 占位符的键值必须保留占位符）：

| 键路径（以 en 为例） | en | ja | ko | zh-TW |
|---|---|---|---|---|
| common.all | All | すべて | 전체 | 全部 |
| common.draft | Draft | 下書き | 초안 | 草稿 |
| common.developing | In Development | 開発中 | 개발 중 | 開發中 |
| common.testing | In Testing | テスト中 | 테스트 중 | 測試中 |
| common.published | Published | 公開済み | 게시됨 | 已發佈 |
| common.archived | Archived | アーカイブ済み | 보관됨 | 已歸檔 |
| common.uncategorized | Uncategorized | 未分類 | 미분류 | 未分類 |
| common.actions | Actions | 操作 | 작업 | 操作 |
| common.search | Search | 検索 | 검색 | 搜尋 |
| common.clear | Clear | クリア | 초기화 | 清除 |
| common.cancel | Cancel | キャンセル | 취소 | 取消 |
| common.save | Save | 保存 | 저장 | 儲存 |
| common.delete | Delete | 削除 | 삭제 | 刪除 |
| common.edit | Edit | 編集 | 편집 | 編輯 |
| common.view | View | 表示 | 보기 | 檢視 |
| common.back | Back | 戻る | 뒤로 | 返回 |
| common.backDesigner | Back to Designer | デザイナーに戻る | 디자이너로 돌아가기 | 返回設計器 |
| common.export | Export | エクスポート | 내보내기 | 匯出 |
| common.add | Add | 追加 | 추가 | 新增 |
| common.design | Design | デザイン | 디자인 | 設計 |
| common.data | Data | データ | 데이터 | 數據 |
| common.preview | Preview | プレビュー | 미리보기 | 預覽 |
| common.copy | Copy | コピー | 복사 | 複製 |
| common.generateTable | Generate Table | テーブル生成 | 테이블 생성 | 產生資料表 |
| common.fromTable | From Table | テーブルから生成 | 테이블에서 생성 | 從資料表產生 |
| common.status | Status | ステータス | 상태 | 狀態 |
| common.version | Version | バージョン | 버전 | 版本 |
| common.fieldCount | Fields | フィールド数 | 필드 수 | 欄位數 |
| common.updateTime | Updated | 更新日時 | 업데이트 시간 | 更新時間 |
| common.formName | Form Name | フォーム名 | 양식 이름 | 表單名稱 |
| common.formCode | Form Code | フォームコード | 양식 코드 | 表單編碼 |
| common.category | Category | カテゴリ | 분류 | 分類 |
| common.submitter | Submitter | 提出者 | 제출자 | 提交人 |
| common.submitTime | Submitted At | 提出日時 | 제출 시간 | 提交時間 |
| common.loadFailed | Load Failed | 読み込み失敗 | 로드 실패 | 載入失敗 |
| common.loadFailedMsg | Unable to load form, please try again later | フォームを読み込めませんでした。後でもう一度お試しください | 양식을 불러올 수 없습니다. 나중에 다시 시도해 주세요 | 無法載入表單，請稍後重試 |
| common.formNotFound | Form Not Found | フォームが存在しません | 양식을 찾을 수 없습니다 | 表單不存在 |
| common.unnamed | Untitled Form | 無題のフォーム | 제목 없는 양식 | 未命名的表單 |
| common.total | {count} records | 計 {count} 件 | 총 {count}건 | 共 {count} 筆 |
| common.selectPlaceholder | Select | 選択してください | 선택해 주세요 | 請選擇 |
| common.confirmDeleteTitle | Confirm Delete | 削除の確認 | 삭제 확인 | 確認刪除 |
| common.confirmDeleteMsg | Are you sure you want to delete? This action cannot be undone. | 削除してもよろしいですか？この操作は元に戻せません。 | 삭제하시겠습니까? 이 작업은 되돌릴 수 없습니다. | 確定要刪除嗎？此操作無法復原。 |
| common.deletedSuccess | Deleted | 削除しました | 삭제됨 | 刪除成功 |
| common.globalSearch | Global Search | 全体検索 | 전체 검색 | 全域搜尋 |
| common.newForm | New Form | 新規フォーム | 새 양식 | 新增表單 |
| common.submitSuccess | Submitted | 送信しました | 제출됨 | 提交成功 |
| common.validateFailed | Validation Failed | 検証失敗 | 유효성 검사 실패 | 驗證失敗 |
| menu.group | Form Management | フォーム管理 | 양식 관리 | 表單管理 |
| menu.list | Forms | フォーム一覧 | 양식 목록 | 表單列表 |
| menu.templates | Templates | テンプレート | 템플릿 | 範本庫 |
| menu.dashboard | Dashboard | 運用ダッシュボード | 운영 대시보드 | 營運儀表板 |
| menu.designer | Form Designer | フォームデザイナー | 양식 디자이너 | 表單設計器 |
| menu.preview | Form Preview | フォームプレビュー | 양식 미리보기 | 表單預覽 |
| menu.settings | Form Settings | フォーム設定 | 양식 설정 | 表單設定 |
| menu.data | Data Management | データ管理 | 데이터 관리 | 資料管理 |
| list.title | Forms | フォーム一覧 | 양식 목록 | 表單列表 |
| list.subtitle | Manage your business forms | ビジネスフォームを管理 | 비즈니스 양식을 관리하세요 | 管理您的業務表單 |
| list.createNew | New Form | 新規フォーム | 새 양식 | 新建表單 |
| list.fromTemplate | From Template | テンプレートから作成 | 템플릿에서 생성 | 從範本建立 |
| list.searchPlaceholder | Search form name/code | フォーム名・コードで検索 | 양식 이름/코드 검색 | 搜尋表單名稱/編碼 |
| list.deletedDetail | Form {name} deleted | フォーム {name} を削除しました | 양식 {name} 삭제됨 | 表單 {name} 已刪除 |
| list.copiedTitle | Copied | コピーしました | 복사됨 | 複製成功 |
| list.copiedDetail | Form copy created | フォームのコピーを作成しました | 양식 복사본이 생성되었습니다 | 表單副本已建立 |
| list.genSuccess | Success | 成功 | 성공 | 成功 |
| list.genSuccessDetail | Database table created | データベーステーブルを作成しました | 데이터베이스 테이블이 생성되었습니다 | 資料庫資料表產生成功 |
| list.genFailed | Failed | 失敗 | 실패 | 失敗 |
| list.genFailedDetail | Generation failed | 生成に失敗しました | 생성 실패 | 產生失敗 |
| list.genConfigSuccessDetail | Form config updated from table | テーブルからフォーム設定を更新しました | 테이블에서 양식 구성을 업데이트했습니다 | 表單設定已從資料表更新 |
| list.genConfigFailedDetail | Config generation failed | 設定の生成に失敗しました | 구성 생성 실패 | 產生設定失敗 |
| list.categoryValue | Category {name} | カテゴリ {name} | 분류 {name} | 分類 {name} |
| list.genTableTitle | Generate Table | データベーステーブルを生成 | 데이터베이스 테이블 생성 | 產生資料庫資料表 |
| list.genTableConfirm | Create the database table for form {name}? | フォーム {name} のテーブルを作成しますか？ | 양식 {name}의 테이블을 생성하시겠습니까? | 確認根據表單 {name} 產生資料庫資料表？ |
| templates.title | Form Templates | フォームテンプレート | 양식 템플릿 | 表單範本庫 |
| templates.subtitle | Quickly create forms from preset templates | プリセットテンプレートからフォームをすばやく作成 | 미리 설정된 템플릿에서 양식을 빠르게 생성 | 從預設範本快速建立表單 |
| templates.search | Search templates | テンプレートを検索 | 템플릿 검색 | 搜尋範本 |
| templates.hot | Popular | 人気 | 인기 | 熱門 |
| templates.fieldCountSuffix | fields | フィールド | 필드 | 個欄位 |
| templates.useThis | Use Template | このテンプレートを使用 | 이 템플릿 사용 | 使用此範本 |
| templates.notFound | No matching templates | 一致するテンプレートがありません | 일치하는 템플릿이 없습니다 | 找不到符合的範本 |
| templates.createdFrom | Created form from template {name} with {count} fields | テンプレート {name} から {count} フィールドのフォームを作成しました | 템플릿 {name}에서 {count}개 필드의 양식을 생성했습니다 | 已從範本 {name} 建立新表單，共 {count} 個欄位 |
| dashboard.title | Form Dashboard | フォーム運用ダッシュボード | 양식 대시보드 | 表單營運儀表板 |
| dashboard.totalForms | Total Forms | フォーム総数 | 총 양식 수 | 表單總數 |
| dashboard.totalFields | Total Fields | フィールド総数 | 총 필드 수 | 欄位總數 |
| dashboard.statusDist | Status Distribution | ステータス分布 | 상태 분포 | 狀態分佈 |
| dashboard.categoryDist | Category Distribution | カテゴリ分布 | 분류 분포 | 分類分佈 |
| dashboard.recentUpdated | Recently Updated | 最近更新されたフォーム | 최근 업데이트된 양식 | 最近更新的表單 |
| dashboard.name | Name | 名前 | 이름 | 名稱 |
| designer.exportSuccess | Exported | エクスポートしました | 내보내기 완료 | 匯出成功 |
| designer.exportDetail | Form JSON downloaded | フォームJSONをダウンロードしました | 양식 JSON 다운로드됨 | 表單 JSON 已下載 |
| designer.importSuccess | Imported | インポートしました | 가져오기 완료 | 匯入成功 |
| designer.importDetail | Imported {count} fields | {count} フィールドをインポートしました | {count}개 필드를 가져왔습니다 | 已匯入 {count} 個欄位 |
| designer.importFailed | Import Failed | インポート失敗 | 가져오기 실패 | 匯入失敗 |
| designer.importFailedDetail | Parse error: {msg} | 解析エラー: {msg} | 구문 분석 오류: {msg} | 解析錯誤: {msg} |
| designer.clearSuccess | Cleared | クリアしました | 지워졌습니다 | 已清空 |
| designer.clearDetail | All fields cleared | すべてのフィールドを削除しました | 모든 필드가 지워졌습니다 | 所有欄位已清除 |
| designer.saveSuccess | Saved | 保存しました | 저장됨 | 儲存成功 |
| designer.saveDetail | Form saved | フォームを保存しました | 양식이 저장되었습니다 | 表單已儲存 |
| designer.saveFailed | Save Failed | 保存失敗 | 저장 실패 | 儲存失敗 |
| designer.submitDetail | Form data: {data} | フォームデータ: {data} | 양식 데이터: {data} | 表單資料: {data} |
| designer.validateDetail | Please check the form | フォームの入力を確認してください | 양식 입력을 확인해 주세요 | 請檢查表單填寫 |
| designer.loadFailed | Form load failed | フォームの読み込みに失敗しました | 양식 로드 실패 | 表單載入失敗 |
| designer.backList | Back to List | 一覧に戻る | 목록으로 돌아가기 | 返回列表 |
| designer.importJson | Import JSON | JSONをインポート | JSON 가져오기 | 匯入 JSON |
| designer.exportJson | Export JSON | JSONをエクスポート | JSON 내보내기 | 匯出 JSON |
| designer.clearFields | Clear Fields | フィールドをクリア | 필드 지우기 | 清空欄位 |
| designer.editMode | Edit Mode | 編集モード | 편집 모드 | 編輯模式 |
| designer.previewMode | Preview Mode | プレビューモード | 미리보기 모드 | 預覽模式 |
| designer.saveAndBack | Save & Back | 保存して戻る | 저장 후 돌아가기 | 儲存並返回 |
| designer.importJsonTitle | Import JSON | JSONをインポート | JSON 가져오기 | 匯入 JSON |
| designer.importJsonMsg | Paste form schema JSON to replace all fields | フォームスキーマJSONを貼り付けてすべてのフィールドを置き換えます | 양식 스키마 JSON을 붙여넣어 모든 필드를 바꿉니다 | 貼上表單 Schema JSON，將取代目前所有欄位 |
| designer.import | Import | インポート | 가져오기 | 匯入 |
| designer.fieldCountSuffix | fields | フィールド | 필드 | 個欄位 |
| designer.testSubmit | Test Submit | テスト送信 | 테스트 제출 | 測試提交 |
| designer.formName | Form Name | フォーム名 | 양식 이름 | 表單名稱 |
| preview.currentUser | Current User | 現在のユーザー | 현재 사용자 | 目前使用者 |
| preview.submitDetail | Data saved | データを保存しました | 데이터가 저장되었습니다 | 資料已儲存 |
| preview.validateDetail | Please correct the errors in the form | フォームのエラーを修正してください | 양식의 오류를 수정해 주세요 | 請修正表單中的錯誤 |
| preview.detail | Details | 詳細 | 상세 | 詳情 |
| preview.back | Back | 戻る | 뒤로 | 返回 |
| preview.yes | Yes | はい | 예 | 是 |
| preview.no | No | いいえ | 아니요 | 否 |
| preview.star | Star | 星 | 별점 | 星 |
| preview.refill | Fill Again | 再入力 | 다시 작성 | 重新填寫 |
| preview.submit | Submit | 送信 | 제출 | 提交 |
| settings.title | Settings | 設定 | 설정 | 設定 |
| settings.saveSettings | Save Settings | 設定を保存 | 설정 저장 | 儲存設定 |
| settings.saveSuccess | Saved | 保存しました | 저장됨 | 儲存成功 |
| settings.saveDetail | Form settings updated | フォーム設定を更新しました | 양식 설정이 업데이트되었습니다 | 表單設定已更新 |
| settings.saveFailed | Save Failed | 保存失敗 | 저장 실패 | 儲存失敗 |
| settings.tabBasic | Basic | 基本設定 | 기본 설정 | 基本設定 |
| settings.tabFlow | Flow | フロー設定 | 흐름 구성 | 流程設定 |
| settings.tabIntegration | Integration | 連携設定 | 통합 구성 | 整合設定 |
| settings.tabPermission | Permissions | 権限設定 | 권한 구성 | 權限設定 |
| settings.desc | Description | 説明 | 설명 | 表單描述 |
| settings.layoutCols | Layout Columns | レイアウト列数 | 레이아웃 열 수 | 版面配置欄數 |
| settings.labelPos | Label Position | ラベル位置 | 라벨 위치 | 標籤位置 |
| settings.labelTop | Top | 上 | 위 | 上方 |
| settings.labelLeft | Left | 左 | 왼쪽 | 左側 |
| settings.labelRight | Right | 右 | 오른쪽 | 右側 |
| settings.flowEnabled | Enable Approval Flow | フロー承認を有効化 | 승인 흐름 사용 | 啟用流程審批 |
| settings.flowNodes | Flow Nodes (Simple) | フローノード（簡易設定） | 흐름 노드(간편 구성) | 流程節點（簡易設定） |
| settings.flowNodesHint | Simplified mode with cascading node config | 簡易モード。ノードのカスケード設定に対応 | 간편 모드로 노드 연계 구성을 지원합니다 | 目前為簡易模式，支援節點級聯設定 |
| settings.flowDesignerLater | Full flow designer coming in a later version | 完全なフローデザイナーは今後のバージョンで提供予定 | 전체 흐름 디자이너는 이후 버전에서 제공됩니다 | 完整流程設計器將在後續版本提供 |
| settings.integrationType | Integration Type | 連携タイプ | 통합 유형 | 整合類型 |
| settings.apiUrl | API URL | API URL | API URL | 介接位址 |
| settings.apiMethod | Method | リクエストメソッド | 요청 메서드 | 請求方法 |
| settings.apiHeaders | Headers | リクエストヘッダー | 요청 헤더 | 請求標頭 |
| settings.fieldMapping | Field Mapping (JSON) | フィールドマッピング（JSON） | 필드 매핑(JSON) | 欄位對映 (JSON) |
| settings.rolesHint | Type a role name and press Enter | ロール名を入力してEnter | 역할 이름을 입력하고 Enter | 輸入角色名稱後按 Enter |
| settings.roles | Allowed Roles | 許可ロール | 허용 역할 | 允許的角色 |
| data.title | Data Management | データ管理 | 데이터 관리 | 資料管理 |
| data.subtitle | {count} submissions | 計 {count} 件の提出 | 총 {count}건 제출 | 共 {count} 筆提交紀錄 |
| data.newData | Add Data | データを追加 | 데이터 추가 | 新增資料 |
| data.editData | Edit Data | データを編集 | 데이터 편집 | 編輯資料 |
| data.deleteConfirm | Delete this record? | このデータを削除しますか？ | 이 데이터를 삭제하시겠습니까? | 確定要刪除這筆資料嗎？ |
| data.deletedDetail | Record deleted | データを削除しました | 데이터가 삭제되었습니다 | 資料已刪除 |
| data.close | Close | 閉じる | 닫기 | 關閉 |
| data.title | Title | タイトル | 제목 | 標題 |

> 注意：`data.title` 与 `form.data.title` 语义冲突——表内最后一个 `data.title` 是「标题」列头，键应为 `form.data.recordTitle`。请将上表 `data.title | Title | タイトル | 제목 | 標題` 这一行命名为 **`data.recordTitle`**，并保留 `data.title = 数据管理`（即「数据管理」页标题），避免键冲突。全表以此修正为准。

- [ ] **Step 2: 验证门（JSON 合法 + 键对齐）**

```bash
for l in zh en ja ko zh-TW; do node -e "require('./src/locales/$l.json'); console.log('$l JSON OK');"; done
node -e "
const zh=require('./src/locales/zh.json');
const flat=(o,p='',r={})=>{for(const k in o){const kk=p?p+'.'+k:k; if(o[k]&&typeof o[k]==='object'&&!Array.isArray(o[k])) flat(o[k],kk,r); else r[kk]=o[k];} return r;};
const zk=Object.keys(flat(zh.form));
['en','ja','ko','zh-TW'].forEach(l=>{
  const j=require('./src/locales/'+l+'.json');
  const lk=Object.keys(flat(j.form));
  const miss=zk.filter(k=>!lk.includes(k)); const extra=lk.filter(k=>!zk.includes(k));
  if(miss.length||extra.length){ console.error(l,'MISSING',miss,'EXTRA',extra); process.exit(1); }
  console.log(l,'键对齐 OK, 共',zk.length,'键');
});
"
```
Expected: 5 行 JSON OK + 4 行键对齐 OK（约 155 键）。

---

### Task 8: FormList / FormTemplateList / FormDashboard 页面级 i18n 替换

**Files:**
- Modify: `sbai-vue-startup/src/views/forms/FormList.vue`
- Modify: `sbai-vue-startup/src/views/forms/FormTemplateList.vue`
- Modify: `sbai-vue-startup/src/views/forms/FormDashboard.vue`

**Interfaces:**
- Consumes: Task 7 的 `form.*` 键 + SBAI `t()`（从 `@/i18n` 导入 `import { t } from '@/i18n';`）
- Produces: 三视图页面级文案替换为 `t('form.x.y')`；业务文案（模板分类名、示例数据等）保留中文

- [ ] **Step 1: 导入 t**

三个视图 `<script setup>` 首部追加 `import { t } from '@/i18n';`（若与 `vue` import 相邻，放在其下）。

- [ ] **Step 2: FormList.vue 字面量替换**

按「源字面量 → `t('key')`」逐项替换（模板与脚本中的每处出现都替换；带 `{param}` 的用第二参数）：
`t` 用法示例：`t('form.list.deletedDetail', { name: formToDelete.value.name })`。

| 源字面量 | 替换为 |
|---|---|
| `'全部'`（筛选选项） | `t('form.common.all')` |
| `'草稿'` | `t('form.common.draft')` |
| `'开发中'` | `t('form.common.developing')` |
| `'测试中'` | `t('form.common.testing')` |
| `'已发布'` | `t('form.common.published')` |
| `'已归档'` | `t('form.common.archived')` |
| `'新表单'`（按钮） | `t('form.common.newForm')` |
| `'删除成功'` | `t('form.common.deletedSuccess')` |
| `` `表单 ${...} 已删除` `` | `t('form.list.deletedDetail', { name: ... })` |
| `'复制成功'` | `t('form.list.copiedTitle')` |
| `'表单副本已创建'` | `t('form.list.copiedDetail')` |
| `'表已生成'` / `'成功'` | `t('form.list.genSuccess')` |
| `'数据库表生成成功'` | `t('form.list.genSuccessDetail')` |
| `'失败'` | `t('form.list.genFailed')` |
| `'生成失败'` | `t('form.list.genFailedDetail')` |
| `'表单配置已从数据库表更新'` | `t('form.list.genConfigSuccessDetail')` |
| `'生成配置失败'` | `t('form.list.genConfigFailedDetail')` |
| `'分类 ' + cat`（getCategoryLabel） | `t('form.list.categoryValue', { name: cat })` |
| `'新建表单'` | `t('form.list.createNew')` |
| `'从模板创建'` | `t('form.list.fromTemplate')` |
| `'搜索表单名称/编码'` | `t('form.list.searchPlaceholder')` |
| `'状态:'` / `'分类:'` | `t('form.common.status') + ':'` / `t('form.common.category') + ':'` |
| `'共 '` + `'条'`（分页文案） | `t('form.common.total', { count })`（保留拼接处 count 变量） |
| `'清除'` | `t('form.common.clear')` |
| `'全局搜索'` | `t('form.common.globalSearch')` |
| `'表单名称'` | `t('form.common.formName')` |
| `'编码'` | `t('form.common.formCode')` |
| `'分类'`（列头） | `t('form.common.category')` |
| `'状态'`（列头） | `t('form.common.status')` |
| `'版本'` | `t('form.common.version')` |
| `'字段数'` | `t('form.common.fieldCount')` |
| `'更新时间'` | `t('form.common.updateTime')` |
| `'操作'` | `t('form.common.actions')` |
| `'设计'` | `t('form.common.design')` |
| `'数据'` | `t('form.common.data')` |
| `'预览'` | `t('form.common.preview')` |
| `'生成表'` | `t('form.common.generateTable')` |
| `'从表生成'` | `t('form.common.fromTable')` |
| `'复制'` | `t('form.common.copy')` |
| `'删除'` | `t('form.common.delete')` |
| `'确认删除'` | `t('form.common.confirmDeleteTitle')` |
| `'确定要删除表单 '` + `'吗'` + `'此操作不可恢复。'` | `t('form.common.confirmDeleteMsg', { name })`（把三段拼接改为带 name 的单键；模板内按现有结构重组） |
| `'取消'` | `t('form.common.cancel')` |
| `'生成数据库表'` | `t('form.list.genTableTitle')` |
| `'确认根据表单 '` + `'生成数据库表'` | `t('form.list.genTableConfirm', { name })` |
| `'生成'`（确认按钮） | `t('form.common.generateTable')`（若上下文为按钮名则用 `t('form.list.genTableTitle')`，按所在位置选择） |

- [ ] **Step 3: FormTemplateList.vue 字面量替换**

| 源字面量 | 替换为 |
|---|---|
| `'全部'`（分类筛选，若为模板分类则保留中文） | 见下：分类名（核心业务/人力资源/服务/行政管理/外部协作）**保留中文**；其余页面级如下 |
| `'创建成功'` | `t('form.list.copiedTitle')` |
| `` `已从模板 ${...} 创建新表单，共 ${...} 个字段` `` | `t('form.templates.createdFrom', { name, count })` |
| `'表单模板库'` | `t('form.templates.title')` |
| `'从预置模板快速创建表单'` | `t('form.templates.subtitle')` |
| `'搜索模板'` | `t('form.templates.search')` |
| `'热门'` | `t('form.templates.hot')` |
| `'个字段'` | `t('form.templates.fieldCountSuffix')` |
| `'使用此模板'` | `t('form.templates.useThis')` |
| `'未找到匹配的模板'` | `t('form.templates.notFound')` |

- [ ] **Step 4: FormDashboard.vue 字面量替换**

| 源字面量 | 替换为 |
|---|---|
| `'全部'` / `'草稿'` / `'开发中'` / `'测试中'` / `'已发布'` / `'已归档'` | `form.common.{all,draft,developing,testing,published,archived}` |
| `'未分类'` | `t('form.common.uncategorized')` |
| `'表单运营仪表盘'` | `t('form.dashboard.title')` |
| `'表单总数'` | `t('form.dashboard.totalForms')` |
| `'字段总数'` | `t('form.dashboard.totalFields')` |
| `'已发布'`（统计卡） | `t('form.common.published')` |
| `'草稿'`（统计卡） | `t('form.common.draft')` |
| `'状态分布'` | `t('form.dashboard.statusDist')` |
| `'分类分布'` | `t('form.dashboard.categoryDist')` |
| `'最近更新的表单'` | `t('form.dashboard.recentUpdated')` |
| `'清除'` | `t('form.common.clear')` |
| `'全局搜索'` | `t('form.common.globalSearch')` |
| `'名称'` | `t('form.dashboard.name')` |
| `'状态'` | `t('form.common.status')` |
| `'字段数'` | `t('form.common.fieldCount')` |
| `'更新时间'` | `t('form.common.updateTime')` |

- [ ] **Step 5: 验证门**

```bash
cd sbai-vue-startup
node -e "
['FormList','FormTemplateList','FormDashboard'].forEach(n=>{
  const s=require('fs').readFileSync('src/views/forms/'+n+'.vue','utf8');
  if(!s.includes(\"@/i18n\")){ console.error(n,'缺 t import'); process.exit(1); }
  if(!s.includes('t(\'form.')){ console.error(n,'无 form.* 键引用'); process.exit(1); }
  console.log(n,'OK');
});
"
```
Expected: 3 行 OK。随后运行 `npx vite build`（若失败且错误指向三视图，先修复再继续；整体 build 门在 Task 13）。

---

### Task 9: FormDesigner 页面级 i18n 替换

**Files:**
- Modify: `sbai-vue-startup/src/views/forms/FormDesigner.vue`

**Interfaces:**
- Consumes: Task 7 键 + `t()`
- Produces: FormDesigner 页面级文案 i18n；**示例表单内容（行 81-111 的示例字段/占位符）与草稿/开发中/测试中/已发布/已归档状态选项保留中文或映射 common 键**（状态选项映射 `form.common.*`）

- [ ] **Step 1: 导入 t**

`<script setup>` 首部追加 `import { t } from '@/i18n';`

- [ ] **Step 2: 字面量替换**

| 源字面量 | 替换为 |
|---|---|
| `'加载失败'` | `t('form.common.loadFailed')` |
| `'无法加载表单，请稍后重试'` | `t('form.common.loadFailedMsg')` |
| `'导出成功'` | `t('form.designer.exportSuccess')` |
| `'表单JSON已下载'` | `t('form.designer.exportDetail')` |
| `'导入成功'` | `t('form.designer.importSuccess')` |
| `` `已导入 ${...} 个字段` `` | `t('form.designer.importDetail', { count })` |
| `` `已从JSON生成 ${...} 个字段` `` | `t('form.designer.importDetail', { count })` |
| `'导入失败'` | `t('form.designer.importFailed')` |
| `` `解析错误: ${...}` `` | `t('form.designer.importFailedDetail', { msg })` |
| `'已清空'` | `t('form.designer.clearSuccess')` |
| `'所有字段已清除'` | `t('form.designer.clearDetail')` |
| `'保存成功'` | `t('form.designer.saveSuccess')` |
| `'表单已保存'` | `t('form.designer.saveDetail')` |
| `'保存失败'` | `t('form.designer.saveFailed')` |
| `'提交成功'` | `t('form.common.submitSuccess')` |
| `` `表单数据: ${...}` `` | `t('form.designer.submitDetail', { data })` |
| `'校验失败'` | `t('form.common.validateFailed')` |
| `'请检查表单填写'` | `t('form.designer.validateDetail')` |
| `'草稿'`/`'开发中'`/`'测试中'`/`'已发布'`/`'已归档'`（状态选项） | `form.common.{draft,developing,testing,published,archived}` |
| `'表单加载失败'` | `t('form.designer.loadFailed')` |
| `'返回列表'` | `t('form.designer.backList')` |
| `'表单名称'` | `t('form.designer.formName')` |
| `'个字段'` | `t('form.designer.fieldCountSuffix')` |
| `'导入JSON'` | `t('form.designer.importJson')` |
| `'导出JSON'` | `t('form.designer.exportJson')` |
| `'清空字段'` | `t('form.designer.clearFields')` |
| `'编辑模式'` | `t('form.designer.editMode')` |
| `'预览模式'` | `t('form.designer.previewMode')` |
| `'保存'`（按钮） | `t('form.common.save')` |
| `'保存并返回'` | `t('form.designer.saveAndBack')` |
| `'粘贴表单Schema JSON，将替换当前所有字段'` | `t('form.designer.importJsonMsg')` |
| `'取消'` | `t('form.common.cancel')` |
| `'导入'` | `t('form.designer.import')` |
| `'未命名表单'`（回退名） | `t('form.common.unnamed')` |
| `'测试提交'` | `t('form.designer.testSubmit')` |

保留中文（业务/示例内容）：行 81 `'示例表单'`、行 83 示例描述、行 96-111 示例表单字段（产品名称/数量/单价/产品A/B/C/客户姓名/意向产品/联系日期/备注/请输入客户姓名/请选择产品/请选择日期/请输入备注）。

- [ ] **Step 3: 验证门**

```bash
cd sbai-vue-startup
node -e "const s=require('fs').readFileSync('src/views/forms/FormDesigner.vue','utf8'); if(!s.includes('@/i18n')||!s.includes('t(\'form.')) process.exit(1); console.log('FormDesigner OK');"
```
Expected: `FormDesigner OK`。

---

### Task 10: FormPreview / FormSettings / FormDataList 页面级 i18n 替换

**Files:**
- Modify: `sbai-vue-startup/src/views/forms/FormPreview.vue`
- Modify: `sbai-vue-startup/src/views/forms/FormSettings.vue`
- Modify: `sbai-vue-startup/src/views/forms/FormDataList.vue`

**Interfaces:**
- Consumes: Task 7 键 + `t()`
- Produces: 三视图页面级文案 i18n；FormDataList 内联渲染组件的字段占位符（请选择/选择日期/选择日期时间/上传文件/上传图片/签名区域/请输入内容）与 FormSettings 业务标签保留中文

- [ ] **Step 1: 导入 t**

三个视图 `<script setup>` 首部追加 `import { t } from '@/i18n';`

- [ ] **Step 2: FormPreview.vue 替换**

| 源字面量 | 替换为 |
|---|---|
| `'错误'` / `'表单不存在'` | `t('form.common.loadFailed')` / `t('form.common.formNotFound')` |
| `'加载失败'` / `'无法加载表单，请稍后重试'` | `t('form.common.loadFailed')` / `t('form.common.loadFailedMsg')` |
| `'当前用户'` | `t('form.preview.currentUser')` |
| `'提交成功'` | `t('form.common.submitSuccess')` |
| `'数据已保存'` | `t('form.preview.submitDetail')` |
| `'校验失败'` | `t('form.common.validateFailed')` |
| `'请修正表单中的错误'` | `t('form.preview.validateDetail')` |
| `'详情'` | `t('form.preview.detail')` |
| `'返回'` | `t('form.preview.back')` |
| `'是'` / `'否'` / `'星'` | `t('form.preview.yes')` / `t('form.preview.no')` / `t('form.preview.star')` |
| `'提交人: '` / `'提交时间: '` | `t('form.common.submitter') + ': '` / `t('form.common.submitTime') + ': '` |
| `'未命名表单'` | `t('form.common.unnamed')` |
| `'重新填写'` | `t('form.preview.refill')` |
| `'提交'` | `t('form.preview.submit')` |

- [ ] **Step 3: FormSettings.vue 替换**

| 源字面量 | 替换为 |
|---|---|
| `'保存成功'` / `'表单设置已更新'` / `'保存失败'` | `t('form.settings.saveSuccess')` / `t('form.settings.saveDetail')` / `t('form.settings.saveFailed')` |
| `'表单不存在'` | `t('form.common.formNotFound')` |
| `'设置'` | `t('form.settings.title')` |
| `'保存设置'` | `t('form.settings.saveSettings')` |
| `'返回设计器'` | `t('form.common.backDesigner')` |
| `'基本设置'`/`'流程配置'`/`'集成配置'`/`'权限配置'` | `t('form.settings.tab{Basic,Flow,Integration,Permission}')` |
| `'表单名称'`/`'表单编码'`/`'表单分类'` | `t('form.common.formName')` / `t('form.common.formCode')` / `t('form.common.category')` |
| `'表单描述'` | `t('form.settings.desc')` |
| `'布局列数'` / `'标签位置'` | `t('form.settings.layoutCols')` / `t('form.settings.labelPos')` |
| `'上方'`/`'左侧'`/`'右侧'` | `t('form.settings.label{Top,Left,Right}')` |
| `'启用流程审批'` | `t('form.settings.flowEnabled')` |
| `'流程节点 (简化配置)'` | `t('form.settings.flowNodes')` |
| `'目前为简化模式，支持节点级联配置'` | `t('form.settings.flowNodesHint')` |
| `'完整流程设计器将在后续版本中提供'` | `t('form.settings.flowDesignerLater')` |
| `'集成类型'`/`'接口地址'`/`'请求方法'`/`'请求头'`/`'字段映射 (JSON)'` | `t('form.settings.integrationType')` / `t('form.settings.apiUrl')` / `t('form.settings.apiMethod')` / `t('form.settings.apiHeaders')` / `t('form.settings.fieldMapping')` |
| `'输入角色名后回车'` / `'允许的角色'` | `t('form.settings.rolesHint')` / `t('form.settings.roles')` |

- [ ] **Step 4: FormDataList.vue 替换**

页面级替换：

| 源字面量 | 替换为 |
|---|---|
| `'提交人'` / `'提交时间'`（列头） | `t('form.common.submitter')` / `t('form.common.submitTime')` |
| `'加载失败'` / `'无法加载表单，请稍后重试'` | `t('form.common.loadFailed')` / `t('form.common.loadFailedMsg')` |
| `'新增数据'` / `'编辑数据'` | `t('form.data.newData')` / `t('form.data.editData')` |
| `'确定要删除这条数据吗'` | `t('form.data.deleteConfirm')` |
| `'已删除'` / `'数据已删除'` | `t('form.common.deletedSuccess')` / `t('form.data.deletedDetail')` |
| `'表单不存在'` | `t('form.common.formNotFound')` |
| `'数据管理'` | `t('form.data.title')` |
| `'共 '`+`'条提交记录'` | `t('form.data.subtitle', { count })` |
| `'搜索'` | `t('form.common.search')` |
| `'新增'` | `t('form.common.add')` |
| `'导出'` | `t('form.common.export')` |
| `'返回设计器'` | `t('form.common.backDesigner')` |
| `'共 '`+`'条'`（分页） | `t('form.common.total', { count })` |
| `'操作'` / `'查看'` / `'编辑'` / `'删除'` | `t('form.common.actions')` / `t('form.common.view')` / `t('form.common.edit')` / `t('form.common.delete')` |
| `'标题'`（弹窗标题） | `t('form.data.recordTitle')` |
| `'关闭'` / `'取消'` / `'保存'` | `t('form.data.close')` / `t('form.common.cancel')` / `t('form.common.save')` |

保留中文（内联渲染组件字段占位符，业务）：`'请选择'`、`'选择日期'`、`'选择日期时间'`、`'上传文件'`、`'上传图片'`、`'签名区域'`、`'请输入内容'`。

- [ ] **Step 5: 验证门**

```bash
cd sbai-vue-startup
node -e "
['FormPreview','FormSettings','FormDataList'].forEach(n=>{
  const s=require('fs').readFileSync('src/views/forms/'+n+'.vue','utf8');
  if(!s.includes('@/i18n')||!s.includes('t(\'form.')){ console.error(n,'缺 t 或 form 键'); process.exit(1); }
  console.log(n,'OK');
});
"
```
Expected: 3 行 OK。

---

### Task 11: Vite proxy

**Files:**
- Modify: `sbai-vue-startup/vite.config.mjs`

**Interfaces:**
- Consumes: 后端 8083（Task 2）
- Produces: 开发环境 `/api` 代理 → 8083（SBAI 现有 axios 绝对地址 `http://localhost:8080/api/v1` 不受影响）

- [ ] **Step 1: 追加 proxy**

在 `vite.config.mjs` 的 `defineConfig` 中追加（保留现有 plugins 等配置）：

```js
    server: {
        proxy: {
            '/api': {
                target: 'http://localhost:8083',
                changeOrigin: true
            }
        }
    },
```

- [ ] **Step 2: 验证门**

```bash
cd sbai-vue-startup
node --check vite.config.mjs && echo "vite.config.mjs 语法 OK"
npx vite --port 5173 > /tmp/vite-dev.log 2>&1 &
sleep 6
curl -s http://localhost:5173/api/form/list | head -c 200; echo
```
Expected: `vite.config.mjs 语法 OK` 且 curl 经 Vite proxy 返回 8083 的 `code:200` JSON。验证后关闭该 vite 进程（`kill %1` 或按需保留供 G4 联调）。

---

### Task 12: 生产 nginx 前缀分流（宿主机版 + 容器版）

**Files:**
- Modify: `xinchuang/deploy/nginx/nginx.conf`
- Modify: `xinchuang/deploy/nginx/nginx.container.conf`

**Interfaces:**
- Consumes: 现有两配置的 `/api/ → 8080|backend:8080` 块
- Produces: `^~ /api/v1/` → SBAI 后端、`/api/` → formdata；`/` 静态不变

- [ ] **Step 1: 修改 nginx.conf（宿主机版）**

把 `location /api/ { proxy_pass http://127.0.0.1:8080; ... }` 块替换为两个 location：

```nginx
        # 反代 SBAI 后端（v1 专属前缀）
        location ^~ /api/v1/ {
            proxy_pass http://127.0.0.1:8080;
            proxy_set_header Host $host;
            proxy_set_header X-Real-IP $remote_addr;
            proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
            proxy_set_header X-Forwarded-Proto $scheme;
            # TODO(CSP/安全头): R-S-002 待建设，接入后在此追加 add_header 策略
        }

        # 反代 formdata 后端（其余 /api 全部）
        location /api/ {
            proxy_pass http://127.0.0.1:8083;
            proxy_set_header Host $host;
            proxy_set_header X-Real-IP $remote_addr;
            proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
            proxy_set_header X-Forwarded-Proto $scheme;
        }
```

- [ ] **Step 2: 修改 nginx.container.conf（容器版）**

同样替换，目标地址 `http://backend:8080` 与 `http://formdata:8083`（其余 header 同 Step 1；两 location 均保留 `# TODO(CSP/安全头)` 注释）。

- [ ] **Step 3: 验证门**

```bash
# 本机若无 nginx 则跳过 nginx -t，改为结构断言
if command -v nginx >/dev/null 2>&1; then nginx -t -c "$PWD/xinchuang/deploy/nginx/nginx.conf" && nginx -t -c "$PWD/xinchuang/deploy/nginx/nginx.container.conf"; fi
for f in xinchuang/deploy/nginx/nginx.conf xinchuang/deploy/nginx/nginx.container.conf; do
  grep -q "^[[:space:]]*location ^~ /api/v1/" "$f" && grep -q "^[[:space:]]*location /api/ {" "$f" && echo "$f 双 location OK";
done
```
Expected: 两文件均打印 `双 location OK`（若本机有 nginx，另见 `syntax is ok`）。

---

### Task 13: docker-compose + formdata.Dockerfile

**Files:**
- Create: `xinchuang/deploy/docker/formdata.Dockerfile`
- Create: `xinchuang/deploy/formdata/`（放置构建 jar）
- Modify: `xinchuang/deploy/docker/docker-compose.yml`

**Interfaces:**
- Consumes: Task 1 的构建产物 jar
- Produces: `formdata` compose 服务 + 镜像；nginx 容器 `formdata:8083` 可解析

- [ ] **Step 1: 放置 jar**

```bash
mkdir -p xinchuang/deploy/formdata
cp formdata-backend/target/dafengqi-formdata-seed-1.0.3.jar xinchuang/deploy/formdata/dafengqi-formdata-seed-1.0.3.jar
```

- [ ] **Step 2: 新建 formdata.Dockerfile**

创建 `xinchuang/deploy/docker/formdata.Dockerfile`（镜像 `backend.Dockerfile` 模式）：

```dockerfile
# Form Management 后端镜像（Spring Boot 3 / Java 21 运行环境，兼容信创 JDK 替换）
# 国产化环境：基础镜像可替换为毕昇 JDK / 麒麟·统信提供的 openjdk:21 镜像（见清单 L2-001）
FROM eclipse-temurin:21-jre

# HEALTHCHECK 依赖 curl：temurin:21-jre 不自带，显式安装
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY formdata/dafengqi-formdata-seed-1.0.3.jar /app/dafengqi-formdata-seed-1.0.3.jar

ENV TZ=Asia/Shanghai \
    SPRING_PROFILES_ACTIVE=default

EXPOSE 8083

HEALTHCHECK --interval=30s --timeout=5s --retries=3 \
  CMD curl -fsS http://127.0.0.1:8083/api/form/list || exit 1

ENTRYPOINT ["java", "-Xms512m", "-Xmx1024m", "-jar", "/app/dafengqi-formdata-seed-1.0.3.jar"]
```

- [ ] **Step 3: docker-compose.yml 增加 formdata 服务**

在 `services:` 下、`frontend:` 之前插入：

```yaml
  formdata:
    build:
      context: ..
      dockerfile: docker/formdata.Dockerfile
    container_name: sbai-formdata
    ports:
      - "8083:8083"
    environment:
      - SPRING_DATASOURCE_DYNAMIC_DATASOURCE_MASTER_URL=jdbc:mysql://${DB_HOST:-host.docker.internal}:${DB_PORT:-3306}/dafengqi?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false
      - SPRING_DATASOURCE_DYNAMIC_DATASOURCE_MASTER_USERNAME=${DB_USERNAME:-root}
      - SPRING_DATASOURCE_DYNAMIC_DATASOURCE_MASTER_PASSWORD=${DB_PASSWORD:-password}
      - SPRING_DATASOURCE_DYNAMIC_DATASOURCE_ANALYSIS_URL=jdbc:postgresql://${PG_HOST:-host.docker.internal}:${PG_PORT:-5432}/iot_analysis?sslmode=disable
      - SPRING_DATASOURCE_DYNAMIC_DATASOURCE_ANALYSIS_USERNAME=${PG_USERNAME:-postgres}
      - SPRING_DATASOURCE_DYNAMIC_DATASOURCE_ANALYSIS_PASSWORD=${PG_PASSWORD:-postgres}
      - TZ=Asia/Shanghai
    extra_hosts:
      - "host.docker.internal:host-gateway"
    restart: unless-stopped
```

- [ ] **Step 4: 验证门**

```bash
docker compose -f xinchuang/deploy/docker/docker-compose.yml config > /dev/null && echo "compose config OK"
grep -q "formdata:" xinchuang/deploy/docker/docker-compose.yml && echo "formdata 服务已加"
grep -q "formdata:8083" xinchuang/deploy/nginx/nginx.container.conf && echo "容器 nginx 指向 formdata OK"
```
Expected: 三行 OK（`docker compose config` 无需 daemon）。

---

### Task 14: 全量验证门 G1-G7

**Files:**
- Verify: 全部产物

**Interfaces:**
- Consumes: Task 1-13 全部产物
- Produces: 完成判定（G1-G7）

- [ ] **Step 1: G1 后端构建**（若已由 Task 1 通过，标记为通过并跳过重跑）

```bash
mvn -q -DskipTests package -f formdata-backend/pom.xml && echo "G1 PASS"
```

- [ ] **Step 2: G2 后端启动 + 接口**

```bash
curl -s http://localhost:8083/api/form/list | head -c 120; echo
curl -s http://localhost:8083/api/lab/form-type/all | head -c 120; echo
```
Expected: 两接口 `"code":200` JSON。若 8083 已由 Task 2 运行则直接通过。

- [ ] **Step 3: G3 前端构建**

```bash
cd sbai-vue-startup
npx vite build 2>&1 | tail -5
```
Expected: `built in` 且无 error。若报错，按错误定位（常见：路由未导出/import 未解析/@primevue/core 解析），修复后重跑。

- [ ] **Step 4: G4 开发联调**

```bash
npx vite --port 5173 > /tmp/vite-dev.log 2>&1 &
sleep 6
# 经 Vite proxy 验证三端点可达（表单列表 / 类型 / 首个表单动态数据）
curl -s http://localhost:5173/api/form/list | head -c 120; echo
curl -s http://localhost:5173/api/lab/form-type/all | head -c 120; echo
```
Expected: 均 `"code":200`（proxy→8083）。浏览器人工抽查：登录后菜单出现「表单管理」分组，进入表单列表→设计器→预览→数据管理链路无报错。

- [ ] **Step 5: G5 与 data-entry 并存**

```bash
# SBAI 后端原接口（8080）回归
curl -s http://localhost:8080/api/v1/data-entry/forms | head -c 120; echo
```
Expected: 返回 SBAI 后端 JSON（200/401 视登录态，但请求确实打到 8080 而非 8083，且 8080 进程未受影响）。

- [ ] **Step 6: G6 生产配置**

```bash
docker compose -f xinchuang/deploy/docker/docker-compose.yml config >/dev/null && echo "compose config PASS"
if command -v nginx >/dev/null 2>&1; then nginx -t -c "$PWD/xinchuang/deploy/nginx/nginx.conf" && echo "nginx.conf PASS"; nginx -t -c "$PWD/xinchuang/deploy/nginx/nginx.container.conf" && echo "nginx.container.conf PASS"; else echo "本机无 nginx，跳过 nginx -t（结构断言已在 Task 12 完成）"; fi
```

- [ ] **Step 7: G7 只读约束**

```bash
# 权威源三交付物未被改动（与信创同步阶段记录的 hash 比对）
md5 -q docs/信创适配测试清单.md docs/信创适配测试清单.xlsx docs/xinchuang-test-cases.json
```
Expected: `d5bd00359f59a24cb97287c178c60ed5`、`ccfedbb15fabdcb393e955bcf5be703e`、`0504fb5a3c2cbf5b88807b06417b8c81`（与任务开始一致）。另确认 `sbai-ai-startup/` 源码未改动（无改动记录即可；非 git 无法 diff，靠 Task 约束 + 本次未触碰）。

- [ ] **Step 8: 收尾**

更新台账 `.superpowers/sdd/progress.md`，追加 Form 集成阶段记录（任务完成情况、G1-G7 结果、遗留项）。若 8083 / 5173 后台进程不再需要，按需关闭（`kill %1`）。

---

## Self-Review 记录

- **Spec 覆盖**：D1（Task 1/2）、D2（Task 3/5）、D3（Task 14 G5）、D4（Task 6/7/8/9/10）、D5-D6（Task 4/11）、D7（Task 12）、compose/Dockerfile（Task 13）、验证门（Task 14 G1-G7）、风险 R1（Task 1 schema.sql + Task 13 部署 env）、R2（Task 12 前缀分流）、R4（Task 4 formRequest 单层适配）。
- **占位符扫描**：本计划各步骤均含实际命令/代码/键目录；无 TBD/TODO。
- **类型/命名一致性**：命名路由名、`form.*` 键名、`t()` 用法、env 变量名（`SPRING_DATASOURCE_DYNAMIC_DATASOURCE_{MASTER,ANALYSIS}_*`）跨任务一致；`form.data.recordTitle` 已修正与 `form.data.title` 的冲突。
- **注意**：本工程无 git 仓库，提交步骤已按 Global Constraints 改为验证步骤；如需版本控制由用户另行决定。
