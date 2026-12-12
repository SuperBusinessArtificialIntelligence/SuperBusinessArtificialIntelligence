<script setup>
import { ref, computed, watch, onMounted, nextTick } from 'vue';
import { list as listDatasources, getSchemas, getTables, getColumns, executeQuery } from '@/api/datasources';
import { fetchHistory as fetchHistoryApi, recordHistory as recordHistoryApi, fetchSaved as fetchSavedApi, saveQuery as saveQueryApi, deleteSavedQuery as deleteSavedQueryApi } from '@/api/sqllab';
import { useToast } from 'primevue/usetoast';
import { useConfirm } from 'primevue/useconfirm';
import { t } from '@/i18n';
import { handleEditorKeydown } from '@/utils/sqlEditor';

const toast = useToast();
const confirm = useConfirm();

const tabs = ref([]);
const activeIndex = ref(0);
const editingTabId = ref(null);
const editingName = ref('');

const activeTab = computed(() => tabs.value[activeIndex.value] || null);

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
    newTab();
    loadHistory();
    loadSaved();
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
        expandedTables.value = {};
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
        expandedTables.value = {};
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
    const el = ta?.$el || ta;
    if (!el) {
        tab.sql += text;
        onSqlInput();
        return;
    }
    const start = el.selectionStart != null ? el.selectionStart : tab.sql.length;
    const end = el.selectionEnd != null ? el.selectionEnd : start;
    tab.sql = tab.sql.slice(0, start) + text + tab.sql.slice(end);
    onSqlInput();
    nextTick(() => {
        el.focus();
        const pos = start + text.length;
        el.setSelectionRange(pos, pos);
    });
}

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

/** 编辑器键盘增强（Tab/Ctrl+/ 运行快捷键），Monaco 过审后由 sqlEditor 适配层无缝升级 */
function onEditorKeydown(e) {
    handleEditorKeydown(e, {
        onRun: () => {
            const tab = activeTab.value;
            if (tab) run(tab);
        }
    });
}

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
        recordHistory(tab);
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

const HISTORY_KEY = 'sbai.sqlLab.history';
const history = ref([]);
const showHistoryDialog = ref(false);

function loadHistory() {
    // 服务端历史（可检索、跨设备）；失败回落 localStorage
    fetchHistoryApi({ limit: 50 })
        .then((res) => {
            const items = res.data || [];
            history.value = items.map((h) => ({
                id: h.id,
                datasourceId: h.datasourceId,
                sql: h.sqlText,
                time: h.durationMs != null ? `${(h.durationMs / 1000).toFixed(1)}s` : '',
                updatedAt: h.createdAt,
                server: true
            }));
        })
        .catch(() => {
            try {
                const parsed = JSON.parse(localStorage.getItem(HISTORY_KEY) || '[]');
                history.value = Array.isArray(parsed) ? parsed : [];
            } catch (e) {
                history.value = [];
            }
        });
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
    // 服务端历史（跨设备可检索）；失败回落 localStorage
    recordHistoryApi({
        datasourceId: selectedDatasourceId.value,
        sql: tab.sql,
        status: 'SUCCESS',
        time: tab.time
    }).then(() => {
        if (showHistoryDialog.value) loadHistory();
    }).catch(() => {
        history.value.unshift({
            id: Date.now() + Math.random(),
            datasourceId: selectedDatasourceId.value,
            sql: tab.sql,
            time: tab.time,
            updatedAt: new Date().toISOString()
        });
        persistHistory();
    });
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

const SAVED_KEY = 'sbai.sqlLab.saved';
const savedQueries = ref([]);
const showSaveDialog = ref(false);
const showSavedDialog = ref(false);
const saveName = ref('');

function loadSaved() {
    // 服务端保存查询（跨设备）；失败回落 localStorage
    fetchSavedApi()
        .then((res) => {
            savedQueries.value = (res.data || []).map((q) => ({
                id: q.id,
                name: q.name,
                datasourceId: q.datasourceId,
                sql: q.sqlText,
                updatedAt: q.createdAt,
                server: true
            }));
        })
        .catch(() => {
            try {
                const parsed = JSON.parse(localStorage.getItem(SAVED_KEY) || '[]');
                savedQueries.value = Array.isArray(parsed) ? parsed : [];
            } catch (e) {
                savedQueries.value = [];
            }
        });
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
    saveQueryApi({ name, datasourceId: selectedDatasourceId.value, sql: tab.sql })
        .then(() => {
            showSaveDialog.value = false;
            saveName.value = '';
            loadSaved();
            toast.add({ severity: 'success', summary: t('sqlLab.saveQuerySuccess'), detail: name, life: 2500 });
        })
        .catch(() => {
            // 本地兜底
            const existing = savedQueries.value.find((q) => q.name === name);
            const record = {
                id: existing ? existing.id : Date.now() + Math.random(),
                name,
                datasourceId: selectedDatasourceId.value,
                sql: tab.sql,
                updatedAt: new Date().toISOString()
            };
            savedQueries.value = existing
                ? savedQueries.value.map((q) => (q.id === existing.id ? record : q))
                : [record, ...savedQueries.value];
            persistSaved();
            showSaveDialog.value = false;
            saveName.value = '';
            toast.add({ severity: 'success', summary: t('sqlLab.saveQuerySuccess'), detail: name, life: 2500 });
        });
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
            deleteSavedQueryApi(q.id)
                .catch(() => { /* 服务端失败仍清理本地视图 */ })
                .finally(() => {
                    savedQueries.value = savedQueries.value.filter((s) => s.id !== q.id);
                    toast.add({ severity: 'success', summary: t('common.delete'), detail: t('sqlLab.deleteQuery'), life: 2500 });
                });
        }
    });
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
</script>

<template>
    <div class="sql-lab p-4">
        <ConfirmDialog />
        <div class="flex flex-wrap gap-3 items-center justify-between mb-3">
            <div class="flex flex-wrap gap-3 items-center">
                <span class="text-surface-900 dark:text-surface-0 font-medium text-xl">{{ t('sqlLab.title') }}</span>
            </div>
            <div class="flex gap-2 items-center">
                <Dropdown v-model="selectedDatasourceId" :options="dataSources" optionLabel="name" optionValue="id" :placeholder="t('sqlLab.selectDatasource')" class="w-64" />
                <Button :label="t('sqlLab.newTab')" icon="pi pi-plus" size="small" @click="newTab" />
                <Button :label="t('sqlLab.history')" icon="pi pi-history" size="small" severity="secondary" outlined @click="showHistoryDialog = true" />
                <Button :label="t('sqlLab.savedQueries')" icon="pi pi-bookmark" size="small" severity="secondary" outlined @click="showSavedDialog = true" />
                <Button :label="t('sqlLab.saveQuery')" icon="pi pi-save" size="small" @click="openSaveDialog" />
            </div>
        </div>
        <TabView v-model:activeIndex="activeIndex">
            <TabPanel v-for="tab in tabs" :key="tab.id">
                <template #header>
                    <div class="flex items-center gap-2">
                        <InputText v-if="editingTabId === tab.id" v-model="editingName" size="small" class="w-32" autofocus @keyup.enter="commitRename" @blur="commitRename" />
                        <span v-else class="cursor-pointer select-none" @dblclick="startRename(tab)"> {{ tab.title }}<span v-if="tab.dirty" class="text-yellow-500 ml-1">*</span> </span>
                        <i v-if="tabs.length > 1" class="pi pi-times text-xs text-surface-400 hover:text-color cursor-pointer ml-2" @click.stop="onTabClose(tab)"></i>
                    </div>
                </template>
                <div class="grid grid-cols-12 gap-3">
                    <div class="col-span-12 lg:col-span-3 border border-surface-200 dark:border-surface-700 rounded-lg p-3">
                        <div class="flex flex-col gap-3">
                            <div class="field mb-0">
                                <label class="text-xs text-surface-500 block mb-1">{{ t('sqlLab.schema') }}</label>
                                <Dropdown v-model="selectedSchema" :options="schemas" optionLabel="label" optionValue="value" :placeholder="t('sqlLab.selectSchema')" :loading="schemasLoading" class="w-full" />
                            </div>
                            <div class="text-xs text-surface-500">{{ t('sqlLab.tables') }}</div>
                            <div class="border border-surface-200 dark:border-surface-700 rounded-lg p-2 overflow-auto" style="max-height: 420px">
                                <div v-if="tablesLoading" class="text-sm text-surface-400 p-2">{{ t('common.loading') }}</div>
                                <div v-else-if="!tables.length" class="text-sm text-surface-400 p-2">{{ t('common.noData') }}</div>
                                <div v-for="tb in tables" :key="tb.value" class="mb-1">
                                    <div class="flex items-center gap-2 px-2 py-1 rounded cursor-pointer hover:bg-surface-100 dark:hover:bg-surface-800 text-sm" @dblclick="insertAtCursor(tb.value)" @click="toggleTable(tb)">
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
                    <div class="col-span-12 lg:col-span-9 flex flex-col gap-3">
                        <div class="flex gap-2 flex-wrap">
                            <Button :label="t('sqlLab.run')" icon="pi pi-play" severity="primary" :loading="tab.loading" @click="run(tab)" />
                            <Button :label="t('sqlLab.format')" icon="pi pi-code" severity="secondary" outlined @click="formatSql(tab)" />
                            <Button :label="t('sqlLab.clear')" icon="pi pi-trash" severity="secondary" outlined @click="clearTab(tab)" />
                            <Button :label="t('sqlLab.exportCsv')" icon="pi pi-download" severity="secondary" outlined :disabled="!tab.columns.length" @click="exportCsv(tab)" />
                        </div>
                        <Textarea
                            ref="sqlEditorRef"
                            v-model="tab.sql"
                            class="w-full font-mono text-sm"
                            rows="10"
                            spellcheck="false"
                            style="background: #1e1e2e; color: #cdd6f4; border: none; border-radius: 6px; padding: 12px; resize: vertical"
                            @input="onSqlInput"
                            @keydown="onEditorKeydown"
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
                </div>
            </TabPanel>
        </TabView>
    </div>
    <Dialog v-model:visible="showHistoryDialog" :header="t('sqlLab.history')" :modal="true" :style="{ width: '560px' }">
        <div class="flex justify-between items-center mb-3">
            <span class="text-sm text-surface-500">{{ history.length }}</span>
            <Button :label="t('sqlLab.clearHistory')" icon="pi pi-trash" severity="danger" text size="small" :disabled="!history.length" @click="clearHistory" />
        </div>
        <div v-if="!history.length" class="p-4 text-center text-color-secondary">
            <i class="pi pi-history text-3xl mb-2"></i>
            <div>{{ t('sqlLab.noHistory') }}</div>
        </div>
        <div v-else class="flex flex-col gap-2" style="max-height: 420px; overflow-y: auto">
            <div v-for="item in history" :key="item.id" class="border border-surface-200 dark:border-surface-700 rounded-lg p-3">
                <div class="flex justify-between items-center gap-2 mb-1">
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
    <Dialog v-model:visible="showSaveDialog" :header="t('sqlLab.saveQuery')" :modal="true" :style="{ width: '420px' }">
        <div class="flex flex-col gap-3">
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
        <div v-else class="flex flex-col gap-2" style="max-height: 420px; overflow-y: auto">
            <div v-for="q in savedQueries" :key="q.id" class="border border-surface-200 dark:border-surface-700 rounded-lg p-3">
                <div class="flex justify-between items-center gap-2 mb-1">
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
</template>

<style lang="scss" scoped>
.sql-lab {
    min-height: 100%;
}
</style>
