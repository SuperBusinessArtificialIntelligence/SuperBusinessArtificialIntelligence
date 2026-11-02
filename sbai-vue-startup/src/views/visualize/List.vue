<script setup>
import { ref, onMounted, watch, computed } from 'vue';
import { useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { list as listDashboards, deleteDash, publish } from '@/api/dashboards';
import { t } from '@/i18n';

const router = useRouter();
const toast = useToast();
const loading = ref(false);
const activeTab = ref(0);
const allDashboards = ref([]);

const searchQuery = ref('');
const sortKey = ref('Newest');
const sortOptions = ref(['Newest', 'Oldest', 'Name A-Z']);

const currentUserId = ref('1');

const gradients = [
    'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
    'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)',
    'linear-gradient(135deg, #4facfe 0%, #00f2fe 100%)',
    'linear-gradient(135deg, #43e97b 0%, #38f9d7 100%)',
    'linear-gradient(135deg, #fa709a 0%, #fee140 100%)',
    'linear-gradient(135deg, #a18cd1 0%, #fbc2eb 100%)',
    'linear-gradient(135deg, #fccb90 0%, #d57eeb 100%)',
    'linear-gradient(135deg, #96fbc4 0%, #f9f586 100%)'
];

const avatars = ['https://primefaces.org/cdn/primevue/images/avatar/amyelsner.png', 'https://primefaces.org/cdn/primevue/images/avatar/ionibowcher.png', 'https://primefaces.org/cdn/primevue/images/avatar/onyamalimba.png'];

const filteredDashboards = computed(() => {
    let list = allDashboards.value;
    if (activeTab.value === 0) {
        list = list.filter((d) => d.ownerId === currentUserId.value);
    } else if (activeTab.value === 1) {
        list = list.filter((d) => d.shared);
    } else if (activeTab.value === 3) {
        list = [...list].sort((a, b) => new Date(b.updatedAtRaw) - new Date(a.updatedAtRaw));
    }
    if (sortKey.value === 'Oldest') {
        list = [...list].sort((a, b) => new Date(a.updatedAtRaw) - new Date(b.updatedAtRaw));
    } else if (sortKey.value === 'Name A-Z') {
        list = [...list].sort((a, b) => a.name.localeCompare(b.name));
    } else if (sortKey.value === 'Newest') {
        list = [...list].sort((a, b) => new Date(b.updatedAtRaw) - new Date(a.updatedAtRaw));
    }
    return list;
});

onMounted(async () => {
    loading.value = true;
    try {
        const userData = localStorage.getItem('user');
        if (userData) {
            const parsed = JSON.parse(userData);
            if (parsed && parsed.id) currentUserId.value = String(parsed.id);
        }
        await loadDashboards();
    } catch (e) {
        console.error('Failed to load dashboards', e);
    } finally {
        loading.value = false;
    }
});

watch(searchQuery, () => {
    clearTimeout(window._searchTimer);
    window._searchTimer = setTimeout(() => loadDashboards(), 300);
});

async function loadDashboards() {
    const res = await listDashboards(searchQuery.value || undefined);
    const items = res.data || [];
    allDashboards.value = items.map((d, i) => ({
        id: d.id,
        name: d.name,
        ownerId: d.createdBy,
        owner: d.createdBy || 'Unknown',
        ownerAvatar: avatars[i % avatars.length],
        modified: formatRelativeTime(d.updatedAt || d.createdAt),
        updatedAtRaw: d.updatedAt || d.createdAt,
        gradient: gradients[i % gradients.length],
        shared: d.shareStatus === 1,
        shareStatus: d.shareStatus
    }));
}

function formatRelativeTime(dateStr) {
    if (!dateStr) return 'recently';
    const now = new Date();
    const d = new Date(dateStr);
    const diffMs = now - d;
    const diffMin = Math.floor(diffMs / 60000);
    if (diffMin < 1) return 'just now';
    if (diffMin < 60) return `${diffMin} minutes ago`;
    const diffHrs = Math.floor(diffMin / 60);
    if (diffHrs < 24) return `${diffHrs} hour${diffHrs > 1 ? 's' : ''} ago`;
    const diffDays = Math.floor(diffHrs / 24);
    if (diffDays < 7) return `${diffDays} day${diffDays > 1 ? 's' : ''} ago`;
    const diffWeeks = Math.floor(diffDays / 7);
    return `${diffWeeks} week${diffWeeks > 1 ? 's' : ''} ago`;
}

function viewDashboard(id) {
    router.push({ name: 'visualize-view', params: { id } });
}

function editDashboard(id) {
    router.push({ name: 'visualize-edit', params: { id } });
}

async function deleteDashboard(id) {
    try {
        await deleteDash(id);
        await loadDashboards();
        toast.add({ severity: 'success', summary: 'Deleted', detail: 'Dashboard deleted', life: 2000 });
    } catch (e) {
        console.error('Failed to delete dashboard', e);
    }
}

async function shareDashboard(id) {
    try {
        await publish(id);
        await loadDashboards();
        toast.add({ severity: 'success', summary: 'Shared', detail: 'Share status toggled', life: 2000 });
    } catch (e) {
        console.error('Failed to share dashboard', e);
    }
}

function newDashboard() {
    router.push({ name: 'visualize-edit', params: { id: 'new' } });
}

function handleImport() {
    toast.add({ severity: 'info', summary: 'Import', detail: 'Import feature coming soon', life: 3000 });
}
</script>

<template>
    <div class="card">
        <div class="text-surface-900 dark:text-surface-0 font-medium text-2xl mb-6">Dashboards</div>

        <TabView v-model:activeIndex="activeTab">
            <TabPanel header="My Dashboards" />
            <TabPanel header="Shared with Me" />
            <TabPanel header="Template Library" />
            <TabPanel header="Recent" />
        </TabView>

        <div class="flex flex-wrap gap-2 items-center justify-between mb-6">
            <div class="flex flex-wrap gap-2">
                <Button label="New Dashboard" icon="pi pi-plus" severity="primary" @click="newDashboard" />
                <Button label="Import" icon="pi pi-upload" severity="secondary" outlined @click="handleImport" />
                <Button :label="t('menu.dataScreen')" icon="pi pi-desktop" severity="secondary" size="small" @click="$router.push('/visualize/screen')" />
            </div>
            <div class="flex flex-wrap gap-3 items-center">
                <IconField>
                    <InputIcon class="pi pi-search" />
                    <InputText v-model="searchQuery" placeholder="Search dashboards..." />
                </IconField>
                <Dropdown v-model="sortKey" :options="sortOptions" class="w-44" />
            </div>
        </div>

        <div class="grid grid-cols-12 gap-4">
            <div v-for="dash in filteredDashboards" :key="dash.id" class="col-span-12 sm:col-span-6 lg:col-span-4 xl:col-span-3">
                <Card class="relative group overflow-hidden">
                    <template #header>
                        <div class="h-28 flex items-center justify-center" :style="{ background: dash.gradient }">
                            <i class="pi pi-chart-bar text-white text-4xl opacity-60"></i>
                        </div>
                    </template>
                    <template #title>
                        <div class="text-sm font-medium truncate">{{ dash.name }}</div>
                    </template>
                    <template #subtitle>
                        <div class="flex items-center gap-2 mt-1">
                            <Avatar :image="dash.ownerAvatar" size="small" shape="circle" />
                            <span class="text-xs text-surface-500">{{ dash.owner }}</span>
                        </div>
                    </template>
                    <template #content>
                        <div class="flex items-center justify-between mt-1">
                            <span class="text-xs text-surface-400">Modified {{ dash.modified }}</span>
                        </div>
                    </template>
                    <template #footer>
                        <div class="absolute inset-0 bg-black/50 opacity-0 group-hover:opacity-100 transition-opacity flex items-center justify-center gap-2 rounded-lg z-10">
                            <Button icon="pi pi-eye" severity="secondary" rounded text raised @click="viewDashboard(dash.id)" />
                            <Button icon="pi pi-pencil" severity="info" rounded text raised @click="editDashboard(dash.id)" />
                            <Button icon="pi pi-share-alt" severity="contrast" rounded text raised @click="shareDashboard(dash.id)" />
                            <Button icon="pi pi-trash" severity="danger" rounded text raised @click="deleteDashboard(dash.id)" />
                        </div>
                    </template>
                </Card>
            </div>
        </div>
    </div>
</template>

<style lang="scss" scoped></style>
