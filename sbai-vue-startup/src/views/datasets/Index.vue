<script setup>
import { ref, onMounted, computed } from 'vue';
import { useToast } from 'primevue/usetoast';
import { useConfirm } from 'primevue/useconfirm';
import { list as listDatasources } from '@/api/datasources';
import { listDatasets, createDataset, updateDataset, deleteDataset, previewChart } from '@/api/datasets';

const toast = useToast();
const confirm = useConfirm();

const datasets = ref([]);
const dataSources = ref([]);
const loading = ref(false);

const datasourceName = computed(() => {
    const map = new Map((dataSources.value || []).map((d) => [d.id, d.name]));
    return (id) => map.get(id) || `#${id}`;
});

async function load() {
    loading.value = true;
    try {
        const res = await listDatasets();
        datasets.value = res.data || [];
    } catch (e) {
        console.error('Failed to load datasets', e);
        toast.add({ severity: 'error', summary: '加载失败', detail: e?.response?.data?.message || e.message, life: 3000 });
    } finally {
        loading.value = false;
    }
}

onMounted(async () => {
    await load();
    try {
        const res = await listDatasources();
        dataSources.value = res.data || [];
    } catch (e) {
        console.error('Failed to load datasources', e);
    }
});

// ==================== 编辑弹窗 ====================

const dialogVisible = ref(false);
const saving = ref(false);
const editingId = ref(null);
const form = ref({ name: '', description: '', datasourceId: null, sqlText: '', computed: [] });

function openCreate() {
    editingId.value = null;
    form.value = { name: '', description: '', datasourceId: dataSources.value[0]?.id ?? null, sqlText: '', computed: [] };
    dialogVisible.value = true;
}

function openEdit(dataset) {
    editingId.value = dataset.id;
    let computed = [];
    try {
        const config = JSON.parse(dataset.columnsJson || '{}');
        computed = (config.computed || []).map((c) => ({ name: c.name, expression: c.expression }));
    } catch (e) {
        computed = [];
    }
    form.value = {
        name: dataset.name,
        description: dataset.description || '',
        datasourceId: dataset.datasourceId,
        sqlText: dataset.sqlText,
        computed
    };
    dialogVisible.value = true;
}

async function save() {
    if (!form.value.name?.trim()) {
        toast.add({ severity: 'warn', summary: '缺少参数', detail: '数据集名称不能为空', life: 2500 });
        return;
    }
    if (!form.value.datasourceId || !form.value.sqlText?.trim()) {
        toast.add({ severity: 'warn', summary: '缺少参数', detail: '数据源与 SQL 不能为空', life: 2500 });
        return;
    }
    saving.value = true;
    const payload = {
        name: form.value.name.trim(),
        description: form.value.description || '',
        datasourceId: form.value.datasourceId,
        sqlText: form.value.sqlText,
        columnsJson: JSON.stringify({
            columns: [],
            computed: form.value.computed.filter((c) => c.name?.trim() && c.expression?.trim())
        })
    };
    try {
        if (editingId.value) {
            await updateDataset(editingId.value, payload);
        } else {
            await createDataset(payload);
        }
        toast.add({ severity: 'success', summary: '已保存', detail: form.value.name, life: 2000 });
        dialogVisible.value = false;
        await load();
    } catch (e) {
        toast.add({ severity: 'error', summary: '保存失败', detail: e?.response?.data?.message || e.message, life: 3500 });
    } finally {
        saving.value = false;
    }
}

function confirmDelete(dataset) {
    confirm.require({
        message: `确认删除数据集「${dataset.name}」？已挂接的图表将无法再通过该数据集取数。`,
        header: '确认删除',
        icon: 'pi pi-exclamation-triangle',
        acceptLabel: '删除',
        rejectLabel: '取消',
        accept: async () => {
            try {
                await deleteDataset(dataset.id);
                await load();
                toast.add({ severity: 'success', summary: '已删除', life: 2000 });
            } catch (e) {
                toast.add({ severity: 'error', summary: '删除失败', detail: e?.response?.data?.message || e.message, life: 3000 });
            }
        }
    });
}

// ==================== SQL 预览（不落库） ====================

const previewLoading = ref(false);
const previewVisible = ref(false);
const previewRows = ref([]);
const previewColumns = ref([]);
const previewError = ref('');

async function testPreview() {
    if (!form.value.datasourceId || !form.value.sqlText?.trim()) {
        toast.add({ severity: 'warn', summary: '缺少参数', detail: '请先选择数据源并填写 SQL', life: 2500 });
        return;
    }
    previewLoading.value = true;
    previewVisible.value = true;
    previewError.value = '';
    previewRows.value = [];
    previewColumns.value = [];
    try {
        // 直接以编辑器 SQL 预览（后端 SqlGuard 只读校验 + 子查询包装），不落库
        const res = await previewChart({
            dataSourceId: form.value.datasourceId,
            sql: form.value.sqlText,
            datasetConfig: {},
            dataRequest: { limit: 100 }
        });
        previewRows.value = res.data?.rows || [];
        previewColumns.value = previewRows.value.length ? Object.keys(previewRows.value[0]) : [];
    } catch (e) {
        previewError.value = e?.response?.data?.message || e.message;
    } finally {
        previewLoading.value = false;
    }
}

function closePreview() {
    previewVisible.value = false;
    previewError.value = '';
    previewRows.value = [];
    previewColumns.value = [];
}
</script>

<template>
    <div class="card p-4">
        <div class="flex flex-wrap gap-2 items-center justify-between mb-4">
            <div>
                <div class="text-surface-900 dark:text-surface-0 font-medium text-2xl">虚拟数据集</div>
                <div class="text-sm text-surface-500 mt-1">以 SQL 作为数据集（对齐 Superset Virtual Dataset），图表可基于其聚合建图；支持计算列。</div>
            </div>
            <Button label="新建数据集" icon="pi pi-plus" severity="primary" @click="openCreate" />
        </div>

        <DataTable :value="datasets" :loading="loading" stripedRows paginator :rows="10" :rowsPerPageOptions="[10, 25, 50]" class="p-datatable-sm">
            <Column field="id" header="ID" style="width: 70px" sortable />
            <Column field="name" header="名称" sortable style="min-width: 180px">
                <template #body="{ data }"><span class="font-medium">{{ data.name }}</span></template>
            </Column>
            <Column header="数据源" style="min-width: 140px">
                <template #body="{ data }">{{ datasourceName(data.datasourceId) }}</template>
            </Column>
            <Column field="sqlText" header="SQL" style="min-width: 260px">
                <template #body="{ data }">
                    <span class="font-mono text-xs text-surface-500">{{ (data.sqlText || '').slice(0, 80) }}{{ (data.sqlText || '').length > 80 ? '…' : '' }}</span>
                </template>
            </Column>
            <Column field="createdAt" header="创建时间" sortable style="min-width: 150px" />
            <Column header="操作" style="width: 110px">
                <template #body="{ data }">
                    <div class="flex gap-1">
                        <Button icon="pi pi-pencil" text rounded size="small" v-tooltip.top="'编辑'" @click="openEdit(data)" />
                        <Button icon="pi pi-trash" text rounded size="small" severity="danger" v-tooltip.top="'删除'" @click="confirmDelete(data)" />
                    </div>
                </template>
            </Column>
            <template #empty>
                <div class="p-4 text-center text-color-secondary">
                    <i class="pi pi-sitemap text-3xl mb-2"></i>
                    <div>暂无数据集。点击右上角"新建数据集"以 SQL 创建。</div>
                </div>
            </template>
        </DataTable>

        <Dialog v-model:visible="dialogVisible" modal :header="editingId ? '编辑数据集' : '新建数据集'" :style="{ width: '760px' }" :breakpoints="{ '960px': '92vw' }">
            <div class="flex flex-col gap-3">
                <div class="flex gap-3">
                    <div class="field flex-1">
                        <label class="text-xs text-surface-500 block mb-1">名称 *</label>
                        <InputText v-model="form.name" class="w-full" placeholder="如：订单聚合数据集" />
                    </div>
                    <div class="field flex-1">
                        <label class="text-xs text-surface-500 block mb-1">数据源 *</label>
                        <Dropdown v-model="form.datasourceId" :options="dataSources" optionLabel="name" optionValue="id" class="w-full" placeholder="选择数据源" />
                    </div>
                </div>
                <div class="field">
                    <label class="text-xs text-surface-500 block mb-1">描述</label>
                    <InputText v-model="form.description" class="w-full" placeholder="数据集用途说明（可选）" />
                </div>
                <div class="field">
                    <label class="text-xs text-surface-500 block mb-1">数据集 SQL *（只读 SELECT，保存时做只读校验）</label>
                    <Textarea v-model="form.sqlText" rows="6" class="w-full font-mono text-sm" spellcheck="false" placeholder="SELECT id, customer, amount FROM demo_orders" />
                </div>
                <div class="field">
                    <div class="flex items-center justify-between mb-1">
                        <label class="text-xs text-surface-500">计算列（名称 + 表达式，如 profit = amount * 0.9）</label>
                        <Button label="添加计算列" icon="pi pi-plus" text size="small" @click="form.computed.push({ name: '', expression: '' })" />
                    </div>
                    <div v-for="(c, i) in form.computed" :key="i" class="flex items-center gap-2 mb-2">
                        <InputText v-model="c.name" class="w-44" placeholder="列名（标识符）" />
                        <InputText v-model="c.expression" class="w-full font-mono text-xs" placeholder="表达式，如 amount * 0.9" />
                        <Button icon="pi pi-times" text rounded severity="danger" @click="form.computed.splice(i, 1)" />
                    </div>
                    <div class="text-xs text-surface-400">表达式仅允许标识符、函数、算术与字面量；禁止分号/注释/DML/DDL。保存于 columns_json.computed。</div>
                </div>
            </div>
            <template #footer>
                <Button label="取消" severity="secondary" text @click="dialogVisible = false" />
                <Button label="SQL 预览" icon="pi pi-eye" severity="secondary" outlined :loading="previewLoading" @click="testPreview" />
                <Button label="保存" icon="pi pi-check" :loading="saving" @click="save" />
            </template>
        </Dialog>

        <Dialog :visible="previewVisible" modal header="SQL 预览" :style="{ width: '720px' }" @update:visible="closePreview">
            <div v-if="previewError" class="text-red-500 text-sm p-2">{{ previewError }}</div>
            <DataTable v-else :value="previewRows" size="small" :paginator="previewRows.length > 10" :rows="10" class="p-datatable-sm">
                <Column v-for="col in previewColumns" :key="col" :field="col" :header="col" sortable />
                <template #empty><div class="p-3 text-center text-surface-400">无返回行</div></template>
            </DataTable>
        </Dialog>
    </div>
</template>
