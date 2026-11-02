<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { getPipeline, createPipeline, updatePipeline, runPipeline } from '@/api/etl';
import { t } from '@/i18n';

const route = useRoute();
const router = useRouter();
const toast = useToast();

const pipelineId = route.params.id;
const isEditing = ref(!!pipelineId);
const loading = ref(false);
const saving = ref(false);

const nodeCategories = ref([
    {
        name: 'Source',
        icon: 'pi pi-cloud-download',
        items: [
            { name: 'MySQL', icon: 'pi pi-database' },
            { name: 'ClickHouse', icon: 'pi pi-database' },
            { name: 'API', icon: 'pi pi-cloud' },
            { name: 'File', icon: 'pi pi-file' }
        ]
    },
    {
        name: 'Process',
        icon: 'pi pi-cog',
        items: [
            { name: 'Filter', icon: 'pi pi-filter' },
            { name: 'Aggregate', icon: 'pi pi-sigma' },
            { name: 'Transform', icon: 'pi pi-refresh' },
            { name: 'Sort', icon: 'pi pi-sort-amount-down' },
            { name: 'Merge', icon: 'pi pi-arrow-right-arrow-left' },
            { name: 'Dedup', icon: 'pi pi-clone' }
        ]
    },
    {
        name: 'Output',
        icon: 'pi pi-cloud-upload',
        items: [
            { name: 'MySQL', icon: 'pi pi-database' },
            { name: 'ClickHouse', icon: 'pi pi-database' },
            { name: 'File', icon: 'pi pi-file-export' }
        ]
    }
]);

const canvasNodes = ref([]);
const selectedNode = ref(null);
const draggingNode = ref(null);
let dragOffsetX = 0;
let dragOffsetY = 0;

const taskConfig = ref({
    name: '',
    scheduleType: 'Daily',
    cronExpression: '',
    timeout: 30,
    retry: 3,
    priority: 'Normal',
    notificationChannel: 'Email'
});

const scheduleTypes = ref(['Daily', 'Weekly', 'Monthly', 'Cron']);
const priorities = ref(['Low', 'Normal', 'High', 'Critical']);
const channels = ref(['Email', 'SMS', 'Webhook', 'None']);

const nodeForm = ref({
    name: '',
    sourceType: '',
    host: '',
    port: '',
    database: '',
    query: '',
    errorHandling: 'Skip'
});

const connections = computed(() => {
    const lines = [];
    const nodes = canvasNodes.value;
    for (let i = 0; i < nodes.length - 1; i++) {
        const from = nodes[i];
        const to = nodes[i + 1];
        const x1 = from.x + 140;
        const y1 = from.y + 35;
        const x2 = to.x;
        const y2 = to.y + 35;
        const cx1 = x1 + Math.abs(x2 - x1) * 0.5;
        const cx2 = x2 - Math.abs(x2 - x1) * 0.5;
        lines.push({ x1, y1, x2, y2, cx1, cy1: y1, cx2, cy2: y2, id: `conn-${i}` });
    }
    return lines;
});

function selectNode(node) {
    selectedNode.value = node;
    nodeForm.value = {
        name: node.label || '',
        sourceType: node.sourceType || '',
        host: node.host || '',
        port: node.port || '',
        database: node.database || '',
        query: node.query || '',
        errorHandling: node.errorHandling || 'Skip'
    };
}

watch(
    nodeForm,
    (form) => {
        const node = selectedNode.value;
        if (!node) return;
        node.label = form.name;
        node.sourceType = form.sourceType;
        node.host = form.host;
        node.port = form.port;
        node.database = form.database;
        node.query = form.query;
        node.errorHandling = form.errorHandling;
    },
    { deep: true }
);

function onKeyDown(event) {
    if ((event.key === 'Delete' || event.key === 'Backspace') && selectedNode.value) {
        const isInput = event.target.tagName === 'INPUT' || event.target.tagName === 'TEXTAREA' || event.target.isContentEditable;
        if (!isInput) {
            deleteNode(selectedNode.value);
        }
    }
}

onMounted(() => {
    document.addEventListener('keydown', onKeyDown);
    if (pipelineId) {
        loading.value = true;
        getPipeline(pipelineId)
            .then((r) => {
                const pipe = r.data || {};
                taskConfig.value = {
                    name: pipe.name || '',
                    scheduleType: pipe.scheduleType || 'Daily',
                    cronExpression: pipe.cronExpression || '',
                    timeout: pipe.timeout || 30,
                    retry: pipe.retry || 3,
                    priority: pipe.priority || 'Normal',
                    notificationChannel: pipe.notificationChannel || 'Email'
                };
                if (pipe.nodes) canvasNodes.value = pipe.nodes;
                if (pipe.config) nodeForm.value = { ...nodeForm.value, ...pipe.config };
            })
            .catch((e) => {
                toast.add({ severity: 'error', summary: t('etl.loadFailed'), detail: e.message || t('etl.unableToLoad'), life: 3000 });
            })
            .finally(() => {
                loading.value = false;
            });
    }
});

onUnmounted(() => {
    document.removeEventListener('keydown', onKeyDown);
});

function deleteNode(node) {
    const idx = canvasNodes.value.indexOf(node);
    if (idx > -1) {
        canvasNodes.value.splice(idx, 1);
        if (selectedNode.value === node) selectedNode.value = null;
    }
}

function onNodeMouseDown(event, node) {
    if (event.button !== 0) return;
    selectNode(node);
    draggingNode.value = node;
    const canvas = event.currentTarget.closest('.pipeline-canvas');
    if (canvas) {
        const rect = canvas.getBoundingClientRect();
        dragOffsetX = event.clientX - rect.left - node.x;
        dragOffsetY = event.clientY - rect.top - node.y;
    } else {
        dragOffsetX = 70;
        dragOffsetY = 35;
    }
    event.preventDefault();
}

function onCanvasMouseMove(event) {
    if (!draggingNode.value) return;
    const canvas = event.currentTarget;
    const rect = canvas.getBoundingClientRect();
    draggingNode.value.x = Math.max(0, event.clientX - rect.left - dragOffsetX);
    draggingNode.value.y = Math.max(0, event.clientY - rect.top - dragOffsetY);
}

function onCanvasMouseUp() {
    draggingNode.value = null;
}

function getTypeColor(type) {
    const map = { Source: 'text-blue-500 border-blue-400', Process: 'text-amber-500 border-amber-400', Output: 'text-green-500 border-green-400' };
    return map[type] || 'text-gray-500 border-gray-400';
}

function getTypeBg(type) {
    const map = { Source: 'bg-blue-50 dark:bg-blue-500/10', Process: 'bg-amber-50 dark:bg-amber-500/10', Output: 'bg-green-50 dark:bg-green-500/10' };
    return map[type] || 'bg-gray-50';
}

function handleSave() {
    saving.value = true;
    const payload = {
        name: taskConfig.value.name,
        scheduleCron: taskConfig.value.cronExpression || '',
        scheduleType: taskConfig.value.scheduleType,
        cronExpression: taskConfig.value.cronExpression,
        timeout: taskConfig.value.timeout,
        retry: taskConfig.value.retry,
        priority: taskConfig.value.priority,
        notificationChannel: taskConfig.value.notificationChannel,
        nodes: canvasNodes.value,
        config: nodeForm.value
    };

    const promise = isEditing.value ? updatePipeline(pipelineId, payload) : createPipeline(payload);

    promise
        .then(() => {
            toast.add({ severity: 'success', summary: isEditing.value ? t('etl.updated') : t('etl.created'), detail: t('etl.savedMsg', { name: taskConfig.value.name }), life: 3000 });
            if (!isEditing.value) {
                router.push({ name: 'etl' });
            }
        })
        .catch((e) => {
            toast.add({ severity: 'error', summary: t('etl.saveFailed'), detail: e.message || t('etl.unableToSave'), life: 3000 });
        })
        .finally(() => {
            saving.value = false;
        });
}

function handleRun() {
    if (!pipelineId) {
        toast.add({ severity: 'warn', summary: t('etl.saveFirst'), detail: t('etl.saveBeforeRun'), life: 3000 });
        return;
    }
    loading.value = true;
    runPipeline(pipelineId)
        .then(() => {
            toast.add({ severity: 'success', summary: t('etl.pipelineRunning'), detail: t('etl.executionStarted'), life: 3000 });
        })
        .catch((e) => {
            toast.add({ severity: 'error', summary: t('etl.runFailed'), detail: e.message || t('etl.unableToRun'), life: 3000 });
        })
        .finally(() => {
            loading.value = false;
        });
}

function handleDebug() {
    toast.add({ severity: 'info', summary: t('etl.debugMode'), detail: t('etl.debugDetail'), life: 3000 });
}

function handleValidate() {
    const issues = [];
    if (!taskConfig.value.name) issues.push(t('etl.nameRequired'));
    if (canvasNodes.value.length === 0) issues.push(t('etl.atLeastOneNode'));
    const hasSource = canvasNodes.value.some((n) => n.type === 'Source');
    const hasOutput = canvasNodes.value.some((n) => n.type === 'Output');
    if (!hasSource) issues.push(t('etl.noSourceNode'));
    if (!hasOutput) issues.push(t('etl.noOutputNode'));
    if (issues.length) {
        toast.add({ severity: 'error', summary: t('etl.validationFailed'), detail: issues.join('; '), life: 5000 });
    } else {
        toast.add({ severity: 'success', summary: t('etl.validationPassed'), detail: t('etl.configValid'), life: 3000 });
    }
}

function addNode(item, category) {
    const existing = canvasNodes.value.filter((n) => n.type === category);
    const col = existing.length % 3;
    const row = Math.floor(existing.length / 3);
    canvasNodes.value.push({
        id: Date.now(),
        label: item.name,
        type: category,
        x: 20 + col * 160,
        y: 20 + row * 90
    });
}

function onDragStart(event, item, category) {
    event.dataTransfer.setData('text/plain', JSON.stringify({ name: item.name, category }));
    event.dataTransfer.effectAllowed = 'copy';
}

function onDragOver(event) {
    event.dataTransfer.dropEffect = 'copy';
}

function onDrop(event) {
    const data = JSON.parse(event.dataTransfer.getData('text/plain'));
    const rect = event.currentTarget.getBoundingClientRect();
    const x = event.clientX - rect.left - 70;
    const y = event.clientY - rect.top - 35;
    canvasNodes.value.push({
        id: Date.now(),
        label: data.name,
        type: data.category,
        x: Math.max(0, x),
        y: Math.max(0, y)
    });
}
</script>

<template>
    <div class="card">
        <div class="flex flex-wrap gap-2 items-center justify-between mb-4">
            <div class="flex items-center gap-2">
                <i class="pi pi-sitemap text-primary text-xl"></i>
                <span class="text-surface-900 dark:text-surface-0 font-medium text-xl">{{ t('etl.editorTitle') }}</span>
            </div>
            <div class="flex flex-wrap gap-2">
                <Button :label="t('common.save')" icon="pi pi-check" severity="primary" :loading="saving" @click="handleSave" />
                <Button :label="t('etl.run')" icon="pi pi-play" severity="success" :loading="loading" @click="handleRun" />
                <Button :label="t('etl.debug')" icon="pi pi-bug" severity="warn" @click="handleDebug" />
                <Button :label="t('etl.validate')" icon="pi pi-exclamation-triangle" severity="secondary" outlined @click="handleValidate" />
            </div>
        </div>

        <div class="grid grid-cols-12 gap-4" style="height: 520px">
            <div class="col-span-12 lg:col-span-2 flex flex-col gap-3 overflow-y-auto">
                <Accordion :activeIndex="0">
                    <AccordionPanel v-for="(cat, ci) in nodeCategories" :key="ci" :value="ci">
                        <AccordionHeader>
                            <div class="flex items-center gap-2">
                                <i :class="[cat.icon, 'text-sm']"></i>
                                <span>{{ cat.name }}</span>
                            </div>
                        </AccordionHeader>
                        <AccordionContent>
                            <div class="flex flex-col gap-1">
                                <div
                                    v-for="item in cat.items"
                                    :key="item.name"
                                    class="flex items-center gap-2 p-2 rounded cursor-pointer hover:bg-surface-100 dark:hover:bg-surface-700 transition-colors draggable-item"
                                    draggable="true"
                                    @dragstart="onDragStart($event, item, cat.name)"
                                    @click="addNode(item, cat.name)"
                                >
                                    <i :class="[item.icon, 'text-sm text-primary']"></i>
                                    <span class="text-sm">{{ item.name }}</span>
                                </div>
                            </div>
                        </AccordionContent>
                    </AccordionPanel>
                </Accordion>
            </div>

            <div
                class="col-span-12 lg:col-span-7 border border-surface-200 dark:border-surface-700 rounded-lg relative overflow-hidden pipeline-canvas"
                style="
                    min-height: 400px;
                    background: repeating-linear-gradient(0deg, transparent, transparent 19px, rgba(0, 0, 0, 0.03) 19px, rgba(0, 0, 0, 0.03) 20px),
                        repeating-linear-gradient(90deg, transparent, transparent 19px, rgba(0, 0, 0, 0.03) 19px, rgba(0, 0, 0, 0.03) 20px);
                "
                @dragover.prevent="onDragOver"
                @drop="onDrop"
                @mousemove="onCanvasMouseMove"
                @mouseup="onCanvasMouseUp"
                @mouseleave="onCanvasMouseUp"
            >
                <svg class="absolute inset-0 w-full h-full pointer-events-none" style="z-index: 0">
                    <path v-for="c in connections" :key="c.id" :d="`M${c.x1},${c.y1} C${c.cx1},${c.cy1} ${c.cx2},${c.cy2} ${c.x2},${c.y2}`" stroke="#94a3b8" stroke-width="2" fill="none" stroke-dasharray="6,3" />
                    <polygon v-for="c in connections" :key="'arrow-' + c.id" :points="`${c.x2 - 6},${c.y2 - 5} ${c.x2},${c.y2} ${c.x2 - 6},${c.y2 + 5}`" fill="#94a3b8" />
                </svg>
                <div
                    v-for="node in canvasNodes"
                    :key="node.id"
                    class="absolute flex flex-col items-center justify-center w-[140px] h-[70px] border-2 rounded-lg shadow-sm cursor-grab transition-shadow hover:shadow-md z-10"
                    :class="[getTypeColor(node.type), getTypeBg(node.type), selectedNode?.id === node.id ? 'ring-2 ring-primary' : '']"
                    :style="{ left: node.x + 'px', top: node.y + 'px' }"
                    @mousedown="onNodeMouseDown($event, node)"
                >
                    <i :class="['pi', node.type === 'Source' ? 'pi-cloud-download' : node.type === 'Output' ? 'pi-cloud-upload' : 'pi-cog', 'text-lg mb-1']"></i>
                    <span class="text-xs font-medium truncate w-full text-center px-1">{{ node.label }}</span>
                    <div
                        class="absolute -top-2 -right-2 w-5 h-5 rounded-full bg-surface-700 text-white flex items-center justify-center cursor-pointer opacity-0 hover:opacity-100 transition-opacity"
                        style="font-size: 10px; line-height: 1"
                        @mousedown.stop
                        @click.stop="deleteNode(node)"
                    >
                        ✕
                    </div>
                </div>
                <div class="absolute inset-0 flex items-center justify-center pointer-events-none" v-if="!canvasNodes.length">
                    <span class="text-surface-400 dark:text-surface-500 text-lg">{{ t('etl.dragPipelineHint') }}</span>
                </div>
            </div>

            <div class="col-span-12 lg:col-span-3 border border-surface-200 dark:border-surface-700 rounded-lg p-4 overflow-y-auto">
                <Accordion :activeIndex="[0, 1]">
                    <AccordionPanel value="0">
                        <AccordionHeader>{{ t('etl.nodeProperties') }}</AccordionHeader>
                        <AccordionContent>
                            <div v-if="selectedNode" class="flex flex-col gap-3">
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('etl.nodeName') }}</label>
                                    <InputText v-model="nodeForm.name" class="w-full" />
                                </div>
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('etl.sourceType') }}</label>
                                    <Dropdown v-model="nodeForm.sourceType" :options="['MySQL', 'ClickHouse', 'API', 'File']" class="w-full" />
                                </div>
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('etl.host') }}</label>
                                    <InputText v-model="nodeForm.host" class="w-full" placeholder="localhost" />
                                </div>
                                <div class="grid grid-cols-2 gap-2">
                                    <div>
                                        <label class="text-xs text-surface-500 block mb-1">{{ t('etl.port') }}</label>
                                        <InputText v-model="nodeForm.port" class="w-full" placeholder="3306" />
                                    </div>
                                    <div>
                                        <label class="text-xs text-surface-500 block mb-1">{{ t('etl.database') }}</label>
                                        <InputText v-model="nodeForm.database" class="w-full" />
                                    </div>
                                </div>
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('etl.queryLogic') }}</label>
                                    <Textarea v-model="nodeForm.query" class="w-full" rows="3" placeholder="SELECT * FROM ..." />
                                </div>
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('etl.errorHandling') }}</label>
                                    <Dropdown v-model="nodeForm.errorHandling" :options="['Skip', 'Retry', 'Abort', 'Log']" class="w-full" />
                                </div>
                            </div>
                            <div v-else class="text-surface-400 text-sm text-center py-4">{{ t('etl.selectNodeHint') }}</div>
                        </AccordionContent>
                    </AccordionPanel>
                    <AccordionPanel value="1">
                        <AccordionHeader>{{ t('etl.taskConfigTitle') }}</AccordionHeader>
                        <AccordionContent>
                            <div class="flex flex-col gap-3">
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('etl.pipelineName') }}</label>
                                    <InputText v-model="taskConfig.name" class="w-full" :placeholder="t('etl.phMyPipeline')" />
                                </div>
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('etl.schedule') }}</label>
                                    <Dropdown v-model="taskConfig.scheduleType" :options="scheduleTypes" class="w-full" />
                                </div>
                                <div v-if="taskConfig.scheduleType === 'Cron'">
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('etl.cronExpression') }}</label>
                                    <InputText v-model="taskConfig.cronExpression" class="w-full" placeholder="0 0 * * *" />
                                </div>
                                <div class="grid grid-cols-2 gap-2">
                                    <div>
                                        <label class="text-xs text-surface-500 block mb-1">{{ t('etl.timeoutMin') }}</label>
                                        <InputText v-model.number="taskConfig.timeout" class="w-full" type="number" />
                                    </div>
                                    <div>
                                        <label class="text-xs text-surface-500 block mb-1">{{ t('etl.retryCount') }}</label>
                                        <InputText v-model.number="taskConfig.retry" class="w-full" type="number" />
                                    </div>
                                </div>
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('etl.priority') }}</label>
                                    <Dropdown v-model="taskConfig.priority" :options="priorities" class="w-full" />
                                </div>
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('etl.notification') }}</label>
                                    <Dropdown v-model="taskConfig.notificationChannel" :options="channels" class="w-full" />
                                </div>
                            </div>
                        </AccordionContent>
                    </AccordionPanel>
                </Accordion>
            </div>
        </div>
    </div>
</template>

<style lang="scss" scoped>
.draggable-item {
    user-select: none;
    &:active {
        opacity: 0.6;
    }
}
</style>
