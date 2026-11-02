<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { listTemplates, applyTemplate as applyTemplateApi } from '@/api/templates';

const router = useRouter();
const toast = useToast();
const searchQuery = ref('');
const selectedCategory = ref('all');
const selectedIndustry = ref('all');
const loading = ref(false);

const categories = ['All', 'Dashboard', 'Report', 'Data Screen', 'Chart'];
const industries = ['All', 'E-Commerce', 'Finance', 'Healthcare', 'Manufacturing', 'Education', 'Logistics'];

const templates = ref([]);
const filteredTemplates = ref([]);

function filter() {
    filteredTemplates.value = templates.value.filter((t) => {
        const matchCategory = selectedCategory.value === 'all' || t.category === selectedCategory.value;
        const matchIndustry = selectedIndustry.value === 'all' || t.industry === selectedIndustry.value;
        const matchSearch = !searchQuery.value || t.name.toLowerCase().includes(searchQuery.value.toLowerCase()) || t.description.toLowerCase().includes(searchQuery.value.toLowerCase());
        return matchCategory && matchIndustry && matchSearch;
    });
}

async function applyTemplate(t) {
    try {
        await applyTemplateApi(t.id, { name: t.name, category: t.category });
        toast.add({
            severity: 'success',
            summary: 'Template Applied',
            detail: `"${t.name}" has been applied successfully`,
            life: 3000
        });
        router.push(t.category === 'Dashboard' ? '/visualize' : '/reports');
    } catch (e) {
        console.error('Failed to apply template', e);
        toast.add({
            severity: 'error',
            summary: 'Apply Failed',
            detail: `Could not apply "${t.name}"`,
            life: 3000
        });
    }
}

onMounted(async () => {
    loading.value = true;
    try {
        const res = await listTemplates();
        templates.value = res.data || [];
    } catch (e) {
        console.error('Failed to load templates', e);
        toast.add({
            severity: 'error',
            summary: 'Load Failed',
            detail: 'Could not load templates from server',
            life: 3000
        });
    } finally {
        loading.value = false;
    }
    filter();
});
</script>

<template>
    <div class="card p-6">
        <div class="flex justify-between items-center mb-6">
            <div>
                <h1 class="text-2xl font-bold">Template Market</h1>
                <p class="text-muted-color mt-1">Browse and apply pre-built BI templates</p>
            </div>
        </div>
        <div class="flex gap-4 flex-wrap mb-6">
            <IconField iconPosition="left" class="flex-1">
                <InputIcon class="pi pi-search" />
                <InputText v-model="searchQuery" placeholder="Search templates..." class="w-full" @input="filter" />
            </IconField>
            <Select v-model="selectedCategory" :options="categories" @change="filter" class="w-10rem" />
            <Select v-model="selectedIndustry" :options="industries" @change="filter" class="w-10rem" />
        </div>
        <div class="grid grid-cols-12 gap-4">
            <div v-for="t in filteredTemplates" :key="t.id" class="col-span-12 md:col-span-6 lg:col-span-4">
                <div class="surface-card border-round shadow-sm overflow-hidden hover:shadow-md transition-shadow cursor-pointer" @click="applyTemplate(t)">
                    <div class="h-32 surface-200 flex items-center justify-center">
                        <i :class="t.thumbnail" class="text-5xl text-muted-color"></i>
                    </div>
                    <div class="p-4">
                        <div class="flex items-center gap-2 mb-2">
                            <Tag :value="t.category" severity="info" />
                            <Tag :value="t.industry" severity="warn" />
                        </div>
                        <h3 class="font-bold text-lg mb-1">{{ t.name }}</h3>
                        <p class="text-sm text-muted-color mb-3">{{ t.description }}</p>
                        <div class="flex items-center gap-3 text-sm">
                            <span><i class="pi pi-download mr-1"></i>{{ t.downloads }}</span>
                            <span><i class="pi pi-star-fill text-yellow-500 mr-1"></i>{{ t.rating }}</span>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>
</template>
