# Explore 图表构建器 + 图表画廊接入 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增 `/explore` 无代码图表构建器（数据面板→图表类型→运行预览→保存/发布→添加到仪表盘），并将 10 种高级图表类型（sankey/boxplot/sunburst/candlestick/waterfall/parallel/dualAxis/wordCloud/calendar/effectScatter）接入共享图表类型注册表，编辑器 palette 同步获得。

**Architecture:** 抽取共享模块 `src/utils/chartOptions.js`（类型注册表 `CHART_TYPES` + option 构建器 `buildChartOption`，单一来源，编辑器与 Explore 共用）；新增 `src/components/ChartPreview.vue`（运行=保存草稿→`chartsApi.getData(id)`→渲染，失败回退模拟数据+徽标）；新增 `src/views/explore/Explore.vue`（TabView：新建图表/我的图表）；改造 `visualize/Editor.vue`（palette 走注册表、"我的图表"分区、`?id=` 预置）。

**Tech Stack:** Vue 3 `<script setup>` + PrimeVue 4 + ECharts 6（vue-echarts 8）+ axios（现有 `@/api/*` 模式）+ 自研 `@/i18n`。

**Spec:** `docs/superpowers/specs/2026-07-31-explore-chart-builder-design.md`

## Global Constraints

- 项目无测试框架（package.json 仅有 lint/build 脚本）→ 每个任务以 `npx vite build` 通过 + 手动检查点作为验证门；不要新增测试框架
- 构建命令：`npx vite build`（工作目录 `sbai-vue-startup`，预期 3–4s 通过，仅有无害 chunk 体积警告；偶发超时则加大 timeout 重试）
- i18n 必须用 `t('explore.KEY')` / `t('menu.KEY')`；所有 5 种语言（zh/en/ko/ja/zh-TW）JSON 键必须齐全且键按字母序排序（用 Python 脚本批量写，`json.dump(..., ensure_ascii=False, indent=4)` + 末尾换行）
- locale 文件：`src/locales/{zh,en,ko,ja,zh-TW}.json`
- 预览数据策略：真实优先（保存草稿→`chartsApi.getData(id)`），失败/空 → `buildChartOption(type, config)` 模拟数据 + "模拟数据" Tag 徽标
- 图表实体 payload：`create/update({ name, chartType, dataSourceId, chartConfigJson, datasetConfigJson })`；`datasetConfigJson = JSON.stringify({ dimensions, metrics })`；`chartConfigJson = JSON.stringify({ filters, schema, tableName })`
- 发布：`update(id, { shareStatus: 1 })`（已发布）/ `shareStatus: 0`（取消）
- widget 结构（编辑器）：`{ id, label, type, col, row, w, h, color, dimensions, metrics, dataSourceId, tableName, chartId?, chartConfig?, datasetConfig? }`
- 保持不翻译：图表类型名（Bar/Line/Sankey…）、操作符（= != > < >= <= LIKE IN）、mock 数据值
- 不加代码注释；复用 common 键（save/cancel/delete/search/confirm/noData/loading）；toast summary=短名词/detail=句子，插值 `{n}`
- 每任务末尾提交说明（项目当前非 git 仓库：跳过 `git commit`，仅列出"变更文件清单"供人工提交）
- wordCloud 依赖 `echarts-wordcloud`：若与 echarts 6 不兼容导致构建/运行失败，回退方案=从 `CHART_TYPES` 移除该条目并记录（其余 9 种不受影响）

---

### Task 1: 脚手架 — 依赖、i18n 键、路由、菜单、Explore 骨架

**Files:**
- Modify: `sbai-vue-startup/package.json`（新增依赖）
- Modify: `src/locales/{zh,en,ko,ja,zh-TW}.json`（新增 `explore` 命名空间 + `menu.explore`）
- Modify: `src/router/index.js`（新增 `/explore` 路由，置于 `visualize` 路由附近）
- Modify: `src/layout/AppMenu.vue`（"数据分析"组新增菜单项）
- Create: `src/views/explore/Explore.vue`（骨架：TabView 双标签空态）

**Interfaces:**
- Produces: `src/views/explore/Explore.vue` 骨架（后续任务填充）；`menu.explore` 键；`explore.*` 键全量（后续任务直接引用，不再改 locale）

- [ ] **Step 1: 安装 wordCloud 依赖**

```bash
cd sbai-vue-startup && npm i echarts-wordcloud
```

预期：安装成功。若报 peer 冲突（echarts ^5 要求），继续尝试 `npm i echarts-wordcloud --legacy-peer-deps`；若仍失败则记录回退（Task 2 从注册表移除 wordCloud）。

- [ ] **Step 2: 写入 locale 键（5 语言）**

在 `sbai-vue-startup` 下运行以下 Python 脚本（值即最终文案）：

```python
import json
V = {
# (zh, en, ko, ja, zh-TW)
'newChart': ('新建图表','New Chart','새 차트','新規チャート','新增圖表'),
'myCharts': ('我的图表','My Charts','내 차트','マイチャート','我的圖表'),
'dataPanel': ('数据','Data','데이터','データ','資料'),
'chartType': ('图表类型','Chart Type','차트 유형','チャートタイプ','圖表類型'),
'chartName': ('图表名称','Chart Name','차트 이름','チャート名','圖表名稱'),
'chartNamePlaceholder': ('输入图表名称','Enter a chart name','차트 이름을 입력하세요','チャート名を入力','輸入圖表名稱'),
'dataSource': ('数据源','Data Source','데이터 소스','データソース','資料源'),
'schema': ('模式','Schema','스키마','スキーマ','模式'),
'table': ('数据表','Table','테이블','テーブル','資料表'),
'selectDataSource': ('选择数据源','Select a Data Source','데이터 소스 선택','データソースを選択','選擇資料源'),
'selectSchema': ('选择模式','Select a Schema','스키마 선택','スキーマを選択','選擇模式'),
'selectTable': ('选择数据表','Select a Table','테이블 선택','テーブルを選択','選擇資料表'),
'dimensions': ('维度','Dimensions','차원','ディメンション','維度'),
'metrics': ('指标','Metrics','지표','メトリクス','指標'),
'filters': ('过滤器','Filters','필터','フィルター','過濾器'),
'addFilter': ('添加过滤器','Add Filter','필터 추가','フィルターを追加','新增過濾器'),
'filterField': ('字段','Field','필드','フィールド','欄位'),
'filterOperator': ('操作符','Operator','연산자','演算子','運算子'),
'filterValue': ('值','Value','값','値','值'),
'run': ('运行','Run','실행','実行','執行'),
'running': ('运行中...','Running...','실행 중...','実行中...','執行中...'),
'save': ('保存','Save','저장','保存','儲存'),
'saveAndPublish': ('保存并发布','Save & Publish','저장 및 게시','保存して公開','儲存並發布'),
'addToDashboard': ('添加到仪表盘','Add to Dashboard','대시보드에 추가','ダッシュボードに追加','新增到儀表板'),
'saved': ('已保存','Saved','저장됨','保存済み','已儲存'),
'chartSaved': ('图表已保存','Chart saved','차트가 저장되었습니다','チャートを保存しました','圖表已儲存'),
'chartCreated': ('图表已创建','Chart created','차트가 생성되었습니다','チャートを作成しました','圖表已建立'),
'saveFailed': ('保存失败','Failed to Save','저장 실패','保存失敗','儲存失敗'),
'saveFailedMsg': ('图表保存失败','Failed to save the chart','차트를 저장하지 못했습니다','チャートを保存できませんでした','圖表儲存失敗'),
'published': ('已发布','Published','게시됨','公開済み','已發布'),
'publishFailed': ('发布失败','Failed to Publish','게시 실패','公開失敗','發布失敗'),
'mockData': ('模拟数据','Mock Data','목업 데이터','モックデータ','模擬資料'),
'mockDataHint': ('当前为模拟数据预览','Currently showing mock data preview','현재 목업 데이터 미리보기입니다','現在モックデータを表示しています','目前為模擬資料預覽'),
'loadFailed': ('加载失败','Failed to Load','로드 실패','読み込み失敗','載入失敗'),
'loadChartsFailed': ('图表列表加载失败','Failed to load the chart list','차트 목록을 불러오지 못했습니다','チャート一覧を読み込めませんでした','圖表清單載入失敗'),
'noCharts': ('暂无图表','No charts yet','차트가 없습니다','チャートはまだありません','尚無圖表'),
'searchCharts': ('搜索图表...','Search charts...','차트 검색...','チャートを検索...','搜尋圖表...'),
'deleteConfirm': ('确定要删除该图表吗？','Are you sure you want to delete this chart?','이 차트를 삭제하시겠습니까?','このチャートを削除しますか?','確定要刪除該圖表嗎？'),
'deleted': ('已删除','Deleted','삭제됨','削除済み','已刪除'),
'chartDeleted': ('图表已删除','Chart deleted','차트가 삭제되었습니다','チャートを削除しました','圖表已刪除'),
'deleteFailed': ('删除失败','Failed to Delete','삭제 실패','削除失敗','刪除失敗'),
'deleteFailedMsg': ('图表删除失败','Failed to delete the chart','차트를 삭제하지 못했습니다','チャートを削除できませんでした','圖表刪除失敗'),
'edit': ('编辑','Edit','편집','編集','編輯'),
'runFirst': ('请先点击"运行"','Please click "Run" first','먼저 "실행"을 클릭하세요','先に「実行」をクリックしてください','請先點擊「執行」'),
'unsavedConfirm': ('有未保存的更改，确定切换吗？','You have unsaved changes. Switch anyway?','저장하지 않은 변경 사항이 있습니다. 전환하시겠습니까?','未保存の変更があります。切り替えますか?','有未儲存的變更，確定切換嗎？'),
'typeGroupComparison': ('比较','Comparison','비교','比較','比較'),
'typeGroupTrend': ('趋势','Trend','추세','トレンド','趨勢'),
'typeGroupDistribution': ('分布','Distribution','분포','分布','分布'),
'typeGroupComposition': ('构成','Composition','구성','構成','構成'),
'typeGroupProcess': ('流程','Process','프로세스','プロセス','流程'),
'typeGroupStatistics': ('统计','Statistics','통계','統計','統計'),
'typeGroupHierarchy': ('层级','Hierarchy','계층','階層','階層'),
'myChartsHint': ('已保存的图表可在此管理，或在仪表盘编辑器中拖入画布','Manage saved charts here, or drag them into the dashboard editor canvas','저장된 차트를 여기서 관리하거나 대시보드 편집기에 끌어다 놓으세요','保存したチャートをここで管理するか、ダッシュボードエディタにドラッグできます','已儲存的圖表可在此管理，或在儀表板編輯器中拖入畫布'),
'preview': ('预览','Preview','미리보기','プレビュー','預覽'),
'chartInfo': ('图表信息','Chart Info','차트 정보','チャート情報','圖表資訊'),
'runHint': ('选择数据源与维度/指标后点击"运行"生成图表','Select a data source and dimensions/metrics, then click "Run"','데이터 소스와 차원/지표를 선택한 후 "실행"을 클릭하세요','データソースとディメンション/メトリクスを選択し「実行」をクリックします','選擇資料源與維度/指標後點擊「執行」產生圖表'),
}
for lang in ['zh','en','ko','ja','zh-TW']:
    p = f'src/locales/{lang}.json'
    d = json.load(open(p))
    d.setdefault('explore', {})
    for k, v in V.items():
        d['explore'][k] = v[LANG.index(lang)]
    d['menu']['explore'] = {'zh':'图表探索','en':'Explore','ko':'차트 탐색','ja':'チャート探索','zh-TW':'圖表探索'}[lang]
    d['explore'] = dict(sorted(d['explore'].items()))
    d['menu'] = dict(sorted(d['menu'].items()))
    with open(p,'w') as f:
        json.dump(d, f, ensure_ascii=False, indent=4)
        f.write('\n')
print('done')
```

（注意：脚本中 `LANG = ['zh','en','ko','ja','zh-TW']` 需在脚本顶部定义。）

- [ ] **Step 3: 注册路由**

编辑 `src/router/index.js`：找到 `visualize` 路由块（path: '/visualize/edit/:id'），在其后新增：

```js
{
    path: '/explore',
    name: 'explore',
    component: () => import('@/views/explore/Explore.vue'),
    meta: { layout: 'app' }
},
```

（`meta.layout` 与相邻路由保持一致——先读相邻路由块的 meta 写法照抄。）

- [ ] **Step 4: 添加菜单项**

编辑 `src/layout/AppMenu.vue` "数据分析"组，在 `menu.dashboards`（/visualize）项之后插入：

```js
{ label: t('menu.explore'), icon: 'pi pi-fw pi-chart-pie', to: '/explore' },
```

- [ ] **Step 5: 创建 Explore.vue 骨架**

创建 `src/views/explore/Explore.vue`：

```vue
<script setup>
import { ref } from 'vue';
import { t } from '@/i18n';

const activeTab = ref(0);
</script>

<template>
    <div class="explore-page p-4">
        <TabView v-model:activeIndex="activeTab">
            <TabPanel :header="t('explore.newChart')">
                <div class="flex align-items-center justify-content-center border-round surface-ground" style="min-height: 400px">
                    <span class="text-color-secondary">{{ t('explore.runHint') }}</span>
                </div>
            </TabPanel>
            <TabPanel :header="t('explore.myCharts')">
                <div class="flex align-items-center justify-content-center border-round surface-ground" style="min-height: 400px">
                    <span class="text-color-secondary">{{ t('common.noData') }}</span>
                </div>
            </TabPanel>
        </TabView>
    </div>
</template>

<style lang="scss" scoped>
.explore-page {
    min-height: 100%;
}
</style>
```

- [ ] **Step 6: 构建验证**

运行 `npx vite build`（工作目录 `sbai-vue-startup`）。
预期：✓ built（3–4s）；仅 chunk 体积警告。
手动检查：`npm run dev` 后菜单"数据分析"组出现"图表探索"，点击后显示两个标签页骨架；切换语言（顶栏 globe）5 语言均正常显示。

- [ ] **Step 7: 变更清单**

本任务变更文件：`package.json`、`package-lock.json`、`src/locales/*.json`×5、`src/router/index.js`、`src/layout/AppMenu.vue`、`src/views/explore/Explore.vue`（新建）。

---

### Task 2: 共享图表类型注册表 chartOptions.js + Explore 类型选择器与预览

**Files:**
- Create: `src/utils/chartOptions.js`
- Modify: `src/views/explore/Explore.vue`（右侧类型选择器 + 预览画布，仍为模拟数据渲染）

**Interfaces:**
- Produces: `CHART_TYPES`（22 项，`{ name, group, icon }`）、`buildChartOption(type, w, data?)`（返回 ECharts option 或 null）、`typeNameMap`（服务端类型映射）、`chartTypeNames`（Set，含全部 22 种）、`PALETTE`（8 色）
- 消费方：Task 3/4/5（Explore.vue）、Task 6（Editor.vue）

- [ ] **Step 1: 创建注册表模块**

创建 `src/utils/chartOptions.js`，完整代码如下：

```js
import 'echarts';
import 'echarts-wordcloud';
import { t } from '@/i18n';

export const PALETTE = ['#6366f1', '#8b5cf6', '#ec4899', '#ef4444', '#f59e0b', '#10b981', '#06b6d4', '#64748b'];

export const CHART_TYPES = [
    { name: 'Bar', group: 'comparison', icon: 'pi pi-chart-bar' },
    { name: 'Line', group: 'comparison', icon: 'pi pi-chart-line' },
    { name: 'Area', group: 'trend', icon: 'pi pi-chart-line' },
    { name: 'DualAxis', group: 'comparison', icon: 'pi pi-chart-bar' },
    { name: 'Radar', group: 'comparison', icon: 'pi pi-star' },
    { name: 'Boxplot', group: 'statistics', icon: 'pi pi-chart-bar' },
    { name: 'Pie', group: 'composition', icon: 'pi pi-chart-pie' },
    { name: 'Scatter', group: 'distribution', icon: 'pi pi-circle' },
    { name: 'EffectScatter', group: 'distribution', icon: 'pi pi-circle' },
    { name: 'Heatmap', group: 'distribution', icon: 'pi pi-th-large' },
    { name: 'Calendar', group: 'distribution', icon: 'pi pi-calendar' },
    { name: 'Parallel', group: 'distribution', icon: 'pi pi-th-large' },
    { name: 'WordCloud', group: 'distribution', icon: 'pi pi-comments' },
    { name: 'Funnel', group: 'process', icon: 'pi pi-arrow-down' },
    { name: 'Sankey', group: 'process', icon: 'pi pi-sort' },
    { name: 'Gauge', group: 'statistics', icon: 'pi pi-gauge' },
    { name: 'Treemap', group: 'hierarchy', icon: 'pi pi-sitemap' },
    { name: 'Sunburst', group: 'hierarchy', icon: 'pi pi-sun' },
    { name: 'Candlestick', group: 'trend', icon: 'pi pi-chart-line' },
    { name: 'Waterfall', group: 'composition', icon: 'pi pi-chart-bar' },
    { name: 'KPI', group: 'statistics', icon: 'pi pi-chart-bar' },
    { name: 'Table', group: 'statistics', icon: 'pi pi-table' },
    { name: 'Map', group: 'distribution', icon: 'pi pi-map' }
];

export const chartTypeNames = new Set(CHART_TYPES.map((c) => c.name));

export const typeNameMap = { bar: 'Bar', line: 'Line', pie: 'Pie', scatter: 'Scatter', area: 'Area', radar: 'Radar', funnel: 'Funnel', gauge: 'Gauge', kpi: 'KPI', table: 'Table', heatmap: 'Heatmap', treemap: 'Treemap' };

export const typeGroupLabels = {
    comparison: () => t('explore.typeGroupComparison'),
    trend: () => t('explore.typeGroupTrend'),
    distribution: () => t('explore.typeGroupDistribution'),
    composition: () => t('explore.typeGroupComposition'),
    process: () => t('explore.typeGroupProcess'),
    statistics: () => t('explore.typeGroupStatistics'),
    hierarchy: () => t('explore.typeGroupHierarchy')
};

function mockSeries(w, count) {
    const color = w.color || '#6366f1';
    const dims = w.dimensions?.length ? w.dimensions : ['A', 'B', 'C', 'D'];
    const metrics = w.metrics?.length ? w.metrics : ['Value'];
    const data = (w.data?.rows || Array.from({ length: count || dims.length }, (_, i) => (i + 1) * 7 + ((i * 3) % 11)));
    return { color, dims, metrics, data };
}

export function buildChartOption(type, w, data) {
    const cfg = mockSeries({ ...w, data }, (data && data.rows ? data.rows.length : 0));
    const { color, dims, metrics, data: values } = cfg;
    const n = dims.length;
    const base = { tooltip: { trigger: 'axis' } };
    const axisBase = { xAxis: { type: 'category', data: dims, show: dims.length > 4 }, yAxis: { type: 'value', show: false }, grid: { top: 8, bottom: 8, left: 8, right: 8 } };
    switch (type) {
        case 'Bar':
            return { ...base, ...axisBase, series: metrics.map((m) => ({ type: 'bar', name: m, data: values, itemStyle: { color } })) };
        case 'Line':
            return { ...base, ...axisBase, series: metrics.map((m) => ({ type: 'line', name: m, data: values, smooth: true, lineStyle: { color }, itemStyle: { color } })) };
        case 'Area':
            return { ...base, ...axisBase, series: metrics.map((m) => ({ type: 'line', name: m, data: values, smooth: true, areaStyle: { color, opacity: 0.3 }, lineStyle: { color }, itemStyle: { color } })) };
        case 'DualAxis':
            return {
                ...base,
                xAxis: { type: 'category', data: dims, show: dims.length > 4 },
                yAxis: [{ type: 'value', show: false }, { type: 'value', show: false }],
                grid: { top: 8, bottom: 8, left: 8, right: 8 },
                series: metrics.map((m, i) => ({ type: i % 2 === 0 ? 'bar' : 'line', name: m, yAxisIndex: i % 2, data: values, itemStyle: { color: i % 2 ? '#f59e0b' : color } }))
            };
        case 'Pie':
            return { tooltip: { trigger: 'item' }, series: [{ type: 'pie', radius: ['30%', '70%'], center: ['50%', '50%'], data: dims.map((d, i) => ({ name: d, value: values[i] })), itemStyle: { color } }] };
        case 'Scatter':
            return { tooltip: { trigger: 'item' }, xAxis: { type: 'value', show: false }, yAxis: { type: 'value', show: false }, grid: { top: 8, bottom: 8, left: 8, right: 8 }, series: metrics.map((m) => ({ type: 'scatter', name: m, data: values.map((v, i) => [i + 1, v]), symbolSize: 8, itemStyle: { color } })) };
        case 'EffectScatter':
            return { tooltip: { trigger: 'item' }, xAxis: { type: 'value', show: false }, yAxis: { type: 'value', show: false }, grid: { top: 8, bottom: 8, left: 8, right: 8 }, series: metrics.map((m) => ({ type: 'effectScatter', name: m, data: values.map((v, i) => [i + 1, v]), symbolSize: 10, rippleEffect: { brushType: 'stroke' }, itemStyle: { color } })) };
        case 'Radar':
            return { tooltip: { trigger: 'item' }, radar: { indicator: dims.map((d) => ({ name: d })), radius: '60%' }, series: metrics.map((m) => ({ type: 'radar', name: m, data: [{ value: values }], areaStyle: { color, opacity: 0.2 }, lineStyle: { color }, itemStyle: { color } })) };
        case 'Boxplot':
            return {
                ...base,
                xAxis: { type: 'category', data: dims, show: dims.length > 4 },
                yAxis: { type: 'value', show: false },
                grid: { top: 8, bottom: 8, left: 8, right: 8 },
                series: [{ type: 'boxplot', name: 'Boxplot', data: dims.map((_, i) => [values[i] * 0.5, values[i] * 0.8, values[i], values[i] * 1.2, values[i] * 1.5]), itemStyle: { color } }]
            };
        case 'Candlestick':
            return {
                tooltip: { trigger: 'axis' },
                xAxis: { type: 'category', data: dims, show: dims.length > 4 },
                yAxis: { type: 'value', show: false },
                grid: { top: 8, bottom: 8, left: 8, right: 8 },
                series: [{ type: 'candlestick', name: 'Candlestick', data: dims.map((_, i) => [values[i], values[i] * 1.1, values[i] * 0.9, values[i] * 1.2]) }]
            };
        case 'Waterfall':
            return {
                ...base,
                ...axisBase,
                series: [
                    { type: 'bar', stack: 'total', itemStyle: { color: 'transparent' }, data: dims.map(() => values.reduce((a, b) => a + b, 0)) },
                    { type: 'bar', stack: 'total', data: values, itemStyle: { color } }
                ]
            };
        case 'Funnel':
            return { tooltip: { trigger: 'item' }, series: [{ type: 'funnel', left: '10%', width: '80%', data: dims.map((d, i) => ({ name: d, value: values[i] })), itemStyle: { color } }] };
        case 'Gauge':
            return { tooltip: { trigger: 'item' }, series: [{ type: 'gauge', progress: { show: true }, axisLine: { lineStyle: { width: 12 } }, data: [{ value: values[0], name: dims[0] }], itemStyle: { color } }] };
        case 'Heatmap':
            return {
                tooltip: { position: 'top' },
                grid: { top: 8, bottom: 8, left: 8, right: 8 },
                xAxis: { type: 'category', data: dims, show: dims.length > 4 },
                yAxis: { type: 'category', data: metrics, show: false },
                visualMap: { min: 0, max: Math.max(...values, 1), calculable: false, orient: 'horizontal', left: 'center', top: 0 },
                series: [{ type: 'heatmap', data: dims.map((_, i) => [i, 0, values[i]]), itemStyle: { color } }]
            };
        case 'Treemap':
            return { tooltip: { trigger: 'item' }, series: [{ type: 'treemap', data: dims.map((d, i) => ({ name: d, value: values[i] })) }] };
        case 'Sunburst':
            return { tooltip: { trigger: 'item' }, series: [{ type: 'sunburst', data: dims.map((d, i) => ({ name: d, value: values[i] })), radius: ['20%', '80%'] }] };
        case 'Sankey':
            return {
                tooltip: { trigger: 'item' },
                series: [{
                    type: 'sankey',
                    left: '5%', right: '5%', top: '10%', bottom: '10%',
                    data: dims.map((d) => ({ name: d })),
                    links: dims.slice(0, -1).map((d, i) => ({ source: d, target: dims[i + 1], value: values[i] }))
                }]
            };
        case 'Parallel':
            return {
                tooltip: { trigger: 'item' },
                parallelAxis: dims.map((d) => ({ dim: 0, name: d })),
                parallel: { left: '8%', right: '8%', top: '10%', bottom: '10%' },
                series: [{ type: 'parallel', data: [values, values.map((v, i) => v * 0.7 + 3)] }]
            };
        case 'WordCloud':
            return { tooltip: { trigger: 'item' }, series: [{ type: 'wordCloud', shape: 'circle', gridSize: 8, sizeRange: [12, 40], data: dims.map((d, i) => ({ name: d, value: values[i] })) }] };
        case 'Calendar':
            return {
                tooltip: { trigger: 'item' },
                calendar: { range: 2026, cellSize: ['auto', 14] },
                visualMap: { min: 0, max: Math.max(...values, 1), calculable: false, orient: 'horizontal', left: 'center', top: 0 },
                series: [{ type: 'heatmap', coordinateSystem: 'calendar', data: dims.map((d, i) => [new Date(2026, i % 12, (i % 27) + 1), values[i]]).filter((x) => x[0] && x[0].toString() !== 'Invalid Date') }]
            };
        case 'Map':
            return { ...base, ...axisBase, series: metrics.map((m) => ({ type: 'bar', name: m, data: values, itemStyle: { color } })) };
        case 'KPI':
        case 'Table':
            return null;
        default:
            return { ...base, ...axisBase, series: metrics.map((m) => ({ type: 'bar', name: m, data: values, itemStyle: { color } })) };
    }
}
```

- [ ] **Step 2: 构建验证（注册表被骨架引用前无法编译，先接入 Explore）**

**Step 3 会立即消费该模块；先临时在 Explore.vue 顶部加一行 `import { CHART_TYPES } from '@/utils/chartOptions';` 并删除，改由 Step 3 完成接入后统一验证。**

- [ ] **Step 3: Explore 接入类型选择器与预览**

重写 `src/views/explore/Explore.vue` 为：

```vue
<script setup>
import { ref, computed } from 'vue';
import { useToast } from 'primevue/usetoast';
import VChart from 'vue-echarts';
import { CHART_TYPES, buildChartOption, typeGroupLabels, PALETTE } from '@/utils/chartOptions';
import { t } from '@/i18n';

const toast = useToast();
const activeTab = ref(0);

const form = ref({
    name: '',
    chartType: 'Bar',
    dataSourceId: null,
    schema: null,
    tableName: null,
    dimensions: [],
    metrics: [],
    filters: [],
    color: PALETTE[0]
});
const chartId = ref(null);
const isDirty = ref(false);

const chartGroups = computed(() => {
    const groups = [];
    CHART_TYPES.forEach((c) => {
        let g = groups.find((x) => x.key === c.group);
        if (!g) {
            g = { key: c.group, label: typeGroupLabels[c.group](), items: [] };
            groups.push(g);
        }
        g.items.push(c);
    });
    return groups;
});

const previewOption = computed(() => (form.value.chartType === 'KPI' || form.value.chartType === 'Table' ? null : buildChartOption(form.value.chartType, form.value)));
</script>

<template>
    <div class="explore-page p-4">
        <TabView v-model:activeIndex="activeTab">
            <TabPanel :header="t('explore.newChart')">
                <Splitter style="height: 640px">
                    <SplitterPanel :size="20" :minSize="15" class="p-3 overflow-auto">
                        <div class="font-medium mb-2">{{ t('explore.dataPanel') }}</div>
                        <div class="flex flex-column gap-3">
                            <div class="field">
                                <label>{{ t('explore.dataSource') }}</label>
                                <Dropdown v-model="form.dataSourceId" :options="dataSources" optionLabel="name" optionValue="id" :placeholder="t('explore.selectDataSource')" class="w-full" />
                            </div>
                            <div class="field">
                                <label>{{ t('explore.dimensions') }}</label>
                                <MultiSelect v-model="form.dimensions" :options="availableColumns" optionLabel="label" optionValue="value" :placeholder="t('explore.dimensions')" class="w-full" />
                            </div>
                            <div class="field">
                                <label>{{ t('explore.metrics') }}</label>
                                <MultiSelect v-model="form.metrics" :options="numericColumns" optionLabel="label" optionValue="value" :placeholder="t('explore.metrics')" class="w-full" />
                            </div>
                            <Divider />
                            <div class="font-medium">{{ t('explore.filters') }}</div>
                            <div v-for="(f, i) in form.filters" :key="i" class="flex align-items-center gap-2">
                                <InputText v-model="f.field" :placeholder="t('explore.filterField')" class="w-full" />
                                <Dropdown v-model="f.operator" :options="filterOperators" class="w-5rem" />
                                <InputText v-model="f.value" :placeholder="t('explore.filterValue')" class="w-full" />
                                <Button icon="pi pi-times" text rounded severity="danger" @click="form.filters.splice(i, 1)" />
                            </div>
                            <Button :label="t('explore.addFilter')" icon="pi pi-plus" text size="small" @click="form.filters.push({ field: '', operator: '=', value: '' })" />
                        </div>
                    </SplitterPanel>
                    <SplitterPanel :size="80" class="p-3">
                        <div class="flex justify-content-between align-items-center mb-3">
                            <span class="font-medium">{{ form.chartType }}</span>
                            <Tag v-if="isMock" severity="warn" :value="t('explore.mockData')" />
                        </div>
                        <div class="flex align-items-center justify-content-center surface-ground border-round" style="height: 460px">
                            <VChart v-if="previewOption" :option="previewOption" autoresize style="height: 100%; width: 100%" />
                            <span v-else class="text-color-secondary">{{ form.chartType }}</span>
                        </div>
                    </SplitterPanel>
                </Splitter>
                <div class="flex gap-2 mt-3">
                    <Accordion class="w-full">
                        <AccordionPanel v-for="g in chartGroups" :key="g.key" :value="g.key">
                            <AccordionHeader>{{ g.label }}</AccordionHeader>
                            <AccordionContent>
                                <div class="flex gap-2 flex-wrap">
                                    <Button
                                        v-for="c in g.items"
                                        :key="c.name"
                                        :label="c.name"
                                        :icon="c.icon"
                                        :severity="form.chartType === c.name ? 'primary' : 'secondary'"
                                        :outlined="form.chartType !== c.name"
                                        size="small"
                                        @click="form.chartType = c.name"
                                    />
                                </div>
                            </AccordionContent>
                        </AccordionPanel>
                    </Accordion>
                </div>
            </TabPanel>
            <TabPanel :header="t('explore.myCharts')">
                <div class="flex align-items-center justify-content-center border-round surface-ground" style="min-height: 400px">
                    <span class="text-color-secondary">{{ t('common.noData') }}</span>
                </div>
            </TabPanel>
        </TabView>
    </div>
</template>

<style lang="scss" scoped>
.explore-page {
    min-height: 100%;
}
</style>
```

注意：此版本引用了 `dataSources`、`availableColumns`、`numericColumns`、`filterOperators`、`isMock` 但尚未定义——由 Task 3 补齐脚本部分；**当前先运行构建验证模板语法**（`undefined ref` 在运行时才报错，构建可通过），并在 `dataSources = ref([])` 等占位声明加入后再跑一次构建。

**在本步立即补上脚本占位声明**（Task 3 会替换为完整实现）：

```js
const dataSources = ref([]);
const availableColumns = ref([]);
const numericColumns = computed(() => availableColumns.value.filter((c) => c.numeric));
const filterOperators = ['=', '!=', '>', '<', '>=', '<=', 'LIKE', 'IN'];
const isMock = ref(false);
```

- [ ] **Step 4: 构建验证**

`npx vite build` → ✓ built。
手动检查：`/explore` 页：右侧类型选择器按 7 组展示 22 种类型；点击 Sankey/WordCloud/Sunburst 等预览区切换渲染；无运行时错误（console 无报错；wordCloud 若不渲染且 console 报 `series.wordCloud not exists`，执行 Global Constraints 中的回退：从 `CHART_TYPES` 删除 wordCloud 条目，重跑构建）。

- [ ] **Step 5: 变更清单**

本任务变更文件：`src/utils/chartOptions.js`（新建）、`src/views/explore/Explore.vue`。

---

### Task 3: Explore 数据面板完整实现

**Files:**
- Modify: `src/views/explore/Explore.vue`（脚本部分：数据源/模式/表/列加载、维度指标联动、未保存确认、颜色选择、表单 watch）

**Interfaces:**
- Consumes: `src/api/datasources.js` 的 `list`/`getSchemas`/`getTables`/`getColumns`
- Produces: `form` 状态（含 `schema`/`tableName`/`dimensions`/`metrics`/`filters`/`color`）供 Task 4 保存使用

- [ ] **Step 1: 补齐 Explore.vue 脚本逻辑**

将 `src/views/explore/Explore.vue` 的 `<script setup>` 整体替换为（模板保持 Task 2 版本，仅新增"模式/数据表"两个字段到模板，见 Step 2）：

```js
<script setup>
import { ref, computed, watch, onMounted } from 'vue';
import { useToast } from 'primevue/usetoast';
import { useConfirm } from 'primevue/useconfirm';
import VChart from 'vue-echarts';
import { list as listDatasources, getSchemas, getTables, getColumns } from '@/api/datasources';
import { CHART_TYPES, buildChartOption, typeGroupLabels, PALETTE } from '@/utils/chartOptions';
import { t } from '@/i18n';

const toast = useToast();
const confirm = useConfirm();
const activeTab = ref(0);

const form = ref({
    name: '',
    chartType: 'Bar',
    dataSourceId: null,
    schema: null,
    tableName: null,
    dimensions: [],
    metrics: [],
    filters: [],
    color: PALETTE[0]
});
const chartId = ref(null);
const isDirty = ref(false);
const isMock = ref(false);

const dataSources = ref([]);
const schemas = ref([]);
const tables = ref([]);
const availableColumns = ref([]);
const columnLoading = ref(false);
const schemasLoading = ref(false);
const tablesLoading = ref(false);
let loadReqId = 0;

const numericColumnTypes = new Set(['int', 'integer', 'bigint', 'decimal', 'float', 'double', 'number', 'numeric']);
const numericColumns = computed(() => availableColumns.value.filter((c) => numericColumnTypes.has(c.type.toLowerCase())));
const filterOperators = ['=', '!=', '>', '<', '>=', '<=', 'LIKE', 'IN'];

const chartGroups = computed(() => {
    const groups = [];
    CHART_TYPES.forEach((c) => {
        let g = groups.find((x) => x.key === c.group);
        if (!g) {
            g = { key: c.group, label: typeGroupLabels[c.group](), items: [] };
            groups.push(g);
        }
        g.items.push(c);
    });
    return groups;
});

const previewOption = computed(() => (form.value.chartType === 'KPI' || form.value.chartType === 'Table' ? null : buildChartOption(form.value.chartType, form.value)));

onMounted(async () => {
    try {
        const res = await listDatasources();
        dataSources.value = (res.data || []).map((d) => ({ id: d.id, name: d.name || d }));
    } catch (e) {
        console.error('Failed to load datasources', e);
    }
});

watch(
    () => form.value.dataSourceId,
    async (newDsId) => {
        const reqId = ++loadReqId;
        schemas.value = [];
        tables.value = [];
        availableColumns.value = [];
        form.value.schema = null;
        form.value.tableName = null;
        form.value.dimensions = [];
        form.value.metrics = [];
        if (!newDsId) return;
        schemasLoading.value = true;
        try {
            const res = await getSchemas(newDsId);
            if (reqId !== loadReqId) return;
            schemas.value = (res.data || []).map((s) => (typeof s === 'string' ? { label: s, value: s } : { label: s.name || s, value: s.name || s }));
            if (schemas.value.length === 1) form.value.schema = schemas.value[0].value;
        } catch (e) {
            console.error('Failed to load schemas', e);
        } finally {
            if (reqId === loadReqId) schemasLoading.value = false;
        }
    }
);

watch(
    () => form.value.schema,
    async (newSchema) => {
        const reqId = ++loadReqId;
        tables.value = [];
        availableColumns.value = [];
        form.value.tableName = null;
        form.value.dimensions = [];
        form.value.metrics = [];
        if (!newSchema || !form.value.dataSourceId) return;
        tablesLoading.value = true;
        try {
            const res = await getTables(form.value.dataSourceId, newSchema);
            if (reqId !== loadReqId) return;
            tables.value = (res.data || []).map((t) => {
                const name = typeof t === 'string' ? t : t.name || t.tableName;
                return { label: name, value: name };
            });
            if (tables.value.length === 1) form.value.tableName = tables.value[0].value;
        } catch (e) {
            console.error('Failed to load tables', e);
        } finally {
            if (reqId === loadReqId) tablesLoading.value = false;
        }
    }
);

watch(
    () => form.value.tableName,
    async (newTable) => {
        const reqId = ++loadReqId;
        availableColumns.value = [];
        form.value.dimensions = [];
        form.value.metrics = [];
        if (!newTable || !form.value.dataSourceId || !form.value.schema) return;
        columnLoading.value = true;
        try {
            const res = await getColumns(form.value.dataSourceId, form.value.schema, newTable);
            if (reqId !== loadReqId) return;
            const seen = new Set();
            availableColumns.value = [];
            (res.data || []).forEach((col) => {
                const colName = col.columnName || col.name || col;
                if (!seen.has(colName)) {
                    seen.add(colName);
                    availableColumns.value.push({ label: colName, value: colName, type: col.dataType || 'string' });
                }
            });
        } catch (e) {
            console.error('Failed to load columns', e);
        } finally {
            if (reqId === loadReqId) columnLoading.value = false;
        }
    }
);

function markDirty() {
    isDirty.value = true;
}

watch(
    () => [form.value.name, form.value.chartType, form.value.dimensions, form.value.metrics, form.value.filters],
    () => markDirty(),
    { deep: true }
);

function onTabChange(e) {
    if (e.index === 1 && isDirty.value) {
        confirm.require({
            message: t('explore.unsavedConfirm'),
            header: t('common.confirm'),
            icon: 'pi pi-exclamation-triangle',
            acceptLabel: t('common.yes'),
            rejectLabel: t('common.no'),
            accept: () => {
                activeTab.value = 1;
            }
        });
    }
}
</script>
```

- [ ] **Step 2: 模板补充"模式/数据表"字段**

在 `src/views/explore/Explore.vue` 模板中，`dataSource` 字段之后、`dimensions` 字段之前插入：

```html
<div class="field">
    <label>{{ t('explore.schema') }}</label>
    <Dropdown v-model="form.schema" :options="schemas" optionLabel="label" optionValue="value" :placeholder="t('explore.selectSchema')" :loading="schemasLoading" class="w-full" />
</div>
<div class="field">
    <label>{{ t('explore.table') }}</label>
    <Dropdown v-model="form.tableName" :options="tables" optionLabel="label" optionValue="value" :placeholder="t('explore.selectTable')" :loading="tablesLoading" class="w-full" />
</div>
```

并将 TabView 的 `v-model:activeIndex="activeTab"` 改为 `v-model:activeIndex="activeTab" @tab-change="onTabChange"`。同时把预览区与类型选择器区下方补充图表信息区（名称/颜色/运行按钮在 Task 4 接入，本步仅加名称输入）：

```html
<div class="field mt-3">
    <label>{{ t('explore.chartName') }}</label>
    <InputText v-model="form.name" :placeholder="t('explore.chartNamePlaceholder')" class="w-full" />
</div>
```

- [ ] **Step 3: 构建验证**

`npx vite build` → ✓ built。
手动检查：选数据源→自动加载模式（单选自动选中）→数据表→列出现；数值列出现在"指标"下拉，非数值列在"维度"；添加/删除过滤器行正常；切换标签页有未保存确认弹窗（点"取消"留在原页）。

- [ ] **Step 4: 变更清单**

本任务变更文件：`src/views/explore/Explore.vue`。

---

### Task 4: ChartPreview 组件 + 运行/保存/发布/添加到仪表盘

**Files:**
- Create: `src/components/ChartPreview.vue`
- Modify: `src/views/explore/Explore.vue`（预览区替换为 ChartPreview；右侧操作栏：运行/保存/保存并发布/添加到仪表盘）

**Interfaces:**
- Consumes: `chartsApi.create/update/getData`；`buildChartOption`
- Produces: ChartPreview props：`type`(String)、`config`(Object `{dimensions, metrics, filters, schema, tableName}`)、`dataSourceId`(Number|String)、`chartName`(String)、`chartId`(Number|String|null)、`height`(String, 默认 '100%')；emits：`saved`(chartId)、`saved-chart`(chart 对象)

- [ ] **Step 1: 创建 ChartPreview.vue**

```vue
<script setup>
import { ref, computed } from 'vue';
import { useToast } from 'primevue/usetoast';
import VChart from 'vue-echarts';
import { create, update, getData } from '@/api/charts';
import { buildChartOption } from '@/utils/chartOptions';
import { t } from '@/i18n';

const props = defineProps({
    type: { type: String, required: true },
    config: { type: Object, required: true },
    dataSourceId: { type: [Number, String], default: null },
    chartName: { type: String, default: '' },
    chartId: { type: [Number, String], default: null },
    height: { type: String, default: '100%' }
});
const emit = defineEmits(['saved']);

const toast = useToast();
const running = ref(false);
const isMock = ref(false);
const option = ref(null);

const payload = computed(() => ({
    name: props.chartName || props.type,
    chartType: props.type,
    dataSourceId: props.dataSourceId,
    chartConfigJson: JSON.stringify({ filters: props.config.filters || [], schema: props.config.schema, tableName: props.config.tableName }),
    datasetConfigJson: JSON.stringify({ dimensions: props.config.dimensions || [], metrics: props.config.metrics || [] })
}));

function renderMock() {
    isMock.value = true;
    option.value = buildChartOption(props.type, props.config);
}

async function run() {
    if (!props.dataSourceId) {
        toast.add({ severity: 'warn', summary: t('explore.run'), detail: t('explore.runFirst'), life: 2500 });
        return;
    }
    running.value = true;
    isMock.value = false;
    try {
        let id = props.chartId;
        if (id) {
            await update(id, payload.value);
        } else {
            const res = await create(payload.value);
            id = res.data?.id;
            if (id) emit('saved', id);
        }
        const dataRes = await getData(id);
        const data = dataRes?.data;
        if (data && (data.rows || data.series || data.values)) {
            option.value = buildChartOption(props.type, { ...props.config, data });
        } else {
            renderMock();
        }
    } catch (e) {
        console.error('Failed to run chart query', e);
        renderMock();
    } finally {
        running.value = false;
    }
}

defineExpose({ run, isMock });
</script>

<template>
    <div class="chart-preview relative h-full">
        <div class="flex justify-content-between align-items-center mb-2">
            <Tag v-if="isMock" severity="warn" :value="t('explore.mockData')" />
            <span v-else />
            <Button v-if="running" :label="t('explore.running')" icon="pi pi-spin pi-spinner" text size="small" :disabled="true" />
        </div>
        <div class="surface-ground border-round overflow-hidden" :style="{ height }">
            <VChart v-if="option" :option="option" autoresize style="height: 100%; width: 100%" />
            <div v-else-if="type === 'KPI'" class="flex flex-column align-items-center justify-content-center h-full">
                <span class="text-5xl font-bold text-primary">{{ ((props.config.metrics || ['Value'])[0]) }}</span>
                <span class="text-color-secondary mt-2">{{ props.type }}</span>
            </div>
            <div v-else-if="type === 'Table'" class="p-3 overflow-auto">
                <DataTable :value="((props.config.dimensions || ['A', 'B', 'C']).map((d, i) => ({ dimension: d, value: (i + 1) * 7 + ((i * 3) % 11) })))" stripedRows size="small">
                    <Column field="dimension" :header="t('explore.dimensions')" />
                    <Column field="value" :header="t('explore.metrics')" />
                </DataTable>
            </div>
            <div v-else class="flex align-items-center justify-content-center h-full">
                <span class="text-color-secondary">{{ t('explore.preview') }}</span>
            </div>
        </div>
    </div>
</template>

<style scoped lang="scss">
.chart-preview {
    width: 100%;
}
</style>
```

- [ ] **Step 2: 接入 Explore 预览区与操作栏**

修改 `src/views/explore/Explore.vue`：
1. import 增加 `import ChartPreview from '@/components/ChartPreview.vue';`、`import * as chartsApi from '@/api/charts';`、`import { useRouter } from 'vue-router';`，新增 `const router = useRouter();`
2. 移除 `previewOption` computed 与 `VChart` 的 import（保留 `buildChartOption` 已不需要时删除；若仍被引用则保留——本步后不再引用即删除）
3. 新增函数：

```js
const previewRef = ref(null);

async function saveChart(publish = false) {
    if (!form.value.dataSourceId || !form.value.tableName) {
        toast.add({ severity: 'warn', summary: t('explore.save'), detail: t('explore.runFirst'), life: 2500 });
        return;
    }
    const payload = {
        name: form.value.name || form.value.chartType,
        chartType: form.value.chartType,
        dataSourceId: form.value.dataSourceId,
        chartConfigJson: JSON.stringify({ filters: form.value.filters, schema: form.value.schema, tableName: form.value.tableName }),
        datasetConfigJson: JSON.stringify({ dimensions: form.value.dimensions, metrics: form.value.metrics })
    };
    try {
        let id = chartId.value;
        if (id) {
            await chartsApi.update(id, payload);
        } else {
            const res = await chartsApi.create(payload);
            id = res.data?.id;
            chartId.value = id;
        }
        if (publish) {
            await chartsApi.update(id, { shareStatus: 1 });
            toast.add({ severity: 'success', summary: t('explore.published'), detail: t('explore.chartSaved'), life: 2500 });
        } else {
            toast.add({ severity: 'success', summary: t('explore.saved'), detail: t('explore.chartSaved'), life: 2500 });
        }
        isDirty.value = false;
    } catch (e) {
        console.error('Failed to save chart', e);
        toast.add({ severity: 'error', summary: t('explore.saveFailed'), detail: e?.response?.data?.message || t('explore.saveFailedMsg'), life: 3000 });
    }
}

function handleSaved(id) {
    chartId.value = id;
    isDirty.value = false;
}

function goToDashboard() {
    if (!chartId.value) {
        toast.add({ severity: 'warn', summary: t('explore.addToDashboard'), detail: t('explore.runFirst'), life: 2500 });
        return;
    }
    router.push({ name: 'visualize-edit', params: { id: 'new' }, query: { id: chartId.value } });
}
```

4. 模板：预览区 `<SplitterPanel :size="80">` 内部替换为：

```html
<div class="flex flex-column h-full">
    <div class="flex justify-content-between align-items-center mb-2 flex-wrap gap-2">
        <InputText v-model="form.name" :placeholder="t('explore.chartNamePlaceholder')" class="w-20rem" />
        <div class="flex gap-2">
            <Button :label="t('explore.run')" icon="pi pi-play" severity="primary" @click="previewRef?.run()" />
            <Button :label="t('explore.save')" icon="pi pi-check" severity="secondary" outlined @click="saveChart(false)" />
            <Button :label="t('explore.saveAndPublish')" icon="pi pi-send" severity="success" outlined @click="saveChart(true)" />
            <Button :label="t('explore.addToDashboard')" icon="pi pi-th-large" outlined @click="goToDashboard" />
        </div>
    </div>
    <ChartPreview ref="previewRef" :type="form.chartType" :config="form" :data-source-id="form.dataSourceId" :chart-name="form.name" :chart-id="chartId" height="480px" @saved="handleSaved" />
    <Accordion class="w-full mt-3">
        <AccordionPanel v-for="g in chartGroups" :key="g.key" :value="g.key">
            <AccordionHeader>{{ g.label }}</AccordionHeader>
            <AccordionContent>
                <div class="flex gap-2 flex-wrap">
                    <Button
                        v-for="c in g.items"
                        :key="c.name"
                        :label="c.name"
                        :icon="c.icon"
                        :severity="form.chartType === c.name ? 'primary' : 'secondary'"
                        :outlined="form.chartType !== c.name"
                        size="small"
                        @click="form.chartType = c.name; isDirty = true"
                    />
                </div>
            </AccordionContent>
        </AccordionPanel>
    </Accordion>
</div>
```

（注意：把原来 SplitterPanel 里的 `Tag v-if="isMock"` 移除——模拟数据徽标已由 ChartPreview 内部渲染。）

- [ ] **Step 3: 构建验证**

`npx vite build` → ✓ built。
手动检查：未选数据源点"运行"→ 提示"请先点击运行"（即 runFirst 文案）；选好数据源/表后点运行 → 无报错（后端返回空或失败时预览显示模拟数据 + 徽标；后端返回真实数据时显示真实数据）；保存 → toast"图表已保存"；保存并发布 → "已发布"；"添加到仪表盘"→ 跳转 `/visualize/edit/new?id=xx`（编辑器当前忽略 query，属预期——Task 6 接入）；切换图表类型后运行 → 预览变化。

- [ ] **Step 4: 变更清单**

本任务变更文件：`src/components/ChartPreview.vue`（新建）、`src/views/explore/Explore.vue`。

---

### Task 5: 我的图表标签页

**Files:**
- Modify: `src/views/explore/Explore.vue`（第二个 TabPanel 完整实现 + 加载/搜索/发布/删除/回填编辑）

**Interfaces:**
- Consumes: `chartsApi.list/update/deleteChart`；Task 4 的 `form`/`chartId` 状态
- Produces: `myCharts` ref、`editChart(chart)`（供"我的图表"回填新建标签页）

- [ ] **Step 1: 实现脚本逻辑**

在 `src/views/explore/Explore.vue` 脚本中新增：

```js
const myCharts = ref([]);
const chartsLoading = ref(false);
const chartSearch = ref('');

async function loadMyCharts() {
    chartsLoading.value = true;
    try {
        const res = await chartsApi.list();
        myCharts.value = (res.data || []).map((c) => ({
            ...c,
            dimensions: (() => { try { return JSON.parse(c.datasetConfigJson || '{}').dimensions || []; } catch (e) { return []; } })(),
            metrics: (() => { try { return JSON.parse(c.datasetConfigJson || '{}').metrics || []; } catch (e) { return []; } })(),
            chartConfig: (() => { try { return JSON.parse(c.chartConfigJson || '{}'); } catch (e) { return {}; } })()
        }));
    } catch (e) {
        console.error('Failed to load charts', e);
        toast.add({ severity: 'error', summary: t('explore.loadFailed'), detail: t('explore.loadChartsFailed'), life: 3000 });
    } finally {
        chartsLoading.value = false;
    }
}

const filteredCharts = computed(() => {
    const q = chartSearch.value.trim().toLowerCase();
    return q ? myCharts.value.filter((c) => (c.name || '').toLowerCase().includes(q)) : myCharts.value;
});

function editChart(chart) {
    form.value.name = chart.name || '';
    form.value.chartType = chart.chartType || 'Bar';
    form.value.dataSourceId = chart.dataSourceId || null;
    form.value.schema = chart.chartConfig.schema || null;
    form.value.tableName = chart.chartConfig.tableName || null;
    form.value.dimensions = [...(chart.dimensions || [])];
    form.value.metrics = [...(chart.metrics || [])];
    form.value.filters = [...(chart.chartConfig.filters || [])];
    form.value.color = PALETTE[0];
    chartId.value = chart.id;
    isDirty.value = false;
    activeTab.value = 0;
}

async function togglePublish(chart) {
    const target = chart.shareStatus === 1 ? 0 : 1;
    try {
        await chartsApi.update(chart.id, { shareStatus: target });
        chart.shareStatus = target;
        toast.add({ severity: 'success', summary: target === 1 ? t('explore.published') : t('explore.saved'), detail: t('explore.chartSaved'), life: 2500 });
    } catch (e) {
        console.error('Failed to toggle publish', e);
        toast.add({ severity: 'error', summary: t('explore.publishFailed'), detail: e?.response?.data?.message || t('explore.saveFailedMsg'), life: 3000 });
    }
}

function confirmDelete(chart) {
    confirm.require({
        message: t('explore.deleteConfirm'),
        header: t('common.confirm'),
        icon: 'pi pi-exclamation-triangle',
        acceptLabel: t('common.delete'),
        rejectLabel: t('common.cancel'),
        accept: async () => {
            try {
                await chartsApi.deleteChart(chart.id);
                await loadMyCharts();
                toast.add({ severity: 'success', summary: t('explore.deleted'), detail: t('explore.chartDeleted'), life: 2500 });
            } catch (e) {
                console.error('Failed to delete chart', e);
                toast.add({ severity: 'error', summary: t('explore.deleteFailed'), detail: e?.response?.data?.message || t('explore.deleteFailedMsg'), life: 3000 });
            }
        }
    });
}
```

在 `onMounted` 中追加 `loadMyCharts()`。

- [ ] **Step 2: 模板实现"我的图表"标签页**

将第二个 TabPanel 内容替换为：

```html
<TabPanel :header="t('explore.myCharts')">
    <Toolbar class="mb-3">
        <template #start>
            <InputText v-model="chartSearch" :placeholder="t('explore.searchCharts')" class="w-20rem" />
        </template>
        <template #end>
            <Button :label="t('explore.newChart')" icon="pi pi-plus" size="small" @click="activeTab = 0" />
        </template>
    </Toolbar>
    <DataTable :value="filteredCharts" :loading="chartsLoading" stripedRows :paginator="true" :rows="10" :rowsPerPageOptions="[10, 20, 50]" class="p-datatable-sm">
        <Column field="name" :header="t('explore.chartName')" sortable />
        <Column field="chartType" :header="t('explore.chartType')" sortable />
        <Column field="updatedAt" :header="t('dashboard.updatedAt')" v-if="false" />
        <Column :header="t('explore.preview')">
            <template #body="{ data }">
                <Tag :value="data.chartType" severity="info" />
            </template>
        </Column>
        <Column :header="t('explore.published')">
            <template #body="{ data }">
                <ToggleSwitch v-model="data.published" @change="togglePublish(data)" />
            </template>
        </Column>
        <Column :header="t('common.edit')" style="width: 8rem">
            <template #body="{ data }">
                <Button icon="pi pi-pencil" text rounded @click="editChart(data)" />
            </template>
        </Column>
        <Column :header="t('common.delete')" style="width: 8rem">
            <template #body="{ data }">
                <Button icon="pi pi-trash" text rounded severity="danger" @click="confirmDelete(data)" />
            </template>
        </Column>
        <template #empty>
            <div class="p-4 text-center">
                <i class="pi pi-chart-bar text-3xl text-color-secondary mb-2"></i>
                <div>{{ t('explore.noCharts') }}</div>
                <div class="text-sm text-color-secondary mt-1">{{ t('explore.myChartsHint') }}</div>
            </div>
        </template>
    </DataTable>
</TabPanel>
```

注意：`loadMyCharts()` 映射时需将 `shareStatus === 1` 转为 `published: true/false` 字段（ToggleSwitch 绑定）：

在 Step 1 的 map 中追加：`published: c.shareStatus === 1,`；`togglePublish` 中同步写 `chart.published = target === 1`。DataTable 中 `data.published` 供 ToggleSwitch 使用。

- [ ] **Step 3: 构建验证**

`npx vite build` → ✓ built。
手动检查：切到"我的图表"→ 列表展示（含 Task 4 保存的图表）；搜索过滤；发布开关切换 toast；删除弹确认后消失；点编辑按钮 → 回填到"新建图表"标签（表单/类型/数据源被还原，点"运行"可重新渲染）。

- [ ] **Step 4: 变更清单**

本任务变更文件：`src/views/explore/Explore.vue`。

---

### Task 6: 仪表盘编辑器接入

**Files:**
- Modify: `src/views/visualize/Editor.vue`

**Interfaces:**
- Consumes: `src/utils/chartOptions.js` 的 `CHART_TYPES`/`buildChartOption`/`typeNameMap`/`chartTypeNames`；`chartsApi.list/getById`
- Produces: palette"我的图表"分区拖入、`/visualize/edit/new?id=<chartId>` 预置

- [ ] **Step 1: 替换本地类型定义为注册表导入**

编辑 `src/views/visualize/Editor.vue`：

1. 在 `import { t } from '@/i18n';` 后新增：

```js
import { CHART_TYPES, buildChartOption, typeNameMap, chartTypeNames as registryChartTypes } from '@/utils/chartOptions';
```

2. 删除本地定义：
   - `const typeNameMap = {...};`（第 103 行）
   - `const chartTypeNames = new Set([...]);`（第 104 行）→ 改为 `const chartTypeNames = registryChartTypes;`
   - `const defaultTypes = [...];`（第 105 行）
   - `function getPreviewOption(w) {...}`（第 107–134 行）
   - `const typeIconMap = {...};`（第 93–101 行）→ 改为：

```js
const typeIconMap = Object.fromEntries(CHART_TYPES.map((c) => [c.name, c.icon]));
typeIconMap['Rich Text'] = 'pi pi-file-edit';
typeIconMap.Title = 'pi pi-heading';
typeIconMap.Text = 'pi pi-paragraph';
typeIconMap.Image = 'pi pi-image';
typeIconMap.Divider = 'pi pi-minus';
typeIconMap.Tab = 'pi pi-th-large';
typeIconMap.Container = 'pi pi-square';
typeIconMap.Date = 'pi pi-calendar';
typeIconMap.Dropdown = 'pi pi-chevron-down';
typeIconMap.Search = 'pi pi-search';
typeIconMap.Slider = 'pi pi-sliders-h';
typeIconMap.Tree = 'pi pi-sitemap';
```

3. `componentCategories` 的 Charts 类目替换为从注册表生成，并新增"我的图表"分区：

```js
const savedCharts = ref([]);

const chartItems = computed(() => [...CHART_TYPES.map((c) => ({ name: c.name, icon: c.icon })), { name: 'Rich Text', icon: 'pi pi-file-edit' }]);

const componentCategories = computed(() => [
    {
        name: t('viz.catCharts'),
        icon: 'pi pi-chart-bar',
        items: chartItems.value
    },
    {
        name: t('explore.myCharts'),
        icon: 'pi pi-bookmark',
        items: savedCharts.value.map((c) => ({
            name: c.name || c.chartType,
            icon: 'pi pi-chart-line',
            chartId: c.id,
            chartType: c.chartType,
            dataSourceId: c.dataSourceId,
            dimensions: c.dimensions || [],
            metrics: c.metrics || [],
            chartConfig: c.chartConfig || {}
        }))
    },
    {
        name: t('viz.catLayout'),
        icon: 'pi pi-th-large',
        items: [
            { name: 'Title', icon: 'pi pi-heading' },
            { name: 'Text', icon: 'pi pi-paragraph' },
            { name: 'Image', icon: 'pi pi-image' },
            { name: 'Divider', icon: 'pi pi-minus' },
            { name: 'Tab', icon: 'pi pi-th-large' },
            { name: 'Container', icon: 'pi pi-square' }
        ]
    },
    {
        name: t('viz.catFilters'),
        icon: 'pi pi-filter',
        items: [
            { name: 'Date', icon: 'pi pi-calendar' },
            { name: 'Dropdown', icon: 'pi pi-chevron-down' },
            { name: 'Search', icon: 'pi pi-search' },
            { name: 'Slider', icon: 'pi pi-sliders-h' },
            { name: 'Tree', icon: 'pi pi-sitemap' }
        ]
    }
]);
```

4. `handleDrop` 增加 chart 分支（在 `const newWidget = {...}` 前插入）：

```js
if (draggedItem.value.chartId) {
    const src = draggedItem.value;
    const newWidget = {
        id: Date.now(),
        label: src.name,
        type: src.chartType,
        col: 1,
        row: nextRow,
        w: 6,
        h: 3,
        color: widgetColors[canvasWidgets.value.length % widgetColors.length],
        dimensions: [...(src.dimensions || [])],
        metrics: [...(src.metrics || [])],
        dataSourceId: src.dataSourceId,
        tableName: src.chartConfig?.tableName || null,
        chartId: src.chartId
    };
    canvasWidgets.value.push(newWidget);
    selectedWidget.value = newWidget;
    draggedItem.value = null;
    toast.add({ severity: 'success', summary: t('viz.added'), detail: t('viz.addedToCanvas', { label: newWidget.label }), life: 2000 });
    return;
}
```

5. 渲染调用：模板第 588 行 `<VChart v-if="getPreviewOption(w)" :option="getPreviewOption(w)"` 改为 `<VChart v-if="buildChartOption(w.type, w)" :option="buildChartOption(w.type, w)"`。

- [ ] **Step 2: 加载"我的图表" + `?id=` 预置**

在 `onMounted` 中（`Promise.all` 之后）追加：

```js
try {
    const chartsRes = await chartsApi.list();
    const list = chartsRes.data || [];
    savedCharts.value = list.map((c) => ({
        ...c,
        dimensions: (() => { try { return JSON.parse(c.datasetConfigJson || '{}').dimensions || []; } catch (e) { return []; } })(),
        metrics: (() => { try { return JSON.parse(c.datasetConfigJson || '{}').metrics || []; } catch (e) { return []; } })(),
        chartConfig: (() => { try { return JSON.parse(c.chartConfigJson || '{}'); } catch (e) { return {}; } })()
    }));
} catch (e) {
    console.error('Failed to load saved charts', e);
}

if (route.query && route.query.id && !isEditMode.value) {
    try {
        const chartRes = await chartsApi.getById(route.query.id);
        const c = chartRes.data;
        if (c) {
            let dims = [], metrics = [], cfg = {};
            try { dims = JSON.parse(c.datasetConfigJson || '{}').dimensions || []; } catch (e) { /* noop */ }
            try { metrics = JSON.parse(c.datasetConfigJson || '{}').metrics || []; } catch (e) { /* noop */ }
            try { cfg = JSON.parse(c.chartConfigJson || '{}'); } catch (e) { /* noop */ }
            const widget = {
                id: Date.now(),
                label: c.name || c.chartType,
                type: c.chartType || 'Bar',
                col: 1,
                row: 1,
                w: 6,
                h: 3,
                color: widgetColors[0],
                dimensions: dims,
                metrics,
                dataSourceId: c.dataSourceId,
                tableName: cfg.tableName || null,
                chartId: c.id
            };
            canvasWidgets.value = [widget];
            selectedWidget.value = widget;
            toast.add({ severity: 'success', summary: t('explore.addToDashboard'), detail: t('explore.chartSaved'), life: 2500 });
        }
    } catch (e) {
        console.error('Failed to load chart for dashboard', e);
        toast.add({ severity: 'error', summary: t('explore.loadFailed'), detail: e.message, life: 3000 });
    }
}
```

- [ ] **Step 3: 构建验证**

`npx vite build` → ✓ built。
手动检查：
1. 打开 `/visualize` → 新建仪表盘：palette"图表"类目含 22 种（Sankey/WordCloud 等可拖入且渲染）；"我的图表"类目显示已保存图表
2. 从"我的图表"拖入画布 → widget 出现且带数据源/维度/指标；点运行/预览正常
3. 访问 `/visualize/edit/new?id=<某个图表id>`（从 Explore"添加到仪表盘"跳转）→ 画布自动预置该图表 widget 并选中
4. 保存仪表盘 → 原图表实体更新（chartId 复用）

- [ ] **Step 4: 变更清单**

本任务变更文件：`src/views/visualize/Editor.vue`。

---

### Task 7: 全量终验

**Files:**
- 不改代码（仅在发现缺陷时修复）

- [ ] **Step 1: 构建**

`npx vite build` → ✓ built。

- [ ] **Step 2: 终验清单（逐项手测）**

1. 5 语言切换（zh/en/ko/ja/zh-TW）下 `/explore` 无硬编码字符串（grep 校验：`grep -rE '(label|header|placeholder|title)="[A-Za-z]' src/views/explore src/components/ChartPreview.vue` 无结果）
2. 菜单"图表探索"入口可访问；路由受登录保护（无 token 跳登录）
3. Explore 新建图表完整链路：选数据源→表→维度/指标→添加过滤器→选类型→运行（含模拟回退徽标）→保存→保存并发布→添加到仪表盘→编辑器预置
4. 编辑器 palette：22 种图表类型 + "我的图表"分区可拖入；保存后 charts 实体可被"我的图表"列表看到
5. 我的图表：搜索/分页/发布开关/删除/编辑回填
6. 词云图表渲染正常（若回退方案生效则注册表无 wordCloud 且无报错）
7. locale 键完整性：`python3` 脚本校验 `explore`/`menu` 命名空间 5 语言键一致（无缺失）
8. 现有功能无回归：`/visualize` 列表、打开已有仪表盘编辑、`/olap`、`/ai/chat` 冒烟

- [ ] **Step 3: 变更文件汇总（供提交）**

新建：`src/utils/chartOptions.js`、`src/components/ChartPreview.vue`、`src/views/explore/Explore.vue`
修改：`package.json`（+echarts-wordcloud）、`src/locales/*.json`×5、`src/router/index.js`、`src/layout/AppMenu.vue`、`src/views/visualize/Editor.vue`
