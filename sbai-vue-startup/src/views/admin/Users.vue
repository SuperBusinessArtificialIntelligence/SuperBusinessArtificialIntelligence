<script setup>
import { ref, onMounted } from 'vue';
import { useToast } from 'primevue/usetoast';
import { list as listUsers, getRoles, getPermissions, createUser, updateUser, importUsers } from '@/api/users';
import { t } from '@/i18n';

const toast = useToast();

const savingUser = ref(false);

const filters = ref({ search: '' });
const selectedUsers = ref([]);
const detailDialog = ref(false);
const selectedUser = ref(null);
const selectedDataPermissions = ref(null);
const loading = ref(false);

const users = ref([]);
const departments = ref(['Engineering', 'Marketing', 'Finance', 'HR', 'Design']);
const allRoles = ref([]);
const permissionTree = ref([]);
const operationLogs = ref([]);

onMounted(async () => {
    await Promise.all([loadUsers(), loadRoles(), loadPermissions()]);
});

async function loadUsers() {
    loading.value = true;
    try {
        const res = await listUsers();
        users.value = res.data || [];
    } catch (err) {
        console.error('Failed to load users:', err);
        users.value = [];
    } finally {
        loading.value = false;
    }
}

async function loadRoles() {
    try {
        const res = await getRoles();
        const roles = res.data || [];
        allRoles.value = roles.map((r) => ({
            key: r.key || r.name || r,
            label: r.label || r.name || r
        }));
    } catch (err) {
        console.error('Failed to load roles:', err);
        allRoles.value = [
            { key: 'admin', label: t('admin.roleAdmin') },
            { key: 'editor', label: t('admin.roleEditor') },
            { key: 'viewer', label: t('admin.roleViewer') }
        ];
    }
}

async function loadPermissions() {
    try {
        const res = await getPermissions();
        const perms = res.data || [];
        permissionTree.value =
            Array.isArray(perms) && perms.length
                ? [
                      {
                          key: '0',
                          label: t('admin.allData'),
                          children: perms.map((p, i) => ({
                              key: `0-${i}`,
                              label: p.label || p.name || p
                          }))
                      }
                  ]
                : [
                      {
                          key: '0',
                          label: t('admin.allData'),
                          children: [
                              { key: '0-0', label: t('admin.departmentSales') },
                              { key: '0-1', label: t('admin.departmentMarketing') },
                              { key: '0-2', label: t('admin.departmentFinance') },
                              { key: '0-3', label: t('admin.departmentEngineering') }
                          ]
                      }
                  ];
    } catch (err) {
        console.error('Failed to load permissions:', err);
        permissionTree.value = [
            {
                key: '0',
                label: t('admin.allData'),
                children: [
                    { key: '0-0', label: t('admin.departmentSales') },
                    { key: '0-1', label: t('admin.departmentMarketing') },
                    { key: '0-2', label: t('admin.departmentFinance') },
                    { key: '0-3', label: t('admin.departmentEngineering') }
                ]
            }
        ];
    }
}

function openNewDialog() {
    selectedUser.value = { name: '', email: '', department: null, roles: [], status: true };
    selectedDataPermissions.value = null;
    detailDialog.value = true;
}

function openDetail(user) {
    selectedUser.value = { ...user };
    selectedDataPermissions.value = null;
    detailDialog.value = true;
}

async function handleBatchImport() {
    try {
        await importUsers({});
        toast.add({ severity: 'success', summary: t('admin.imported'), detail: t('admin.usersImported'), life: 3000 });
        await loadUsers();
    } catch (err) {
        console.error('Failed to import users:', err);
        toast.add({ severity: 'error', summary: t('admin.failed'), detail: err?.response?.data?.message || t('admin.importFailedMsg'), life: 3000 });
    }
}

async function handleSaveUser() {
    if (!selectedUser.value) return;
    savingUser.value = true;
    try {
        if (selectedUser.value.id) {
            await updateUser(selectedUser.value.id, selectedUser.value);
            toast.add({ severity: 'success', summary: t('admin.updated'), detail: t('admin.userUpdated', { name: selectedUser.value.name }), life: 3000 });
        } else {
            await createUser(selectedUser.value);
            toast.add({ severity: 'success', summary: t('admin.created'), detail: t('admin.userCreated', { name: selectedUser.value.name }), life: 3000 });
        }
        detailDialog.value = false;
        await loadUsers();
    } catch (err) {
        console.error('Failed to save user:', err);
        toast.add({ severity: 'error', summary: t('admin.failed'), detail: err?.response?.data?.message || t('admin.saveUserFailed'), life: 3000 });
    } finally {
        savingUser.value = false;
    }
}

async function handleToggleStatus(user) {
    try {
        if (user.id) {
            await updateUser(user.id, { status: user.status });
        }
        toast.add({ severity: 'success', summary: t('admin.updated'), detail: t('admin.statusChanged', { name: user.name }), life: 3000 });
    } catch (err) {
        console.error('Failed to update user status:', err);
        user.status = !user.status;
        toast.add({ severity: 'error', summary: t('admin.failed'), detail: err?.response?.data?.message || t('admin.statusUpdateFailed'), life: 3000 });
    }
}
</script>

<template>
    <div class="users-page p-4">
        <div class="flex justify-between items-center mb-3">
            <span class="text-xl font-semibold">{{ t('admin.userManagement') }}</span>
        </div>

        <Toolbar class="mb-3">
            <template #start>
                <div class="flex gap-2">
                    <Button :label="t('admin.newUser')" icon="pi pi-plus" severity="primary" @click="openNewDialog" />
                    <Button :label="t('admin.batchImport')" icon="pi pi-upload" severity="secondary" @click="handleBatchImport" />
                </div>
            </template>
            <template #end>
                <InputText v-model="filters.search" :placeholder="t('admin.searchUsers')" class="w-80" />
            </template>
        </Toolbar>

        <DataTable :value="users" v-model:selection="selectedUsers" dataKey="id" stripedRows :paginator="true" :rows="10" :rowsPerPageOptions="[10, 20, 50]" class="p-datatable-sm">
            <Column selectionMode="multiple" headerStyle="width: 3rem" />
            <Column field="name" :header="t('admin.user')">
                <template #body="{ data }">
                    <div class="flex items-center gap-2">
                        <Avatar :image="data.avatar" shape="circle" size="normal" />
                        <div>
                            <div class="font-medium">{{ data.name }}</div>
                            <div class="text-sm text-color-secondary">{{ data.email }}</div>
                        </div>
                    </div>
                </template>
            </Column>
            <Column field="department" :header="t('admin.department')" />
            <Column field="roles" :header="t('admin.roles')">
                <template #body="{ data }">
                    <div class="flex gap-1 flex-wrap">
                        <Tag v-for="role in data.roles" :key="role" :value="role" :severity="role === 'Admin' ? 'danger' : 'info'" />
                    </div>
                </template>
            </Column>
            <Column :header="t('admin.status')">
                <template #body="{ data }">
                    <ToggleSwitch v-model="data.status" @change="handleToggleStatus(data)" />
                </template>
            </Column>
            <Column field="lastLogin" :header="t('admin.lastLogin')" />
            <Column :header="t('admin.actions')" headerStyle="width: 8rem">
                <template #body="{ data }">
                    <Button icon="pi pi-ellipsis-v" text rounded @click="openDetail(data)" />
                </template>
            </Column>
        </DataTable>

        <Dialog v-model:visible="detailDialog" :header="selectedUser?.name" modal :style="{ width: '50rem' }" :closable="true">
            <TabView v-if="selectedUser">
                <TabPanel :header="t('admin.tabBasicInfo')">
                    <div class="grid formgrid p-fluid">
                        <div class="field col-12">
                            <label>{{ t('admin.name') }}</label>
                            <InputText v-model="selectedUser.name" />
                        </div>
                        <div class="field col-12">
                            <label>{{ t('admin.email') }}</label>
                            <InputText v-model="selectedUser.email" />
                        </div>
                        <div class="field col-12">
                            <label>{{ t('admin.department') }}</label>
                            <Dropdown v-model="selectedUser.department" :options="departments" class="w-full" />
                        </div>
                    </div>
                </TabPanel>
                <TabPanel :header="t('admin.tabRoleAssignment')">
                    <div class="flex flex-col gap-2">
                        <div v-for="role in allRoles" :key="role.key" class="flex items-center gap-2">
                            <Checkbox :id="role.key" :binary="true" v-model="selectedUser.roles" :value="role.label" />
                            <label :for="role.key">{{ role.label }}</label>
                        </div>
                    </div>
                </TabPanel>
                <TabPanel :header="t('admin.tabDataPermissions')">
                    <TreeSelect v-model="selectedDataPermissions" :options="permissionTree" selectionMode="checkbox" class="w-full" />
                </TabPanel>
                <TabPanel :header="t('admin.tabOperationLogs')">
                    <DataTable :value="operationLogs" stripedRows class="p-datatable-sm">
                        <Column field="time" :header="t('admin.time')" />
                        <Column field="action" :header="t('admin.action')" />
                        <Column field="ip" :header="t('admin.ip')" />
                    </DataTable>
                </TabPanel>
            </TabView>
            <template #footer>
                <Button :label="t('admin.cancel')" severity="secondary" text @click="detailDialog = false" />
                <Button :label="t('admin.save')" severity="primary" :loading="savingUser" @click="handleSaveUser" />
            </template>
        </Dialog>

        <ConfirmDialog />
    </div>
</template>

<style lang="scss" scoped>
.users-page {
    min-height: 100%;
}
</style>
