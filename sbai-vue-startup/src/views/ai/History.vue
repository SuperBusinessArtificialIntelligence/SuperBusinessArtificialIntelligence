<script setup>
import { ref, computed, onMounted } from 'vue';
import { useRouter } from 'vue-router';

import DataTable from 'primevue/datatable';
import Column from 'primevue/column';
import InputText from 'primevue/inputtext';
import Dropdown from 'primevue/dropdown';
import Tag from 'primevue/tag';
import Button from 'primevue/button';
import IconField from 'primevue/iconfield';
import InputIcon from 'primevue/inputicon';
import ConfirmDialog from 'primevue/confirmdialog';
import { useConfirm } from 'primevue/useconfirm';
import { useToast } from 'primevue/usetoast';

import { listSessions, deleteSession } from '@/api/ai';
import { t, getLocale } from '@/i18n';

const dateLocale = { zh: 'zh-CN', en: 'en-US', ko: 'ko-KR', ja: 'ja-JP', 'zh-TW': 'zh-TW' };

const router = useRouter();
const confirm = useConfirm();
const toast = useToast();

const searchQuery = ref('');
const selectedAgent = ref(null);
const selectedDateRange = ref(null);
const loading = ref(false);

const agentTypes = ref([
    { label: t('ai.agentAll'), value: null },
    { label: 'NL2SQL', value: 'nl2sql' },
    { label: t('ai.agentChartGen'), value: 'chart' },
    { label: t('ai.agentReportWrite'), value: 'report' },
    { label: t('ai.agentAnomalyDetect'), value: 'anomaly' },
    { label: t('ai.agentCleaningDesc'), value: 'cleaning' }
]);

const dateRanges = ref([
    { label: t('ai.dateAll'), value: null },
    { label: t('ai.today'), value: 'today' },
    { label: t('ai.date7d'), value: '7d' },
    { label: t('ai.date30d'), value: '30d' },
    { label: t('ai.dateQuarter'), value: 'quarter' }
]);

const agentTagMap = {
    nl2sql: { label: 'NL2SQL', severity: 'info' },
    chart: { label: t('ai.agentChart'), severity: 'success' },
    report: { label: t('ai.agentReport'), severity: 'warn' },
    anomaly: { label: t('ai.agentAnomaly'), severity: 'danger' },
    cleaning: { label: t('ai.agentCleaning'), severity: 'secondary' }
};

const conversations = ref([]);
const starredIds = ref(new Set());

const filteredConversations = computed(() => {
    let result = conversations.value;

    if (searchQuery.value) {
        const q = searchQuery.value.toLowerCase();
        result = result.filter((c) => c.title.toLowerCase().includes(q));
    }

    if (selectedAgent.value) {
        result = result.filter((c) => c.agent === selectedAgent.value);
    }

    if (selectedDateRange.value) {
        const now = new Date();
        let cutoff;
        switch (selectedDateRange.value) {
            case 'today':
                cutoff = new Date(now.getFullYear(), now.getMonth(), now.getDate());
                break;
            case '7d':
                cutoff = new Date(now.getTime() - 7 * 24 * 60 * 60 * 1000);
                break;
            case '30d':
                cutoff = new Date(now.getTime() - 30 * 24 * 60 * 60 * 1000);
                break;
            case 'quarter':
                cutoff = new Date(now.getFullYear(), now.getMonth() - 3, 1);
                break;
        }
        if (cutoff) {
            result = result.filter((c) => new Date(c.date) >= cutoff);
        }
    }

    return result;
});

onMounted(async () => {
    loading.value = true;
    try {
        await loadSessions();
    } catch (e) {
        console.error('Failed to load sessions', e);
    } finally {
        loading.value = false;
    }
});

async function loadSessions() {
    const res = await listSessions();
    const sessions = res.data || [];
    conversations.value = sessions.map((s) => ({
        id: s.id,
        title: s.title,
        agent: s.agentType,
        date: s.createdAt,
        messages: s.messageCount || 0,
        starred: starredIds.value.has(s.id)
    }));
}

function viewConversation(id) {
    router.push({ name: 'ai-chat-session', params: { sessionId: id } });
}

function toggleStar(conv) {
    conv.starred = !conv.starred;
    if (conv.starred) {
        starredIds.value.add(conv.id);
    } else {
        starredIds.value.delete(conv.id);
    }
    toast.add({
        severity: 'success',
        summary: conv.starred ? t('ai.starred') : t('ai.unstarred'),
        detail: conv.starred ? t('ai.favAdded', { title: conv.title }) : t('ai.favRemoved', { title: conv.title }),
        life: 2000
    });
}

function confirmDelete(conv) {
    confirm.require({
        message: t('ai.confirmDeleteMsg', { title: conv.title }),
        header: t('ai.deleteConversation'),
        icon: 'pi pi-exclamation-triangle',
        rejectLabel: t('common.cancel'),
        acceptLabel: t('common.delete'),
        acceptClass: 'p-button-danger',
        accept: async () => {
            try {
                await deleteSession(conv.id);
                const idx = conversations.value.findIndex((c) => c.id === conv.id);
                if (idx !== -1) {
                    conversations.value.splice(idx, 1);
                }
                toast.add({
                    severity: 'info',
                    summary: t('ai.deleted'),
                    detail: t('ai.deletedMsg', { title: conv.title }),
                    life: 2000
                });
            } catch (e) {
                console.error('Failed to delete session', e);
                toast.add({
                    severity: 'error',
                    summary: t('ai.deleteFailed'),
                    detail: t('ai.deleteFailedMsg'),
                    life: 2000
                });
            }
        }
    });
}

function formatDate(dateStr) {
    const d = new Date(dateStr);
    const now = new Date();
    const yesterday = new Date(now);
    yesterday.setDate(yesterday.getDate() - 1);
    const locale = dateLocale[getLocale()] || 'en-US';
    const time = d.toLocaleTimeString(locale, { hour: '2-digit', minute: '2-digit' });

    if (isSameDay(d, now)) {
        return `${t('ai.today')} ${time}`;
    }
    if (isSameDay(d, yesterday)) {
        return `${t('ai.yesterday')} ${time}`;
    }
    return d.toLocaleDateString(locale, { month: 'short', day: 'numeric', year: 'numeric', hour: '2-digit', minute: '2-digit' });
}

function isSameDay(d1, d2) {
    return d1.getFullYear() === d2.getFullYear() && d1.getMonth() === d2.getMonth() && d1.getDate() === d2.getDate();
}
</script>

<template>
    <div>
        <div class="flex items-center justify-between mb-6">
            <div class="flex items-center gap-4 flex-1">
                <IconField>
                    <InputIcon class="pi pi-search" />
                    <InputText v-model="searchQuery" :placeholder="t('ai.searchConversations')" class="w-64" />
                </IconField>
                <Dropdown v-model="selectedAgent" :options="agentTypes" optionLabel="label" :placeholder="t('ai.agentType')" class="w-44" :showClear="true" />
                <Dropdown v-model="selectedDateRange" :options="dateRanges" optionLabel="label" :placeholder="t('ai.dateRange')" class="w-40" :showClear="true" />
            </div>
            <Button :label="t('ai.newChat')" icon="pi pi-plus" @click="$router.push({ name: 'ai-chat' })" />
        </div>

        <div class="card">
            <DataTable
                :value="filteredConversations"
                :rows="10"
                :paginator="true"
                :rowsPerPageOptions="[10, 20, 50]"
                sortField="date"
                :sortOrder="-1"
                stripedRows
                :pt="{
                    th: { class: 'text-xs uppercase tracking-wider text-surface-500 bg-surface-50 dark:bg-surface-800' },
                    bodyRow: { class: 'cursor-pointer hover:bg-surface-50 dark:hover:bg-surface-800 transition-colors' }
                }"
                @row-click="viewConversation($event.data.id)"
            >
                <Column field="title" :header="t('ai.title')" sortable :style="{ minWidth: '16rem' }">
                    <template #body="{ data }">
                        <div class="flex items-center gap-2">
                            <i class="pi pi-comment text-surface-400"></i>
                            <span class="font-medium text-sm">{{ data.title }}</span>
                        </div>
                    </template>
                </Column>

                <Column field="agent" :header="t('ai.agentType')" :style="{ width: '10rem' }">
                    <template #body="{ data }">
                        <Tag :value="agentTagMap[data.agent]?.label" :severity="agentTagMap[data.agent]?.severity" :rounded="true" />
                    </template>
                </Column>

                <Column field="date" :header="t('ai.date')" sortable :style="{ width: '12rem' }">
                    <template #body="{ data }">
                        <span class="text-sm text-surface-600 dark:text-surface-300">{{ formatDate(data.date) }}</span>
                    </template>
                </Column>

                <Column field="messages" :header="t('ai.messages')" sortable :style="{ width: '8rem' }">
                    <template #body="{ data }">
                        <span class="text-sm">{{ data.messages }}</span>
                    </template>
                </Column>

                <Column field="starred" header="" :style="{ width: '4rem' }">
                    <template #body="{ data }">
                        <Button
                            :icon="data.starred ? 'pi pi-star-fill' : 'pi pi-star'"
                            :class="data.starred ? 'text-yellow-500' : 'text-surface-300'"
                            severity="secondary"
                            text
                            size="small"
                            @click.stop="toggleStar(data)"
                            v-tooltip.top="data.starred ? t('ai.removeFromFav') : t('ai.addFav')"
                        />
                    </template>
                </Column>

                <Column :header="t('ai.actions')" :style="{ width: '10rem' }">
                    <template #body="{ data }">
                        <div class="flex items-center gap-1">
                            <Button icon="pi pi-eye" severity="secondary" text size="small" v-tooltip.top="t('ai.view')" @click.stop="viewConversation(data.id)" />
                            <Button
                                :icon="data.starred ? 'pi pi-star-fill' : 'pi pi-star'"
                                :class="data.starred ? 'text-yellow-500' : ''"
                                severity="secondary"
                                text
                                size="small"
                                v-tooltip.top="data.starred ? t('ai.unstar') : t('ai.star')"
                                @click.stop="toggleStar(data)"
                            />
                            <Button icon="pi pi-trash" severity="danger" text size="small" v-tooltip.top="t('common.delete')" @click.stop="confirmDelete(data)" />
                        </div>
                    </template>
                </Column>

                <template #empty>
                    <div class="flex flex-col items-center justify-center py-16 text-surface-400">
                        <i class="pi pi-inbox text-5xl mb-4 opacity-50"></i>
                        <p class="text-lg font-medium mb-1">{{ t('ai.noConversations') }}</p>
                        <p class="text-sm">{{ t('ai.noConversationsHint') }}</p>
                    </div>
                </template>
            </DataTable>
        </div>

        <ConfirmDialog />
    </div>
</template>

<style lang="scss" scoped></style>
