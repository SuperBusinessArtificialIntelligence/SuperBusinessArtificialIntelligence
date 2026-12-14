<script setup>
import { ref, computed, onMounted } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { getTypes, getSchemas, getTables, getColumns, create, update, getById, testConnection } from '@/api/datasources';
import { typeConfig, connectionPreview, SKIP_TABLE_STEP_CATEGORIES, SUPPORTED_TYPES, initFormValues, searchTypes } from '@/config/datasource-types';
import { qrows, pickSchema, mapColumn, mapTable } from '@/utils/dsMeta';
import { t } from '@/i18n';

const router = useRouter();
const route = useRoute();

const loading = ref(false);
const tablesLoading = ref(false);
const createdDsId = ref(null);

const currentStep = ref(0);
const steps = ref([{ label: t('ds.stepSelectType') }, { label: t('ds.stepConnection') }, { label: t('ds.stepTest') }, { label: t('ds.stepSelectTables') }, { label: t('ds.stepConfirm') }]);

const categoryLabelMap = {
    RDBMS: 'ds.rdbms',
    OLAP: 'ds.olap',
    NoSQL: 'ds.nosql',
    Cache: 'ds.cache',
    Search: 'ds.search',
    File: 'ds.file',
    API: 'ds.api',
    'Message Queue': 'ds.mq',
    MQ: 'ds.mq',
    Cloud: 'ds.cloud',
    ObjectStorage: 'ds.objectStorage',
    SaaS: 'ds.saas',
    Analytics: 'ds.analytics',
    DevOps: 'ds.devops',
    IoT: 'ds.iot',
    Specialized: 'ds.specialized',
    'AI/ML': 'ds.aiml',
    Government: 'ds.government',
    Other: 'ds.other'
};

function categoryLabel(cat) {
    return categoryLabelMap[cat] ? t(categoryLabelMap[cat]) : cat;
}

const selectedType = ref(null);
const selectedSubtype = ref(null);
const searchKeyword = ref('');
const nameAutoSet = ref(false);
const showAdvanced = ref(false);

const categoryMeta = {
    RDBMS: { icon: 'pi pi-database', color: 'text-blue-500', bg: 'bg-blue-50 dark:bg-blue-500/10' },
    OLAP: { icon: 'pi pi-chart-bar', color: 'text-teal-500', bg: 'bg-teal-50 dark:bg-teal-500/10' },
    NoSQL: { icon: 'pi pi-sitemap', color: 'text-green-500', bg: 'bg-green-50 dark:bg-green-500/10' },
    Cache: { icon: 'pi pi-bolt', color: 'text-orange-500', bg: 'bg-orange-50 dark:bg-orange-500/10' },
    Search: { icon: 'pi pi-search', color: 'text-purple-500', bg: 'bg-purple-50 dark:bg-purple-500/10' },
    File: { icon: 'pi pi-file', color: 'text-cyan-500', bg: 'bg-cyan-50 dark:bg-cyan-500/10' },
    API: { icon: 'pi pi-cloud', color: 'text-indigo-500', bg: 'bg-indigo-50 dark:bg-indigo-500/10' },
    'Message Queue': { icon: 'pi pi-share-alt', color: 'text-pink-500', bg: 'bg-pink-50 dark:bg-pink-500/10' },
    Cloud: { icon: 'pi pi-cloud-upload', color: 'text-sky-500', bg: 'bg-sky-50 dark:bg-sky-500/10' },
    MQ: { icon: 'pi pi-share-alt', color: 'text-pink-500', bg: 'bg-pink-50 dark:bg-pink-500/10' },
    ObjectStorage: { icon: 'pi pi-inbox', color: 'text-amber-500', bg: 'bg-amber-50 dark:bg-amber-500/10' },
    SaaS: { icon: 'pi pi-globe', color: 'text-violet-500', bg: 'bg-violet-50 dark:bg-violet-500/10' },
    Analytics: { icon: 'pi pi-chart-line', color: 'text-emerald-500', bg: 'bg-emerald-50 dark:bg-emerald-500/10' },
    DevOps: { icon: 'pi pi-cog', color: 'text-slate-500', bg: 'bg-slate-50 dark:bg-slate-500/10' },
    IoT: { icon: 'pi pi-wifi', color: 'text-cyan-600', bg: 'bg-cyan-50 dark:bg-cyan-500/10' },
    Specialized: { icon: 'pi pi-star', color: 'text-rose-500', bg: 'bg-rose-50 dark:bg-rose-500/10' },
    'AI/ML': { icon: 'pi pi-spark', color: 'text-fuchsia-500', bg: 'bg-fuchsia-50 dark:bg-fuchsia-500/10' },
    Government: { icon: 'pi pi-shield', color: 'text-red-600', bg: 'bg-red-50 dark:bg-red-500/10' }
};

const dsTypes = ref([]);
const dsTypesLoading = ref(true);

const editMode = computed(() => !!route.params.id);

onMounted(() => {
    getTypes()
        .then((r) => {
            const types = r.data || [];
            const grouped = {};
            types.forEach((t) => {
                const cat = t.category || 'Other';
                if (!grouped[cat]) {
                    grouped[cat] = {
                        category: cat,
                        icon: categoryMeta[cat]?.icon || 'pi pi-database',
                        color: categoryMeta[cat]?.color || 'text-surface-500',
                        bg: categoryMeta[cat]?.bg || 'bg-surface-50',
                        items: []
                    };
                }
                grouped[cat].items.push({ label: t.name, value: t.code });
            });
            dsTypes.value = Object.values(grouped);
        })
        .catch((e) => {
            console.error('Failed to load datasource types', e);
        })
        .finally(() => {
            dsTypesLoading.value = false;
        });

    if (editMode.value) {
        getById(route.params.id)
            .then((r) => {
                const ds = r.data || {};
                const config = JSON.parse(ds.connConfigJson || '{}');
                storedConfig.value = config;
                selectedType.value = dsTypes.value.find((g) => g.items.some((i) => i.value === ds.typeCode))?.category || null;
                selectedSubtype.value = ds.typeCode;
                const cfg = typeConfig(ds.typeCode);
                connForm.value = { name: ds.name || '' };
                if (cfg) {
                    cfg.fields.forEach((f) => {
                        connForm.value[f.key] = config[f.key] ?? (f.type === 'switch' ? false : (f.default ?? ''));
                    });
                }
            })
            .catch((e) => {
                console.error('Failed to load datasource for editing', e);
            });
    }
});

const connForm = ref({
    name: '',
    host: '',
    port: '',
    database: '',
    username: '',
    password: '',
    ssl: false
});

// 编辑模式：暂存原连接配置 JSON，切换类型时尽量保留已有参数
const storedConfig = ref({});

const activeType = computed(() => (selectedSubtype.value ? typeConfig(selectedSubtype.value) : null));

const fields = computed(() => {
    const cfg = activeType.value;
    if (!cfg) return [];
    return cfg.fields.map((f) => ({
        ...f,
        options: f.options ? f.options.map((o) => ({ ...o, label: t(o.label) })) : undefined,
        value: connForm.value[f.key]
    }));
});

const uriPreview = computed(() => connectionPreview(selectedSubtype.value, connForm.value));

// 第 1 步：Superset 式搜索 + "支持的数据库"置顶卡片
const keyword = computed(() => String(searchKeyword.value).trim().toLowerCase());

const supportedItems = computed(() => {
    const kw = keyword.value;
    return SUPPORTED_TYPES.filter((s) => {
        const cfg = typeConfig(s.code);
        if (!cfg) return false;
        return !kw || cfg.name.toLowerCase().includes(kw) || cfg.code.toLowerCase().includes(kw);
    }).map((s) => ({ value: s.code, label: typeConfig(s.code).name, desc: s.desc }));
});

const flatSearchItems = computed(() => {
    if (!keyword.value) return [];
    return searchTypes(keyword.value).map((t) => ({ value: t.code, label: t.name }));
});

const filteredGroups = computed(() => {
    const kw = keyword.value;
    if (!kw) return dsTypes.value;
    return dsTypes.value.map((g) => ({ ...g, items: g.items.filter((i) => i.label.toLowerCase().includes(kw) || i.value.toLowerCase().includes(kw)) })).filter((g) => g.items.length);
});

const basicFields = computed(() => fields.value.filter((f) => f.group !== 'adv'));
const advancedFields = computed(() => fields.value.filter((f) => f.group === 'adv'));

const skipTableStep = computed(() => {
    const cfg = activeType.value;
    return cfg ? SKIP_TABLE_STEP_CATEGORIES.includes(cfg.category) : false;
});

const testStatus = ref(null);
const testMessage = ref('');
const schemaPreview = ref(null);
const currentSchema = ref('');

function buildFormData() {
    const cfg = activeType.value;
    const payload = { name: connForm.value.name, typeCode: selectedSubtype.value, connConfigJson: {} };
    if (cfg) {
        cfg.fields.forEach((f) => {
            const v = connForm.value[f.key];
            payload.connConfigJson[f.key] = typeof v === 'boolean' ? String(v) : (v ?? '');
        });
    }
    payload.connConfigJson = JSON.stringify(payload.connConfigJson);
    return payload;
}

function doTestConnection() {
    testStatus.value = 'testing';
    testMessage.value = '';
    schemaPreview.value = null;
    const formData = buildFormData();
    loading.value = true;
    const testTarget = editMode.value
        ? update(route.params.id, formData).then(() => route.params.id)
        : createdDsId.value
          ? update(createdDsId.value, formData).then(() => createdDsId.value)
          : create(formData).then((createRes) => {
                const ds = createRes.data || {};
                return ds.id;
            });
    testTarget
        .then((dsId) => {
            createdDsId.value = dsId;
            return testConnection(dsId);
        })
        .then((testRes) => {
            const result = testRes.data || {};
            testStatus.value = result.success !== false ? 'success' : 'error';
            testMessage.value = result.message || (result.success !== false ? t('ds.connSuccessMsg') : t('ds.connFailMsg'));
            if (result.success !== false) {
                return getSchemas(createdDsId.value).then((schemasRes) => {
                    schemaPreview.value = qrows(schemasRes).map((s) => ({
                        schema: typeof s === 'string' ? s : s.schema_name || s.name || s.schema,
                        tables: s.tables || s.count || 0
                    }));
                    if (schemaPreview.value.length) {
                        currentSchema.value = pickSchema(
                            schemaPreview.value.map((s) => ({ schema_name: s.schema })),
                            connForm.value
                        );
                    }
                });
            }
        })
        .catch((e) => {
            testStatus.value = 'error';
            testMessage.value = e.message || t('ds.connTestFailMsg');
        })
        .finally(() => {
            loading.value = false;
        });
}

const tables = ref([]);
const expandedTables = ref({});

const tableColumns = ref({});

function toggleTable(name) {
    expandedTables.value[name] = !expandedTables.value[name];
    if (expandedTables.value[name] && !tableColumns.value[name] && createdDsId.value) {
        getColumns(createdDsId.value, currentSchema.value, name).then((r) => {
            tableColumns.value[name] = qrows(r).map(mapColumn);
        });
    }
}

const selectedTables = computed(() => tables.value.filter((t) => t.selected));

const configSummary = computed(() => ({
    [t('ds.sourceType')]: activeType.value?.name || selectedSubtype.value,
    [t('ds.connName')]: connForm.value.name || t('ds.notSet'),
    [t('ds.host')]: connForm.value.host || t('ds.notSet'),
    [t('ds.port')]: connForm.value.port || t('ds.notSet'),
    [t('ds.database')]: connForm.value.database || t('ds.notSet'),
    [t('ds.sslEnabled')]: connForm.value.ssl ? t('ds.yes') : t('ds.no'),
    [t('ds.selectedTables')]: selectedTables.value.length ? selectedTables.value.map((x) => x.name).join(', ') : t('ds.none'),
    [t('ds.connectionString')]: uriPreview.value || t('ds.notSet')
}));

function nextStep() {
    if (currentStep.value === 2 && schemaPreview.value) {
        tablesLoading.value = true;
        getTables(createdDsId.value, currentSchema.value)
            .then((r) => {
                tables.value = qrows(r).map((t) => ({ ...mapTable(t), selected: false }));
            })
            .finally(() => {
                tablesLoading.value = false;
            });
    }
    if (currentStep.value === 3 && skipTableStep.value) {
        if (currentStep.value < steps.value.length - 1) currentStep.value++;
    }
    if (currentStep.value < steps.value.length - 1) currentStep.value++;
}

function prevStep() {
    if (currentStep.value > 0) currentStep.value--;
}

function finish() {
    if (editMode.value) {
        const formData = buildFormData();
        loading.value = true;
        update(route.params.id, formData)
            .then(() => {
                router.push({ name: 'datasource' });
            })
            .finally(() => {
                loading.value = false;
            });
    } else if (!createdDsId.value) {
        const formData = buildFormData();
        loading.value = true;
        create(formData)
            .then(() => {
                router.push({ name: 'datasource' });
            })
            .finally(() => {
                loading.value = false;
            });
    } else {
        router.push({ name: 'datasource' });
    }
}

function selectSubtype(subtype) {
    selectedSubtype.value = subtype;
    const cfg = typeConfig(subtype);
    if (!cfg) return;
    // 初始化该数据源表单：连接名称以数据源名称命名，并预填 host/端口/库名等默认值（对标 Superset）
    const form = initFormValues(subtype) || {};
    // 编辑模式：切换类型时尽量保留已保存的连接参数
    if (editMode.value) {
        cfg.fields.forEach((f) => {
            const v = storedConfig.value[f.key];
            if (v !== undefined && v !== null && v !== '') form[f.key] = v;
        });
    }
    const manualName = connForm.value.name && !nameAutoSet.value;
    if (manualName) {
        // 用户已手动填写连接名称：保留，不覆盖
        form.name = connForm.value.name;
    } else {
        nameAutoSet.value = true;
    }
    connForm.value = form;
    showAdvanced.value = false;
}
</script>

<template>
    <div class="card">
        <div class="text-surface-900 dark:text-surface-0 font-medium text-2xl mb-6">{{ editMode ? t('ds.editTitle') : t('ds.newTitle') }}</div>

        <Steps :model="steps" :activeStep="currentStep" readonly class="mb-8" />

        <div v-if="currentStep === 0" class="flex flex-col gap-6">
            <IconField class="w-full max-w-md">
                <InputIcon class="pi pi-search" />
                <InputText v-model="searchKeyword" :placeholder="t('ds.searchType')" class="w-full" />
            </IconField>

            <!-- 支持的数据库（Superset 风格置顶卡片：名称 + 简介） -->
            <div v-if="supportedItems.length" class="flex flex-col gap-2">
                <div class="flex items-center gap-2 mb-1">
                    <i class="pi pi-check-circle text-green-500"></i>
                    <span class="font-medium text-surface-700 dark:text-surface-200 text-sm">{{ t('ds.supportedDatabases') }}</span>
                </div>
                <div class="grid grid-cols-1 md:grid-cols-2 gap-2">
                    <div
                        v-for="item in supportedItems"
                        :key="item.value"
                        class="flex items-start gap-3 px-4 py-3 rounded-lg border cursor-pointer transition-all"
                        :class="
                            selectedSubtype === item.value
                                ? 'border-primary bg-primary-50 dark:bg-primary-500/10 text-primary'
                                : 'border-surface-200 dark:border-surface-600 hover:border-surface-300 dark:hover:border-surface-500 text-surface-700 dark:text-surface-200'
                        "
                        @click="selectSubtype(item.value)"
                    >
                        <i class="pi pi-database text-blue-500 mt-1"></i>
                        <div class="flex flex-col gap-1">
                            <span class="font-medium text-sm">{{ item.label }}</span>
                            <span class="text-xs text-surface-500 dark:text-surface-400">{{ item.desc }}</span>
                        </div>
                    </div>
                </div>
            </div>

            <!-- 搜索命中结果（平铺） -->
            <div v-if="keyword && flatSearchItems.length" class="flex flex-col gap-2">
                <div class="flex items-center gap-2 mb-1">
                    <i class="pi pi-filter text-surface-500"></i>
                    <span class="font-medium text-surface-700 dark:text-surface-200 text-sm">{{ t('ds.searchResults') }}</span>
                </div>
                <div class="flex flex-wrap gap-2">
                    <div
                        v-for="item in flatSearchItems"
                        :key="item.value"
                        class="flex items-center gap-2 px-4 py-3 rounded-lg border cursor-pointer transition-all min-w-[130px]"
                        :class="
                            selectedSubtype === item.value
                                ? 'border-primary bg-primary-50 dark:bg-primary-500/10 text-primary'
                                : 'border-surface-200 dark:border-surface-600 hover:border-surface-300 dark:hover:border-surface-500 text-surface-700 dark:text-surface-200'
                        "
                        @click="selectSubtype(item.value)"
                    >
                        <i class="pi pi-database" :class="selectedSubtype === item.value ? 'text-primary' : 'text-surface-500'"></i>
                        <span class="font-medium text-sm">{{ item.label }}</span>
                    </div>
                </div>
            </div>

            <!-- 全部数据源（分类分组） -->
            <template v-if="!keyword">
                <div v-for="group in filteredGroups" :key="group.category" class="flex flex-col gap-2">
                    <div class="flex items-center gap-2 mb-1">
                        <i :class="[group.icon, group.color]"></i>
                        <span class="font-medium text-surface-700 dark:text-surface-200 text-sm">{{ categoryLabel(group.category) }}</span>
                    </div>
                    <div class="flex flex-wrap gap-2">
                        <div
                            v-for="item in group.items"
                            :key="item.value"
                            class="flex items-center gap-2 px-4 py-3 rounded-lg border cursor-pointer transition-all min-w-[130px]"
                            :class="
                                selectedSubtype === item.value
                                    ? 'border-primary bg-primary-50 dark:bg-primary-500/10 text-primary'
                                    : 'border-surface-200 dark:border-surface-600 hover:border-surface-300 dark:hover:border-surface-500 text-surface-700 dark:text-surface-200'
                            "
                            @click="selectSubtype(item.value)"
                        >
                            <i :class="[group.icon, selectedSubtype === item.value ? 'text-primary' : group.color]"></i>
                            <span class="font-medium text-sm">{{ item.label }}</span>
                        </div>
                    </div>
                </div>
            </template>
        </div>

        <div v-if="currentStep === 1" class="flex flex-col gap-4 max-w-3xl">
            <Message severity="info" :closable="false">{{ t('ds.initHint') }}</Message>
            <div class="grid grid-cols-12 gap-4">
                <div class="col-span-12">
                    <label class="text-surface-600 dark:text-surface-300 text-sm font-medium block mb-1">{{ t('ds.connName') }}</label>
                    <InputText v-model="connForm.name" :placeholder="t('ds.phConnName')" class="w-full" />
                    <small class="text-surface-500 dark:text-surface-400 mt-1 block">{{ t('ds.connNameHint') }}</small>
                </div>
                <template v-for="f in basicFields" :key="f.key">
                    <div class="col-span-12 md:col-span-6">
                        <label class="text-surface-600 dark:text-surface-300 text-sm font-medium block mb-1">{{ t(f.label) }}</label>
                        <InputText v-if="f.type === 'text'" v-model="connForm[f.key]" :placeholder="t(f.placeholder || '')" class="w-full" />
                        <InputText v-else-if="f.type === 'password'" v-model="connForm[f.key]" type="password" :placeholder="t(f.placeholder || '')" class="w-full" />
                        <InputNumber v-else-if="f.type === 'number'" v-model="connForm[f.key]" class="w-full" />
                        <Select v-else-if="f.type === 'select'" v-model="connForm[f.key]" :options="f.options" optionLabel="label" optionValue="value" class="w-full" />
                        <Textarea v-else-if="f.type === 'textarea'" v-model="connForm[f.key]" :rows="5" class="w-full" />
                        <div v-else-if="f.type === 'switch'" class="flex items-center gap-2 pt-1">
                            <InputSwitch v-model="connForm[f.key]" />
                            <span class="text-surface-600 dark:text-surface-300 text-sm">{{ t(f.label) }}</span>
                        </div>
                    </div>
                </template>
            </div>

            <!-- 高级选项（Superset 风格：基础参数 + 可折叠高级参数） -->
            <div v-if="advancedFields.length" class="rounded-lg border border-surface-200 dark:border-surface-600">
                <button type="button" class="w-full flex items-center justify-between px-4 py-3 bg-surface-50 dark:bg-surface-800 rounded-t-lg cursor-pointer border-none" @click="showAdvanced = !showAdvanced">
                    <span class="flex items-center gap-2 font-medium text-surface-700 dark:text-surface-200 text-sm">
                        <i class="pi pi-sliders-h text-surface-500"></i>
                        {{ t('ds.advancedOptions') }}
                    </span>
                    <i :class="['pi text-sm text-surface-500', showAdvanced ? 'pi-chevron-up' : 'pi-chevron-down']"></i>
                </button>
                <div v-if="showAdvanced" class="grid grid-cols-12 gap-4 p-4">
                    <template v-for="f in advancedFields" :key="f.key">
                        <div class="col-span-12 md:col-span-6">
                            <label class="text-surface-600 dark:text-surface-300 text-sm font-medium block mb-1">{{ t(f.label) }}</label>
                            <InputText v-if="f.type === 'text'" v-model="connForm[f.key]" :placeholder="t(f.placeholder || '')" class="w-full" />
                            <InputText v-else-if="f.type === 'password'" v-model="connForm[f.key]" type="password" :placeholder="t(f.placeholder || '')" class="w-full" />
                            <InputNumber v-else-if="f.type === 'number'" v-model="connForm[f.key]" class="w-full" />
                            <Select v-else-if="f.type === 'select'" v-model="connForm[f.key]" :options="f.options" optionLabel="label" optionValue="value" class="w-full" />
                            <Textarea v-else-if="f.type === 'textarea'" v-model="connForm[f.key]" :rows="5" class="w-full" />
                            <div v-else-if="f.type === 'switch'" class="flex items-center gap-2 pt-1">
                                <InputSwitch v-model="connForm[f.key]" />
                                <span class="text-surface-600 dark:text-surface-300 text-sm">{{ t(f.label) }}</span>
                            </div>
                        </div>
                    </template>
                </div>
            </div>

            <div v-if="uriPreview" class="rounded-lg border border-surface-200 dark:border-surface-600 p-3">
                <div class="text-xs text-surface-500 dark:text-surface-400 mb-1">{{ t('ds.connectionString') }}</div>
                <code class="text-sm break-all text-primary">{{ uriPreview }}</code>
            </div>
            <Message v-if="activeType && activeType.help" severity="info" :closable="false">{{ activeType.help }}</Message>
        </div>

        <div v-if="currentStep === 2" class="flex flex-col gap-4 max-w-2xl">
            <Button :label="t('ds.testConnection')" icon="pi pi-plug" :loading="loading || testStatus === 'testing'" @click="doTestConnection" class="w-full sm:w-auto" />
            <Message v-if="testStatus === 'success'" severity="success" :closable="false">
                {{ testMessage }}
            </Message>
            <Message v-if="testStatus === 'error'" severity="error" :closable="false">
                {{ testMessage }}
            </Message>
            <div v-if="schemaPreview" class="mt-2">
                <div class="font-medium text-surface-700 dark:text-surface-200 text-sm mb-2">{{ t('ds.schemaPreview') }}</div>
                <DataTable :value="schemaPreview">
                    <Column field="schema" :header="t('ds.schema')" />
                    <Column field="tables" :header="t('ds.colTables')" />
                </DataTable>
            </div>
        </div>

        <div v-if="currentStep === 3" class="flex flex-col gap-4">
            <DataTable :value="tables" v-model:selection="tables" dataKey="name" @row-toggle="toggleTable($event.data.name)" expandedRowsDisplay="inline">
                <Column selectionMode="multiple" headerClass="w-10" style="min-width: 2rem" />
                <Column field="name" :header="t('ds.tableName')" sortable style="min-width: 180px">
                    <template #body="{ data }">
                        <span class="font-medium">{{ data.name }}</span>
                    </template>
                </Column>
                <Column field="rows" :header="t('ds.rows')" sortable style="min-width: 100px">
                    <template #body="{ data }">
                        {{ data.rows.toLocaleString() }}
                    </template>
                </Column>
                <Column field="size" :header="t('ds.size')" sortable style="min-width: 100px" />
                <Column field="columns" :header="t('ds.columns')" sortable style="min-width: 80px" />
                <Column :expander="true" headerClass="w-10" style="min-width: 2rem" />
                <template #expansion="{ data }">
                    <div class="p-3">
                        <div v-if="tableColumns[data.name]" class="text-sm font-medium mb-2">{{ t('ds.columns') }}</div>
                        <DataTable v-if="tableColumns[data.name]" :value="tableColumns[data.name]">
                            <Column field="name" :header="t('ds.column')" style="min-width: 120px" />
                            <Column field="type" :header="t('ds.type')" style="min-width: 120px" />
                            <Column field="nullable" :header="t('ds.nullable')" style="min-width: 80px">
                                <template #body="{ data: col }">
                                    <Tag :value="col.nullable ? 'YES' : 'NO'" :severity="col.nullable ? 'warn' : 'info'" rounded />
                                </template>
                            </Column>
                            <Column field="key" :header="t('ds.key')" style="min-width: 60px" />
                            <Column field="default" :header="t('ds.default')" style="min-width: 100px" />
                            <Column field="comment" :header="t('ds.comment')" style="min-width: 150px" />
                        </DataTable>
                    </div>
                </template>
            </DataTable>
            <div class="text-sm text-surface-500 dark:text-surface-400">{{ t('ds.tablesSelected', { n: selectedTables.length }) }}</div>
        </div>

        <div v-if="currentStep === 4" class="flex flex-col gap-4 max-w-2xl">
            <Card>
                <template #title>
                    <span class="text-surface-900 dark:text-surface-0 font-medium">{{ t('ds.configurationSummary') }}</span>
                </template>
                <template #content>
                    <div class="flex flex-col gap-2">
                        <div v-for="(value, key) in configSummary" :key="key" class="flex items-start gap-2">
                            <span class="text-surface-500 dark:text-surface-400 text-sm min-w-[140px]">{{ key }}</span>
                            <span class="text-surface-700 dark:text-surface-200 text-sm font-medium">{{ value }}</span>
                        </div>
                    </div>
                </template>
            </Card>
        </div>

        <Divider />

        <div class="flex justify-between">
            <Button :label="t('ds.back')" icon="pi pi-chevron-left" :disabled="currentStep === 0" severity="secondary" outlined @click="prevStep" />
            <Button v-if="currentStep < steps.length - 1" :label="t('ds.next')" icon="pi pi-chevron-right" iconPos="right" @click="nextStep" :disabled="(currentStep === 0 && !selectedSubtype) || (currentStep === 1 && !connForm.name)" />
            <Button v-if="currentStep === steps.length - 1" :label="t('ds.finish')" icon="pi pi-check" :loading="loading" @click="finish" />
        </div>
    </div>
</template>

<style lang="scss" scoped></style>
