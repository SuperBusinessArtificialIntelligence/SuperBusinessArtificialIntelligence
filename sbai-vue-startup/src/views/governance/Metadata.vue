<script setup>
import { ref, onMounted, watch } from 'vue';
import { listMetadata, searchMetadata } from '@/api/governance';
import { t } from '@/i18n';

const dataSources = ref([t('gov.allSources')]);
const selectedSource = ref(t('gov.allSources'));
const metadataSearch = ref('');
const treeNodes = ref([]);
const selectedField = ref(null);
const fieldDetail = ref(null);
const loading = ref(false);
const searchTimer = ref(null);

const buildTree = (metadataList) => {
    const schemas = {};
    metadataList.forEach((table) => {
        const schema = table.schemaName || table.datasourceId || 'default';
        if (!schemas[schema]) {
            schemas[schema] = { key: schema, label: schema, icon: 'pi pi-database', children: [] };
        }
        const tableNode = {
            key: `${schema}-${table.tableName || table.name}-${table.id}`,
            label: table.tableName || table.name || 'unknown',
            icon: 'pi pi-table',
            children: (table.columns || []).map((col) => ({
                key: `${schema}-${table.tableName || table.name}-${col.name || col.columnName}`,
                label: `${col.name || col.columnName} (${col.dataType || col.type || 'unknown'})`,
                icon: col.isPrimaryKey || col.primaryKey ? 'pi pi-key' : 'pi pi-file',
                data: { tableId: table.id, column: col, schema, table: table.tableName || table.name }
            }))
        };
        schemas[schema].children.push(tableNode);
    });
    return Object.values(schemas);
};

const loadAll = async () => {
    loading.value = true;
    try {
        const res = await listMetadata();
        const list = res.data || [];
        treeNodes.value = buildTree(list);
        const sourceSet = new Set([t('gov.allSources')]);
        list.forEach((t) => sourceSet.add(t.datasourceId || t.schemaName || 'default'));
        dataSources.value = Array.from(sourceSet);
    } catch (e) {
        console.error('Failed to load metadata:', e);
    } finally {
        loading.value = false;
    }
};

onMounted(loadAll);

watch(metadataSearch, (q) => {
    if (searchTimer.value) clearTimeout(searchTimer.value);
    if (!q) {
        loadAll();
        return;
    }
    searchTimer.value = setTimeout(async () => {
        try {
            const res = await searchMetadata(q);
            const list = res.data || [];
            treeNodes.value = buildTree(list);
        } catch (e) {
            console.error('Failed to search metadata:', e);
        }
    }, 300);
});

const onNodeSelect = (node) => {
    if (node.data && node.data.column) {
        const col = node.data.column;
        fieldDetail.value = {
            name: col.name || col.columnName,
            table: node.data.table,
            schema: node.data.schema,
            dataType: col.dataType || col.type,
            description: col.description || '',
            nullable: col.nullable !== false,
            isPrimaryKey: !!(col.isPrimaryKey || col.primaryKey),
            defaultValue: col.defaultValue || 'NULL',
            tags: col.tags || []
        };
        selectedField.value = fieldDetail.value.name;
    }
};
</script>

<template>
    <div>
        <div class="text-surface-900 dark:text-surface-0 font-medium text-2xl mb-6">{{ t('gov.titleMetadata') }}</div>

        <div class="card">
            <div class="grid grid-cols-12 gap-6">
                <div class="col-span-12 lg:col-span-4">
                    <div class="flex flex-wrap gap-3 items-center mb-4">
                        <Dropdown v-model="selectedSource" :options="dataSources" class="w-full" />
                    </div>
                    <div class="mb-4">
                        <IconField class="w-full">
                            <InputIcon class="pi pi-search" />
                            <InputText v-model="metadataSearch" :placeholder="t('gov.searchFields')" class="w-full" />
                        </IconField>
                    </div>
                    <Tree :value="treeNodes" selectionMode="single" @nodeSelect="onNodeSelect" class="w-full" />
                </div>
                <div class="col-span-12 lg:col-span-8">
                    <Panel :header="t('gov.fieldDetail')" :toggleable="true">
                        <template v-if="fieldDetail">
                            <div class="grid grid-cols-12 gap-4">
                                <div class="col-span-6">
                                    <div class="mb-3">
                                        <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('gov.fieldName') }}</div>
                                        <div class="text-surface-900 dark:text-surface-0 font-medium">{{ fieldDetail.name }}</div>
                                    </div>
                                    <div class="mb-3">
                                        <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('gov.table') }}</div>
                                        <div class="text-surface-900 dark:text-surface-0 font-medium">{{ fieldDetail.schema }}.{{ fieldDetail.table }}</div>
                                    </div>
                                    <div class="mb-3">
                                        <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('gov.dataType') }}</div>
                                        <Tag :value="fieldDetail.dataType" severity="info" />
                                    </div>
                                    <div class="mb-3">
                                        <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('gov.description') }}</div>
                                        <div class="text-surface-900 dark:text-surface-0">{{ fieldDetail.description }}</div>
                                    </div>
                                </div>
                                <div class="col-span-6">
                                    <div class="mb-3">
                                        <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('gov.nullable') }}</div>
                                        <Tag :value="fieldDetail.nullable ? t('common.yes') : t('common.no')" :severity="fieldDetail.nullable ? 'warn' : 'success'" />
                                    </div>
                                    <div class="mb-3">
                                        <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('gov.primaryKey') }}</div>
                                        <Tag :value="fieldDetail.isPrimaryKey ? t('common.yes') : t('common.no')" :severity="fieldDetail.isPrimaryKey ? 'success' : 'secondary'" />
                                    </div>
                                    <div class="mb-3">
                                        <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('gov.defaultValue') }}</div>
                                        <div class="text-surface-900 dark:text-surface-0 font-mono text-sm">{{ fieldDetail.defaultValue }}</div>
                                    </div>
                                    <div class="mb-3">
                                        <div class="text-surface-500 dark:text-surface-400 text-sm mb-1">{{ t('gov.tags') }}</div>
                                        <div class="flex flex-wrap gap-1">
                                            <Tag v-for="tag in fieldDetail.tags" :key="tag" :value="tag" severity="info" />
                                        </div>
                                    </div>
                                </div>
                            </div>
                        </template>
                        <div v-else class="text-surface-400 text-center py-8">{{ t('gov.selectFieldHint') }}</div>
                    </Panel>
                </div>
            </div>
        </div>
    </div>
</template>

<style lang="scss" scoped></style>
