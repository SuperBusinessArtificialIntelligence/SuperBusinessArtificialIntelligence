<script setup>
import { ref, onMounted } from 'vue';
import { useToast } from 'primevue/usetoast';
import { getRoles, getPermissions, createRole, deleteRole, updateRolePermissions } from '@/api/users';
import { t } from '@/i18n';

const toast = useToast();

const loading = ref(false);

const selectedRole = ref(null);
const functionPerms = ref(null);
const menuPerms = ref(null);

const roles = ref([]);
const functionTree = ref([]);
const menuTree = ref([]);
const dataSources = ref([
    { name: 'Sales DB', accessLevel: 'read' },
    { name: 'Marketing DB', accessLevel: 'write' },
    { name: 'Finance DB', accessLevel: 'admin' },
    { name: 'HR System', accessLevel: 'none' }
]);
const accessLevels = ['none', 'read', 'write', 'admin'];

onMounted(async () => {
    await Promise.all([loadRoles(), loadPermissions()]);
});

async function loadRoles() {
    loading.value = true;
    try {
        const res = await getRoles();
        roles.value = (res.data || []).map((r, i) => ({
            id: r.id || r.key || i + 1,
            name: r.label || r.name || r,
            type: r.type || 'Custom',
            userCount: r.userCount || 0,
            description: r.description || ''
        }));
    } catch (err) {
        console.error('Failed to load roles:', err);
        roles.value = [];
    } finally {
        loading.value = false;
    }
}

async function loadPermissions() {
    try {
        const res = await getPermissions();
        const perms = res.data || [];
        if (Array.isArray(perms) && perms.length) {
            functionTree.value = buildTree(perms);
            menuTree.value = buildMenuTree(perms);
        } else {
            functionTree.value = buildDefaultFunctionTree();
            menuTree.value = buildDefaultMenuTree();
        }
    } catch (err) {
        console.error('Failed to load permissions:', err);
        functionTree.value = buildDefaultFunctionTree();
        menuTree.value = buildDefaultMenuTree();
    }
}

function buildTree(perms) {
    if (!perms || !perms.length) return buildDefaultFunctionTree();
    return perms.map((p, i) => ({
        key: String(i),
        label: p.label || p.name || p.module || p,
        children: (p.children || p.permissions || []).map((c, j) => ({
            key: `${i}-${j}`,
            label: c.label || c.name || c
        }))
    }));
}

function buildMenuTree(perms) {
    const items = perms.filter((p) => p.type === 'menu' || p.module === 'menu');
    if (items.length) {
        return items.map((p, i) => ({
            key: `m${i}`,
            label: p.label || p.name || p
        }));
    }
    return buildDefaultMenuTree();
}

function buildDefaultFunctionTree() {
    return [
        {
            key: '0',
            label: t('admin.dashboards'),
            children: [
                { key: '0-0', label: t('admin.viewDashboard') },
                { key: '0-1', label: t('admin.editDashboard') },
                { key: '0-2', label: t('admin.shareDashboard') }
            ]
        },
        {
            key: '1',
            label: t('admin.reports'),
            children: [
                { key: '1-0', label: t('admin.createReport') },
                { key: '1-1', label: t('admin.editReport') },
                { key: '1-2', label: t('admin.deleteReport') }
            ]
        },
        {
            key: '2',
            label: t('admin.administration'),
            children: [
                { key: '2-0', label: t('admin.userManagement') },
                { key: '2-1', label: t('admin.roleManagement') },
                { key: '2-2', label: t('admin.systemConfig') }
            ]
        }
    ];
}

function buildDefaultMenuTree() {
    return [
        { key: 'm0', label: t('admin.home') },
        { key: 'm1', label: t('admin.dashboards') },
        { key: 'm2', label: t('admin.reports') },
        { key: 'm3', label: t('admin.settings') },
        { key: 'm4', label: t('admin.adminPanel') }
    ];
}

async function handleNewRole() {
    try {
        await createRole({ name: 'New Role', type: 'Custom', description: '' });
        toast.add({ severity: 'success', summary: t('admin.created'), detail: t('admin.roleCreated'), life: 3000 });
        await loadRoles();
    } catch (err) {
        console.error('Failed to create role:', err);
        toast.add({ severity: 'error', summary: t('admin.failed'), detail: err?.response?.data?.message || t('admin.roleCreateFailed'), life: 3000 });
    }
}

async function handleDeleteRole(role) {
    try {
        await deleteRole(role.id);
        toast.add({ severity: 'success', summary: t('admin.deleted'), detail: t('admin.roleDeleted', { name: role.name }), life: 3000 });
        if (selectedRole.value?.id === role.id) selectedRole.value = null;
        await loadRoles();
    } catch (err) {
        console.error('Failed to delete role:', err);
        toast.add({ severity: 'error', summary: t('admin.failed'), detail: err?.response?.data?.message || t('admin.roleDeleteFailed'), life: 3000 });
    }
}

async function handleSavePermissions() {
    if (!selectedRole.value) return;
    try {
        await updateRolePermissions(selectedRole.value.id, {
            functionPerms: functionPerms.value,
            menuPerms: menuPerms.value
        });
        toast.add({ severity: 'success', summary: t('admin.saved'), detail: t('admin.permissionsUpdated', { name: selectedRole.value.name }), life: 3000 });
    } catch (err) {
        console.error('Failed to save permissions:', err);
        toast.add({ severity: 'error', summary: t('admin.failed'), detail: err?.response?.data?.message || t('admin.permissionsSaveFailed'), life: 3000 });
    }
}
</script>

<template>
    <div class="roles-page p-4">
        <span class="text-xl font-semibold block mb-3">{{ t('admin.roleManagement') }}</span>

        <Splitter class="h-30rem">
            <SplitterPanel :size="35" class="p-3">
                <div class="flex justify-between items-center mb-2">
                    <span class="font-medium">{{ t('admin.roles') }}</span>
                    <Button :label="t('admin.newRole')" icon="pi pi-plus" size="small" severity="primary" @click="handleNewRole" />
                </div>
                <DataTable :value="roles" v-model:selection="selectedRole" selectionMode="single" dataKey="id" stripedRows class="p-datatable-sm">
                    <Column field="name" :header="t('admin.name')" />
                    <Column :header="t('admin.type')">
                        <template #body="{ data }">
                            <Tag :value="data.type" :severity="data.type === 'System' ? 'contrast' : 'info'" />
                        </template>
                    </Column>
                    <Column field="userCount" :header="t('admin.users')" />
                    <Column :header="t('admin.actions')" headerStyle="width: 4rem">
                        <template #body="{ data }">
                            <Button icon="pi pi-trash" text rounded severity="danger" @click="handleDeleteRole(data)" />
                        </template>
                    </Column>
                </DataTable>
            </SplitterPanel>

            <SplitterPanel :size="65" class="p-3" v-if="selectedRole">
                <TabView>
                    <TabPanel :header="t('admin.tabFunctionPerms')">
                        <Tree :value="functionTree" selectionMode="checkbox" v-model:selectionKeys="functionPerms" class="w-full" />
                    </TabPanel>
                    <TabPanel :header="t('admin.tabDataPerms')">
                        <DataTable :value="dataSources" stripedRows class="p-datatable-sm">
                            <Column field="name" :header="t('admin.dataSource')" />
                            <Column :header="t('admin.accessLevel')">
                                <template #body="{ data }">
                                    <Dropdown v-model="data.accessLevel" :options="accessLevels" class="w-full" />
                                </template>
                            </Column>
                        </DataTable>
                    </TabPanel>
                    <TabPanel :header="t('admin.tabMenuPerms')">
                        <Tree :value="menuTree" selectionMode="checkbox" v-model:selectionKeys="menuPerms" class="w-full" />
                    </TabPanel>
                </TabView>
                <div class="flex justify-content-end mt-3">
                    <Button :label="t('admin.savePermissions')" icon="pi pi-save" severity="primary" @click="handleSavePermissions" />
                </div>
            </SplitterPanel>
        </Splitter>
    </div>
</template>

<style lang="scss" scoped>
.roles-page {
    min-height: 100%;
}
</style>
