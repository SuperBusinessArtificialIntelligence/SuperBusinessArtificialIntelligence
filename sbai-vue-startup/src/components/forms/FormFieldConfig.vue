<script setup>
import { computed, watch, ref } from 'vue';
import { FormService } from '@/service/FormService';
import FormConditionEditor from './FormConditionEditor.vue';

const props = defineProps({
    field: { type: Object, default: null },
    allFields: { type: Array, default: () => [] },
    formSchema: { type: Object, default: null }
});

const emit = defineEmits(['update-field', 'delete-field', 'update-form-schema']);

const localField = ref(null);
const activeTab = ref('basic');
const showFieldSelect = ref(false);
const selectedChildType = ref(null);

const availableChildTypes = [
    { label: '单行文本', value: 'text' },
    { label: '多行文本', value: 'textarea' },
    { label: '数字', value: 'number' },
    { label: '下拉选择', value: 'select' },
    { label: '单选框', value: 'radio' },
    { label: '复选框', value: 'checkbox' },
    { label: '开关', value: 'switch' },
    { label: '日期', value: 'date' },
    { label: '日期时间', value: 'datetime' },
    { label: '时间', value: 'time' },
    { label: '评分', value: 'rating' },
    { label: '滑块', value: 'slider' },
    { label: '文件上传', value: 'file' },
    { label: '图片上传', value: 'image' }
];

watch(
    () => props.field,
    (val) => {
        if (val) {
            localField.value = JSON.parse(JSON.stringify(val));
        } else {
            localField.value = null;
        }
    },
    { immediate: true, deep: true }
);

const hasField = computed(() => !!localField.value);

const layoutColumnsOptions = [
    { label: '单列', value: 1 },
    { label: '双列', value: 2 },
    { label: '三列', value: 3 },
    { label: '四列', value: 4 },
    { label: '五列', value: 5 },
    { label: '六列', value: 6 }
];

const labelPositionOptions = [
    { label: '顶部', value: 'top' },
    { label: '左侧', value: 'left' },
    { label: '右侧', value: 'right' }
];

function updateFormLayout(key, value) {
    if (!props.formSchema) return;
    const layout = { ...(props.formSchema.layout || {}), [key]: value };
    emit('update-form-schema', { ...props.formSchema, layout });
}

const tabFields = [
    { key: 'basic', label: '基本属性', icon: 'pi pi-cog' },
    { key: 'validation', label: '校验', icon: 'pi pi-check-circle' },
    { key: 'options', label: '选项', icon: 'pi pi-list' },
    { key: 'condition', label: '条件逻辑', icon: 'pi pi-sitemap' },
    { key: 'advanced', label: '高级', icon: 'pi pi-sliders-h' }
];

const showOptionsTab = computed(() => {
    return ['select', 'radio', 'checkbox'].includes(localField.value?.type);
});

const visibleTabs = computed(() => {
    return tabFields.filter((tab) => tab.key !== 'options' || showOptionsTab.value);
});

const tableConfigRows = computed(() => {
    const cells = localField.value?.props?.cells || [];
    const start = localField.value?.props?.headerRow ? 1 : 0;
    return cells.slice(start);
});

const fieldTypeMap = computed(() => {
    const map = {};
    for (const ft of FormService.fieldTypes || []) {
        map[ft.type] = ft.label;
    }
    return map;
});

function removeCellField(ri, ci) {
    const cells = localField.value?.props?.cells || [];
    if (!cells[ri]?.[ci]) return;
    cells[ri][ci].field = null;
    emitUpdate();
}

function emitUpdate() {
    if (localField.value) {
        emit('update-field', JSON.parse(JSON.stringify(localField.value)));
    }
}

function resizeTable(newRows, newCols) {
    const cells = localField.value.props?.cells || [];
    const result = [];
    for (let r = 0; r < newRows; r++) {
        const row = [];
        for (let c = 0; c < newCols; c++) {
            if (r < cells.length && c < (cells[r] || []).length) {
                row.push({ ...cells[r][c] });
            } else {
                row.push({ label: '', field: null });
            }
        }
        result.push(row);
    }
    localField.value.props.cells = result;
    localField.value.props.rows = newRows;
    localField.value.props.cols = newCols;
    emitUpdate();
}

function addColumn() {
    const cells = localField.value.props?.cells || [];
    for (const row of cells) {
        row.push({ label: '', field: null });
    }
    localField.value.props.cols = (localField.value.props.cols || 0) + 1;
    emitUpdate();
}

function deleteColumn() {
    const cells = localField.value.props?.cells || [];
    if ((localField.value.props.cols || 0) <= 1) return;
    for (const row of cells) {
        row.pop();
    }
    localField.value.props.cols = (localField.value.props.cols || 0) - 1;
    emitUpdate();
}

function removeGridChild(index) {
    if (localField.value?.props?.children) {
        localField.value.props.children.splice(index, 1);
        emitUpdate();
    }
}

function addGridChild(type) {
    if (!localField.value) return;
    const field = FormService.createField(type);
    field.label = type;
    if (!localField.value.props) localField.value.props = {};
    if (!localField.value.props.children) localField.value.props.children = [];
    localField.value.props.children.push(field);
    showFieldSelect.value = false;
    selectedChildType.value = null;
    emitUpdate();
}

function addDesignerColumn() {
    if (!localField.value) return;
    if (!localField.value.props) localField.value.props = {};
    if (!localField.value.props.children) localField.value.props.children = [];
    const ci = localField.value.props.children.length + 1;
    localField.value.props.children.push({
        id: 'subcol_' + Date.now() + '_' + ci,
        type: 'text',
        label: '列' + ci,
        field: 'col' + ci,
        required: false,
        width: 'auto'
    });
    emitUpdate();
}

function removeDesignerColumn(index) {
    if (localField.value?.props?.children && localField.value.props.children.length > 1) {
        localField.value.props.children.splice(index, 1);
        emitUpdate();
    }
}

function addOption() {
    if (!localField.value.props) localField.value.props = {};
    if (!localField.value.props.options) localField.value.props.options = [];
    const idx = localField.value.props.options.length + 1;
    localField.value.props.options.push({ label: '选项' + idx, value: 'option' + idx });
    emitUpdate();
}

function removeOption(index) {
    if (localField.value.props?.options) {
        localField.value.props.options.splice(index, 1);
        emitUpdate();
    }
}

function onConditionUpdate(conditions) {
    localField.value.conditions = conditions;
    emitUpdate();
}
</script>

<template>
    <div class="field-config">
        <div v-if="!hasField" class="config-body p-4 overflow-y-auto">
            <div class="flex flex-col gap-4">
                <div class="flex items-center gap-2 mb-2">
                    <i class="pi pi-cog text-primary-500"></i>
                    <span class="font-semibold text-sm">表单属性</span>
                </div>
                <div>
                    <label class="block font-medium text-sm mb-1">表单布局</label>
                    <Select :modelValue="formSchema?.layout?.columns || 1" :options="layoutColumnsOptions" optionLabel="label" optionValue="value" fluid @change="(e) => updateFormLayout('columns', e.value)" />
                </div>
                <div>
                    <label class="block font-medium text-sm mb-1">标签位置</label>
                    <Select :modelValue="formSchema?.layout?.labelPosition || 'top'" :options="labelPositionOptions" optionLabel="label" optionValue="value" fluid @change="(e) => updateFormLayout('labelPosition', e.value)" />
                </div>
                <div v-if="formSchema?.layout?.labelPosition !== 'top'">
                    <label class="block font-medium text-sm mb-1">标签宽度 (px)</label>
                    <InputNumber :modelValue="formSchema?.layout?.labelWidth || 120" :min="60" :max="300" fluid @input="(e) => updateFormLayout('labelWidth', e.value)" />
                </div>
            </div>
        </div>

        <template v-else>
            <div class="px-4 py-3 border-b border-surface-200 dark:border-surface-700">
                <div class="flex items-center justify-between">
                    <div class="flex items-center gap-2">
                        <i class="pi pi-pencil text-primary-500"></i>
                        <span class="font-semibold">{{ localField.type }}</span>
                    </div>
                    <Button icon="pi pi-trash" severity="danger" text rounded size="small" @click="emit('delete-field', localField.id)" />
                </div>
                <span class="text-sm text-surface-400">{{ localField.label || '未命名字段' }}</span>
            </div>

            <div class="flex gap-1 px-3 py-2 border-b border-surface-100 dark:border-surface-700 overflow-x-auto">
                <Button
                    v-for="tab in visibleTabs"
                    :key="tab.key"
                    :icon="tab.icon"
                    :label="tab.label"
                    size="small"
                    :text="activeTab !== tab.key"
                    :severity="activeTab === tab.key ? 'primary' : 'secondary'"
                    @click="activeTab = tab.key"
                    class="whitespace-nowrap"
                />
            </div>

            <div class="config-body p-4 overflow-y-auto" style="max-height: calc(100vh - 350px)">
                <!-- Basic -->
                <div v-if="activeTab === 'basic'" class="flex flex-col gap-4">
                    <div>
                        <label class="block font-medium text-sm mb-1">字段标签</label>
                        <InputText v-model="localField.label" placeholder="输入字段标签" fluid @input="emitUpdate" />
                    </div>
                    <div>
                        <label class="block font-medium text-sm mb-1">字段名称</label>
                        <InputText v-model="localField.name" placeholder="field_name" fluid @input="emitUpdate" />
                    </div>
                    <div>
                        <label class="block font-medium text-sm mb-1">占位提示</label>
                        <InputText v-model="localField.placeholder" placeholder="请输入..." fluid @input="emitUpdate" />
                    </div>
                    <div>
                        <label class="block font-medium text-sm mb-1">帮助文本</label>
                        <Textarea v-model="localField.helpText" rows="2" placeholder="显示在字段下方的提示文字" fluid @input="emitUpdate" />
                    </div>
                    <div>
                        <label class="block font-medium text-sm mb-1">默认值</label>
                        <InputText v-model="localField.defaultValue" placeholder="默认值" fluid @input="emitUpdate" />
                    </div>
                    <div class="flex gap-4">
                        <div class="flex items-center gap-2">
                            <Checkbox v-model="localField.required" binary @change="emitUpdate" inputId="cfg_required" />
                            <label for="cfg_required">必填</label>
                        </div>
                        <div class="flex items-center gap-2">
                            <Checkbox v-model="localField.disabled" binary @change="emitUpdate" inputId="cfg_disabled" />
                            <label for="cfg_disabled">禁用</label>
                        </div>
                        <div class="flex items-center gap-2">
                            <Checkbox v-model="localField.readonly" binary @change="emitUpdate" inputId="cfg_readonly" />
                            <label for="cfg_readonly">只读</label>
                        </div>
                    </div>
                    <div>
                        <label class="block font-medium text-sm mb-1">跨列数</label>
                        <Select v-model="localField.colSpan" :options="[1, 2, 3, 4, 5, 6]" fluid @change="emitUpdate" />
                    </div>
                </div>

                <!-- Validation -->
                <div v-if="activeTab === 'validation'" class="flex flex-col gap-4">
                    <div class="flex items-center gap-2">
                        <Checkbox v-model="localField.validation.required" binary @change="emitUpdate" inputId="val_required" />
                        <label for="val_required">必填校验</label>
                    </div>
                    <div>
                        <label class="block font-medium text-sm mb-1">最小长度/最小值</label>
                        <InputNumber v-model="localField.validation.minLength" :min="0" fluid @input="emitUpdate" />
                    </div>
                    <div>
                        <label class="block font-medium text-sm mb-1">最大长度/最大值</label>
                        <InputNumber v-model="localField.validation.maxLength" :min="0" fluid @input="emitUpdate" />
                    </div>
                    <div>
                        <label class="block font-medium text-sm mb-1">正则校验</label>
                        <InputText v-model="localField.validation.pattern" placeholder="如: ^[a-zA-Z]+$" fluid @input="emitUpdate" />
                    </div>
                    <div>
                        <label class="block font-medium text-sm mb-1">自定义错误消息</label>
                        <InputText v-model="localField.validation.customMessage" placeholder="输入错误提醒文字" fluid @input="emitUpdate" />
                    </div>
                </div>

                <!-- Options -->
                <div v-if="activeTab === 'options'" class="flex flex-col gap-4">
                    <div class="flex items-center justify-between">
                        <label class="block font-medium text-sm">选项列表</label>
                        <Button icon="pi pi-plus" size="small" text @click="addOption" />
                    </div>
                    <div v-for="(opt, idx) in localField.props?.options || []" :key="idx" class="flex gap-2 items-center">
                        <InputText v-model="opt.label" placeholder="显示名称" fluid @input="emitUpdate" />
                        <InputText v-model="opt.value" placeholder="值" fluid @input="emitUpdate" />
                        <Button icon="pi pi-trash" severity="danger" text rounded size="small" @click="removeOption(idx)" />
                    </div>
                    <div v-if="localField.type === 'select'">
                        <div class="flex items-center gap-2">
                            <Checkbox v-model="localField.props.multiple" binary @change="emitUpdate" inputId="opt_multiple" />
                            <label for="opt_multiple">允许多选</label>
                        </div>
                        <div class="flex items-center gap-2 mt-2">
                            <Checkbox v-model="localField.props.filterable" binary @change="emitUpdate" inputId="opt_filter" />
                            <label for="opt_filter">可搜索过滤</label>
                        </div>
                    </div>
                    <div v-if="localField.type === 'radio' || localField.type === 'checkbox'" class="flex items-center gap-2">
                        <Checkbox v-model="localField.props.inline" binary @change="emitUpdate" inputId="opt_inline" />
                        <label for="opt_inline">平铺排列</label>
                    </div>
                </div>

                <!-- Condition -->
                <div v-if="activeTab === 'condition'" class="flex flex-col gap-4">
                    <FormConditionEditor :conditions="localField.conditions || []" :allFields="allFields" :currentFieldId="localField.id" @update="onConditionUpdate" />
                </div>

                <!-- Advanced -->
                <div v-if="activeTab === 'advanced'" class="flex flex-col gap-4">
                    <div v-if="['text', 'textarea', 'number'].includes(localField.type)">
                        <label class="block font-medium text-sm mb-1">CSS类名</label>
                        <InputText v-model="localField.props.cssClass" placeholder="自定义CSS类" fluid @input="emitUpdate" />
                    </div>
                    <div v-if="localField.type === 'text'">
                        <label class="block font-medium text-sm mb-1">前缀</label>
                        <InputText v-model="localField.props.prefix" placeholder="如: ¥" fluid @input="emitUpdate" />
                        <label class="block font-medium text-sm mb-1 mt-2">后缀</label>
                        <InputText v-model="localField.props.suffix" placeholder="如: 元" fluid @input="emitUpdate" />
                    </div>
                    <div v-if="localField.type === 'number'">
                        <label class="block font-medium text-sm mb-1">前缀</label>
                        <InputText v-model="localField.props.prefix" placeholder="如: ¥" fluid @input="emitUpdate" />
                        <label class="block font-medium text-sm mb-1 mt-2">后缀</label>
                        <InputText v-model="localField.props.suffix" placeholder="如: 元" fluid @input="emitUpdate" />
                        <label class="block font-medium text-sm mb-1 mt-2">小数位数</label>
                        <InputNumber v-model="localField.props.decimalPlaces" :min="0" :max="10" fluid @input="emitUpdate" />
                    </div>
                    <div v-if="localField.type === 'textarea'">
                        <label class="block font-medium text-sm mb-1">显示行数</label>
                        <InputNumber v-model="localField.props.rows" :min="1" :max="20" fluid @input="emitUpdate" />
                    </div>
                    <div v-if="localField.type === 'date' || localField.type === 'datetime'">
                        <label class="block font-medium text-sm mb-1">日期格式</label>
                        <InputText v-model="localField.props.format" placeholder="yy-mm-dd" fluid @input="emitUpdate" />
                    </div>
                    <div v-if="localField.type === 'file' || localField.type === 'image'">
                        <label class="block font-medium text-sm mb-1">最大文件大小 (MB)</label>
                        <InputNumber v-model="localField.props.maxSize" :min="1" :max="100" fluid @input="emitUpdate" />
                        <label class="block font-medium text-sm mb-1 mt-2">最大文件数</label>
                        <InputNumber v-model="localField.props.maxFiles" :min="1" :max="50" fluid @input="emitUpdate" />
                    </div>
                    <div v-if="localField.type === 'slider'">
                        <label class="block font-medium text-sm mb-1">最小值</label>
                        <InputNumber v-model="localField.props.min" fluid @input="emitUpdate" />
                        <label class="block font-medium text-sm mb-1 mt-2">最大值</label>
                        <InputNumber v-model="localField.props.max" fluid @input="emitUpdate" />
                        <label class="block font-medium text-sm mb-1 mt-2">步长</label>
                        <InputNumber v-model="localField.props.step" :min="0.01" fluid @input="emitUpdate" />
                    </div>
                    <div v-if="localField.type === 'heading'">
                        <label class="block font-medium text-sm mb-1">标题级别</label>
                        <Select v-model="localField.props.level" :options="[1, 2, 3, 4, 5, 6]" fluid @change="emitUpdate" />
                        <label class="block font-medium text-sm mb-1 mt-2">标题内容</label>
                        <InputText v-model="localField.props.content" fluid @input="emitUpdate" />
                    </div>
                    <div v-if="localField.type === 'divider'">
                        <label class="block font-medium text-sm mb-1">分割线标题</label>
                        <InputText v-model="localField.props.title" fluid @input="emitUpdate" />
                        <div class="flex items-center gap-2 mt-2">
                            <Checkbox v-model="localField.props.dashed" binary @change="emitUpdate" inputId="div_dashed" />
                            <label for="div_dashed">虚线</label>
                        </div>
                    </div>
                    <div v-if="localField.type === 'html'">
                        <label class="block font-medium text-sm mb-1">HTML内容</label>
                        <Textarea v-model="localField.props.content" rows="6" fluid @input="emitUpdate" />
                    </div>
                    <div v-if="localField.type === 'rating'">
                        <label class="block font-medium text-sm mb-1">星星数量</label>
                        <InputNumber v-model="localField.props.stars" :min="1" :max="10" fluid @input="emitUpdate" />
                    </div>
                    <div v-if="localField.type === 'signature'">
                        <label class="block font-medium text-sm mb-1">宽度</label>
                        <InputNumber v-model="localField.props.width" :min="200" :max="1000" fluid @input="emitUpdate" />
                        <label class="block font-medium text-sm mb-1 mt-2">高度</label>
                        <InputNumber v-model="localField.props.height" :min="100" :max="600" fluid @input="emitUpdate" />
                    </div>
                    <div v-if="localField.type === 'grid'" class="flex flex-col gap-4">
                        <label class="block font-medium text-sm mb-1">栅格列数</label>
                        <InputNumber v-model="localField.props.columns" :min="1" :max="6" fluid @input="emitUpdate" />
                        <label class="block font-medium text-sm mb-1">间距 (px)</label>
                        <InputNumber v-model="localField.props.gutter" :min="0" :max="50" fluid @input="emitUpdate" />
                        <Divider />
                        <label class="block font-medium text-sm mb-1">子字段管理</label>
                        <div v-if="localField.props?.children && localField.props.children.length > 0" class="flex flex-col gap-2">
                            <div v-for="(child, ci) in localField.props.children" :key="child.id" class="flex items-center gap-2 p-2 bg-surface-50 dark:bg-surface-800 rounded">
                                <i class="pi pi-arrows-v text-surface-400"></i>
                                <span class="text-sm flex-1">{{ child.label || child.type }}</span>
                                <Tag :value="child.type" severity="info" rounded class="text-xs" />
                                <Button icon="pi pi-pencil" severity="secondary" text rounded size="small" @click="emit('update-field', localField)" />
                                <Button icon="pi pi-trash" severity="danger" text rounded size="small" @click="removeGridChild(ci)" />
                            </div>
                        </div>
                        <div v-else class="text-sm text-surface-400 text-center py-2">暂无子字段，从左侧拖入字段到栅格中</div>
                        <div class="flex gap-2">
                            <Button label="从字段库添加" icon="pi pi-plus" size="small" @click="showFieldSelect = true" />
                            <Select v-if="showFieldSelect" v-model="selectedChildType" :options="availableChildTypes" optionLabel="label" optionValue="type" placeholder="选择字段类型" fluid @change="addGridChild" />
                        </div>
                    </div>
                    <div v-if="localField.type === 'subformDesigner'" class="flex flex-col gap-4">
                        <label class="block font-medium text-sm mb-1">子表列定义</label>
                        <div v-for="(col, ci) in localField.props?.children || []" :key="col.id" class="flex flex-col gap-2 p-3 bg-surface-50 dark:bg-surface-800 rounded mb-2">
                            <div class="flex items-center gap-2">
                                <span class="text-xs font-medium text-surface-500 w-16">列名</span>
                                <InputText v-model="col.label" placeholder="列名" size="small" fluid @input="emitUpdate" />
                                <Button icon="pi pi-trash" severity="danger" text rounded size="small" @click="removeDesignerColumn(ci)" :disabled="(localField.props?.children?.length || 0) <= 1" />
                            </div>
                            <div class="flex items-center gap-2">
                                <span class="text-xs font-medium text-surface-500 w-16">字段名</span>
                                <InputText v-model="col.field" placeholder="field_name" size="small" fluid @input="emitUpdate" />
                            </div>
                            <div class="flex items-center gap-2">
                                <span class="text-xs font-medium text-surface-500 w-16">类型</span>
                                <Select v-model="col.type" :options="availableChildTypes" optionLabel="label" optionValue="type" fluid @change="emitUpdate" />
                                <div class="flex items-center gap-1">
                                    <Checkbox v-model="col.required" binary @change="emitUpdate" :inputId="'col_req_' + ci" />
                                    <label :for="'col_req_' + ci" class="text-xs">必填</label>
                                </div>
                            </div>
                        </div>
                        <Button label="添加列" icon="pi pi-plus" size="small" text @click="addDesignerColumn" />
                    </div>
                    <div v-if="localField.type === 'table'" class="flex flex-col gap-4">
                        <div class="flex gap-3">
                            <div class="flex-1">
                                <label class="block font-medium text-sm mb-1">行数</label>
                                <InputNumber v-model="localField.props.rows" :min="1" :max="20" fluid @input="resizeTable(localField.props.rows, localField.props.cols)" />
                            </div>
                            <div class="flex-1">
                                <label class="block font-medium text-sm mb-1">列数</label>
                                <div class="flex gap-1 items-center">
                                    <InputNumber v-model="localField.props.cols" :min="1" :max="10" class="flex-1" style="max-width: 80px" @input="resizeTable(localField.props.rows, localField.props.cols)" />
                                    <Button icon="pi pi-plus" size="small" severity="primary" rounded v-tooltip.top="'添加列'" @click="addColumn" />
                                    <Button icon="pi pi-minus" size="small" severity="danger" rounded v-tooltip.top="'删除最后一列'" @click="deleteColumn" :disabled="(localField.props.cols || 0) <= 1" />
                                </div>
                            </div>
                        </div>
                        <div class="flex flex-wrap gap-3">
                            <div class="flex items-center gap-2">
                                <Checkbox v-model="localField.props.headerRow" binary @change="emitUpdate" inputId="tbl_header" />
                                <label for="tbl_header">表头行</label>
                            </div>
                            <div class="flex items-center gap-2">
                                <Checkbox v-model="localField.props.bordered" binary @change="emitUpdate" inputId="tbl_bordered" />
                                <label for="tbl_bordered">边框</label>
                            </div>
                            <div class="flex items-center gap-2">
                                <Checkbox v-model="localField.props.striped" binary @change="emitUpdate" inputId="tbl_striped" />
                                <label for="tbl_striped">斑马纹</label>
                            </div>
                            <div class="flex items-center gap-2">
                                <Checkbox v-model="localField.props.compact" binary @change="emitUpdate" inputId="tbl_compact" />
                                <label for="tbl_compact">紧凑模式</label>
                            </div>
                        </div>
                        <Divider />
                        <label class="block font-medium text-sm">单元格内容</label>
                        <div class="table-preview border rounded overflow-hidden">
                            <table class="w-full border-collapse text-sm">
                                <thead v-if="localField.props.headerRow">
                                    <tr class="bg-surface-50 dark:bg-surface-800">
                                        <th v-for="(cell, ci) in localField.props.cells?.[0] || []" :key="'h-' + ci" class="px-2 py-1 text-left font-medium border border-surface-200 dark:border-surface-700">
                                            <div v-if="cell.field" class="flex items-center gap-1">
                                                <Tag :value="fieldTypeMap[cell.field.type] || cell.field.type" severity="info" rounded class="text-xs" />
                                                <Button icon="pi pi-times" size="small" text rounded severity="danger" @click="removeCellField(0, ci)" />
                                            </div>
                                            <InputText v-else v-model="cell.label" placeholder="列名" size="small" fluid @input="emitUpdate" />
                                        </th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <tr v-for="(row, ri) in tableConfigRows" :key="'r-' + ri" :class="{ 'bg-surface-50': localField.props.striped && ri % 2 === 1 }">
                                        <td v-for="(cell, ci) in row" :key="'c-' + ri + '-' + ci" class="px-2 py-1 border border-surface-200 dark:border-surface-700">
                                            <div v-if="cell.field" class="flex items-center gap-1">
                                                <Tag :value="fieldTypeMap[cell.field.type] || cell.field.type" severity="info" rounded class="text-xs" />
                                                <Button icon="pi pi-times" size="small" text rounded severity="danger" @click="removeCellField(ri + (localField.props.headerRow ? 1 : 0), ci)" />
                                            </div>
                                            <InputText v-else v-model="cell.label" placeholder="内容" size="small" fluid @input="emitUpdate" />
                                        </td>
                                    </tr>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </div>
            </div>
        </template>
    </div>
</template>

<style scoped>
.field-config {
    height: 100%;
    display: flex;
    flex-direction: column;
    background: var(--surface-card);
}
.config-empty {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    height: 100%;
    padding: 2rem;
}
.config-body {
    flex: 1;
}
</style>
