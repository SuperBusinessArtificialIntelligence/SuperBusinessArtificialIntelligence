<script setup>
import { ref, computed } from 'vue';

const props = defineProps({
    conditions: { type: Array, default: () => [] },
    allFields: { type: Array, default: () => [] },
    currentFieldId: { type: String, default: '' }
});

const emit = defineEmits(['update']);

const localConditions = ref(JSON.parse(JSON.stringify(props.conditions || [])));

const operators = [
    { label: '等于', value: 'equals' },
    { label: '不等于', value: 'notEquals' },
    { label: '包含', value: 'contains' },
    { label: '大于', value: 'greaterThan' },
    { label: '小于', value: 'lessThan' },
    { label: '为空', value: 'isEmpty' },
    { label: '不为空', value: 'notEmpty' }
];

const actionOptions = [
    { label: '显示', value: 'show' },
    { label: '隐藏', value: 'hide' },
    { label: '只读', value: 'readonly' },
    { label: '必填', value: 'required' }
];

const availableFields = computed(() => {
    return props.allFields.filter((f) => f.id !== props.currentFieldId && f.id && f.name);
});

function addCondition() {
    localConditions.value.push({
        id: 'cond_' + Date.now(),
        action: 'show',
        logic: 'AND',
        rules: [{ sourceField: '', operator: 'equals', value: '' }]
    });
    emitUpdate();
}

function removeCondition(index) {
    localConditions.value.splice(index, 1);
    emitUpdate();
}

function addRule(condIndex) {
    localConditions.value[condIndex].rules.push({ sourceField: '', operator: 'equals', value: '' });
    emitUpdate();
}

function removeRule(condIndex, ruleIndex) {
    localConditions.value[condIndex].rules.splice(ruleIndex, 1);
    emitUpdate();
}

function emitUpdate() {
    emit('update', JSON.parse(JSON.stringify(localConditions.value)));
}
</script>

<template>
    <div class="condition-editor">
        <div v-if="localConditions.length === 0" class="text-center py-4">
            <p class="text-surface-400 text-sm mb-3">暂无条件逻辑</p>
            <Button label="添加条件" icon="pi pi-plus" size="small" @click="addCondition" />
        </div>

        <div v-for="(cond, cIdx) in localConditions" :key="cond.id" class="condition-group border rounded-md p-3 mb-3">
            <div class="flex items-center justify-between mb-2">
                <span class="font-medium text-sm">条件 {{ cIdx + 1 }}</span>
                <Button icon="pi pi-trash" severity="danger" text rounded size="small" @click="removeCondition(cIdx)" />
            </div>

            <div class="flex items-center gap-2 mb-2">
                <label class="text-xs text-surface-500">执行动作:</label>
                <Select v-model="cond.action" :options="actionOptions" optionLabel="label" optionValue="value" size="small" fluid @change="emitUpdate" />
            </div>

            <div v-for="(rule, rIdx) in cond.rules" :key="rIdx" class="rule-item flex items-center gap-2 mb-2 p-2 bg-surface-50 dark:bg-surface-800 rounded">
                <Select v-model="rule.sourceField" :options="availableFields" optionLabel="name" optionValue="id" placeholder="选择字段" size="small" fluid @change="emitUpdate" />
                <Select v-model="rule.operator" :options="operators" optionLabel="label" optionValue="value" size="small" fluid @change="emitUpdate" />
                <InputText v-if="rule.operator !== 'isEmpty' && rule.operator !== 'notEmpty'" v-model="rule.value" placeholder="值" size="small" fluid @input="emitUpdate" />
                <Button icon="pi pi-trash" severity="danger" text rounded size="small" @click="removeRule(cIdx, rIdx)" />
            </div>

            <div class="flex items-center gap-2 mt-2">
                <Button label="添加规则" icon="pi pi-plus" size="small" text @click="addRule(cIdx)" />
                <div class="flex items-center gap-1 ml-auto">
                    <label class="text-xs text-surface-500">逻辑:</label>
                    <Select
                        v-model="cond.logic"
                        :options="[
                            { label: 'AND (全部满足)', value: 'AND' },
                            { label: 'OR (满足任一)', value: 'OR' }
                        ]"
                        optionLabel="label"
                        optionValue="value"
                        size="small"
                        @change="emitUpdate"
                    />
                </div>
            </div>
        </div>

        <div v-if="localConditions.length > 0" class="text-center mt-2">
            <Button label="添加条件组" icon="pi pi-plus" size="small" text @click="addCondition" />
        </div>
    </div>
</template>
