<script setup>
import { ref, computed, watch } from 'vue';
import FormFieldRenderer from './FormFieldRenderer.vue';

const props = defineProps({
    formSchema: { type: Object, required: true }
});

const formData = ref({});
const errors = ref({});
const submitted = ref(false);

const sortedFields = computed(() => {
    return [...props.formSchema.fields].sort((a, b) => a.sort - b.sort);
});

const visibleFields = computed(() => {
    return sortedFields.value.filter((f) => {
        if (f.hidden) return false;
        return evaluateConditions(f.id);
    });
});

const gridColumns = computed(() => props.formSchema.layout?.columns || 1);

function evaluateConditions(fieldId) {
    const field = props.formSchema.fields.find((f) => f.id === fieldId);
    if (!field || !field.conditions || field.conditions.length === 0) return true;

    return field.conditions.every((cond) => {
        const results = cond.rules.map((rule) => {
            const sourceValue = formData.value[rule.sourceField];
            switch (rule.operator) {
                case 'equals':
                    return sourceValue === rule.value;
                case 'notEquals':
                    return sourceValue !== rule.value;
                case 'contains':
                    return String(sourceValue || '').includes(rule.value);
                case 'greaterThan':
                    return Number(sourceValue) > Number(rule.value);
                case 'lessThan':
                    return Number(sourceValue) < Number(rule.value);
                case 'isEmpty':
                    return !sourceValue || sourceValue === '';
                case 'notEmpty':
                    return sourceValue !== null && sourceValue !== undefined && sourceValue !== '';
                default:
                    return true;
            }
        });

        const ok = cond.logic === 'AND' ? results.every(Boolean) : results.some(Boolean);
        if (cond.action === 'show') return ok;
        if (cond.action === 'hide') return !ok;
        return ok;
    });
}

function validate() {
    const newErrors = {};
    sortedFields.value.forEach((f) => {
        const val = formData.value[f.id];
        const fErrors = [];

        if (f.required || f.validation?.required) {
            if (val === null || val === undefined || val === '' || (Array.isArray(val) && val.length === 0)) {
                fErrors.push(f.validation?.customMessage || `${f.label || f.name} 为必填项`);
            }
        }

        if (val && f.validation?.minLength && String(val).length < f.validation.minLength) {
            fErrors.push(`最少 ${f.validation.minLength} 个字符`);
        }
        if (val && f.validation?.maxLength && String(val).length > f.validation.maxLength) {
            fErrors.push(`最多 ${f.validation.maxLength} 个字符`);
        }
        if (val && f.validation?.pattern) {
            try {
                if (!new RegExp(f.validation.pattern).test(val)) {
                    fErrors.push(f.validation?.customMessage || '格式不正确');
                }
            } catch (e) {
                /* invalid regex */
            }
        }

        if (fErrors.length > 0) newErrors[f.id] = fErrors;
    });
    errors.value = newErrors;
    return Object.keys(newErrors).length === 0;
}

function onSubmit() {
    submitted.value = true;
    if (validate()) {
        return Promise.resolve(formData.value);
    }
    return Promise.reject(errors.value);
}

function initFormData() {
    const data = {};
    if (props.formSchema?.fields) {
        for (const f of props.formSchema.fields) {
            if (f.type === 'subformDesigner') {
                data[f.id] = [];
            } else if (f.type === 'grid') {
                data[f.id] = {};
            } else {
                data[f.id] = f.defaultValue || '';
            }
        }
    }
    return data;
}

watch(
    () => props.formSchema,
    () => {
        formData.value = initFormData();
        errors.value = {};
        submitted.value = false;
    },
    { deep: true, immediate: true }
);

defineExpose({ validate, onSubmit, formData });
</script>

<template>
    <div class="form-preview-renderer">
        <div v-if="!formSchema || !formSchema.fields || formSchema.fields.length === 0" class="flex flex-col items-center justify-center py-8 text-surface-400">
            <i class="pi pi-file text-3xl mb-2"></i>
            <p>表单暂无字段</p>
        </div>

        <template v-else>
            <div v-if="visibleFields.length === 0" class="text-center py-4 text-surface-400">暂无可见字段</div>

            <Fluid>
                <div class="gap-4" :style="{ display: 'grid', gridTemplateColumns: `repeat(${gridColumns}, minmax(0, 1fr))` }">
                    <div v-for="field in visibleFields" :key="field.id" :class="['preview-field-wrapper', `field-colspan-${field.colSpan || 1}`]">
                        <FormFieldRenderer
                            :field="field"
                            v-model="formData[field.id]"
                            :errors="submitted ? errors : {}"
                            @update:modelValue="
                                (v) => {
                                    formData[field.id] = v;
                                }
                            "
                        />
                    </div>
                </div>
            </Fluid>
        </template>
    </div>
</template>

<style scoped>
.form-preview-renderer {
    padding: 1rem 0;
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
