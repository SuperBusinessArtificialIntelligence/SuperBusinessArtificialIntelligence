<script setup>
import { ref, watch } from 'vue';
import { useToast } from 'primevue/usetoast';

/**
 * 通用访问规则（ACL）管理弹窗：看板/数据源共用。
 * - withEffect=false：数据源规则（roleCode/userId）
 * - withEffect=true ：看板规则（roleCode/userId/effect VIEW|EDIT）
 */
const props = defineProps({
    modelValue: { type: Boolean, default: false },
    title: { type: String, default: '访问规则（ACL）' },
    targetId: { type: [Number, String], default: null },
    withEffect: { type: Boolean, default: false },
    loadFn: { type: Function, required: true },
    addFn: { type: Function, required: true },
    deleteFn: { type: Function, required: true }
});
const emit = defineEmits(['update:modelValue']);

const toast = useToast();
const rules = ref([]);
const loading = ref(false);
const saving = ref(false);
const form = ref({ roleCode: '', userId: null, effect: 'VIEW' });

const roleOptions = [
    { label: 'ROLE_ADMIN（系统管理员）', value: 'ROLE_ADMIN' },
    { label: 'ROLE_ANALYST（数据分析师）', value: 'ROLE_ANALYST' },
    { label: 'ROLE_USER（普通用户）', value: 'ROLE_USER' }
];
const effectOptions = [
    { label: 'VIEW（可查看）', value: 'VIEW' },
    { label: 'EDIT（可编辑）', value: 'EDIT' }
];

watch(
    () => props.modelValue,
    (open) => {
        if (open && props.targetId != null) reload();
    }
);

async function reload() {
    loading.value = true;
    try {
        const res = await props.loadFn(props.targetId);
        rules.value = res.data || [];
    } catch (e) {
        toast.add({ severity: 'error', summary: '加载失败', detail: e.message || '无法加载访问规则', life: 3000 });
        rules.value = [];
    } finally {
        loading.value = false;
    }
}

async function add() {
    const rule = {};
    if (form.value.userId != null && form.value.userId !== '') rule.userId = Number(form.value.userId);
    if (form.value.roleCode) rule.roleCode = form.value.roleCode;
    if (props.withEffect) rule.effect = form.value.effect;
    if (!rule.roleCode && rule.userId == null) {
        toast.add({ severity: 'warn', summary: '缺少参数', detail: '角色编码与用户 ID 至少填写一项', life: 3000 });
        return;
    }
    saving.value = true;
    try {
        await props.addFn(props.targetId, rule);
        toast.add({ severity: 'success', summary: '已添加', detail: '访问规则已保存', life: 2000 });
        form.value = { roleCode: '', userId: null, effect: 'VIEW' };
        reload();
    } catch (e) {
        toast.add({ severity: 'error', summary: '添加失败', detail: e.message || '请检查配置', life: 3000 });
    } finally {
        saving.value = false;
    }
}

async function remove(row) {
    try {
        await props.deleteFn(props.targetId, row.id);
        toast.add({ severity: 'success', summary: '已删除', life: 2000 });
        reload();
    } catch (e) {
        toast.add({ severity: 'error', summary: '删除失败', detail: e.message, life: 3000 });
    }
}

function close() {
    emit('update:modelValue', false);
}
</script>

<template>
    <Dialog
        :visible="modelValue"
        modal
        :header="title"
        :style="{ width: '640px' }"
        :breakpoints="{ '960px': '90vw' }"
        @update:visible="emit('update:modelValue', $event)"
    >
        <DataTable :value="rules" :loading="loading" size="small" class="mb-4" stripedRows>
            <Column field="id" header="ID" style="width: 60px" />
            <Column field="roleCode" header="角色编码">
                <template #body="{ data }">{{ data.roleCode || '—' }}</template>
            </Column>
            <Column field="userId" header="用户 ID">
                <template #body="{ data }">{{ data.userId ?? '—' }}</template>
            </Column>
            <Column v-if="withEffect" field="effect" header="权限" style="width: 90px" />
            <Column style="width: 60px">
                <template #body="{ data }">
                    <Button icon="pi pi-trash" severity="danger" text rounded size="small" @click="remove(data)" />
                </template>
            </Column>
            <template #empty>
                <div class="text-surface-500 text-sm text-center py-3">暂无规则（未配置规则的数据源/看板对所有登录用户开放）</div>
            </template>
        </DataTable>

        <div class="border-t border-surface-200 dark:border-surface-700 pt-4">
            <div class="text-sm font-medium mb-3">新增规则</div>
            <div class="flex flex-wrap gap-2 items-end">
                <div class="field flex-1 min-w-44">
                    <label class="block text-xs text-surface-500 mb-1">角色编码</label>
                    <Dropdown v-model="form.roleCode" :options="roleOptions" optionLabel="label" optionValue="value" placeholder="选择角色" class="w-full" showClear />
                </div>
                <div class="field min-w-36">
                    <label class="block text-xs text-surface-500 mb-1">用户 ID</label>
                    <InputNumber v-model="form.userId" placeholder="留空则不限" class="w-full" :useGrouping="false" />
                </div>
                <div v-if="withEffect" class="field min-w-40">
                    <label class="block text-xs text-surface-500 mb-1">权限</label>
                    <Dropdown v-model="form.effect" :options="effectOptions" optionLabel="label" optionValue="value" class="w-full" />
                </div>
                <Button label="添加" icon="pi pi-plus" :loading="saving" @click="add" />
            </div>
            <div class="text-xs text-surface-500 mt-2">说明：配置规则后，资源仅对命中的角色/用户（及管理员、创建者）开放。</div>
        </div>

        <template #footer>
            <Button label="关闭" severity="secondary" text @click="close" />
        </template>
    </Dialog>
</template>
