<script setup>
import { ref, computed, watch, inject } from 'vue';

const props = defineProps({
    field: { type: Object, required: true },
    modelValue: { type: null, default: null },
    errors: { type: Object, default: () => ({}) },
    disabled: { type: Boolean, default: false },
    designerMode: { type: Boolean, default: false },
    selectedFieldId: { type: String, default: null }
});

const emit = defineEmits(['update:modelValue', 'field-click', 'cell-drop']);

const updateFormField = inject('updateFormField', null);

const cellDragOver = ref(null);
const gridDragOver = ref(false);
const subformData = ref([]);
const gridData = ref({});

watch(
    () => props.modelValue,
    (val) => {
        if (props.field.type === 'subformDesigner' && Array.isArray(val)) {
            subformData.value = val;
        }
        if (props.field.type === 'grid' && val && typeof val === 'object') {
            gridData.value = val;
        }
    },
    { immediate: true, deep: true }
);

function addSubformRow() {
    const field = props.field;
    const cols = field.props?.children || [];
    const row = {};
    cols.forEach((col) => {
        const key = col.field || col.id;
        if (col.type === 'checkbox') row[key] = [];
        else if (col.type === 'switch') row[key] = false;
        else row[key] = '';
    });
    subformData.value.push(row);
    emit('update:modelValue', subformData.value);
}

function removeSubformRow(index) {
    subformData.value.splice(index, 1);
    emit('update:modelValue', subformData.value);
}

function addSubformColumn() {
    const field = props.field;
    if (!field.props) field.props = {};
    if (!field.props.children) field.props.children = [];
    const ci = field.props.children.length + 1;
    const newCol = { id: 'subcol_' + Date.now() + '_' + ci, type: 'text', label: '列' + ci, field: 'col' + ci, required: false };
    field.props.children.push(newCol);
}

function removeSubformColumn() {
    const field = props.field;
    if (field.props?.children && field.props.children.length > 1) {
        field.props.children.pop();
    }
}

function removeSubformColumnAt(index) {
    const field = props.field;
    if (field.props?.children && field.props.children.length > 1) {
        field.props.children.splice(index, 1);
    }
}

function addTableColumn() {
    if (updateFormField) {
        updateFormField(props.field.id, (field) => {
            if (!field.props) field.props = {};
            const oldCells = field.props.cells || [];
            field.props.cells = oldCells.map((row) => [...row, { label: '', field: null }]);
            field.props.cols = (field.props.cols || 0) + 1;
        });
    }
}

function removeTableColumn() {
    if (updateFormField) {
        updateFormField(props.field.id, (field) => {
            if ((field.props?.cols || 0) <= 1) return;
            const oldCells = field.props.cells || [];
            field.props.cells = oldCells.map((row) => row.slice(0, -1));
            field.props.cols = (field.props.cols || 0) - 1;
        });
    }
}

function addGridColumn() {
    if (updateFormField) {
        updateFormField(props.field.id, (field) => {
            if (!field.props) field.props = {};
            field.props.columns = (field.props.columns || 2) + 1;
        });
    }
}

function removeGridColumn() {
    if (updateFormField) {
        updateFormField(props.field.id, (field) => {
            if ((field.props?.columns || 2) <= 1) return;
            field.props.columns = (field.props.columns || 2) - 1;
        });
    }
}

function onChildClick(child) {
    if (props.designerMode) {
        emit('field-click', child);
    }
}

function removeGridChild(index) {
    const field = props.field;
    if (field.props?.children) {
        field.props.children.splice(index, 1);
    }
}

function onGridDragOver(event) {
    event.preventDefault();
    event.dataTransfer.dropEffect = 'copy';
    gridDragOver.value = true;
}

function onGridDragLeave() {
    gridDragOver.value = null;
}

function onGridDrop(event) {
    event.preventDefault();
    event.stopPropagation();
    gridDragOver.value = null;
    const fieldType = event.dataTransfer.getData('fieldType');
    if (fieldType) {
        emit('cell-drop', { tableFieldId: props.field.id, fieldType, containerType: 'grid' });
    }
}

function onCellClick() {
    if (props.designerMode) {
        emit('field-click', props.field);
    }
}

function onCellDragOver(event, ri, ci) {
    event.preventDefault();
    event.dataTransfer.dropEffect = 'copy';
    cellDragOver.value = { ri, ci };
}

function onCellDragLeave() {
    cellDragOver.value = null;
}

function onCellDrop(event, ri, ci) {
    event.preventDefault();
    event.stopPropagation();
    cellDragOver.value = null;
    const fieldType = event.dataTransfer.getData('fieldType');
    if (fieldType) {
        emit('cell-drop', { tableFieldId: props.field.id, row: ri, col: ci, fieldType });
    }
}

const localValue = computed({
    get: () => props.modelValue,
    set: (val) => emit('update:modelValue', val)
});

const fieldErrors = computed(() => props.errors[props.field.id] || []);

function onFieldClick() {
    if (props.designerMode) {
        emit('field-click', props.field);
    }
}

const wrapperClass = computed(() => ['form-field-wrapper', `field-colspan-${props.field.colSpan || 1}`, { 'p-invalid': fieldErrors.value.length > 0, 'field-highlight': props.designerMode }]);

const tableBodyRows = computed(() => {
    const cells = props.field.props?.cells || [];
    const start = props.field.props?.headerRow ? 1 : 0;
    return cells.slice(start);
});
</script>

<template>
    <div :class="wrapperClass" @click.stop="onFieldClick">
        <label v-if="field.type !== 'divider' && field.type !== 'heading' && field.type !== 'html' && field.type !== 'table' && field.type !== 'grid' && field.type !== 'subformDesigner'" :for="field.id" class="form-field-label">
            {{ field.label || field.name || field.type }}
            <span v-if="field.required" class="text-red-500">*</span>
        </label>

        <small v-if="field.helpText && !fieldErrors.length" class="form-field-help">{{ field.helpText }}</small>

        <template v-if="field.type === 'text'">
            <InputText :id="field.id" v-model="localValue" :placeholder="field.placeholder" :disabled="disabled || field.disabled" :readonly="field.readonly" :invalid="fieldErrors.length > 0" fluid @click="onFieldClick" />
        </template>

        <template v-else-if="field.type === 'textarea'">
            <Textarea
                :id="field.id"
                v-model="localValue"
                :placeholder="field.placeholder"
                :disabled="disabled || field.disabled"
                :readonly="field.readonly"
                :invalid="fieldErrors.length > 0"
                :rows="field.props?.rows || 3"
                fluid
                @click="onFieldClick"
            />
        </template>

        <template v-else-if="field.type === 'number'">
            <InputNumber
                :id="field.id"
                v-model="localValue"
                :placeholder="field.placeholder"
                :disabled="disabled || field.disabled"
                :readonly="field.readonly"
                :invalid="fieldErrors.length > 0"
                :min="field.props?.min"
                :max="field.props?.max"
                :step="field.props?.step"
                fluid
                @click="onFieldClick"
            />
        </template>

        <template v-else-if="field.type === 'email'">
            <InputText :id="field.id" v-model="localValue" placeholder="example@email.com" :disabled="disabled || field.disabled" :readonly="field.readonly" :invalid="fieldErrors.length > 0" type="email" fluid @click="onFieldClick" />
        </template>

        <template v-else-if="field.type === 'phone'">
            <InputMask :id="field.id" v-model="localValue" mask="999-9999-9999" placeholder="___-____-____" :disabled="disabled || field.disabled" :readonly="field.readonly" :invalid="fieldErrors.length > 0" fluid @click="onFieldClick" />
        </template>

        <template v-else-if="field.type === 'select'">
            <Select
                :id="field.id"
                v-model="localValue"
                :options="field.options || field.props?.options || []"
                optionLabel="label"
                optionValue="value"
                :placeholder="field.placeholder || '请选择'"
                :disabled="disabled || field.disabled"
                :readonly="field.readonly"
                :invalid="fieldErrors.length > 0"
                :filter="field.props?.filterable"
                fluid
                @click="onFieldClick"
            />
        </template>

        <template v-else-if="field.type === 'radio'">
            <div class="flex" :class="{ 'flex-col': !field.props?.inline, 'flex-wrap gap-3': field.props?.inline }" @click="onFieldClick">
                <div v-for="opt in field.options || field.props?.options || []" :key="opt.value" class="flex items-center gap-2" :class="{ 'mb-2': !field.props?.inline }">
                    <RadioButton :id="field.id + '_' + opt.value" v-model="localValue" :value="opt.value" :disabled="disabled || field.disabled" :invalid="fieldErrors.length > 0" />
                    <label :for="field.id + '_' + opt.value">{{ opt.label }}</label>
                </div>
            </div>
        </template>

        <template v-else-if="field.type === 'checkbox'">
            <div class="flex" :class="{ 'flex-col': !field.props?.inline, 'flex-wrap gap-3': field.props?.inline }" @click="onFieldClick">
                <div v-for="opt in field.options || field.props?.options || []" :key="opt.value" class="flex items-center gap-2" :class="{ 'mb-2': !field.props?.inline }">
                    <Checkbox :id="field.id + '_' + opt.value" v-model="localValue" :value="opt.value" :disabled="disabled || field.disabled" :invalid="fieldErrors.length > 0" />
                    <label :for="field.id + '_' + opt.value">{{ opt.label }}</label>
                </div>
            </div>
        </template>

        <template v-else-if="field.type === 'switch'">
            <ToggleSwitch :id="field.id" v-model="localValue" :disabled="disabled || field.disabled" :invalid="fieldErrors.length > 0" @click="onFieldClick" />
        </template>

        <template v-else-if="field.type === 'date'">
            <DatePicker
                :id="field.id"
                v-model="localValue"
                :placeholder="field.placeholder || '选择日期'"
                :disabled="disabled || field.disabled"
                :readonly="field.readonly"
                :invalid="fieldErrors.length > 0"
                dateFormat="yy-mm-dd"
                fluid
                @click="onFieldClick"
            />
        </template>

        <template v-else-if="field.type === 'datetime'">
            <DatePicker
                :id="field.id"
                v-model="localValue"
                :placeholder="field.placeholder || '选择日期时间'"
                :disabled="disabled || field.disabled"
                :readonly="field.readonly"
                :invalid="fieldErrors.length > 0"
                dateFormat="yy-mm-dd HH:mm"
                showTime
                hourFormat="24"
                fluid
                @click="onFieldClick"
            />
        </template>

        <template v-else-if="field.type === 'time'">
            <DatePicker
                :id="field.id"
                v-model="localValue"
                :placeholder="field.placeholder || '选择时间'"
                :disabled="disabled || field.disabled"
                :readonly="field.readonly"
                :invalid="fieldErrors.length > 0"
                timeOnly
                showTime
                hourFormat="24"
                fluid
                @click="onFieldClick"
            />
        </template>

        <template v-else-if="field.type === 'file'">
            <FileUpload mode="basic" :name="field.id" :disabled="disabled || field.disabled" :invalid="fieldErrors.length > 0" chooseLabel="上传文件" @click="onFieldClick" />
        </template>

        <template v-else-if="field.type === 'image'">
            <FileUpload mode="basic" :name="field.id" :disabled="disabled || field.disabled" :invalid="fieldErrors.length > 0" chooseLabel="上传图片" accept="image/*" @click="onFieldClick" />
        </template>

        <template v-else-if="field.type === 'signature'">
            <div class="border rounded p-2" :style="{ width: (field.props?.width || 400) + 'px', height: (field.props?.height || 200) + 'px' }" @click="onFieldClick">
                <div class="flex items-center justify-center h-full text-surface-400">签名区域</div>
            </div>
        </template>

        <template v-else-if="field.type === 'richText'">
            <Textarea
                :id="field.id"
                v-model="localValue"
                :placeholder="field.placeholder || '请输入内容...'"
                :disabled="disabled || field.disabled"
                :readonly="field.readonly"
                :invalid="fieldErrors.length > 0"
                :rows="field.props?.height ? Math.floor(field.props.height / 30) : 6"
                fluid
                @click="onFieldClick"
            />
        </template>

        <template v-else-if="field.type === 'rating'">
            <Rating v-model="localValue" :stars="field.props?.stars || 5" :cancel="field.props?.cancel !== false" :disabled="disabled || field.disabled" :readonly="field.readonly" @click="onFieldClick" />
        </template>

        <template v-else-if="field.type === 'slider'">
            <InputSlider v-model="localValue" :min="field.props?.min || 0" :max="field.props?.max || 100" :step="field.props?.step || 1" :disabled="disabled || field.disabled" @click="onFieldClick" />
        </template>

        <template v-else-if="field.type === 'table'">
            <div class="table-wrapper">
                <div v-if="designerMode" class="flex items-center justify-between mb-2" style="position: relative; z-index: 10">
                    <span class="font-medium text-sm">{{ field.label || '表格布局' }}</span>
                    <div class="flex gap-1">
                        <Button icon="pi pi-plus" size="small" severity="primary" text rounded v-tooltip.top="'添加列'" @click.stop="addTableColumn" />
                        <Button icon="pi pi-minus" size="small" severity="danger" text rounded v-tooltip.top="'删除最后一列'" @click.stop="removeTableColumn" :disabled="(field.props?.cols || 0) <= 1" />
                    </div>
                </div>
                <div @click="onFieldClick">
                    <table class="w-full border-collapse" :class="{ 'table-bordered': field.props?.bordered, 'table-striped': field.props?.striped, 'table-compact': field.props?.compact }">
                        <thead v-if="field.props?.headerRow">
                            <tr>
                                <th v-for="(cell, ci) in field.props?.cells?.[0] || []" :key="'h-' + ci" class="px-3 py-2 text-left text-sm font-semibold bg-surface-50 dark:bg-surface-800 border border-surface-200 dark:border-surface-700">
                                    <span v-if="cell.label" class="text-surface-700">{{ cell.label }}</span>
                                    <span v-else class="text-surface-300 italic text-xs">列 {{ ci + 1 }}</span>
                                </th>
                            </tr>
                        </thead>
                        <tbody>
                            <tr v-for="(row, ri) in tableBodyRows" :key="'r-' + ri">
                                <td v-for="(cell, ci) in row" :key="'c-' + ri + '-' + ci" class="text-sm border border-surface-200 dark:border-surface-700" :class="{ 'p-0': cell.field, 'px-3 py-2': !cell.field }">
                                    <div v-if="cell.field" class="cell-field-wrapper" :class="{ 'cell-field-selected': designerMode && cell.field.id === props.selectedFieldId }" @click.stop>
                                        <FormFieldRenderer :field="cell.field" :modelValue="null" :errors="{}" :designerMode="designerMode" :selectedFieldId="props.selectedFieldId" @field-click="(f) => emit('field-click', f)" />
                                    </div>
                                    <div
                                        v-else
                                        class="cell-drop-zone"
                                        :class="{ 'cell-drag-over': cellDragOver?.ri === ri && cellDragOver?.ci === ci }"
                                        @click.stop="onCellClick(ri, ci)"
                                        @dragover.prevent="onCellDragOver($event, ri, ci)"
                                        @dragleave="onCellDragLeave"
                                        @drop.prevent="onCellDrop($event, ri, ci)"
                                    >
                                        <span class="text-surface-300">{{ cell.label || '+ 放入字段' }}</span>
                                    </div>
                                </td>
                            </tr>
                        </tbody>
                    </table>
                </div>
            </div>
        </template>

        <template v-else-if="field.type === 'grid'">
            <div v-if="designerMode" class="flex items-center justify-between mb-2" style="position: relative; z-index: 10">
                <span class="font-medium text-sm">{{ field.label || '栅格布局' }}</span>
                <div class="flex gap-1">
                    <Button icon="pi pi-plus" size="small" severity="primary" text rounded v-tooltip.top="'添加列'" @click.stop="addGridColumn" />
                    <Button icon="pi pi-minus" size="small" severity="danger" text rounded v-tooltip.top="'删除最后一列'" @click.stop="removeGridColumn" :disabled="(field.props?.columns || 2) <= 1" />
                </div>
            </div>
            <div
                class="grid-container"
                :style="{ display: 'grid', gridTemplateColumns: 'repeat(' + (field.props?.columns || 2) + ', 1fr)', gap: (field.props?.gutter || 10) + 'px' }"
                @click.stop="onFieldClick"
                @dragover.stop.prevent="onGridDragOver"
                @dragleave="onGridDragLeave"
                @drop.stop.prevent="onGridDrop"
            >
                <div v-if="!field.props?.children || field.props.children.length === 0" class="grid-empty col-span-full text-center py-4 text-surface-300 border-2 border-dashed rounded">
                    <i class="pi pi-plus text-xl mb-1"></i>
                    <p class="text-sm m-0">拖入字段到栅格</p>
                </div>
                <div v-for="(child, ci) in field.props?.children || []" :key="child.id" class="grid-child" :class="{ 'cell-field-selected': designerMode && child.id === props.selectedFieldId }" @click.stop="onChildClick(child)">
                    <div class="grid-child-header flex items-center justify-between">
                        <span class="text-xs font-medium text-surface-500">{{ child.label || child.type }}</span>
                        <Button v-if="designerMode" icon="pi pi-trash" severity="danger" text rounded size="small" @click.stop="removeGridChild(ci)" />
                    </div>
                    <FormFieldRenderer
                        :field="child"
                        :modelValue="gridData[child.field || child.id]"
                        :errors="{}"
                        :designerMode="designerMode"
                        :selectedFieldId="props.selectedFieldId"
                        @field-click="(f) => emit('field-click', f)"
                        @update:modelValue="
                            (v) => {
                                gridData[child.field || child.id] = v;
                                emit('update:modelValue', gridData.value);
                            }
                        "
                    />
                </div>
                <div v-if="designerMode && gridDragOver" class="grid-drop-indicator col-span-full text-center py-2 text-primary-500 border-2 border-dashed border-primary-300 rounded bg-primary-50"><i class="pi pi-arrow-down"></i> 放置到此</div>
            </div>
        </template>

        <template v-else-if="field.type === 'subformDesigner'">
            <div class="subform-designer" @click="onFieldClick">
                <div v-if="designerMode" class="flex items-center justify-between mb-2" style="position: relative; z-index: 10">
                    <span class="font-medium text-sm">{{ field.label || '设计子表' }}</span>
                    <div class="flex gap-1">
                        <Button icon="pi pi-plus" size="small" severity="primary" text rounded v-tooltip.top="'添加列'" @click.stop="addSubformColumn" />
                        <Button icon="pi pi-minus" size="small" severity="danger" text rounded v-tooltip.top="'删除最后一列'" @click.stop="removeSubformColumn" :disabled="!(field.props?.children && field.props.children.length > 1)" />
                    </div>
                </div>
                <div class="subform-table-wrapper border rounded overflow-hidden">
                    <table class="w-full border-collapse text-sm">
                        <thead>
                            <tr class="bg-surface-50 dark:bg-surface-800">
                                <th v-for="(col, ci) in field.props?.children || []" :key="col.id" class="px-3 py-2 text-left font-medium border border-surface-200 dark:border-surface-700">
                                    <div class="flex items-center gap-2">
                                        <span>{{ col.label || '列' + (ci + 1) }}</span>
                                        <Tag :value="col.type" severity="info" rounded class="text-xs" />
                                        <span v-if="col.required" class="text-red-500">*</span>
                                        <Button v-if="designerMode" icon="pi pi-times" size="small" text rounded severity="danger" @click.stop="removeSubformColumnAt(ci)" />
                                    </div>
                                </th>
                                <th v-if="designerMode" class="px-2 py-1 border border-surface-200 dark:border-surface-700" style="width: 60px">
                                    <span class="text-xs text-surface-400">操作</span>
                                </th>
                            </tr>
                        </thead>
                        <tbody>
                            <tr v-for="(row, ri) in subformData" :key="ri">
                                <td v-for="col in field.props?.children || []" :key="col.id" class="px-2 py-1 border border-surface-200 dark:border-surface-700">
                                    <FormFieldRenderer
                                        :field="col"
                                        :modelValue="row[col.field || col.id]"
                                        :errors="{}"
                                        :designerMode="false"
                                        @update:modelValue="
                                            (v) => {
                                                row[col.field || col.id] = v;
                                            }
                                        "
                                    />
                                </td>
                                <td v-if="designerMode" class="px-2 py-1 border border-surface-200 dark:border-surface-700 text-center">
                                    <Button icon="pi pi-trash" severity="danger" text rounded size="small" @click.stop="removeSubformRow(ri)" />
                                </td>
                            </tr>
                        </tbody>
                    </table>
                </div>
                <div v-if="designerMode" class="mt-2">
                    <Button label="添加行" icon="pi pi-plus" size="small" text @click.stop="addSubformRow" />
                </div>
                <div v-else class="mt-2 text-center">
                    <Button label="添加行" icon="pi pi-plus" size="small" text @click.stop="addSubformRow" />
                </div>
            </div>
        </template>

        <template v-else-if="field.type === 'subform'">
            <div class="subform-placeholder border-2 border-dashed rounded p-4 text-center text-surface-400 cursor-pointer" @click="onFieldClick">
                <i class="pi pi-table text-2xl mb-2"></i>
                <p>子表单: {{ field.label || '未命名' }}</p>
            </div>
        </template>

        <template v-else-if="field.type === 'divider'">
            <Divider v-if="!field.props?.title && !field.props?.dashed" />
            <Divider v-else :align="'center'" type="dashed" />
            <span v-if="field.props?.title" class="text-surface-500 text-sm">{{ field.props.title }}</span>
        </template>

        <template v-else-if="field.type === 'heading'">
            <component :is="'h' + (field.props?.level || 3)" class="mt-0 mb-2">{{ field.props?.content || field.label || '标题' }}</component>
        </template>

        <template v-else-if="field.type === 'html'">
            <div v-html="field.props?.content || '<p>HTML内容</p>'" class="html-block"></div>
        </template>

        <small v-if="fieldErrors.length > 0" class="text-red-500 block mt-1">{{ fieldErrors[0] }}</small>
    </div>
</template>

<style scoped>
.form-field-wrapper {
    margin-bottom: 1rem;
    padding: 0.25rem;
    border-radius: 6px;
    transition: all 0.2s;
}
.field-highlight:hover {
    background: var(--p-primary-50);
    outline: 2px dashed var(--p-primary-300);
    cursor: pointer;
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
.form-field-label {
    display: block;
    font-weight: 600;
    margin-bottom: 0.375rem;
    font-size: 0.875rem;
}
.form-field-help {
    color: var(--text-color-secondary);
    font-size: 0.75rem;
    margin-bottom: 0.25rem;
    display: block;
}
.html-block :deep(p) {
    margin: 0;
}
.html-block :deep(img) {
    max-width: 100%;
}
.table-wrapper table {
    font-size: 0.875rem;
}
.table-wrapper .table-bordered th,
.table-wrapper .table-bordered td {
    border: 1px solid var(--surface-border);
}
.table-wrapper .table-compact th,
.table-wrapper .table-compact td {
    padding: 0.375rem 0.5rem;
}
.table-wrapper .table-striped tbody tr:nth-child(odd) td {
    background: var(--surface-50);
}
.cell-field-wrapper {
    min-height: 36px;
}
.cell-field-wrapper.cell-field-selected {
    outline: 2px solid var(--p-primary-500);
    border-radius: 4px;
    background: var(--p-primary-50);
}
.cell-drop-zone {
    min-height: 36px;
    border: 2px dashed var(--surface-300);
    border-radius: 4px;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    transition: all 0.15s;
    font-size: 0.75rem;
}
.cell-drop-zone:hover {
    border-color: var(--p-primary-400);
    background: var(--p-primary-50);
}
.cell-drag-over {
    border-color: var(--p-primary-500);
    background: var(--p-primary-100);
}
.grid-container {
    padding: 0.5rem;
    border: 2px dashed var(--surface-300);
    border-radius: 6px;
    min-height: 80px;
    transition: border-color 0.15s;
}
.grid-container:hover {
    border-color: var(--p-primary-400);
}
.grid-empty {
    grid-column: 1 / -1;
}
.grid-child {
    padding: 0.5rem;
    border: 1px solid var(--surface-200);
    border-radius: 4px;
    background: var(--surface-card);
}
.grid-child:hover {
    border-color: var(--p-primary-300);
}
.grid-child.cell-field-selected {
    outline: 2px solid var(--p-primary-500);
}
.grid-child-header {
    margin-bottom: 0.25rem;
}
.grid-drop-indicator {
    grid-column: 1 / -1;
}
.subform-designer {
    padding: 0.5rem;
    border: 1px solid var(--surface-200);
    border-radius: 6px;
}
.subform-table-wrapper {
    overflow-x: auto;
}
</style>
