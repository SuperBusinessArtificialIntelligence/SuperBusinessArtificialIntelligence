# SQL Lab 工作台 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增 `/sql-lab` SQL 工作台（多标签编辑、数据源结构树双击插入、运行/格式化/清空、结果表、CSV 导出、查询历史、保存的查询），对齐 Apache Superset SQL Lab。

**Architecture:** 独立页面 `src/views/olap/SqlLab.vue`（与现有 MDX 工作台 Workbench.vue 并存）；数据源级联加载复用 Explore 页已验证的 `loadReqId` 守卫 + `backfilling` 标志模式；持久化用 localStorage（`sbai.sqlLab.saved` / `sbai.sqlLab.history`，后端无查询持久化端点——设计决策，后端持久化列为后续项）；SQL 编辑器沿用项目现有 `Textarea` 模式（不引入新依赖）。

**Tech Stack:** Vue 3 `<script setup>` + PrimeVue 4（组件经 PrimeVueResolver 自动导入）+ `@/api/datasources`（`list`/`getSchemas`/`getTables`/`getColumns`/`executeQuery`）+ 自研 `@/i18n`。

**Spec:** P2 路线图（`docs/superpowers/specs/2026-07-31-explore-chart-builder-design.md` L109）："SQL Lab 工作台（多标签/结构树/结果导出/保存查询/历史）"。

## Global Constraints

- 项目无测试框架（package.json 仅有 lint/build 脚本）→ 每个任务以 `npx vite build` 通过 + 手动检查点作为验证门；不要新增测试框架
- 构建命令：`npx vite build`（工作目录 `sbai-vue-startup`，预期 3–7s 通过，仅有无害 chunk 体积警告；偶发超时则加大 timeout 重试）
- i18n 必须用 `t('sqlLab.KEY')` / `t('menu.KEY')`；所有 5 种语言（zh/en/ko/ja/zh-TW）JSON 键必须齐全且键按字母序排序（用 Python 脚本批量写，`json.dump(..., ensure_ascii=False, indent=4)` + 末尾换行）；新增 `sqlLab` 命名空间
- locale 文件：`src/locales/{zh,en,ko,ja,zh-TW}.json`
- 持久化：localStorage 键 `sbai.sqlLab.saved`（保存的查询数组）与 `sbai.sqlLab.history`（历史数组，最多 50 条）；解析失败容错为 `[]`
- 数据源下拉为全局选择（顶部工具栏），作用于所有标签；`executeQuery(dsId, sql)` 返回 `res.data`，结果行 = `data.rows || data || []`，列 = 首行 `Object.keys`，耗时 = `data.executionTime`（秒字符串，带 `s` 后缀）
- 级联加载模式（与 Explore.vue 一致）：`loadReqId` 递增守卫（仅当真正发起请求时递增）+ 在守卫分支内清空下游状态；`backfilling` 标志供回填场景
- 保持不翻译：SQL 关键字、操作符、表名/列名、mock 数据值、SQL 片段
- 不加代码注释；复用 common 键（save/cancel/delete/confirm/noData/loading）；toast summary=短名词/detail=句子，插值 `{n}`
- PrimeVue 组件经 `PrimeVueResolver` 自动导入（vite.config.mjs），无需手动 import；仅 `useToast`/`useConfirm` 等组合式函数需显式导入
- 每任务末尾提交说明（项目当前非 git 仓库：跳过 `git commit`，仅列出"变更文件清单"供人工提交）
- 不引入新 npm 依赖（SQL 编辑器沿用 Textarea，不装 monaco/codemirror）

---

### Task 1: 脚手架 — locale 键、路由、菜单、SqlLab.vue 骨架

**Files:**
- Modify: `src/locales/{zh,en,ko,ja,zh-TW}.json`（新增 `sqlLab` 命名空间 + `menu.sqlLab`）
- Modify: `src/router/index.js`（新增 `/sql-lab` 路由，置于 `explore` 路由后）
- Modify: `src/layout/AppMenu.vue`（"数据分析"组新增菜单项，置于"图表探索"之后）
- Create: `src/views/olap/SqlLab.vue`（骨架：工具栏 + TabView 双空态）

**Interfaces:**
- Produces: `src/views/olap/SqlLab.vue` 骨架（后续任务填充）；`menu.sqlLab` 键；`sqlLab.*` 键全量（后续任务直接引用，不再改 locale）

- [ ] **Step 1: 写入 locale 键（5 语言）**

在 `sbai-vue-startup` 下运行以下 Python 脚本（值即最终文案）：

```python
import json
LANG = ['zh', 'en', 'ko', 'ja', 'zh-TW']
V = {
# (zh, en, ko, ja, zh-TW)
'title': ('SQL 工作台', 'SQL Lab', 'SQL 랩', 'SQL ラボ', 'SQL 工作台'),
'newTab': ('新建标签', 'New Tab', '새 탭', '新規タブ', '新增頁籤'),
'run': ('运行', 'Run', '실행', '実行', '執行'),
'format': ('格式化', 'Format', '포맷', '整形', '格式化'),
'clear': ('清空', 'Clear', '지우기', 'クリア', '清空'),
'exportCsv': ('导出 CSV', 'Export CSV', 'CSV 내보내기', 'CSV エクスポート', '匯出 CSV'),
'exportSuccess': ('CSV 已导出', 'CSV exported', 'CSV가 내보내졌습니다', 'CSVをエクスポートしました', 'CSV 已匯出'),
'exportFailed': ('导出失败', 'Failed to export', '내보내기 실패', 'エクスポート失敗', '匯出失敗'),
'saveQuery': ('保存查询', 'Save Query', '쿼리 저장', 'クエリを保存', '儲存查詢'),
'savedQueries': ('已保存的查询', 'Saved Queries', '저장된 쿼리', '保存済みクエリ', '已儲存的查詢'),
'queryName': ('查询名称', 'Query Name', '쿼리 이름', 'クエリ名', '查詢名稱'),
'queryNamePlaceholder': ('输入查询名称', 'Enter a query name', '쿼리 이름을 입력하세요', 'クエリ名を入力', '輸入查詢名稱'),
'saveQuerySuccess': ('查询已保存', 'Query saved', '쿼리가 저장되었습니다', 'クエリを保存しました', '查詢已儲存'),
'deleteQuery': ('删除查询', 'Delete Query', '쿼리 삭제', 'クエリを削除', '刪除查詢'),
'deleteQueryConfirm': ('确定删除该查询吗？', 'Delete this query?', '이 쿼리를 삭제하시겠습니까?', 'このクエリを削除しますか?', '確定刪除該查詢嗎？'),
'deleteFailed': ('删除失败', 'Failed to delete', '삭제 실패', '削除失敗', '刪除失敗'),
'loadFailed': ('加载失败', 'Failed to load', '로드 실패', '読み込み失敗', '載入失敗'),
'history': ('查询历史', 'Query History', '쿼리 기록', 'クエリ履歴', '查詢歷史'),
'noHistory': ('暂无历史记录', 'No history yet', '기록이 없습니다', '履歴はありません', '尚無歷史紀錄'),
'clearHistory': ('清空历史', 'Clear History', '기록 지우기', '履歴をクリア', '清空歷史'),
'historyCleared': ('历史已清空', 'History cleared', '기록이 지워졌습니다', '履歴をクリアしました', '歷史已清空'),
'load': ('加载', 'Load', '불러오기', '読み込む', '載入'),
'runTime': ('耗时', 'Time', '소요 시간', '所要時間', '耗時'),
'rows': ('行数', 'Rows', '행 수', '行数', '列數'),
'noResults': ('无结果', 'No results', '결과 없음', '結果なし', '無結果'),
'queryFailed': ('查询失败', 'Query failed', '쿼리 실패', 'クエリ失敗', '查詢失敗'),
'selectDatasource': ('选择数据源', 'Select a Data Source', '데이터 소스 선택', 'データソースを選択', '選擇資料源'),
'datasource': ('数据源', 'Data Source', '데이터 소스', 'データソース', '資料源'),
'schema': ('模式', 'Schema', '스키마', 'スキーマ', '模式'),
'tables': ('数据表', 'Tables', '테이블', 'テーブル', '資料表'),
'columns': ('字段', 'Columns', '컬럼', 'カラム', '欄位'),
'selectSchema': ('选择模式', 'Select a Schema', '스키마 선택', 'スキーマを選択', '選擇模式'),
'runFirst': ('请先选择数据源并输入 SQL', 'Select a data source and enter SQL first', '데이터 소스와 SQL을 먼저 입력하세요', 'データソースとSQLを先に入力してください', '請先選擇資料源並輸入 SQL'),
'closeTab': ('关闭标签', 'Close Tab', '탭 닫기', 'タブを閉じる', '關閉頁籤'),
'defaultTabName': ('查询', 'Query', '쿼리', 'クエリ', '查詢'),
'unsavedConfirm': ('该标签有未保存的修改，确定关闭吗？', 'This tab has unsaved changes. Close it anyway?', '저장하지 않은 변경 사항이 있습니다. 닫으시겠습니까?', '未保存の変更があります。閉じますか?', '此頁籤有未儲存的變更，確定關閉嗎？'),
'savedQueriesEmpty': ('暂无保存的查询', 'No saved queries', '저장된 쿼리가 없습니다', '保存済みクエリはありません', '尚無已儲存的查詢'),
'insertHint': ('双击数据表或字段插入到 SQL', 'Double-click a table or column to insert it into the SQL', '테이블이나 컬럼을 더블클릭하여 SQL에 삽입하세요', 'テーブルまたはカラムをダブルクリックしてSQLに挿入', '雙擊資料表或欄位插入到 SQL'),
'emptyHint': ('输入 SQL 并点击运行', 'Enter SQL and click Run', 'SQL을 입력하고 실행을 클릭하세요', 'SQLを入力して実行をクリック', '輸入 SQL 並點擊執行'),
'exportEmpty': ('没有可导出的结果', 'No results to export', '내보낼 결과가 없습니다', 'エクスポートする結果がありません', '沒有可匯出的結果'),
}
for lang in LANG:
    p = f'src/locales/{lang}.json'
    d = json.load(open(p))
    d.setdefault('sqlLab', {})
    for k, v in V.items():
        d['sqlLab'][k] = v[LANG.index(lang)]
    d['menu']['sqlLab'] = {'zh': 'SQL 工作台', 'en': 'SQL Lab', 'ko': 'SQL 랩', 'ja': 'SQL ラボ', 'zh-TW': 'SQL 工作台'}[lang]
    d['sqlLab'] = dict(sorted(d['sqlLab'].items()))
    d['menu'] = dict(sorted(d['menu'].items()))
    with open(p, 'w') as f:
        json.dump(d, f, ensure_ascii=False, indent=4)
        f.write('\n')
print('done')
```

- [ ] **Step 2: 注册路由**

编辑 `src/router/index.js`：在 `explore` 路由块（path: '/explore'）之后新增：

```js
{
    path: '/sql-lab',
    name: 'sql-lab',
    component: () => import('@/views/olap/SqlLab.vue'),
    meta: { breadcrumb: ['SQL Lab'] }
},
```

（`meta.breadcrumb` 与相邻路由写法一致——先读相邻路由块的 meta 写法照抄。）

- [ ] **Step 3: 添加菜单项**

编辑 `src/layout/AppMenu.vue` "数据分析"组，在 `menu.explore`（/explore）项之后插入：

```js
{ label: t('menu.sqlLab'), icon: 'pi pi-fw pi-database', to: '/sql-lab' },
```

- [ ] **Step 4: 创建 SqlLab.vue 骨架**

创建 `src/views/olap/SqlLab.vue`：

```vue
<script setup>
import { ref } from 'vue';
import { t } from '@/i18n';

const activeIndex = ref(0);
const tabs = ref([
    { id: Date.now(), title: t('sqlLab.defaultTabName'), sql: '', results: [], columns: [], time: '', error: '', loading: false, savedSql: '', dirty: false }
]);
</script>

<template>
    <div class="sql-lab p-4">
        <div class="flex flex-wrap gap-3 items-center justify-between mb-3">
            <div class="flex flex-wrap gap-3 items-center">
                <span class="text-surface-900 dark:text-surface-0 font-medium text-xl">{{ t('sqlLab.title') }}</span>
            </div>
            <div class="flex gap-2">
                <Button :label="t('sqlLab.newTab')" icon="pi pi-plus" size="small" />
            </div>
        </div>
        <TabView v-model:activeIndex="activeIndex">
            <TabPanel v-for="tab in tabs" :key="tab.id" :header="tab.title">
                <div class="flex align-items-center justify-content-center border-round surface-ground" style="min-height: 360px">
                    <span class="text-color-secondary">{{ t('sqlLab.emptyHint') }}</span>
                </div>
            </TabPanel>
        </TabView>
    </div>
</template>

<style lang="scss" scoped>
.sql-lab {
    min-height: 100%;
}
</style>
```

- [ ] **Step 5: 构建验证**

运行 `npx vite build`（工作目录 `sbai-vue-startup`）。
预期：✓ built（3–7s）；仅 chunk 体积警告。
手动检查（无浏览器则跳过，记入 Task 7）：菜单"数据分析"组出现"SQL 工作台"，点击后显示单标签空态；切换语言 5 语言均正常显示。

- [ ] **Step 6: 变更清单**

本任务变更文件：`src/locales/*.json`×5、`src/router/index.js`、`src/layout/AppMenu.vue`、`src/views/olap/SqlLab.vue`（新建）。

---

### Task 2: 多标签引擎

**Files:**
- Modify: `src/views/olap/SqlLab.vue`（标签数组操作、新建/关闭/重命名、dirty 追踪、关闭确认）

**Interfaces:**
- Consumes: Task 1 的 `tabs`/`activeIndex` 骨架
- Produces: `newTab()`、`removeTab(index)`、`renameTab` 状态、`activeTab` computed（供 Task 3/4/5/6 使用）

- [ ] **Step 1: 替换脚本为多标签引擎**

将 `src/views/olap/SqlLab.vue` 的 `<script setup>` 整体替换为（onSqlInput 方案）：

```js
<script setup>
import { ref, computed } from 'vue';
import { useToast } from 'primevue/usetoast';
import { useConfirm } from 'primevue/useconfirm';
import { t } from '@/i18n';

const toast = useToast();
const confirm = useConfirm();

const tabs = ref([]);
const activeIndex = ref(0);
const editingTabId = ref(null);
const editingName = ref('');

const activeTab = computed(() => tabs.value[activeIndex.value] || null);

function newTab() {
    const tab = { id: Date.now() + Math.random(), title: t('sqlLab.defaultTabName'), sql: '', results: [], columns: [], time: '', error: '', loading: false, savedSql: '', dirty: false };
    tabs.value.push(tab);
    activeIndex.value = tabs.value.length - 1;
    return tab;
}

function removeTab(id) {
    const idx = tabs.value.findIndex((tb) => tb.id === id);
    if (idx === -1) return;
    tabs.value.splice(idx, 1);
    if (tabs.value.length === 0) {
        newTab();
        return;
    }
    if (activeIndex.value >= tabs.value.length) activeIndex.value = tabs.value.length - 1;
    else if (activeIndex.value > idx) activeIndex.value -= 1;
}

function onTabClose(tab) {
    if (tab.dirty) {
        confirm.require({
            message: t('sqlLab.unsavedConfirm'),
            header: t('common.confirm'),
            icon: 'pi pi-exclamation-triangle',
            acceptLabel: t('common.delete'),
            rejectLabel: t('common.cancel'),
            accept: () => removeTab(tab.id)
        });
        return;
    }
    removeTab(tab.id);
}

function onSqlInput() {
    if (activeTab.value) activeTab.value.dirty = activeTab.value.sql !== activeTab.value.savedSql;
}

function startRename(tab) {
    editingTabId.value = tab.id;
    editingName.value = tab.title;
}

function commitRename() {
    const name = editingName.value.trim();
    if (editingTabId.value !== null && name) {
        const tab = tabs.value.find((tb) => tb.id === editingTabId.value);
        if (tab) tab.title = name;
    }
    editingTabId.value = null;
    editingName.value = '';
}
</script>
```

（注意：本项目 PrimeVue 4.3.1 的 TabView/TabPanel 无 `closable` 属性、无 `tab-close` 事件——关闭按钮放在 `#header` 插槽中手动实现，见 Step 2。）

- [ ] **Step 2: 替换模板**

将 `<template>` 整体替换为：

```html
<template>
    <div class="sql-lab p-4">
        <div class="flex flex-wrap gap-3 items-center justify-between mb-3">
            <div class="flex flex-wrap gap-3 items-center">
                <span class="text-surface-900 dark:text-surface-0 font-medium text-xl">{{ t('sqlLab.title') }}</span>
            </div>
            <div class="flex gap-2">
                <Button :label="t('sqlLab.newTab')" icon="pi pi-plus" size="small" @click="newTab" />
            </div>
        </div>
        <TabView v-model:activeIndex="activeIndex">
            <TabPanel v-for="tab in tabs" :key="tab.id">
                <template #header>
                    <div class="flex items-center gap-2">
                        <InputText
                            v-if="editingTabId === tab.id"
                            v-model="editingName"
                            size="small"
                            class="w-32"
                            autofocus
                            @keyup.enter="commitRename"
                            @blur="commitRename"
                        />
                        <span v-else class="cursor-pointer select-none" @dblclick="startRename(tab)">
                            {{ tab.title }}<span v-if="tab.dirty" class="text-yellow-500 ml-1">*</span>
                        </span>
                        <i v-if="tabs.length > 1" class="pi pi-times text-xs text-surface-400 hover:text-color cursor-pointer ml-2" @click.stop="onTabClose(tab)"></i>
                    </div>
                </template>
                <div class="flex align-items-center justify-content-center border-round surface-ground" style="min-height: 360px">
                    <span class="text-color-secondary">{{ t('sqlLab.emptyHint') }}</span>
                </div>
            </TabPanel>
        </TabView>
    </div>
</template>
```

（关闭图标用 `@click.stop` 防止触发 TabView 头部激活事件；仅当标签数 > 1 时显示。）

- [ ] **Step 3: 构建验证**

`npx vite build` → ✓ built。
手动检查（无浏览器则跳过，记入 Task 7）：新建标签 → 标签数+1 且自动激活；双击标签标题 → 内联重命名（Enter/失焦提交）；标签有修改 → 标题出现 `*`；关闭有修改的标签 → 确认弹窗（取消不关闭）；关闭到 0 个时自动补一个空标签。

- [ ] **Step 4: 变更清单**

本任务变更文件：`src/views/olap/SqlLab.vue`。

---

### Task 3: 数据源结构树面板

**Files:**
- Modify: `src/views/olap/SqlLab.vue`（左侧结构树：数据源→模式→表→字段级联加载 + 双击插入）

**Interfaces:**
- Consumes: `@/api/datasources` 的 `list`/`getSchemas`/`getTables`/`getColumns`（已验证存在）
- Produces: `selectedDatasourceId`（全局）、`schemas`/`tables`/`columnsByTable` 状态、`insertAtCursor(text)`（供 Task 4+ 复用）、`sqlEditorRef`

- [ ] **Step 1: 脚本新增级联加载与插入**

先将脚本顶部 import 行替换为（Task 2 的 import 是 `import { ref, computed } from 'vue';`）：

```js
import { ref, computed, watch, onMounted, nextTick } from 'vue';
import { list as listDatasources, getSchemas, getTables, getColumns } from '@/api/datasources';
```

（`@/api/datasources` 的 import 行后续 Task 4 还会往里面加 `executeQuery`。）

然后在 `const activeTab = computed(...)` 之后新增：

```js
const dataSources = ref([]);
const selectedDatasourceId = ref(null);
const schemas = ref([]);
const tables = ref([]);
const columnsByTable = ref({});
const expandedTables = ref({});
const schemasLoading = ref(false);
const tablesLoading = ref(false);
const columnsLoading = ref(false);
let loadReqId = 0;

const sqlEditorRef = ref(null);

const selectedSchema = ref(null);

onMounted(async () => {
    try {
        const res = await listDatasources();
        const dsList = res.data || [];
        dataSources.value = dsList;
        if (dsList.length > 0) selectedDatasourceId.value = dsList[0].id;
    } catch (e) {
        console.error('Failed to load datasources', e);
    }
});

watch(
    () => selectedDatasourceId.value,
    async (newDsId) => {
        schemas.value = [];
        tables.value = [];
        columnsByTable.value = {};
        selectedSchema.value = null;
        if (!newDsId) return;
        const reqId = ++loadReqId;
        schemasLoading.value = true;
        try {
            const res = await getSchemas(newDsId);
            if (reqId !== loadReqId) return;
            schemas.value = (res.data || []).map((s) => {
                const name = typeof s === 'string' ? s : s.name || s;
                return { label: name, value: name };
            });
        } catch (e) {
            console.error('Failed to load schemas', e);
        } finally {
            if (reqId === loadReqId) schemasLoading.value = false;
        }
    }
);

watch(
    () => selectedSchema.value,
    async (newSchema) => {
        tables.value = [];
        columnsByTable.value = {};
        if (!newSchema || !selectedDatasourceId.value) return;
        const reqId = ++loadReqId;
        tablesLoading.value = true;
        try {
            const res = await getTables(selectedDatasourceId.value, newSchema);
            if (reqId !== loadReqId) return;
            tables.value = (res.data || []).map((tb) => {
                const name = typeof tb === 'string' ? tb : tb.name || tb.tableName;
                return { label: name, value: name };
            });
        } catch (e) {
            console.error('Failed to load tables', e);
        } finally {
            if (reqId === loadReqId) tablesLoading.value = false;
        }
    }
);

async function loadColumns(tb) {
    if (columnsByTable.value[tb.value]) return;
    if (!selectedSchema.value || !selectedDatasourceId.value) return;
    const reqId = ++loadReqId;
    columnsLoading.value = true;
    try {
        const res = await getColumns(selectedDatasourceId.value, selectedSchema.value, tb.value);
        if (reqId !== loadReqId) return;
        const seen = new Set();
        const cols = [];
        (res.data || []).forEach((col) => {
            const name = col.columnName || col.name || col;
            if (!seen.has(name)) {
                seen.add(name);
                cols.push({ label: name, value: name });
            }
        });
        columnsByTable.value[tb.value] = cols;
    } catch (e) {
        console.error('Failed to load columns', e);
    } finally {
        if (reqId === loadReqId) columnsLoading.value = false;
    }
}

function toggleTable(tb) {
    if (expandedTables.value[tb.value]) {
        expandedTables.value[tb.value] = false;
        return;
    }
    expandedTables.value[tb.value] = true;
    loadColumns(tb);
}

function insertAtCursor(text) {
    const tab = activeTab.value;
    if (!tab) return;
    const ta = Array.isArray(sqlEditorRef.value) ? sqlEditorRef.value[activeIndex.value] : sqlEditorRef.value;
    if (!ta) {
        tab.sql += text;
        onSqlInput();
        return;
    }
    const start = ta.selectionStart != null ? ta.selectionStart : tab.sql.length;
    const end = ta.selectionEnd != null ? ta.selectionEnd : start;
    tab.sql = tab.sql.slice(0, start) + text + tab.sql.slice(end);
    onSqlInput();
    nextTick(() => {
        ta.focus();
        const pos = start + text.length;
        ta.setSelectionRange(pos, pos);
    });
}
```

（`sqlEditorRef` 会同时被多个 TabPanel 内的 Textarea 引用，Vue 3 会把 v-for 中的同名 ref 收集为数组——Task 3 阶段尚无 Textarea（值为 null，走 `tab.sql += text` 分支）；Task 4 加入 Textarea 后按 `activeIndex` 取当前面板的实例。注意两个 watch 的引用顺序：`selectedSchema` 的 ref 声明在其 watch 之前。）

- [ ] **Step 2: 模板新增结构树面板**

将 `<TabPanel>` 内部的空态块（`<div class="flex align-items-center justify-content-center ...">` 所在区域）整体替换为左右分栏：左列结构树（数据源下拉在顶部工具栏，不在此列）、右列编辑区占位：

```html
<div class="grid grid-cols-12 gap-3">
    <div class="col-span-12 lg:col-span-3 border border-surface-200 dark:border-surface-700 rounded-lg p-3">
        <div class="flex flex-column gap-3">
            <div class="field mb-0">
                <label class="text-xs text-surface-500 block mb-1">{{ t('sqlLab.schema') }}</label>
                <Dropdown v-model="selectedSchema" :options="schemas" optionLabel="label" optionValue="value" :placeholder="t('sqlLab.selectSchema')" :loading="schemasLoading" class="w-full" />
            </div>
            <div class="text-xs text-surface-500">{{ t('sqlLab.tables') }}</div>
            <div class="border border-surface-200 dark:border-surface-700 rounded-lg p-2 overflow-auto" style="max-height: 420px">
                <div v-if="tablesLoading" class="text-sm text-surface-400 p-2">{{ t('common.loading') }}</div>
                <div v-else-if="!tables.length" class="text-sm text-surface-400 p-2">{{ t('common.noData') }}</div>
                <div v-for="tb in tables" :key="tb.value" class="mb-1">
                    <div
                        class="flex items-center gap-2 px-2 py-1 rounded cursor-pointer hover:bg-surface-100 dark:hover:bg-surface-800 text-sm"
                        @dblclick="insertAtCursor(tb.value)"
                        @click="toggleTable(tb)"
                    >
                        <i :class="expandedTables[tb.value] ? 'pi pi-chevron-down text-xs' : 'pi pi-chevron-right text-xs'" class="text-surface-400"></i>
                        <i class="pi pi-table text-xs text-primary"></i>
                        <span>{{ tb.label }}</span>
                    </div>
                    <div v-if="expandedTables[tb.value]" class="ml-5">
                        <div v-if="columnsLoading && !columnsByTable[tb.value]" class="text-xs text-surface-400 px-2 py-1">{{ t('common.loading') }}</div>
                        <div
                            v-for="col in columnsByTable[tb.value] || []"
                            :key="col.value"
                            class="flex items-center gap-2 px-2 py-1 rounded cursor-pointer hover:bg-surface-100 dark:hover:bg-surface-800 text-xs"
                            @dblclick="insertAtCursor(col.value)"
                        >
                            <i class="pi pi-hashtag text-xs text-surface-400"></i>
                            <span>{{ col.label }}</span>
                        </div>
                    </div>
                </div>
            </div>
            <div class="text-xs text-surface-400">{{ t('sqlLab.insertHint') }}</div>
        </div>
    </div>
    <div class="col-span-12 lg:col-span-9">
        <div class="flex align-items-center justify-content-center border-round surface-ground" style="min-height: 360px">
            <span class="text-color-secondary">{{ t('sqlLab.emptyHint') }}</span>
        </div>
    </div>
</div>
```

顶部工具栏（标题行右侧按钮组，"新建标签"按钮之前）新增全局数据源下拉：

```html
<Dropdown v-model="selectedDatasourceId" :options="dataSources" optionLabel="name" optionValue="id" :placeholder="t('sqlLab.selectDatasource')" class="w-64" />
```

- [ ] **Step 3: 构建验证**

`npx vite build` → ✓ built。
手动检查（无浏览器则跳过，记入 Task 7）：选择数据源 → 模式加载（单选自动选中）；选择模式 → 表列表；点击表展开 → 字段列表（懒加载一次）；双击表名/字段名 → 插入到 SQL 光标处；切换数据源 → 结构树清空重载。

- [ ] **Step 4: 变更清单**

本任务变更文件：`src/views/olap/SqlLab.vue`。

---

### Task 4: 运行/格式化/清空 + 结果表

**Files:**
- Modify: `src/views/olap/SqlLab.vue`（右侧编辑区：SQL 编辑器 + 操作按钮 + 结果表）

**Interfaces:**
- Consumes: `executeQuery(dsId, sql)`（`@/api/datasources`）、Task 3 的 `activeTab`/`sqlEditorRef`/`insertAtCursor`
- Produces: `run(tab)`、`formatSql(tab)`、`clearTab(tab)`（Task 5 在 `run` 中追加历史记录调用）

- [ ] **Step 1: 脚本新增运行/格式化/清空**

在脚本中新增（把 `executeQuery` 加入 Task 3 已有的 `@/api/datasources` import 行，不新建 import 行）：

```js
async function run(tab) {
    if (!selectedDatasourceId.value) {
        toast.add({ severity: 'warn', summary: t('sqlLab.run'), detail: t('sqlLab.selectDatasource'), life: 3000 });
        return;
    }
    if (!tab.sql.trim()) {
        toast.add({ severity: 'warn', summary: t('sqlLab.run'), detail: t('sqlLab.runFirst'), life: 3000 });
        return;
    }
    tab.loading = true;
    tab.error = '';
    try {
        const res = await executeQuery(selectedDatasourceId.value, tab.sql);
        const data = res.data || {};
        const rows = data.rows || data || [];
        tab.results = rows;
        tab.columns = rows.length > 0 ? Object.keys(rows[0]) : [];
        tab.time = data.executionTime ? `${data.executionTime}s` : '';
        tab.savedSql = tab.sql;
        tab.dirty = false;
    } catch (e) {
        console.error('SQL query failed', e);
        tab.results = [];
        tab.columns = [];
        tab.error = e?.response?.data?.message || e.message || '';
        toast.add({ severity: 'error', summary: t('sqlLab.queryFailed'), detail: tab.error || t('sqlLab.loadFailed'), life: 3000 });
    } finally {
        tab.loading = false;
    }
}

function formatSql(tab) {
    if (!tab.sql.trim()) return;
    tab.sql = tab.sql
        .replace(/\s+/g, ' ')
        .replace(/\b(SELECT|FROM|WHERE|AND|OR|ORDER BY|GROUP BY|HAVING|LIMIT|JOIN|LEFT|RIGHT|INNER|OUTER|ON|AS|INSERT|UPDATE|DELETE|SET|INTO|VALUES)\b/gi, (m) => '\n' + m.toUpperCase())
        .trim();
    onSqlInput();
}

function clearTab(tab) {
    tab.sql = '';
    tab.results = [];
    tab.columns = [];
    tab.time = '';
    tab.error = '';
    tab.savedSql = '';
    tab.dirty = false;
}
```

- [ ] **Step 2: 模板替换编辑区**

将右侧编辑区占位（`<div class="col-span-12 lg:col-span-9">` 内的空态块）替换为（所有绑定均用 v-for 的 `tab`，**不要**用 `activeTab`——TabView 的 TabPanel 全部常驻挂载（v-show 切换），用 `activeTab` 会让每个标签页共享同一份结果/SQL）：

```html
<div class="col-span-12 lg:col-span-9 flex flex-column gap-3">
    <div class="flex gap-2 flex-wrap">
        <Button :label="t('sqlLab.run')" icon="pi pi-play" severity="primary" :loading="tab.loading" @click="run(tab)" />
        <Button :label="t('sqlLab.format')" icon="pi pi-code" severity="secondary" outlined @click="formatSql(tab)" />
        <Button :label="t('sqlLab.clear')" icon="pi pi-trash" severity="secondary" outlined @click="clearTab(tab)" />
    </div>
    <Textarea
        ref="sqlEditorRef"
        v-model="tab.sql"
        class="w-full font-mono text-sm"
        rows="10"
        spellcheck="false"
        style="background: #1e1e2e; color: #cdd6f4; border: none; border-radius: 6px; padding: 12px; resize: vertical"
        @input="onSqlInput"
    />
    <div class="flex items-center gap-3 text-xs text-surface-500">
        <Tag v-if="tab.time" :value="t('sqlLab.runTime') + ': ' + tab.time" severity="info" />
        <span v-if="tab.columns.length">{{ t('sqlLab.rows') + ': ' + tab.results.length }}</span>
    </div>
    <div class="border border-surface-200 dark:border-surface-700 rounded-lg">
        <DataTable :value="tab.results || []" size="small" :rows="10" :rowsPerPageOptions="[10, 20, 50]" :paginator="tab.results.length > 10" class="text-sm" stripedRows>
            <Column v-for="col in tab.columns" :key="col" :field="col" :header="col" sortable headerClass="whitespace-nowrap" />
            <template #empty>
                <div class="p-4 text-center">
                    <i class="pi pi-database text-2xl text-color-secondary mb-2"></i>
                    <div>{{ tab.sql ? t('sqlLab.noResults') : t('sqlLab.emptyHint') }}</div>
                </div>
            </template>
        </DataTable>
    </div>
</div>
```

- [ ] **Step 3: 构建验证**

`npx vite build` → ✓ built。
手动检查（无浏览器则跳过，记入 Task 7）：空 SQL 运行 → warn toast；未选数据源 → warn toast；正常 SQL → 结果表 + 耗时 Tag + 行数；错误 SQL → error toast 且结果区清空；格式化 → 关键字换行大写；清空 → SQL 与结果清空。

- [ ] **Step 4: 变更清单**

本任务变更文件：`src/views/olap/SqlLab.vue`。

---

### Task 5: CSV 导出 + 查询历史

**Files:**
- Modify: `src/views/olap/SqlLab.vue`（CSV 导出按钮/函数 + 历史侧栏/对话框 + `run` 内追加历史记录）

**Interfaces:**
- Consumes: Task 4 的 `run(tab)`（本任务在其中插入 `recordHistory(tab)` 调用）
- Produces: `history` ref（localStorage `sbai.sqlLab.history`）、`recordHistory(tab)`、`loadHistoryItem(item)`、`clearHistory()`

- [ ] **Step 1: 脚本新增 CSV 导出与历史**

在脚本中新增：

```js
const HISTORY_KEY = 'sbai.sqlLab.history';
const history = ref([]);
const showHistoryDialog = ref(false);

function loadHistory() {
    try {
        history.value = JSON.parse(localStorage.getItem(HISTORY_KEY) || '[]');
    } catch (e) {
        history.value = [];
    }
}

function persistHistory() {
    try {
        localStorage.setItem(HISTORY_KEY, JSON.stringify(history.value.slice(0, 50)));
    } catch (e) {
        console.error('Failed to persist history', e);
    }
}

function recordHistory(tab) {
    if (!tab.sql.trim()) return;
    history.value.unshift({
        id: Date.now() + Math.random(),
        datasourceId: selectedDatasourceId.value,
        sql: tab.sql,
        time: tab.time,
        updatedAt: new Date().toISOString()
    });
    persistHistory();
}

function loadHistoryItem(item) {
    const tab = newTab();
    tab.sql = item.sql;
    tab.savedSql = item.sql;
    tab.title = item.sql.split('\n')[0].slice(0, 20) || t('sqlLab.defaultTabName');
    selectedDatasourceId.value = item.datasourceId;
    onSqlInput();
    showHistoryDialog.value = false;
}

function deleteHistoryItem(item) {
    history.value = history.value.filter((h) => h.id !== item.id);
    persistHistory();
}

function clearHistory() {
    history.value = [];
    persistHistory();
    toast.add({ severity: 'success', summary: t('sqlLab.historyCleared'), detail: t('sqlLab.historyCleared'), life: 2500 });
}

function csvEscape(v) {
    const s = v == null ? '' : String(v);
    return /[",\n]/.test(s) ? '"' + s.replace(/"/g, '""') + '"' : s;
}

function exportCsv(tab) {
    if (!tab.columns.length || !tab.results.length) {
        toast.add({ severity: 'warn', summary: t('sqlLab.exportFailed'), detail: t('sqlLab.exportEmpty'), life: 3000 });
        return;
    }
    const lines = [tab.columns.map(csvEscape).join(','), ...tab.results.map((r) => tab.columns.map((c) => csvEscape(r[c])).join(','))];
    const blob = new Blob(['\ufeff' + lines.join('\n')], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `${(tab.title || 'query').replace(/[\\/:*?"<>|]/g, '_')}.csv`;
    a.click();
    URL.revokeObjectURL(url);
    toast.add({ severity: 'success', summary: t('sqlLab.exportSuccess'), detail: `${lines.length - 1} ${t('sqlLab.rows')}`, life: 2500 });
}
```

- [ ] **Step 2: `run` 内追加历史记录**

在 Task 4 的 `run()` 中，`tab.dirty = false;` 之后追加：

```js
        recordHistory(tab);
```

- [ ] **Step 3: onMounted 加载历史 + 模板新增按钮与对话框**

1. `onMounted` 中追加 `loadHistory();`
2. 工具栏（顶部按钮组）在"新建标签"按钮后新增：

```html
<Button :label="t('sqlLab.history')" icon="pi pi-history" size="small" severity="secondary" outlined @click="showHistoryDialog = true" />
```

3. 操作行（Task 4 的按钮组，在 v-for 的 TabPanel 内）在"清空"后新增导出按钮（用 `tab` 绑定，不用 `activeTab`）：

```html
<Button :label="t('sqlLab.exportCsv')" icon="pi pi-download" severity="secondary" outlined :disabled="!tab.columns.length" @click="exportCsv(tab)" />
```

4. 模板末尾（`</template>` 前）新增历史对话框：

```html
<Dialog v-model:visible="showHistoryDialog" :header="t('sqlLab.history')" :modal="true" :style="{ width: '560px' }">
    <div class="flex justify-content-between align-items-center mb-3">
        <span class="text-sm text-surface-500">{{ history.length }}</span>
        <Button :label="t('sqlLab.clearHistory')" icon="pi pi-trash" severity="danger" text size="small" :disabled="!history.length" @click="clearHistory" />
    </div>
    <div v-if="!history.length" class="p-4 text-center text-color-secondary">
        <i class="pi pi-history text-3xl mb-2"></i>
        <div>{{ t('sqlLab.noHistory') }}</div>
    </div>
    <div v-else class="flex flex-column gap-2" style="max-height: 420px; overflow-y: auto">
        <div v-for="item in history" :key="item.id" class="border border-surface-200 dark:border-surface-700 rounded-lg p-3">
            <div class="flex justify-content-between align-items-center gap-2 mb-1">
                <span class="font-mono text-xs text-surface-700 dark:text-surface-200 truncate flex-1">{{ item.sql }}</span>
                <div class="flex gap-1 flex-none">
                    <Button icon="pi pi-upload" text rounded size="small" v-tooltip.top="t('sqlLab.load')" @click="loadHistoryItem(item)" />
                    <Button icon="pi pi-times" text rounded size="small" severity="danger" v-tooltip.top="t('common.delete')" @click="deleteHistoryItem(item)" />
                </div>
            </div>
            <div class="text-xs text-surface-400">
                {{ new Date(item.updatedAt).toLocaleString() }}<span v-if="item.time"> · {{ t('sqlLab.runTime') + ': ' + item.time }}</span>
            </div>
        </div>
    </div>
</Dialog>
```

- [ ] **Step 4: 构建验证**

`npx vite build` → ✓ built。
手动检查（无浏览器则跳过，记入 Task 7）：运行成功 → 历史新增一条（含耗时/时间戳）；刷新页面历史仍在；历史加载 → 新标签回填 SQL 并切到该数据源；单条删除/清空历史 → 本地存储同步；导出 CSV → 下载文件可用 Excel 打开（中文不乱码，BOM 生效）；无结果时导出按钮禁用。

- [ ] **Step 5: 变更清单**

本任务变更文件：`src/views/olap/SqlLab.vue`。

---

### Task 6: 保存的查询

**Files:**
- Modify: `src/views/olap/SqlLab.vue`（保存查询对话框 + 已保存列表对话框 + 加载/删除）

**Interfaces:**
- Consumes: Task 5 的 `newTab()`、`onSqlInput()`、`t('sqlLab.*')` 键
- Produces: `savedQueries` ref（localStorage `sbai.sqlLab.saved`）、`confirmSaveQuery()`、`loadSavedQuery(q)`、`deleteSavedQuery(q)`

- [ ] **Step 1: 脚本新增保存查询逻辑**

在脚本中新增：

```js
const SAVED_KEY = 'sbai.sqlLab.saved';
const savedQueries = ref([]);
const showSaveDialog = ref(false);
const showSavedDialog = ref(false);
const saveName = ref('');

function loadSaved() {
    try {
        savedQueries.value = JSON.parse(localStorage.getItem(SAVED_KEY) || '[]');
    } catch (e) {
        savedQueries.value = [];
    }
}

function persistSaved() {
    try {
        localStorage.setItem(SAVED_KEY, JSON.stringify(savedQueries.value));
    } catch (e) {
        console.error('Failed to persist saved queries', e);
    }
}

function openSaveDialog() {
    const tab = activeTab.value;
    if (!tab || !tab.sql.trim()) {
        toast.add({ severity: 'warn', summary: t('sqlLab.saveQuery'), detail: t('sqlLab.runFirst'), life: 3000 });
        return;
    }
    saveName.value = tab.title !== t('sqlLab.defaultTabName') ? tab.title : tab.sql.split('\n')[0].slice(0, 30);
    showSaveDialog.value = true;
}

function confirmSaveQuery() {
    const tab = activeTab.value;
    if (!tab) return;
    const name = saveName.value.trim() || tab.sql.split('\n')[0].slice(0, 30) || t('sqlLab.defaultTabName');
    const existing = savedQueries.value.find((q) => q.name === name);
    const record = {
        id: existing ? existing.id : Date.now() + Math.random(),
        name,
        datasourceId: selectedDatasourceId.value,
        sql: tab.sql,
        updatedAt: new Date().toISOString()
    };
    if (existing) {
        savedQueries.value = savedQueries.value.map((q) => (q.id === existing.id ? record : q));
    } else {
        savedQueries.value.unshift(record);
    }
    persistSaved();
    showSaveDialog.value = false;
    saveName.value = '';
    toast.add({ severity: 'success', summary: t('sqlLab.saveQuerySuccess'), detail: name, life: 2500 });
}

function loadSavedQuery(q) {
    const tab = newTab();
    tab.sql = q.sql;
    tab.savedSql = q.sql;
    tab.title = q.name;
    if (q.datasourceId) selectedDatasourceId.value = q.datasourceId;
    onSqlInput();
    showSavedDialog.value = false;
}

function deleteSavedQuery(q) {
    confirm.require({
        message: t('sqlLab.deleteQueryConfirm'),
        header: t('common.confirm'),
        icon: 'pi pi-exclamation-triangle',
        acceptLabel: t('common.delete'),
        rejectLabel: t('common.cancel'),
        accept: () => {
            savedQueries.value = savedQueries.value.filter((s) => s.id !== q.id);
            persistSaved();
            toast.add({ severity: 'success', summary: t('common.delete'), detail: t('sqlLab.deleteQuery'), life: 2500 });
        }
    });
}
```

- [ ] **Step 2: onMounted 加载 + 模板新增按钮与两个对话框**

1. `onMounted` 中追加 `loadSaved();`
2. 工具栏（顶部按钮组）"历史"按钮后新增：

```html
<Button :label="t('sqlLab.savedQueries')" icon="pi pi-bookmark" size="small" severity="secondary" outlined @click="showSavedDialog = true" />
<Button :label="t('sqlLab.saveQuery')" icon="pi pi-save" size="small" @click="openSaveDialog" />
```

3. 模板末尾（`</template>` 前）新增保存对话框与已保存列表对话框：

```html
<Dialog v-model:visible="showSaveDialog" :header="t('sqlLab.saveQuery')" :modal="true" :style="{ width: '420px' }">
    <div class="flex flex-column gap-3">
        <label class="text-xs text-surface-500">{{ t('sqlLab.queryName') }}</label>
        <InputText v-model="saveName" class="w-full" :placeholder="t('sqlLab.queryNamePlaceholder')" @keyup.enter="confirmSaveQuery" autofocus />
        <span class="font-mono text-xs text-surface-400 truncate">{{ activeTab?.sql }}</span>
    </div>
    <template #footer>
        <Button :label="t('common.cancel')" icon="pi pi-times" severity="secondary" @click="showSaveDialog = false" />
        <Button :label="t('common.save')" icon="pi pi-check" @click="confirmSaveQuery" />
    </template>
</Dialog>

<Dialog v-model:visible="showSavedDialog" :header="t('sqlLab.savedQueries')" :modal="true" :style="{ width: '560px' }">
    <div v-if="!savedQueries.length" class="p-4 text-center text-color-secondary">
        <i class="pi pi-bookmark text-3xl mb-2"></i>
        <div>{{ t('sqlLab.savedQueriesEmpty') }}</div>
    </div>
    <div v-else class="flex flex-column gap-2" style="max-height: 420px; overflow-y: auto">
        <div v-for="q in savedQueries" :key="q.id" class="border border-surface-200 dark:border-surface-700 rounded-lg p-3">
            <div class="flex justify-content-between align-items-center gap-2 mb-1">
                <span class="text-sm font-medium truncate flex-1">{{ q.name }}</span>
                <div class="flex gap-1 flex-none">
                    <Button icon="pi pi-upload" text rounded size="small" v-tooltip.top="t('sqlLab.load')" @click="loadSavedQuery(q)" />
                    <Button icon="pi pi-times" text rounded size="small" severity="danger" v-tooltip.top="t('common.delete')" @click="deleteSavedQuery(q)" />
                </div>
            </div>
            <div class="font-mono text-xs text-surface-500 truncate">{{ q.sql }}</div>
            <div class="text-xs text-surface-400 mt-1">{{ new Date(q.updatedAt).toLocaleString() }}</div>
        </div>
    </div>
</Dialog>
```

- [ ] **Step 3: 构建验证**

`npx vite build` → ✓ built。
手动检查（无浏览器则跳过，记入 Task 7）：保存查询 → 默认名取标题/首行，回车或保存提交；重名 → 覆盖更新；加载 → 新标签回填 SQL + 标题 + 数据源；删除 → 确认后移除；刷新页面数据仍在；空 SQL 保存 → warn toast。

- [ ] **Step 4: 变更清单**

本任务变更文件：`src/views/olap/SqlLab.vue`。

---

### Task 7: 全量终验

**Files:**
- 不改代码（仅在发现缺陷时修复）

- [ ] **Step 1: 构建**

`npx vite build` → ✓ built。

- [ ] **Step 2: 终验清单（逐项手测）**

1. 5 语言切换（zh/en/ko/ja/zh-TW）下 `/sql-lab` 无硬编码字符串（grep 校验：`grep -rE ' (label|header|placeholder|title)="[A-Za-z]' src/views/olap/SqlLab.vue` 无结果——注意属性名前加空格前缀，避免误匹配 `:header="col"` 这类动态绑定）
2. 菜单"SQL 工作台"入口可访问；路由受登录保护（无 token 跳登录）
3. 多标签：新建/关闭（含 dirty 确认）/双击重命名/`*` 标记
4. 结构树：数据源→模式→表→字段级联；双击表/字段插入光标处；切换数据源清空重载
5. 运行/格式化/清空；结果表分页/排序；耗时与行数显示；错误 SQL toast
6. CSV 导出：Excel 打开中文无乱码（BOM）；无结果时禁用
7. 历史：运行后记录、刷新保留、加载回填、单删/清空
8. 保存查询：保存/覆盖/加载/删除/刷新保留
9. locale 键完整性：`python3` 脚本校验 `sqlLab`/`menu` 命名空间 5 语言键一致（无缺失）
10. 现有功能无回归：`/olap` MDX 工作台、`/explore`、`/visualize` 冒烟

- [ ] **Step 3: 变更文件汇总（供提交）**

新建：`src/views/olap/SqlLab.vue`
修改：`src/locales/*.json`×5、`src/router/index.js`、`src/layout/AppMenu.vue`
