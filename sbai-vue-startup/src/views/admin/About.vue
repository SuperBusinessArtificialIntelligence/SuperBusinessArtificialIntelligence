<script setup>
import { ref, onMounted } from 'vue';
import { getVersion } from '@/api/system';
import { t } from '@/i18n';

const info = ref({});

onMounted(async () => {
    try {
        const res = await getVersion();
        info.value = res.data || {};
    } catch (e) {
        console.error(e);
    }
});
</script>

<template>
    <div class="card p-6">
        <h2 class="text-2xl font-bold mb-4">{{ t('about.title') }}</h2>
        <div class="grid grid-cols-1 gap-3 text-surface-700">
            <div>
                <span class="font-semibold">{{ t('about.name') }}: </span>{{ info.name }}
            </div>
            <div>
                <span class="font-semibold">{{ t('about.version') }}: </span>{{ info.version }}
            </div>
            <div>
                <span class="font-semibold">{{ t('about.buildTime') }}: </span>{{ info.buildTime }}
            </div>
            <div>
                <span class="font-semibold">{{ t('about.backend') }}: </span>{{ info.backend }}
            </div>
        </div>
    </div>
</template>
