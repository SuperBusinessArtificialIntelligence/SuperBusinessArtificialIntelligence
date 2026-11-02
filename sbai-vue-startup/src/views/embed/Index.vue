<script setup>
import { ref, computed, onMounted } from 'vue';
import { useToast } from 'primevue/usetoast';
import { list as listApps, create, update, remove, generateToken, generateCode } from '@/api/embed';
import { t } from '@/i18n';

const toast = useToast();

const filters = ref({ search: '' });
const selectedApps = ref([]);
const configDialog = ref(false);
const selectedApp = ref(null);
const generatedCode = ref('');
const generatedSnippets = ref({});

const embedApps = ref([]);
const loading = ref(false);
const newDialog = ref(false);
const newApp = ref({ name: '', type: 'iframe', allowedDomains: '', dataPermissions: 'follow_user' });

const embedCode = computed(() => generatedCode.value || (selectedApp.value ? `<iframe src="${window.location.origin}/embed/view?dashboardId=${selectedApp.value.id}" width="100%" height="600" frameborder="0" allowfullscreen></iframe>` : ''));

async function refreshEmbedCode() {
    if (!selectedApp.value) return;
    try {
        const base = window.location.origin;
        const res = await generateCode(selectedApp.value.id, {
            baseUrl: base,
            token: selectedApp.value.securityToken,
            height: 600
        });
        generatedCode.value = res.data?.code || '';
        generatedSnippets.value = res.data?.snippets || {};
    } catch (e) {
        console.error('Failed to generate embed code', e);
        generatedCode.value = '';
    }
}

function openConfig(app) {
    selectedApp.value = { ...app };
    generatedCode.value = '';
    generatedSnippets.value = {};
    configDialog.value = true;
    refreshEmbedCode();
}

function copyCode() {
    navigator.clipboard.writeText(embedCode.value);
}

async function loadApps() {
    loading.value = true;
    try {
        const res = await listApps();
        embedApps.value = res.data || [];
    } catch (e) {
        console.error('Failed to load embed apps', e);
        toast.add({ severity: 'error', summary: t('embed.loadFailed'), detail: t('embed.unableToLoad'), life: 3000 });
    } finally {
        loading.value = false;
    }
}

onMounted(loadApps);

async function handleGenerateToken() {
    try {
        const res = await generateToken({
            dashboardId: selectedApp.value?.id,
            tenantId: selectedApp.value?.tenantId,
            userId: selectedApp.value?.userId,
            permissions: selectedApp.value?.dataPermissions
        });
        if (res.data) {
            selectedApp.value.securityToken = res.data.token || res.data;
            await refreshEmbedCode();
            toast.add({ severity: 'success', summary: t('embed.tokenGenerated'), detail: t('embed.tokenCreatedMsg'), life: 3000 });
        }
    } catch (err) {
        console.error('Failed to generate token:', err);
        toast.add({ severity: 'error', summary: t('embed.tokenFailed'), detail: err.message || t('embed.unableToGenerateToken'), life: 3000 });
    }
}

function openNewDialog() {
    newApp.value = { name: '', type: 'iframe', allowedDomains: '', dataPermissions: 'follow_user' };
    newDialog.value = true;
}

async function handleCreate() {
    try {
        const res = await create(newApp.value);
        embedApps.value.push(res.data);
        toast.add({ severity: 'success', summary: t('embed.created'), detail: t('embed.appCreatedMsg'), life: 3000 });
        newDialog.value = false;
    } catch (e) {
        console.error('Failed to create embed app', e);
        toast.add({ severity: 'error', summary: t('embed.createFailed'), detail: e.message || t('embed.unableToCreate'), life: 3000 });
    }
}

async function handleSave() {
    if (!selectedApp.value) return;
    try {
        const res = await update(selectedApp.value.id, selectedApp.value);
        const idx = embedApps.value.findIndex((a) => a.id === selectedApp.value.id);
        if (idx >= 0) embedApps.value[idx] = res.data;
        toast.add({ severity: 'success', summary: t('embed.saved'), detail: t('embed.updatedMsg'), life: 3000 });
        configDialog.value = false;
    } catch (e) {
        console.error('Failed to save embed app', e);
        toast.add({ severity: 'error', summary: t('embed.saveFailed'), detail: e.message || t('embed.unableToSave'), life: 3000 });
    }
}

async function handleDelete() {
    if (!selectedApp.value || !confirm(t('embed.deleteConfirm'))) return;
    try {
        await remove(selectedApp.value.id);
        embedApps.value = embedApps.value.filter((a) => a.id !== selectedApp.value.id);
        toast.add({ severity: 'success', summary: t('embed.deleted'), detail: t('embed.deletedMsg'), life: 3000 });
        configDialog.value = false;
    } catch (e) {
        console.error('Failed to delete embed app', e);
        toast.add({ severity: 'error', summary: t('embed.deleteFailed'), detail: e.message || t('embed.unableToDelete'), life: 3000 });
    }
}

function handlePreview() {
    if (!selectedApp.value) return;
    window.open(`https://embed.example.com/app/${selectedApp.value.id}`, '_blank');
}
</script>

<template>
    <div class="embed-page p-4">
        <div class="flex justify-between items-center mb-3">
            <span class="text-xl font-semibold">{{ t('embed.title') }}</span>
            <Button :label="t('embed.newApp')" icon="pi pi-plus" severity="primary" @click="openNewDialog" />
        </div>

        <Toolbar class="mb-3">
            <template #end>
                <InputText v-model="filters.search" :placeholder="t('embed.searchPlaceholder')" class="w-80" />
            </template>
        </Toolbar>

        <DataTable :value="embedApps" v-model:selection="selectedApps" dataKey="id" stripedRows :paginator="true" :rows="10" class="p-datatable-sm" :loading="loading">
            <Column selectionMode="multiple" headerStyle="width: 3rem" />
            <Column :header="t('embed.colStatus')">
                <template #body="{ data }">
                    <Tag :value="data.status" :severity="data.status === 'Active' ? 'success' : 'danger'" />
                </template>
            </Column>
            <Column field="name" :header="t('embed.colAppName')" />
            <Column :header="t('embed.colType')">
                <template #body="{ data }">
                    <Tag :value="data.type" severity="info" />
                </template>
            </Column>
            <Column field="resourceCount" :header="t('embed.colResources')" />
            <Column field="monthlyCalls" :header="t('embed.colMonthlyCalls')" />
            <Column :header="t('embed.colActions')" headerStyle="width: 8rem">
                <template #body="{ data }">
                    <Button icon="pi pi-cog" text rounded @click="openConfig(data)" />
                </template>
            </Column>
        </DataTable>

        <Dialog v-model:visible="configDialog" :header="selectedApp?.name" modal :style="{ width: '45rem' }" :closable="true">
            <TabView v-if="selectedApp">
                <TabPanel :header="t('embed.tabEmbedConfig')">
                    <div class="grid formgrid p-fluid">
                        <div class="field col-12">
                            <label>{{ t('embed.allowedDomains') }}</label>
                            <InputText v-model="selectedApp.allowedDomains" :placeholder="t('embed.domainsPlaceholder')" />
                        </div>
                        <div class="field col-12 flex items-center gap-2">
                            <label>{{ t('embed.securityToken') }}</label>
                            <InputText v-model="selectedApp.securityToken" class="flex-1" />
                            <Button :label="t('embed.generate')" icon="pi pi-refresh" severity="secondary" @click="handleGenerateToken" />
                        </div>
                        <div class="field col-12">
                            <label>{{ t('embed.dataPermissions') }}</label>
                            <Dropdown v-model="selectedApp.dataPermissions" :options="['follow_user', 'fixed']" class="w-full" />
                        </div>
                    </div>
                </TabPanel>
                <TabPanel :header="t('embed.tabEmbedCode')">
                    <div class="flex flex-col gap-2">
                        <div class="flex justify-between items-center">
                            <span class="font-medium">iframe</span>
                            <Button icon="pi pi-copy" text rounded @click="copyCode" />
                        </div>
                        <Textarea :value="embedCode" readonly rows="4" class="w-full font-mono" />
                    </div>
                </TabPanel>
            </TabView>
            <template #footer>
                <Button :label="t('common.preview')" icon="pi pi-eye" severity="secondary" @click="handlePreview" />
                <Button :label="t('common.save')" icon="pi pi-check" severity="primary" @click="handleSave" />
                <Button :label="t('common.delete')" icon="pi pi-trash" severity="danger" text @click="handleDelete" />
            </template>
        </Dialog>
        <Dialog v-model:visible="newDialog" :header="t('embed.newApp')" modal :style="{ width: '30rem' }" :closable="true">
            <div class="flex flex-col gap-3">
                <div>
                    <label>{{ t('embed.appName') }}</label>
                    <InputText v-model="newApp.name" class="w-full" :placeholder="t('embed.appNamePlaceholder')" />
                </div>
                <div>
                    <label>{{ t('embed.type') }}</label>
                    <Dropdown v-model="newApp.type" :options="['iframe', 'JS SDK', 'Web Component']" class="w-full" />
                </div>
                <div>
                    <label>{{ t('embed.allowedDomains') }}</label>
                    <InputText v-model="newApp.allowedDomains" class="w-full" :placeholder="t('embed.domainsPlaceholder')" />
                </div>
                <div>
                    <label>{{ t('embed.dataPermissions') }}</label>
                    <Dropdown v-model="newApp.dataPermissions" :options="['follow_user', 'fixed']" class="w-full" />
                </div>
            </div>
            <template #footer>
                <Button :label="t('common.cancel')" icon="pi pi-times" severity="secondary" text @click="newDialog = false" />
                <Button :label="t('common.create')" icon="pi pi-check" severity="primary" @click="handleCreate" />
            </template>
        </Dialog>
    </div>
</template>

<style lang="scss" scoped>
.embed-page {
    min-height: 100%;
}
</style>
