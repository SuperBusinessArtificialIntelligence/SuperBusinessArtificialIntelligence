<script setup>
import { ref, computed } from 'vue';
import { useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { FormService } from '@/service/FormService';
import { formTemplates } from '@/service/formTemplates';
import { t } from '@/i18n';

const router = useRouter();
const toast = useToast();

const searchQuery = ref('');
const activeCategory = ref('all');

const categories = [
    { label: t('form.common.all'), value: 'all', icon: 'pi pi-th-large' },
    { label: t('form.common.catCore'), value: 'core', icon: 'pi pi-briefcase' },
    { label: t('form.common.catHr'), value: 'hr', icon: 'pi pi-users' },
    { label: t('form.common.catItsm'), value: 'itsm', icon: 'pi pi-desktop' },
    { label: t('form.common.catAdmin'), value: 'admin', icon: 'pi pi-building' },
    { label: t('form.common.catExt'), value: 'ext', icon: 'pi pi-share-alt' }
];

const templates = ref(formTemplates);

const filteredTemplates = computed(() => {
    return templates.value.filter((t) => {
        if (activeCategory.value !== 'all' && t.category !== activeCategory.value) return false;
        if (searchQuery.value && !t.name.toLowerCase().includes(searchQuery.value.toLowerCase())) return false;
        return true;
    });
});

const categoryLabels = { core: t('form.common.catCore'), hr: t('form.common.catHr'), itsm: t('form.common.catItsm'), admin: t('form.common.catAdmin'), ext: t('form.common.catExt') };

function useTemplate(tpl) {
    const fields = (tpl.fields || []).map((f, i) => {
        const field = FormService.createField(f.type);
        Object.assign(field, f);
        field.sort = i + 1;
        return field;
    });

    const form = FormService.createForm({
        name: tpl.name,
        code: 'tpl_' + Date.now(),
        category: tpl.category,
        description: tpl.description
    });

    form.fields = fields;
    form.status = 'developing';
    FormService.saveForm(form).then(() => {
        toast.add({ severity: 'success', summary: t('form.templates.createdTitle'), detail: t('form.templates.createdFrom', { name: tpl.name, count: fields.length }), life: 3000 });
        router.push({ name: 'form-designer', params: { id: form.id } });
    });
}
</script>

<template>
    <div>
        <div class="flex items-center justify-between mb-4">
            <div>
                <h2 class="m-0">{{ t('form.templates.title') }}</h2>
                <p class="text-surface-500 text-sm mt-1">{{ t('form.templates.subtitle') }}</p>
            </div>
            <IconField>
                <InputIcon><i class="pi pi-search" /></InputIcon>
                <InputText v-model="searchQuery" :placeholder="t('form.templates.search')" />
            </IconField>
        </div>

        <div class="flex gap-2 mb-6 flex-wrap">
            <Button v-for="cat in categories" :key="cat.value" :label="cat.label" :icon="cat.icon" :severity="activeCategory === cat.value ? 'primary' : 'secondary'" size="small" @click="activeCategory = cat.value" />
        </div>

        <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
            <div v-for="tpl in filteredTemplates" :key="tpl.id" class="card cursor-pointer hover:shadow-lg transition-shadow duration-200 relative">
                <div v-if="tpl.popular" class="absolute top-2 right-2">
                    <Tag :value="t('form.templates.hot')" severity="danger" />
                </div>
                <div class="flex flex-col h-full">
                    <div class="flex items-center gap-3 mb-3">
                        <div class="w-10 h-10 rounded-lg bg-primary-100 dark:bg-primary-900/30 flex items-center justify-center">
                            <i class="pi pi-file text-primary-500"></i>
                        </div>
                        <div>
                            <h4 class="font-semibold m-0">{{ tpl.name }}</h4>
                            <Tag :value="categoryLabels[tpl.category] || tpl.category" size="small" severity="info" />
                        </div>
                    </div>
                    <p class="text-sm text-surface-500 flex-1">{{ tpl.description }}</p>
                    <div class="flex items-center justify-between mt-3 pt-3 border-t border-surface-100 dark:border-surface-700">
                        <span class="text-xs text-surface-400">{{ tpl.fields.length }} {{ t('form.templates.fieldCountSuffix') }}</span>
                        <Button :label="t('form.templates.useThis')" icon="pi pi-copy" size="small" @click="useTemplate(tpl)" />
                    </div>
                </div>
            </div>
        </div>

        <div v-if="filteredTemplates.length === 0" class="text-center py-8 text-surface-400">
            <i class="pi pi-search text-3xl mb-2"></i>
            <p>{{ t('form.templates.notFound') }}</p>
        </div>
    </div>
</template>
