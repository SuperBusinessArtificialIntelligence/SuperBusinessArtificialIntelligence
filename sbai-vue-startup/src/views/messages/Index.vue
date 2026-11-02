<script setup>
import { ref, computed, onMounted } from 'vue';
import { useToast } from 'primevue/usetoast';
import InputText from 'primevue/inputtext';
import { list as listNotifications, countUnread, markRead, markAllRead as apiMarkAllRead, deleteNotif } from '@/api/notifications';
import { t } from '@/i18n';

const toast = useToast();

const categories = ref([
    { label: t('messages.all'), icon: 'pi pi-inbox', value: 'all', unread: 0 },
    { label: t('messages.system'), icon: 'pi pi-cog', value: 'system', unread: 0 },
    { label: t('messages.task'), icon: 'pi pi-check-square', value: 'task', unread: 0 },
    { label: t('messages.collaboration'), icon: 'pi pi-users', value: 'collaboration', unread: 0 },
    { label: t('messages.alert'), icon: 'pi pi-exclamation-triangle', value: 'alert', unread: 0 }
]);

const selectedCategory = ref('all');
const searchQuery = ref('');
const selectedMessage = ref(null);
const loading = ref(false);
const messages = ref([]);

onMounted(() => {
    loadMessages();
});

async function loadMessages() {
    loading.value = true;
    try {
        const res = await listNotifications();
        messages.value = res.data?.records || res.data || [];
        await countUnread();
        updateCategoryCounts();
    } catch (err) {
        console.error('Failed to load messages:', err);
        messages.value = [];
    } finally {
        loading.value = false;
    }
}

function updateCategoryCounts() {
    const cats = categories.value;
    cats[0].unread = messages.value.filter((m) => !m.read).length;
    cats[1].unread = messages.value.filter((m) => m.type === 'system' && !m.read).length;
    cats[2].unread = messages.value.filter((m) => m.type === 'task' && !m.read).length;
    cats[3].unread = messages.value.filter((m) => m.type === 'collaboration' && !m.read).length;
    cats[4].unread = messages.value.filter((m) => m.type === 'alert' && !m.read).length;
}

const filteredMessages = computed(() => {
    let result = messages.value;
    if (selectedCategory.value !== 'all') {
        result = result.filter((m) => m.type === selectedCategory.value);
    }
    if (searchQuery.value) {
        const q = searchQuery.value.toLowerCase();
        result = result.filter((m) => m.title.toLowerCase().includes(q) || m.preview.toLowerCase().includes(q));
    }
    return result;
});

const unreadCount = computed(() => messages.value.filter((m) => !m.read).length);

async function selectMessage(msg) {
    selectedMessage.value = msg;
    if (!msg.read) {
        try {
            await markRead(msg.id);
            msg.read = true;
            updateCategoryCounts();
        } catch (err) {
            console.error('Failed to mark as read:', err);
        }
    }
}

async function markAsRead(msg) {
    msg.read = true;
    try {
        await markRead(msg.id);
        updateCategoryCounts();
    } catch (err) {
        console.error('Failed to mark as read:', err);
    }
}

async function deleteMessage(msg) {
    try {
        await deleteNotif(msg.id);
        const idx = messages.value.indexOf(msg);
        if (idx > -1) messages.value.splice(idx, 1);
        if (selectedMessage.value === msg) selectedMessage.value = null;
        updateCategoryCounts();
    } catch (err) {
        console.error('Failed to delete message:', err);
    }
}

async function markAllRead() {
    try {
        await apiMarkAllRead();
        messages.value.forEach((m) => (m.read = true));
        updateCategoryCounts();
    } catch (err) {
        console.error('Failed to mark all as read:', err);
    }
}

const replyText = ref('');
const showReplyInput = ref(false);

function toggleReply() {
    showReplyInput.value = !showReplyInput.value;
    if (!showReplyInput.value) {
        replyText.value = '';
    }
}

async function sendReply() {
    if (!replyText.value.trim()) return;
    try {
        toast.add({
            severity: 'success',
            summary: t('messages.replySent'),
            detail: replyText.value,
            life: 2000
        });
        replyText.value = '';
        showReplyInput.value = false;
    } catch (e) {
        console.error('Failed to send reply', e);
    }
}

async function deleteAll() {
    try {
        await Promise.all(messages.value.map((m) => deleteNotif(m.id)));
        messages.value = [];
        selectedMessage.value = null;
        updateCategoryCounts();
        toast.add({
            severity: 'success',
            summary: t('messages.deleted'),
            detail: t('messages.allDeletedMsg'),
            life: 2000
        });
    } catch (err) {
        console.error('Failed to delete all messages:', err);
        toast.add({
            severity: 'error',
            summary: t('messages.deleteFailed'),
            detail: t('messages.couldNotDeleteAll'),
            life: 2000
        });
    }
}
</script>

<template>
    <div class="flex flex-col lg:flex-row gap-6">
        <div class="lg:w-64 flex-shrink-0">
            <div class="card p-3">
                <div class="text-surface-900 dark:text-surface-0 font-bold text-lg mb-3 px-3 pt-2">{{ t('menu.messageCenter') }}</div>
                <Listbox :options="categories" optionLabel="label" optionValue="value" v-model="selectedCategory" class="border-none shadow-none">
                    <template #option="{ option }">
                        <div class="flex items-center justify-between w-full">
                            <div class="flex items-center gap-2">
                                <i :class="option.icon"></i>
                                <span>{{ option.label }}</span>
                            </div>
                            <Badge :value="option.unread" v-if="option.unread > 0"></Badge>
                        </div>
                    </template>
                </Listbox>
            </div>
        </div>

        <div class="flex-1 flex flex-col lg:flex-row gap-6 min-h-0">
            <div class="flex-1 card p-0 flex flex-col">
                <div class="flex items-center gap-2 p-4 border-b border-surface-200 dark:border-surface-700 flex-wrap">
                    <div class="font-bold text-surface-900 dark:text-surface-0">{{ selectedCategory === 'all' ? t('messages.allMessages') : categories.find((c) => c.value === selectedCategory)?.label }}</div>
                    <Badge :value="unreadCount" severity="danger" class="mr-auto"></Badge>
                    <Button :label="t('messages.markAllRead')" icon="pi pi-check" text size="small" @click="markAllRead"></Button>
                    <Button :label="t('messages.deleteAll')" icon="pi pi-trash" text size="small" severity="danger" @click="deleteAll"></Button>
                    <IconField>
                        <InputIcon class="pi pi-search" />
                        <InputText v-model="searchQuery" :placeholder="t('messages.searchPlaceholder')" size="small" />
                    </IconField>
                </div>
                <ScrollPanel class="flex-1" style="height: 600px">
                    <div
                        v-for="msg in filteredMessages"
                        :key="msg.id"
                        class="flex items-start gap-3 p-4 cursor-pointer border-b border-surface-100 dark:border-surface-800 transition-colors duration-150"
                        :class="{ 'bg-primary-50 dark:bg-primary-900/20': selectedMessage?.id === msg.id, 'hover:bg-surface-50 dark:hover:bg-surface-800': selectedMessage?.id !== msg.id }"
                        @click="selectMessage(msg)"
                    >
                        <div class="flex-shrink-0 mt-1">
                            <div v-if="!msg.read" class="w-2 h-2 rounded-full bg-primary mt-2"></div>
                            <div v-else class="w-2 h-2 rounded-full bg-transparent mt-2"></div>
                        </div>
                        <Avatar :image="msg.avatar" shape="circle" size="large"></Avatar>
                        <div class="flex-1 min-w-0">
                            <div class="flex items-center justify-between gap-2">
                                <span class="font-medium text-surface-900 dark:text-surface-0 truncate">{{ msg.title }}</span>
                                <span class="text-xs text-surface-500 dark:text-surface-400 whitespace-nowrap">{{ msg.time }}</span>
                            </div>
                            <p class="text-sm text-surface-600 dark:text-surface-300 mt-1 truncate">{{ msg.preview }}</p>
                            <div class="flex items-center gap-2 mt-2">
                                <Tag :value="msg.type" :severity="msg.type === 'alert' ? 'danger' : msg.type === 'system' ? 'info' : msg.type === 'task' ? 'warn' : 'success'" rounded></Tag>
                            </div>
                        </div>
                    </div>
                    <div v-if="filteredMessages.length === 0" class="flex items-center justify-center p-8 text-surface-400">{{ t('messages.noMessagesFound') }}</div>
                </ScrollPanel>
            </div>

            <div v-if="selectedMessage" class="lg:w-96 card p-0 flex flex-col overflow-y-auto" style="max-height: 700px">
                <div class="p-4 border-b border-surface-200 dark:border-surface-700">
                    <div class="flex items-center justify-between mb-3">
                        <span class="font-bold text-surface-900 dark:text-surface-0 text-lg">{{ selectedMessage.title }}</span>
                        <Tag :value="selectedMessage.type" :severity="selectedMessage.type === 'alert' ? 'danger' : selectedMessage.type === 'system' ? 'info' : selectedMessage.type === 'task' ? 'warn' : 'success'"></Tag>
                    </div>
                    <div class="flex items-center gap-3 mb-3">
                        <Avatar :image="selectedMessage.avatar" shape="circle" size="large"></Avatar>
                        <div>
                            <div class="font-medium text-surface-900 dark:text-surface-0">{{ selectedMessage.sender }}</div>
                            <div class="text-sm text-surface-500">{{ selectedMessage.senderEmail }}</div>
                        </div>
                    </div>
                    <div class="text-sm text-surface-500">{{ selectedMessage.time }}</div>
                </div>
                <div class="flex-1 p-4 overflow-y-auto">
                    <p class="text-surface-700 dark:text-surface-200 leading-relaxed">{{ selectedMessage.content }}</p>
                    <div v-if="selectedMessage.attachments?.length" class="mt-4">
                        <Divider></Divider>
                        <div class="font-medium text-surface-900 dark:text-surface-0 mb-2">{{ t('messages.attachments') }}</div>
                        <div v-for="att in selectedMessage.attachments" :key="att.name" class="flex items-center gap-2 p-2 bg-surface-50 dark:bg-surface-800 rounded mb-2">
                            <i class="pi pi-file text-primary"></i>
                            <span class="text-sm flex-1">{{ att.name }}</span>
                            <span class="text-xs text-surface-500">{{ att.size }}</span>
                        </div>
                    </div>
                </div>
                <Divider class="m-0"></Divider>
                <div class="p-4 flex gap-2">
                    <Button :label="t('messages.markRead')" icon="pi pi-check" text severity="secondary" @click="markAsRead(selectedMessage)" :disabled="selectedMessage.read"></Button>
                    <Button :label="t('common.delete')" icon="pi pi-trash" text severity="danger" @click="deleteMessage(selectedMessage)"></Button>
                    <Button :label="t('messages.reply')" icon="pi pi-reply" text class="ml-auto" @click="toggleReply"></Button>
                </div>
                <div v-if="showReplyInput" class="p-4 border-t border-surface-200 dark:border-surface-700">
                    <div class="flex gap-2">
                        <InputText v-model="replyText" :placeholder="t('messages.replyPlaceholder')" class="flex-1" />
                        <Button icon="pi pi-send" @click="sendReply" :disabled="!replyText.trim()" />
                    </div>
                </div>
            </div>

            <div v-else class="lg:w-96 card flex items-center justify-center text-surface-400">
                <div class="text-center p-8">
                    <i class="pi pi-envelope text-4xl mb-3 block"></i>
                    <p>{{ t('messages.selectMessageHint') }}</p>
                </div>
            </div>
        </div>
    </div>
</template>

<style lang="scss" scoped></style>
