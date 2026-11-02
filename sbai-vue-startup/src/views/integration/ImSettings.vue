<script setup>
import { ref, onMounted } from 'vue';
import { getImConfig, saveImConfig, testWebhook } from '@/api/im';
import { t } from '@/i18n';

const configs = ref([]);
const loading = ref(false);
const testing = ref({});
const toast = ref();

const platforms = [
    { code: 'dingtalk', name: 'DingTalk', icon: 'pi pi-comments', color: '#0089FF', desc: t('integration.dingtalkDesc') },
    { code: 'feishu', name: 'Feishu / Lark', icon: 'pi pi-send', color: '#3370FF', desc: t('integration.feishuDesc') },
    { code: 'wecom', name: 'WeCom / WeChat Work', icon: 'pi pi-wechat', color: '#07C160', desc: t('integration.wecomDesc') },
    { code: 'slack', name: 'Slack', icon: 'pi pi-hashtag', color: '#4A154B', desc: 'Slack workspace notification' }
];

function loadConfigs() {
    loading.value = true;
    getImConfig()
        .then((r) => {
            const existing = r.data?.data || [];
            configs.value = platforms.map((p) => {
                const found = existing.find((c) => c.platform === p.code);
                return { ...p, webhookUrl: found?.webhookUrl || '', secret: found?.secret || '', enabled: found?.enabled ?? false, id: found?.id };
            });
        })
        .finally(() => {
            loading.value = false;
        });
}

function save(config) {
    saveImConfig({ platform: config.code, webhookUrl: config.webhookUrl, secret: config.secret, enabled: config.enabled }).then(() => {
        toast.value.add({ severity: 'success', summary: t('integration.saved'), detail: t('integration.configSaved', { name: config.name }), life: 3000 });
    });
}

function test(config) {
    testing.value[config.code] = true;
    testWebhook({ platform: config.code, webhookUrl: config.webhookUrl, secret: config.secret })
        .then((r) => {
            toast.value.add({ severity: r.data?.code === 200 ? 'success' : 'error', summary: t('integration.testResult'), detail: r.data?.data || t('integration.testFailed'), life: 5000 });
        })
        .finally(() => {
            testing.value[config.code] = false;
        });
}

onMounted(loadConfigs);
</script>

<template>
    <div class="card p-6">
        <Toast ref="toast" />
        <h1 class="text-2xl font-bold mb-2">{{ t('menu.imIntegration') }}</h1>
        <p class="text-muted-color mb-6">{{ t('integration.subtitle') }}</p>
        <div class="grid grid-cols-12 gap-6">
            <div v-for="cfg in configs" :key="cfg.code" class="col-span-12 lg:col-span-6">
                <div class="border-round surface-card p-4 shadow-sm">
                    <div class="flex items-center gap-3 mb-4">
                        <i :class="cfg.icon" class="text-2xl" :style="{ color: cfg.color }"></i>
                        <div>
                            <h3 class="font-bold text-lg">{{ cfg.name }}</h3>
                            <p class="text-sm text-muted-color">{{ cfg.desc }}</p>
                        </div>
                        <div class="ml-auto">
                            <InputSwitch v-model="cfg.enabled" @change="save(cfg)" />
                        </div>
                    </div>
                    <div class="field mb-3">
                        <label class="text-sm">{{ t('integration.webhookUrl') }}</label>
                        <InputText v-model="cfg.webhookUrl" class="w-full" :placeholder="t('integration.webhookUrlPlaceholder')" @blur="save(cfg)" />
                    </div>
                    <div class="field mb-3">
                        <label class="text-sm">{{ t('integration.secretOptional') }}</label>
                        <InputText v-model="cfg.secret" class="w-full" :placeholder="t('integration.signingSecret')" @blur="save(cfg)" />
                    </div>
                    <Button :label="t('integration.test', { name: cfg.name })" icon="pi pi-send" class="p-button-outlined p-button-sm" :loading="testing[cfg.code]" @click="test(cfg)" :disabled="!cfg.webhookUrl" />
                </div>
            </div>
        </div>
    </div>
</template>
