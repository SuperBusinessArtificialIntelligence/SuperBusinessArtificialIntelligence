<script setup>
import { ref, onMounted } from 'vue';
import { FormService } from '@/service/FormService';

const emit = defineEmits(['add-field']);

const fieldTypes = ref([]);
const searchQuery = ref('');
const activeCategory = ref('all');

const categories = [
    { key: 'all', label: '全部', icon: 'pi pi-th-large' },
    { key: 'basic', label: '基础字段', icon: 'pi pi-pencil' },
    { key: 'advanced', label: '高级字段', icon: 'pi pi-star' },
    { key: 'layout', label: '布局组件', icon: 'pi pi-layout' }
];

onMounted(async () => {
    fieldTypes.value = await FormService.getFieldTypes();
});

const filteredTypes = ref([]);

function filterTypes() {
    let result = fieldTypes.value;
    if (activeCategory.value !== 'all') {
        result = result.filter((t) => t.category === activeCategory.value);
    }
    if (searchQuery.value) {
        const q = searchQuery.value.toLowerCase();
        result = result.filter((t) => t.label.toLowerCase().includes(q));
    }
    filteredTypes.value = result;
}

function onDragStart(event, fieldType) {
    event.dataTransfer.setData('fieldType', fieldType);
    event.dataTransfer.effectAllowed = 'copy';
}

function addField(type) {
    const field = FormService.createField(type);
    emit('add-field', field);
}
</script>

<template>
    <div class="field-palette">
        <div class="px-4 py-3 border-b border-surface-200 dark:border-surface-700">
            <h3 class="text-lg font-semibold m-0">字段库</h3>
        </div>

        <div class="p-3">
            <IconField>
                <InputIcon><i class="pi pi-search" /></InputIcon>
                <InputText v-model="searchQuery" placeholder="搜索字段..." fluid @input="filterTypes" />
            </IconField>
        </div>

        <div class="flex gap-1 px-3 pb-3 flex-wrap">
            <Button
                v-for="cat in categories"
                :key="cat.key"
                :label="cat.label"
                :icon="cat.icon"
                :severity="activeCategory === cat.key ? 'primary' : 'secondary'"
                size="small"
                text
                @click="
                    activeCategory = cat.key;
                    filterTypes();
                "
            />
        </div>

        <div class="field-list px-3 pb-3 overflow-y-auto" style="max-height: calc(100vh - 350px)">
            <div v-for="ft in filteredTypes" :key="ft.type" class="field-item" draggable="true" @dragstart="onDragStart($event, ft.type)" @click="addField(ft.type)">
                <i :class="ft.icon" class="text-primary-500"></i>
                <span class="field-item-label">{{ ft.label }}</span>
                <Tag :value="ft.category === 'basic' ? '基础' : ft.category === 'advanced' ? '高级' : '布局'" :severity="ft.category === 'basic' ? 'info' : ft.category === 'advanced' ? 'warn' : 'contrast'" size="small" />
            </div>

            <div v-if="filteredTypes.length === 0" class="text-center text-surface-400 py-4">
                <i class="pi pi-search text-2xl mb-2"></i>
                <p class="m-0">未找到匹配的字段</p>
            </div>
        </div>
    </div>
</template>

<style scoped>
.field-palette {
    height: 100%;
    display: flex;
    flex-direction: column;
}
.field-list {
    flex: 1;
}
.field-item {
    display: flex;
    align-items: center;
    gap: 0.75rem;
    padding: 0.625rem 0.75rem;
    margin-bottom: 0.25rem;
    border-radius: 6px;
    cursor: grab;
    transition: all 0.15s;
    border: 1px solid transparent;
    user-select: none;
}
.field-item:hover {
    background: var(--p-primary-50);
    border-color: var(--p-primary-200);
}
.field-item:active {
    cursor: grabbing;
    transform: scale(0.98);
}
.field-item-label {
    flex: 1;
    font-size: 0.875rem;
    font-weight: 500;
}
</style>
