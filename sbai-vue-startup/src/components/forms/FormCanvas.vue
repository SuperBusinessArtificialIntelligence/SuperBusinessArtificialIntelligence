<script setup>
import { ref, computed } from 'vue';
import { FormService } from '@/service/FormService';
import FormFieldRenderer from './FormFieldRenderer.vue';

const props = defineProps({
    formSchema: { type: Object, required: true },
    selectedFieldId: { type: String, default: null }
});

const emit = defineEmits(['add-field', 'select-field', 'update-fields', 'reorder-fields', 'cell-drop']);

const dragOverIndex = ref(-1);

const sortedFields = computed(() => {
    return [...props.formSchema.fields].sort((a, b) => a.sort - b.sort);
});

function onDrop(event) {
    event.preventDefault();
    const fieldType = event.dataTransfer.getData('fieldType');
    if (fieldType) {
        const field = FormService.createField(fieldType);
        emit('add-field', field);
    }
    dragOverIndex.value = -1;
}

function onDragOver(event, index) {
    event.preventDefault();
    event.dataTransfer.dropEffect = 'copy';
    dragOverIndex.value = index;
}

function onDragLeave() {
    dragOverIndex.value = -1;
}

function onFieldClick(field) {
    emit('select-field', field.id);
}

function onDropAt(event, index) {
    event.preventDefault();
    const fieldType = event.dataTransfer.getData('fieldType');
    if (fieldType) {
        const field = FormService.createField(fieldType);
        field.sort = index;
        emit('add-field', field);
    }
    dragOverIndex.value = -1;
}

function removeField(fieldId) {
    const fields = props.formSchema.fields.filter((f) => f.id !== fieldId);
    emit('update-fields', fields);
}

const gridColumns = computed(() => props.formSchema.layout?.columns || 1);
</script>

<template>
    <div class="form-canvas" @drop="onDrop" @dragover.prevent="onDragOver($event, -1)" @dragleave="onDragLeave">
        <div class="canvas-header px-6 py-3 border-b border-surface-200 dark:border-surface-700 flex items-center justify-between">
            <div>
                <h3 class="text-lg font-semibold m-0">{{ formSchema.name || '未命名表单' }}</h3>
                <span v-if="formSchema.code" class="text-sm text-surface-400">{{ formSchema.code }}</span>
            </div>
            <div class="flex items-center gap-2">
                <Tag :value="formSchema.status" :severity="formSchema.status === 'published' ? 'success' : formSchema.status === 'testing' ? 'warn' : 'info'" />
                <Badge :value="sortedFields.length + '个字段'" />
            </div>
        </div>

        <div class="canvas-body p-6 overflow-y-auto" style="max-height: calc(100vh - 250px)">
            <div v-if="sortedFields.length === 0" class="canvas-empty">
                <i class="pi pi-cursor text-4xl mb-4 text-primary-300"></i>
                <p class="text-xl text-surface-400 mb-2">拖拽字段到此处</p>
                <p class="text-sm text-surface-400">从左侧字段库拖拽字段，或点击字段库中的字段添加</p>
            </div>

            <div v-else class="gap-4" :style="{ display: 'grid', gridTemplateColumns: `repeat(${gridColumns}, minmax(0, 1fr))` }">
                <div
                    v-for="(field, index) in sortedFields"
                    :key="field.id"
                    :class="['canvas-field-wrapper relative rounded-lg transition-all duration-150', `field-colspan-${field.colSpan || 1}`, { 'field-selected': selectedFieldId === field.id }]"
                    draggable="true"
                    @dragstart="
                        (e) => {
                            e.dataTransfer.setData('text/plain', '');
                            emit('reorder-fields', { dragId: field.id, dropIndex: index });
                        }
                    "
                    @dragover="onDragOver($event, index)"
                    @drop="(e) => onDropAt(e, index)"
                >
                    <FormFieldRenderer :field="field" :modelValue="null" :errors="{}" :selectedFieldId="selectedFieldId" designerMode @field-click="onFieldClick" @cell-drop="(d) => emit('cell-drop', d)" />

                    <div v-if="selectedFieldId === field.id" class="canvas-field-actions">
                        <Button icon="pi pi-trash" severity="danger" text rounded size="small" @click.stop="removeField(field.id)" />
                    </div>
                </div>

                <div v-if="dragOverIndex >= 0" class="canvas-drop-indicator" :class="{ 'row-span-full': formSchema.layout?.columns > 1 }"><i class="pi pi-arrow-down"></i> 放置到此位置</div>
            </div>
        </div>
    </div>
</template>

<style scoped>
.form-canvas {
    height: 100%;
    display: flex;
    flex-direction: column;
    background: var(--surface-card);
}
.canvas-body {
    flex: 1;
}
.canvas-empty {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    min-height: 400px;
    border: 3px dashed var(--p-primary-200);
    border-radius: 12px;
    padding: 2rem;
}
.canvas-field-wrapper {
    position: relative;
    padding: 0.75rem;
    border: 2px solid transparent;
    border-radius: 8px;
}
.canvas-field-wrapper:hover {
    border-color: var(--p-primary-200);
    background: var(--p-primary-50);
}
.canvas-field-wrapper.field-selected {
    border-color: var(--p-primary-500);
    background: var(--p-primary-50);
}
.canvas-field-actions {
    position: absolute;
    top: 0.5rem;
    right: 0.5rem;
    display: flex;
    gap: 0.25rem;
    opacity: 0;
    transition: opacity 0.15s;
}
.field-selected .canvas-field-actions,
.canvas-field-wrapper:hover .canvas-field-actions {
    opacity: 1;
}
.canvas-drop-indicator {
    border: 2px dashed var(--p-primary-400);
    border-radius: 8px;
    padding: 1rem;
    text-align: center;
    color: var(--p-primary-500);
    background: var(--p-primary-50);
    grid-column: 1 / -1;
}
.field-colspan-1 {
    grid-column: span 1;
}
.field-colspan-2 {
    grid-column: span 2;
}
.field-colspan-3 {
    grid-column: span 3;
}
.field-colspan-4 {
    grid-column: span 4;
}
.field-colspan-5 {
    grid-column: span 5;
}
.field-colspan-6 {
    grid-column: span 6;
}
</style>
