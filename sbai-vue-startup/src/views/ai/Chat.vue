<script setup>
import { ref, computed, onMounted, nextTick } from 'vue';
import { useRoute } from 'vue-router';

import Button from 'primevue/button';
import Chip from 'primevue/chip';
import Textarea from 'primevue/textarea';
import Avatar from 'primevue/avatar';
import DataTable from 'primevue/datatable';
import Column from 'primevue/column';
import Chart from 'primevue/chart';
import Skeleton from 'primevue/skeleton';
import SelectButton from 'primevue/selectbutton';
import Badge from 'primevue/badge';
import Panel from 'primevue/panel';
import Card from 'primevue/card';
import { useToast } from 'primevue/usetoast';

import { createSession, listSessions, getMessages, copilotChat, streamMessage } from '@/api/ai';
import { t } from '@/i18n';

const toast = useToast();
const route = useRoute();

const selectedAgent = ref(null);
const inputText = ref('');
const isLoading = ref(false);
const leftPanelVisible = ref(true);
const rightPanelVisible = ref(false);
const activeConversationId = ref(null);
const rightPanelTitle = ref('');
const rightPanelContent = ref('');
const sessionsLoaded = ref(false);
const copilotMode = ref(false);

const contextChips = ref([
    { label: 'sales_db', icon: 'pi pi-database' },
    { label: 'transactions', icon: 'pi pi-table' }
]);

const quickAgentOptions = ref([
    { label: 'NL2SQL', value: 'nl2sql' },
    { label: t('ai.agentChart'), value: 'chart' },
    { label: t('ai.agentReport'), value: 'report' }
]);

function mapAgentMode(mode) {
    const mapping = { nl2sql: 'NL2SQL', chart: 'CHART_RECOMMEND', default: 'DATA_ANALYSIS' };
    return mapping[mode] || mapping.default;
}

const suggestions = ref([t('ai.sugRevenue'), t('ai.sugRetention'), t('ai.sugAnomaly'), t('ai.sugQuality')]);

const conversations = ref([]);

const activeConversation = computed(() => {
    return conversations.value.find((c) => c.id === activeConversationId.value) || conversations.value[0];
});

const groupedConversations = computed(() => {
    const groups = { [t('ai.today')]: [], [t('ai.yesterday')]: [], [t('ai.older')]: [] };
    const today = new Date();
    const yesterday = new Date(today);
    yesterday.setDate(yesterday.getDate() - 1);

    conversations.value.forEach((c) => {
        const d = new Date(c.date);
        if (isSameDay(d, today)) {
            groups[t('ai.today')].push(c);
        } else if (isSameDay(d, yesterday)) {
            groups[t('ai.yesterday')].push(c);
        } else {
            groups[t('ai.older')].push(c);
        }
    });

    return Object.entries(groups).filter(([, items]) => items.length > 0);
});

function isSameDay(d1, d2) {
    return d1.getFullYear() === d2.getFullYear() && d1.getMonth() === d2.getMonth() && d1.getDate() === d2.getDate();
}

onMounted(async () => {
    try {
        const res = await listSessions();
        const sessions = res.data || [];
        conversations.value = sessions.map((s) => ({
            id: s.id,
            title: s.title,
            date: new Date(s.createdAt),
            agent: s.agentType,
            messages: []
        }));
        sessionsLoaded.value = true;
        const sessionId = route.params.sessionId;
        if (sessionId) {
            activeConversationId.value = Number(sessionId);
            await loadMessages(Number(sessionId));
        } else if (conversations.value.length > 0) {
            activeConversationId.value = conversations.value[0].id;
            await loadMessages(conversations.value[0].id);
        }
    } catch (e) {
        console.error('Failed to load sessions', e);
        toast.add({ severity: 'error', summary: t('ai.loadError'), detail: e.message || 'Failed to load sessions', life: 5000 });
        sessionsLoaded.value = true;
    }
});

async function loadMessages(sessionId) {
    try {
        const conv = conversations.value.find((c) => c.id === sessionId);
        if (!conv) return;
        const res = await getMessages(sessionId);
        const msgs = res.data || [];
        conv.messages = msgs.map((m) => ({
            id: m.id,
            role: m.role,
            content: normalizeContent(m),
            timestamp: new Date(m.timestamp || m.createdAt)
        }));
    } catch (e) {
        console.error('Failed to load messages', e);
        toast.add({ severity: 'error', summary: t('ai.loadError'), detail: e.message || 'Failed to load messages', life: 5000 });
    }
}

function normalizeContent(msg) {
    if (msg.role === 'user') return msg.content;
    if (Array.isArray(msg.content)) return msg.content;
    if (typeof msg.content === 'string') {
        const trimmed = msg.content.trim();
        if (trimmed.startsWith('{') || trimmed.startsWith('[')) {
            try {
                const parsed = JSON.parse(trimmed);
                return normalizeContent(parsed);
            } catch (e) {
                return [{ type: 'text', data: msg.content }];
            }
        }
        return [{ type: 'text', data: msg.content }];
    }
    const blocks = [];
    if (msg.answer) blocks.push({ type: 'text', data: msg.answer });
    if (msg.sql) blocks.push({ type: 'sql', data: msg.sql });
    if (msg.chartConfigJson) {
        try {
            const chartData = JSON.parse(msg.chartConfigJson);
            blocks.push({ type: 'chart', data: chartData });
        } catch (e) {
            blocks.push({ type: 'text', data: msg.chartConfigJson });
        }
    }
    if (msg.insights && Array.isArray(msg.insights) && msg.insights.length > 0) {
        blocks.push({ type: 'table', data: { columns: [{ field: 'insight', header: t('ai.insights') }], rows: msg.insights.map((i) => ({ insight: i })) } });
    }
    if (msg.forecast && Array.isArray(msg.forecast)) {
        const fb = buildForecastBlock(msg.forecast);
        if (fb) blocks.push(fb);
    }
    if (msg.attribution && typeof msg.attribution === 'object') {
        const ab = buildAttributionBlock(msg.attribution);
        if (ab) blocks.push(ab);
    }
    return blocks.length > 0 ? blocks : [{ type: 'text', data: msg.content || '' }];
}

function buildForecastBlock(series) {
    if (!Array.isArray(series) || series.length === 0) return null;
    const labels = series.map((s) => s.period);
    const values = series.map((s) => s.value);
    const uppers = series.map((s) => s.upper);
    const lowers = series.map((s) => s.lower);
    const chartData = {
        labels,
        datasets: [
            { label: 'Forecast', data: values, borderColor: '#6366f1', fill: false },
            { label: 'Upper', data: uppers, borderColor: '#8b5cf6', borderDash: [5, 5], fill: false },
            { label: 'Lower', data: lowers, borderColor: '#8b5cf6', borderDash: [5, 5], fill: '-1' }
        ]
    };
    return { type: 'forecast', data: chartData };
}

function buildAttributionBlock(attribution) {
    if (!attribution || typeof attribution !== 'object') return null;
    const entries = Object.entries(attribution);
    if (entries.length === 0) return null;
    return { type: 'attribution', data: entries.map(([k, v]) => ({ dimension: k, contribution: v })) };
}

async function selectConversation(id) {
    activeConversationId.value = id;
    const conv = conversations.value.find((c) => c.id === id);
    if (conv && conv.messages.length === 0) {
        await loadMessages(id);
    }
    scrollToBottom();
}

async function newChat() {
    try {
        const res = await createSession({ title: 'New Chat', agentType: mapAgentMode(selectedAgent.value || 'nl2sql') });
        const session = res.data;
        const conv = {
            id: session.id,
            title: session.title,
            date: new Date(session.createdAt),
            agent: session.agentType,
            messages: []
        };
        conversations.value.unshift(conv);
        activeConversationId.value = session.id;
        scrollToBottom();
    } catch (e) {
        console.error('Failed to create session', e);
        toast.add({ severity: 'error', summary: t('ai.createError'), detail: e.message || 'Failed to create session', life: 5000 });
    }
}

async function sendMessage() {
    if (!inputText.value.trim()) return;

    const conversation = conversations.value.find((c) => c.id === activeConversationId.value);
    if (!conversation) return;

    const userMsg = {
        id: Date.now(),
        role: 'user',
        content: inputText.value,
        timestamp: new Date()
    };
    conversation.messages.push(userMsg);
    const userQuery = inputText.value;
    inputText.value = '';
    isLoading.value = true;

    if (conversation.title === 'New Chat') {
        conversation.title = userQuery.length > 30 ? userQuery.substring(0, 30) + '...' : userQuery;
    }

    try {
        if (copilotMode.value) {
            const res = await copilotChat({ question: userQuery, datasourceId: 1 });
            const blocks = (res.data || []).map((b) => {
                if (b.type === 'text') return { type: 'text', data: b.data };
                if (b.type === 'tool') return { type: 'text', data: JSON.stringify(b.data, null, 2) };
                return b;
            });
            const aiMsg = {
                id: Date.now() + 1,
                role: 'ai',
                content: blocks,
                timestamp: new Date()
            };
            conversation.messages.push(aiMsg);
        } else {
            const aiMsgId = Date.now() + 1;
            const aiMsg = {
                id: aiMsgId,
                role: 'ai',
                content: [{ type: 'text', data: '' }],
                timestamp: new Date(),
                streaming: true
            };
            conversation.messages.push(aiMsg);
            scrollToBottom();

            streamMessage(conversation.id, userQuery, {
                onToken(token) {
                    const msg = conversation.messages.find((m) => m.id === aiMsgId);
                    if (msg) {
                        const textBlock = msg.content.find((b) => b.type === 'text');
                        if (textBlock) {
                            textBlock.data += token;
                        }
                        scrollToBottom();
                    }
                },
                onDone(fullContent) {
                    const msg = conversation.messages.find((m) => m.id === aiMsgId);
                    if (msg) {
                        msg.streaming = false;
                        if (fullContent) {
                            const textBlock = msg.content.find((b) => b.type === 'text');
                            if (textBlock) textBlock.data = fullContent;
                        }
                    }
                    isLoading.value = false;
                    scrollToBottom();
                },
                onError(err) {
                    console.error('Streaming error', err);
                    const msg = conversation.messages.find((m) => m.id === aiMsgId);
                    if (msg) {
                        msg.streaming = false;
                        const textBlock = msg.content.find((b) => b.type === 'text');
                        if (textBlock && !textBlock.data) {
                            textBlock.data = t('ai.streamError');
                        }
                    }
                    toast.add({ severity: 'error', summary: t('ai.sendError'), detail: err.message || 'Streaming failed', life: 5000 });
                    isLoading.value = false;
                    scrollToBottom();
                }
            });
            return;
        }
    } catch (e) {
        console.error('Failed to send message', e);
        toast.add({ severity: 'error', summary: t('ai.sendError'), detail: e.message || 'Failed to send message', life: 5000 });
    } finally {
        isLoading.value = false;
        scrollToBottom();
    }

    scrollToBottom();
}

function scrollToBottom() {
    nextTick(() => {
        const el = document.querySelector('.chat-message-area');
        if (el) el.scrollTop = el.scrollHeight;
    });
}

function insertSuggestion(text) {
    inputText.value = text;
}

async function executeSql(sql) {
    try {
        const { query } = await import('@/api/ai');
        const res = await query({ sql });
        const conversation = conversations.value.find((c) => c.id === activeConversationId.value);
        if (conversation) {
            const aiMsg = {
                id: Date.now() + 1,
                role: 'ai',
                content: [{ type: 'text', data: 'SQL executed successfully. Rows returned: ' + (res.data?.length || 0) }],
                timestamp: new Date()
            };
            conversation.messages.push(aiMsg);
        }
    } catch (e) {
        toast.add({ severity: 'error', summary: t('ai.sqlExecution'), detail: e.message || 'Execution failed' });
    }
}

function exportChart() {
    const canvas = document.querySelector('.p-chart canvas');
    if (canvas) {
        const link = document.createElement('a');
        link.download = 'chart-export.png';
        link.href = canvas.toDataURL('image/png');
        link.click();
        toast.add({ severity: 'success', summary: t('ai.exported'), detail: 'Chart saved as PNG' });
    } else {
        toast.add({ severity: 'warn', summary: t('ai.exportChart'), detail: 'No chart to export' });
    }
}

async function generateReport(text) {
    try {
        const { create } = await import('@/api/reports');
        const res = await create({ content: text, title: 'AI Generated Report' });
        toast.add({ severity: 'success', summary: t('ai.reportGenerated'), detail: 'Report ID: ' + (res.data?.id || 'N/A') });
    } catch (e) {
        toast.add({ severity: 'error', summary: t('ai.reportGenerated'), detail: e.message || 'Report generation failed' });
    }
}

function copyContent(content) {
    navigator.clipboard.writeText(content);
}

function clearContext() {
    contextChips.value = [];
}

function formatTime(date) {
    const d = new Date(date);
    return d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

function messageHasType(msg, type) {
    return msg.content?.some((c) => c.type === type);
}

function getMessageContentByType(msg, type) {
    return msg.content?.find((c) => c.type === type);
}

function aiContentAsText(msg) {
    return (
        msg.content
            ?.filter((c) => c.type === 'text')
            .map((c) => c.data)
            .join('\n') || ''
    );
}
</script>

<template>
    <div class="flex gap-8" style="min-height: 81vh">
        <div v-show="leftPanelVisible" class="w-[20rem] card p-0 flex flex-col shrink-0">
            <div class="p-4 border-b border-surface-200 dark:border-surface-700">
                <Button :label="t('ai.newChat')" icon="pi pi-plus" class="w-full justify-center" @click="newChat" />
            </div>
            <div class="flex-1 overflow-y-auto p-2">
                <template v-for="[group, items] in groupedConversations" :key="group">
                    <div class="px-3 py-2 text-xs font-semibold text-surface-500 uppercase tracking-wider">{{ group }}</div>
                    <div
                        v-for="conv in items"
                        :key="conv.id"
                        class="flex items-center gap-3 px-3 py-3 mx-1 mb-1 rounded-lg cursor-pointer transition-colors duration-150"
                        :class="conv.id === activeConversationId ? 'bg-primary-50 dark:bg-primary-900/20 text-primary-700 dark:text-primary-300' : 'hover:bg-surface-100 dark:hover:bg-surface-700 text-surface-700 dark:text-surface-200'"
                        @click="selectConversation(conv.id)"
                    >
                        <i class="pi pi-comment text-sm"></i>
                        <div class="flex-1 min-w-0">
                            <div class="text-sm font-medium truncate">{{ conv.title }}</div>
                            <div class="flex items-center gap-2 mt-0.5">
                                <span class="text-xs text-surface-400">{{ conv.messages.length }} {{ t('ai.messages') }}</span>
                                <Badge v-if="conv.messages.length > 0" :value="conv.messages.length" severity="info" />
                            </div>
                        </div>
                    </div>
                </template>
            </div>
        </div>

        <div class="flex-1 card p-0 flex flex-col min-w-0">
            <div class="flex items-center gap-3 p-4 border-b border-surface-200 dark:border-surface-700 flex-wrap">
                <Button icon="pi pi-bars" class="lg:hidden" severity="secondary" text @click="leftPanelVisible = !leftPanelVisible" />
                <Chip v-for="chip in contextChips" :key="chip.label" :label="chip.label" :icon="chip.icon" class="text-sm" removable />
                <Button v-if="contextChips.length > 0" :label="t('ai.clearContext')" icon="pi pi-times" severity="secondary" text size="small" @click="clearContext" />
                <div class="ml-auto flex items-center gap-2">
                    <Button icon="pi pi-info-circle" severity="secondary" text v-tooltip.left="t('ai.showDetails')" @click="rightPanelVisible = !rightPanelVisible" :class="{ 'text-primary': rightPanelVisible }" />
                </div>
            </div>

            <ScrollPanel class="chat-message-area flex-1 p-4 md:px-8 lg:px-12">
                <div class="space-y-6">
                    <template v-if="activeConversation && activeConversation.messages.length > 0">
                        <div v-for="msg in activeConversation.messages" :key="msg.id">
                            <div v-if="msg.role === 'user'" class="flex justify-end mb-6">
                                <Card class="max-w-[75%] shadow-none bg-primary text-primary-contrast rounded-2xl rounded-br-sm">
                                    <template #content>
                                        <p class="text-sm leading-relaxed whitespace-pre-wrap">{{ msg.content }}</p>
                                    </template>
                                </Card>
                                <div class="text-xs text-surface-400 mt-1 text-right">{{ formatTime(msg.timestamp) }}</div>
                            </div>

                            <div v-else class="flex gap-3 mb-6">
                                <Avatar icon="pi pi-robot" shape="circle" class="bg-primary-100 dark:bg-primary-900/30 text-primary-700 dark:text-primary-300 shrink-0" size="large" />
                                <div class="flex-1 min-w-0">
                                    <div class="text-xs font-semibold text-surface-500 mb-2">{{ t('ai.aiAssistant') }}</div>
                                    <div class="space-y-3">
                                        <template v-for="(block, bIdx) in msg.content" :key="bIdx">
                                            <Card v-if="block.type === 'text'" class="shadow-none bg-surface-50 dark:bg-surface-800">
                                                <template #content>
                                                    <p class="text-sm leading-relaxed text-surface-800 dark:text-surface-100 whitespace-pre-wrap">{{ block.data }}</p>
                                                </template>
                                            </Card>

                                            <div v-else-if="block.type === 'sql'" class="bg-surface-900 dark:bg-surface-800 rounded-lg overflow-hidden">
                                                <div class="flex items-center justify-between px-4 py-2 bg-surface-800 dark:bg-surface-700">
                                                    <span class="text-xs font-mono text-surface-300">sql</span>
                                                    <Button icon="pi pi-copy" severity="secondary" text size="small" @click="copyContent(block.data)" />
                                                </div>
                                                <pre class="p-4 text-sm font-mono text-green-400 overflow-x-auto"><code>{{ block.data }}</code></pre>
                                            </div>

                                            <Card v-else-if="block.type === 'chart'" class="shadow-none bg-surface-50 dark:bg-surface-800">
                                                <template #content>
                                                    <Chart type="line" :data="block.data" class="h-64" />
                                                </template>
                                            </Card>

                                            <Card v-else-if="block.type === 'table'" class="shadow-none bg-surface-50 dark:bg-surface-800 overflow-hidden p-0">
                                                <template #content>
                                                    <DataTable
                                                        :value="block.data.rows"
                                                        :pt="{
                                                            root: { class: 'text-sm' },
                                                            th: { class: 'bg-surface-100 dark:bg-surface-700 text-xs' }
                                                        }"
                                                    >
                                                        <Column v-for="col in block.data.columns" :key="col.field" :field="col.field" :header="col.header" />
                                                    </DataTable>
                                                </template>
                                            </Card>

                                            <Card v-else-if="block.type === 'forecast'" class="shadow-none bg-surface-50 dark:bg-surface-800">
                                                <template #content>
                                                    <p class="text-xs font-semibold text-surface-500 mb-2">{{ t('ai.forecastTitle') }}</p>
                                                    <Chart type="line" :data="block.data" class="h-64" />
                                                </template>
                                            </Card>

                                            <Card v-else-if="block.type === 'attribution'" class="shadow-none bg-surface-50 dark:bg-surface-800">
                                                <template #content>
                                                    <p class="text-xs font-semibold text-surface-500 mb-2">{{ t('ai.attributionTitle') }}</p>
                                                    <ul class="text-sm space-y-1">
                                                        <li v-for="item in block.data" :key="item.dimension" class="flex justify-between">
                                                            <span>{{ item.dimension }}</span>
                                                            <span class="font-mono text-primary-500">{{ (item.contribution * 100).toFixed(1) }}%</span>
                                                        </li>
                                                    </ul>
                                                </template>
                                            </Card>
                                        </template>
                                    </div>

                                    <div class="flex items-center gap-2 mt-3 flex-wrap">
                                        <Button v-if="messageHasType(msg, 'sql')" :label="t('ai.executeSql')" icon="pi pi-play" size="small" severity="info" outlined @click="executeSql(getMessageContentByType(msg, 'sql')?.data)" />
                                        <Button v-if="messageHasType(msg, 'chart')" :label="t('ai.exportChart')" icon="pi pi-download" size="small" severity="success" outlined @click="exportChart(getMessageContentByType(msg, 'chart')?.data)" />
                                        <Button :label="t('ai.generateReport')" icon="pi pi-file-edit" size="small" severity="warn" outlined @click="generateReport(aiContentAsText(msg))" />
                                        <Button icon="pi pi-copy" size="small" severity="secondary" text v-tooltip.top="t('ai.copy')" @click="copyContent(aiContentAsText(msg))" />
                                    </div>

                                    <div class="text-xs text-surface-400 mt-2">{{ formatTime(msg.timestamp) }}</div>
                                </div>
                            </div>
                        </div>
                    </template>

                    <template v-else-if="activeConversation && activeConversation.messages.length === 0">
                        <div class="flex flex-col items-center justify-center text-surface-400 py-20">
                            <i class="pi pi-comments text-6xl mb-4 opacity-50"></i>
                            <p class="text-lg font-medium">{{ t('ai.startConversation') }}</p>
                            <p class="text-sm">{{ t('ai.startConversationHint') }}</p>
                        </div>
                    </template>

                    <div v-if="isLoading" class="flex gap-3 mb-6">
                        <Avatar icon="pi pi-robot" shape="circle" class="bg-primary-100 dark:bg-primary-900/30 text-primary-700 dark:text-primary-300 shrink-0" size="large" />
                        <div class="flex-1 space-y-3">
                            <div class="text-xs font-semibold text-surface-500 mb-2">{{ t('ai.aiAssistant') }}</div>
                            <div class="bg-surface-100 dark:bg-surface-800 rounded-2xl rounded-bl-sm px-4 py-4 inline-flex items-center gap-1">
                                <span class="typing-dot w-2 h-2 bg-primary rounded-full"></span>
                                <span class="typing-dot w-2 h-2 bg-primary rounded-full"></span>
                                <span class="typing-dot w-2 h-2 bg-primary rounded-full"></span>
                            </div>
                            <Skeleton class="h-4 w-3/4" />
                            <Skeleton class="h-4 w-1/2" />
                            <Skeleton class="h-20 w-full rounded-lg" />
                        </div>
                    </div>
                </div>
            </ScrollPanel>

            <div class="border-t border-surface-200 dark:border-surface-700 p-4 md:px-8 lg:px-12">
                <div class="flex items-center gap-3 mb-3">
                    <SelectButton v-model="selectedAgent" :options="quickAgentOptions" optionLabel="label" optionValue="value" class="text-xs" />
                    <span class="text-xs text-surface-400">{{ t('ai.quickAgentSwitch') }}</span>
                </div>
                <div class="flex flex-wrap gap-2 mb-3">
                    <Chip v-for="suggestion in suggestions" :key="suggestion" :label="suggestion" class="cursor-pointer text-xs" @click="insertSuggestion(suggestion)" />
                </div>
                <div class="flex items-end gap-3">
                    <div class="flex-1 relative">
                        <Textarea v-model="inputText" :placeholder="t('ai.inputPlaceholder')" class="w-full resize-none" :autoResize="true" rows="2" @keydown.enter.exact.prevent="sendMessage" />
                        <div class="absolute bottom-2 left-2 flex items-center gap-1">
                            <Button icon="pi pi-paperclip" severity="secondary" text size="small" v-tooltip.top="t('ai.attachFile')" disabled />
                            <Button icon="pi pi-search" severity="secondary" text size="small" v-tooltip.top="t('ai.searchKb')" disabled />
                            <Button icon="pi pi-file" severity="secondary" text size="small" v-tooltip.top="t('ai.insertTemplate')" disabled />
                        </div>
                    </div>
                    <Button
                        :icon="copilotMode ? 'pi pi-bolt' : 'pi pi-robot'"
                        :class="copilotMode ? 'bg-primary text-primary-contrast' : ''"
                        class="shrink-0"
                        severity="secondary"
                        outlined
                        v-tooltip.top="copilotMode ? t('ai.copilotOn') : t('ai.copilotOff')"
                        @click="copilotMode = !copilotMode"
                    />
                    <Button icon="pi pi-send" class="shrink-0" :disabled="!inputText.trim() || isLoading" @click="sendMessage" />
                    <Button icon="pi pi-microphone" class="shrink-0" severity="secondary" outlined disabled v-tooltip.top="t('ai.voiceComingSoon')" />
                </div>
            </div>
        </div>

        <Panel v-if="rightPanelVisible" class="w-[22rem] shrink-0" :header="t('ai.details')" :toggleable="true" @toggle="rightPanelVisible = false">
            <template #icons>
                <Button icon="pi pi-times" severity="secondary" text size="small" @click="rightPanelVisible = false" />
            </template>
            <div v-if="rightPanelTitle" class="space-y-4">
                <div class="flex items-center gap-2 text-primary">
                    <i class="pi pi-check-circle text-lg"></i>
                    <span class="font-medium text-sm">{{ rightPanelTitle }}</span>
                </div>
                <p class="text-sm text-surface-600 dark:text-surface-300">{{ rightPanelContent }}</p>
            </div>
            <div v-else class="text-surface-400 text-sm text-center py-6">
                <i class="pi pi-info-circle text-4xl mb-3 opacity-50"></i>
                <p>{{ t('ai.selectActionHint') }}</p>
            </div>
        </Panel>
    </div>
</template>

<style lang="scss" scoped>
@keyframes typingBounce {
    0%,
    80%,
    100% {
        transform: scale(0.6);
        opacity: 0.4;
    }
    40% {
        transform: scale(1);
        opacity: 1;
    }
}

.typing-dot {
    display: inline-block;
    animation: typingBounce 1.4s ease-in-out infinite both;

    &:nth-child(1) {
        animation-delay: -0.32s;
    }
    &:nth-child(2) {
        animation-delay: -0.16s;
    }
    &:nth-child(3) {
        animation-delay: 0s;
    }
}

.chat-message-area {
    scroll-behavior: smooth;
}
</style>
