<script setup>
import { t } from '@/i18n';
</script>

<template>
    <div class="grid grid-cols-12 gap-4">
        <div class="col-span-12">
            <div class="card">
                <div class="font-semibold text-xl mb-4">{{ t('pages.emptyPage') }}</div>
                <p>{{ t('pages.emptyPageHint') }}</p>
            </div>
        </div>
    </div>
</template>
