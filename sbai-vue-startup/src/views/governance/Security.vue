<script setup>
import { ref, onMounted } from 'vue';
import { useToast } from 'primevue/usetoast';
import { getConfigs, updateConfig } from '@/api/system';
import { listMaskingRules, createMaskingRule, updateMaskingRule, deleteMaskingRule, listColumnPermissions, createColumnPermission, updateColumnPermission, deleteColumnPermission, listRowLevelRules, createRowLevelRule, updateRowLevelRule, deleteRowLevelRule } from '@/api/governance';
import { t } from '@/i18n';

const toast = useToast();

const classificationRules = ref([]);
const maskingRules = ref([]);
const accessPolicies = ref([]);
const loading = ref(false);

const showMaskingDialog = ref(false);
const editingMaskingRule = ref({});
const isMaskingNew = ref(false);

const columnPermissions = ref([]);
const showColumnDialog = ref(false);
const editingColumnPerm = ref({});
const isColumnNew = ref(false);

const rowLevelRules = ref([]);
const showRowLevelDialog = ref(false);
const editingRowLevelRule = ref({});
const isRowLevelNew = ref(false);

const levelSeverity = {
    Public: 'info',
    Internal: 'success',
    Confidential: 'warn',
    Secret: 'danger'
};

onMounted(async () => {
    loading.value = true;
    try {
        const res = await getConfigs();
        const configs = res.data || [];
        const securityConfig = configs.find((c) => c.key === 'data_security');
        if (securityConfig) {
            try {
                const sec = JSON.parse(securityConfig.value);
                classificationRules.value = sec.classificationRules || [];
                accessPolicies.value = sec.accessPolicies || [];
            } catch (e) {
                console.error('Failed to parse security config:', e);
            }
        }
    } catch (e) {
        console.error('Failed to load security config:', e);
    }
    try {
        const res = await listMaskingRules();
        maskingRules.value = (res.data || []).map((r) => ({ ...r, enabled: !!r.enabled }));
    } catch (e) {
        console.error('Failed to load masking rules:', e);
    }
    try {
        await loadColumnPermissions();
    } catch (e) {
        console.error('Failed to load column permissions:', e);
    }
    try {
        await loadRowLevelRules();
    } catch (e) {
        console.error('Failed to load row level rules:', e);
    } finally {
        loading.value = false;
    }
});

async function loadColumnPermissions() {
    const res = await listColumnPermissions();
    columnPermissions.value = res.data || [];
}

function openNewColumnPerm() {
    isColumnNew.value = true;
    editingColumnPerm.value = {
        roleCode: 'ROLE_USER',
        dataSourceId: null,
        tableName: '',
        columnName: '',
        effect: 'DENY',
        maskType: 'FULL',
        enabled: 1,
        description: ''
    };
    showColumnDialog.value = true;
}

function editColumnPerm(row) {
    isColumnNew.value = false;
    editingColumnPerm.value = { ...row, enabled: row.enabled ? 1 : 0 };
    showColumnDialog.value = true;
}

async function saveColumnPerm() {
    try {
        const payload = {
            ...editingColumnPerm.value,
            enabled: editingColumnPerm.value.enabled ? 1 : 0,
            dataSourceId: Number(editingColumnPerm.value.dataSourceId)
        };
        if (isColumnNew.value) {
            await createColumnPermission(payload);
        } else {
            await updateColumnPermission(editingColumnPerm.value.id, payload);
        }
        showColumnDialog.value = false;
        await loadColumnPermissions();
        toast.add({ severity: 'success', summary: '已保存', detail: '列级权限规则已保存', life: 3000 });
    } catch (e) {
        console.error('Failed to save column permission:', e);
        toast.add({ severity: 'error', summary: '失败', detail: e?.response?.data?.message || '列级权限保存失败', life: 3000 });
    }
}

async function handleDeleteColumnPerm(row) {
    try {
        await deleteColumnPermission(row.id);
        await loadColumnPermissions();
        toast.add({ severity: 'success', summary: '已删除', detail: '列级权限规则已删除', life: 3000 });
    } catch (e) {
        console.error('Failed to delete column permission:', e);
        toast.add({ severity: 'error', summary: '失败', detail: '列级权限删除失败', life: 3000 });
    }
}

async function handleToggleColumnPerm(row) {
    try {
        await updateColumnPermission(row.id, { ...row, enabled: row.enabled ? 0 : 1 });
        await loadColumnPermissions();
        toast.add({ severity: 'success', summary: '已更新', detail: '列级权限状态已更新', life: 3000 });
    } catch (e) {
        console.error('Failed to toggle column permission:', e);
    }
}

async function loadRowLevelRules() {
    const res = await listRowLevelRules();
    rowLevelRules.value = res.data || [];
}

function openNewRowLevelRule() {
    isRowLevelNew.value = true;
    editingRowLevelRule.value = {
        name: '',
        dataSourceId: null,
        tableName: '',
        roleCode: 'ROLE_USER',
        userId: null,
        filterExpression: '',
        enabled: 1,
        description: ''
    };
    showRowLevelDialog.value = true;
}

function editRowLevelRule(row) {
    isRowLevelNew.value = false;
    editingRowLevelRule.value = { ...row, enabled: row.enabled ? 1 : 0 };
    showRowLevelDialog.value = true;
}

async function saveRowLevelRule() {
    try {
        const payload = {
            ...editingRowLevelRule.value,
            enabled: editingRowLevelRule.value.enabled ? 1 : 0,
            dataSourceId: Number(editingRowLevelRule.value.dataSourceId),
            userId: editingRowLevelRule.value.userId ? Number(editingRowLevelRule.value.userId) : null
        };
        if (isRowLevelNew.value) {
            await createRowLevelRule(payload);
        } else {
            await updateRowLevelRule(editingRowLevelRule.value.id, payload);
        }
        showRowLevelDialog.value = false;
        await loadRowLevelRules();
        toast.add({ severity: 'success', summary: '已保存', detail: '行级安全规则已保存，查询时按角色注入 WHERE 条件', life: 3000 });
    } catch (e) {
        console.error('Failed to save row level rule:', e);
        toast.add({ severity: 'error', summary: '失败', detail: e?.response?.data?.message || '行级安全规则保存失败', life: 4000 });
    }
}

async function handleDeleteRowLevelRule(row) {
    try {
        await deleteRowLevelRule(row.id);
        await loadRowLevelRules();
        toast.add({ severity: 'success', summary: '已删除', detail: '行级安全规则已删除', life: 3000 });
    } catch (e) {
        console.error('Failed to delete row level rule:', e);
        toast.add({ severity: 'error', summary: '失败', detail: '行级安全规则删除失败', life: 3000 });
    }
}

async function handleToggleRowLevelRule(row) {
    try {
        await updateRowLevelRule(row.id, { ...row, enabled: row.enabled ? 0 : 1 });
        await loadRowLevelRules();
        toast.add({ severity: 'success', summary: '已更新', detail: '行级安全规则状态已更新', life: 3000 });
    } catch (e) {
        console.error('Failed to toggle row level rule:', e);
    }
}

async function saveSecurityConfig() {
    try {
        await updateConfig(
            'data_security',
            JSON.stringify({
                classificationRules: classificationRules.value,
                accessPolicies: accessPolicies.value
            })
        );
    } catch (e) {
        console.error('Failed to save security config:', e);
    }
}

function editClassificationRule(rule) {
    toast.add({ severity: 'info', summary: t('gov.edit'), detail: t('gov.editingClassRule', { level: rule.level }), life: 3000 });
}

function openNewMaskingRule() {
    isMaskingNew.value = true;
    editingMaskingRule.value = { name: '', dataType: '', replacement: '', targetFields: '', enabled: true };
    showMaskingDialog.value = true;
}

function editMaskingRule(rule) {
    isMaskingNew.value = false;
    editingMaskingRule.value = { ...rule };
    showMaskingDialog.value = true;
}

async function saveMaskingRule() {
    try {
        if (isMaskingNew.value) {
            await createMaskingRule(editingMaskingRule.value);
        } else {
            await updateMaskingRule(editingMaskingRule.value.id, editingMaskingRule.value);
        }
        showMaskingDialog.value = false;
        const res = await listMaskingRules();
        maskingRules.value = (res.data || []).map((r) => ({ ...r, enabled: !!r.enabled }));
        toast.add({ severity: 'success', summary: t('gov.updated'), detail: t('gov.masking.saved'), life: 3000 });
    } catch (e) {
        console.error('Failed to save masking rule:', e);
        toast.add({ severity: 'error', summary: t('gov.failed'), detail: t('gov.masking.saveFailed'), life: 3000 });
    }
}

async function handleDeleteMaskingRule(rule) {
    try {
        await deleteMaskingRule(rule.id);
        const res = await listMaskingRules();
        maskingRules.value = (res.data || []).map((r) => ({ ...r, enabled: !!r.enabled }));
        toast.add({ severity: 'success', summary: t('gov.deleted'), detail: t('gov.masking.deleted'), life: 3000 });
    } catch (e) {
        console.error('Failed to delete masking rule:', e);
        toast.add({ severity: 'error', summary: t('gov.failed'), detail: t('gov.masking.deleteFailed'), life: 3000 });
    }
}

async function handleToggleMaskingEnabled(rule) {
    try {
        await updateMaskingRule(rule.id, { ...rule, enabled: !rule.enabled });
        const res = await listMaskingRules();
        maskingRules.value = (res.data || []).map((r) => ({ ...r, enabled: !!r.enabled }));
        toast.add({ severity: 'success', summary: t('gov.updated'), detail: t('gov.masking.updated'), life: 3000 });
    } catch (e) {
        console.error('Failed to update masking rule:', e);
    }
}

function editAccessPolicy(policy) {
    toast.add({ severity: 'info', summary: t('gov.edit'), detail: t('gov.editingAccessPolicy', { role: policy.role }), life: 3000 });
}

async function handleToggleEnabled(policy) {
    try {
        await saveSecurityConfig();
        toast.add({ severity: 'success', summary: t('gov.updated'), detail: t('gov.policyUpdated', { role: policy.role, state: policy.enabled ? t('gov.enabled_') : t('gov.disabled_') }), life: 3000 });
    } catch (e) {
        console.error('Failed to update policy:', e);
        toast.add({ severity: 'error', summary: t('gov.failed'), detail: t('gov.failedUpdatePolicy'), life: 3000 });
    }
}
</script>

<template>
    <div>
        <div class="text-surface-900 dark:text-surface-0 font-medium text-2xl mb-6">{{ t('gov.titleSecurity') }}</div>

        <div class="grid grid-cols-12 gap-6">
            <div class="col-span-12 lg:col-span-6">
                <div class="card">
                    <Fieldset :legend="t('gov.legendClassification')">
                        <DataTable :value="classificationRules">
                            <Column field="level" :header="t('gov.level')" headerClass="whitespace-nowrap" style="min-width: 120px">
                                <template #body="{ data }">
                                    <Tag :value="data.level" :severity="levelSeverity[data.level]" class="font-medium" />
                                </template>
                            </Column>
                            <Column field="maskingRule" :header="t('gov.maskingRule')" headerClass="whitespace-nowrap" style="min-width: 120px" />
                            <Column field="targetTables" :header="t('gov.targetTables')" headerClass="whitespace-nowrap" style="min-width: 200px" />
                            <Column :header="t('gov.actions')" headerClass="whitespace-nowrap" style="min-width: 80px">
                                <template #body="{ data }">
                                    <Button icon="pi pi-pencil" severity="warn" text rounded size="small" @click="editClassificationRule(data)" />
                                </template>
                            </Column>
                        </DataTable>
                    </Fieldset>
                </div>
            </div>
            <div class="col-span-12 lg:col-span-6">
                <div class="card">
                    <Fieldset :legend="t('gov.legendMasking')">
                        <div class="flex justify-end mb-3">
                            <Button :label="t('gov.masking.new')" icon="pi pi-plus" size="small" @click="openNewMaskingRule" />
                        </div>
                        <DataTable :value="maskingRules">
                            <Column field="name" :header="t('gov.ruleName')" headerClass="whitespace-nowrap" style="min-width: 120px">
                                <template #body="{ data }">
                                    <span class="font-medium">{{ data.name }}</span>
                                </template>
                            </Column>
                            <Column field="dataType" :header="t('gov.masking.dataType')" headerClass="whitespace-nowrap" style="min-width: 100px" />
                            <Column field="replacement" :header="t('gov.replacement')" headerClass="whitespace-nowrap" style="min-width: 100px">
                                <template #body="{ data }">
                                    <Tag :value="data.replacement" severity="info" />
                                </template>
                            </Column>
                            <Column field="targetFields" :header="t('gov.targetFields')" headerClass="whitespace-nowrap" style="min-width: 160px" />
                            <Column field="enabled" :header="t('gov.masking.enabled')" headerClass="whitespace-nowrap" style="min-width: 80px">
                                <template #body="{ data }">
                                    <InputSwitch :modelValue="data.enabled" @update:modelValue="handleToggleMaskingEnabled(data)" />
                                </template>
                            </Column>
                            <Column :header="t('gov.actions')" headerClass="whitespace-nowrap" style="min-width: 120px">
                                <template #body="{ data }">
                                    <Button icon="pi pi-pencil" severity="warn" text rounded size="small" @click="editMaskingRule(data)" />
                                    <Button icon="pi pi-trash" severity="danger" text rounded size="small" @click="handleDeleteMaskingRule(data)" />
                                </template>
                            </Column>
                        </DataTable>
                    </Fieldset>
                </div>
            </div>
            <div class="col-span-12">
                <div class="card">
                    <Fieldset legend="列级权限">
                        <div class="flex justify-end mb-3">
                            <Button label="新建列权限" icon="pi pi-plus" size="small" @click="openNewColumnPerm" />
                        </div>
                        <DataTable :value="columnPermissions">
                            <Column field="roleCode" header="角色" headerClass="whitespace-nowrap" style="min-width: 120px" />
                            <Column field="dataSourceId" header="数据源" headerClass="whitespace-nowrap" style="min-width: 90px" />
                            <Column field="tableName" header="表" headerClass="whitespace-nowrap" style="min-width: 120px" />
                            <Column field="columnName" header="列" headerClass="whitespace-nowrap" style="min-width: 120px" />
                            <Column field="effect" header="策略" headerClass="whitespace-nowrap" style="min-width: 90px">
                                <template #body="{ data }">
                                    <Tag :value="data.effect" :severity="data.effect === 'DENY' ? 'danger' : 'warn'" />
                                </template>
                            </Column>
                            <Column field="maskType" header="掩码" headerClass="whitespace-nowrap" style="min-width: 90px" />
                            <Column field="enabled" header="启用" headerClass="whitespace-nowrap" style="min-width: 80px">
                                <template #body="{ data }">
                                    <InputSwitch :modelValue="!!data.enabled" @update:modelValue="handleToggleColumnPerm(data)" />
                                </template>
                            </Column>
                            <Column header="操作" headerClass="whitespace-nowrap" style="min-width: 120px">
                                <template #body="{ data }">
                                    <Button icon="pi pi-pencil" severity="warn" text rounded size="small" @click="editColumnPerm(data)" />
                                    <Button icon="pi pi-trash" severity="danger" text rounded size="small" @click="handleDeleteColumnPerm(data)" />
                                </template>
                            </Column>
                        </DataTable>
                    </Fieldset>
                </div>
            </div>
            <div class="col-span-12">
                <div class="card">
                    <Fieldset legend="行级安全（RLS）">
                        <div class="flex justify-end mb-3">
                            <Button label="新建行级规则" icon="pi pi-plus" size="small" @click="openNewRowLevelRule" />
                        </div>
                        <DataTable :value="rowLevelRules">
                            <Column field="name" header="规则名" headerClass="whitespace-nowrap" style="min-width: 120px" />
                            <Column field="dataSourceId" header="数据源" headerClass="whitespace-nowrap" style="min-width: 90px" />
                            <Column field="tableName" header="表" headerClass="whitespace-nowrap" style="min-width: 120px" />
                            <Column field="roleCode" header="角色" headerClass="whitespace-nowrap" style="min-width: 120px">
                                <template #body="{ data }">
                                    <span>{{ data.roleCode || '（基础过滤器）' }}</span>
                                </template>
                            </Column>
                            <Column field="userId" header="用户 ID" headerClass="whitespace-nowrap" style="min-width: 90px" />
                            <Column field="filterExpression" header="行级条件" headerClass="whitespace-nowrap" style="min-width: 240px">
                                <template #body="{ data }">
                                    <code class="text-xs">{{ data.filterExpression }}</code>
                                </template>
                            </Column>
                            <Column field="enabled" header="启用" headerClass="whitespace-nowrap" style="min-width: 80px">
                                <template #body="{ data }">
                                    <InputSwitch :modelValue="!!data.enabled" @update:modelValue="handleToggleRowLevelRule(data)" />
                                </template>
                            </Column>
                            <Column header="操作" headerClass="whitespace-nowrap" style="min-width: 120px">
                                <template #body="{ data }">
                                    <Button icon="pi pi-pencil" severity="warn" text rounded size="small" @click="editRowLevelRule(data)" />
                                    <Button icon="pi pi-trash" severity="danger" text rounded size="small" @click="handleDeleteRowLevelRule(data)" />
                                </template>
                            </Column>
                        </DataTable>
                    </Fieldset>
                </div>
            </div>
            <div class="col-span-12">
                <div class="card">
                    <Fieldset :legend="t('gov.legendAccess')">
                        <DataTable :value="accessPolicies">
                            <Column field="role" :header="t('gov.role')" headerClass="whitespace-nowrap" style="min-width: 140px">
                                <template #body="{ data }">
                                    <Chip :label="data.role" />
                                </template>
                            </Column>
                            <Column field="tables" :header="t('gov.accessibleTables')" headerClass="whitespace-nowrap" style="min-width: 200px" />
                            <Column field="rowLevel" :header="t('gov.rowLevel')" headerClass="whitespace-nowrap" style="min-width: 160px" />
                            <Column field="enabled" :header="t('gov.enabled')" headerClass="whitespace-nowrap" style="min-width: 100px">
                                <template #body="{ data }">
                                    <InputSwitch v-model="data.enabled" @change="handleToggleEnabled(data)" />
                                </template>
                            </Column>
                            <Column :header="t('gov.actions')" headerClass="whitespace-nowrap" style="min-width: 80px">
                                <template #body="{ data }">
                                    <Button icon="pi pi-pencil" severity="warn" text rounded size="small" @click="editAccessPolicy(data)" />
                                </template>
                            </Column>
                        </DataTable>
                    </Fieldset>
                </div>
            </div>
        </div>
    </div>

    <Dialog v-model:visible="showMaskingDialog" :header="isMaskingNew ? t('gov.masking.newRule') : t('gov.masking.editRule')" modal style="width: 480px">
        <div class="flex flex-col gap-4">
            <div>
                <label class="block font-medium mb-1">{{ t('gov.masking.name') }}</label>
                <InputText v-model="editingMaskingRule.name" class="w-full" />
            </div>
            <div>
                <label class="block font-medium mb-1">{{ t('gov.masking.dataType') }}</label>
                <InputText v-model="editingMaskingRule.dataType" class="w-full" />
            </div>
            <div>
                <label class="block font-medium mb-1">{{ t('gov.masking.replacement') }}</label>
                <InputText v-model="editingMaskingRule.replacement" class="w-full" />
            </div>
            <div>
                <label class="block font-medium mb-1">{{ t('gov.masking.targetFields') }}</label>
                <InputText v-model="editingMaskingRule.targetFields" class="w-full" />
            </div>
            <div class="flex items-center gap-2">
                <label>{{ t('gov.masking.enabled') }}</label>
                <InputSwitch v-model="editingMaskingRule.enabled" />
            </div>
        </div>
        <template #footer>
            <Button :label="t('gov.masking.cancel')" severity="secondary" @click="showMaskingDialog = false" />
            <Button :label="t('gov.masking.save')" @click="saveMaskingRule" />
        </template>
    </Dialog>

    <Dialog v-model:visible="showColumnDialog" :header="isColumnNew ? '新建列权限' : '编辑列权限'" modal style="width: 520px">
        <div class="flex flex-col gap-4">
            <div>
                <label class="block font-medium mb-1">角色编码</label>
                <InputText v-model="editingColumnPerm.roleCode" class="w-full" placeholder="ROLE_USER" />
            </div>
            <div>
                <label class="block font-medium mb-1">数据源 ID</label>
                <InputNumber v-model="editingColumnPerm.dataSourceId" class="w-full" :min="1" />
            </div>
            <div>
                <label class="block font-medium mb-1">表名（可选）</label>
                <InputText v-model="editingColumnPerm.tableName" class="w-full" />
            </div>
            <div>
                <label class="block font-medium mb-1">列名（* 表示全部输出列）</label>
                <InputText v-model="editingColumnPerm.columnName" class="w-full" placeholder="phone 或 *" />
            </div>
            <div class="grid grid-cols-2 gap-3">
                <div>
                    <label class="block font-medium mb-1">策略</label>
                    <Dropdown v-model="editingColumnPerm.effect" :options="['DENY', 'MASK']" class="w-full" />
                </div>
                <div>
                    <label class="block font-medium mb-1">掩码类型</label>
                    <Dropdown v-model="editingColumnPerm.maskType" :options="['FULL', 'PARTIAL', 'NULL']" class="w-full" :disabled="editingColumnPerm.effect !== 'MASK'" />
                </div>
            </div>
            <div>
                <label class="block font-medium mb-1">说明</label>
                <InputText v-model="editingColumnPerm.description" class="w-full" />
            </div>
            <div class="flex items-center gap-2">
                <label>启用</label>
                <InputSwitch v-model="editingColumnPerm.enabled" :true-value="1" :false-value="0" />
            </div>
        </div>
        <template #footer>
            <Button label="取消" severity="secondary" @click="showColumnDialog = false" />
            <Button label="保存" @click="saveColumnPerm" />
        </template>
    </Dialog>

    <Dialog v-model:visible="showRowLevelDialog" :header="isRowLevelNew ? '新建行级规则' : '编辑行级规则'" modal style="width: 560px">
        <div class="flex flex-col gap-4">
            <div>
                <label class="block font-medium mb-1">规则名（可选）</label>
                <InputText v-model="editingRowLevelRule.name" class="w-full" placeholder="北区数据" />
            </div>
            <div class="grid grid-cols-2 gap-3">
                <div>
                    <label class="block font-medium mb-1">数据源 ID</label>
                    <InputNumber v-model="editingRowLevelRule.dataSourceId" class="w-full" :min="1" />
                </div>
                <div>
                    <label class="block font-medium mb-1">表名（必填）</label>
                    <InputText v-model="editingRowLevelRule.tableName" class="w-full" placeholder="sales" />
                </div>
            </div>
            <div class="grid grid-cols-2 gap-3">
                <div>
                    <label class="block font-medium mb-1">角色编码（可选）</label>
                    <InputText v-model="editingRowLevelRule.roleCode" class="w-full" placeholder="ROLE_ANALYST" />
                </div>
                <div>
                    <label class="block font-medium mb-1">用户 ID（可选）</label>
                    <InputNumber v-model="editingRowLevelRule.userId" class="w-full" :min="1" />
                </div>
            </div>
            <div>
                <label class="block font-medium mb-1">行级条件（必填，多个条件用 AND 连接）</label>
                <InputText v-model="editingRowLevelRule.filterExpression" class="w-full" placeholder="region = 'North' AND revenue >= 100" />
                <div class="text-xs text-surface-400 mt-1">保存时按 SQL 白名单校验；支持 =/!=/&gt;/&lt;/&gt;=/&lt;=/LIKE/IN/IS NULL；不支持子查询。</div>
            </div>
            <div>
                <label class="block font-medium mb-1">说明</label>
                <InputText v-model="editingRowLevelRule.description" class="w-full" />
            </div>
            <div class="flex items-center gap-2">
                <label>启用</label>
                <InputSwitch v-model="editingRowLevelRule.enabled" :true-value="1" :false-value="0" />
            </div>
        </div>
        <template #footer>
            <Button label="取消" severity="secondary" @click="showRowLevelDialog = false" />
            <Button label="保存" @click="saveRowLevelRule" />
        </template>
    </Dialog>
</template>

<style lang="scss" scoped></style>
