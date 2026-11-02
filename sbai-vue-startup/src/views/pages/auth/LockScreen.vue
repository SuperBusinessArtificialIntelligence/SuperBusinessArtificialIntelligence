<script setup>
import AppConfig from '@/layout/AppConfig.vue';
import { useLayout } from '@/layout/composables/layout';
import { useRouter } from 'vue-router';
import { t } from '@/i18n';

const { isDarkTheme } = useLayout();
const router = useRouter();

function logo() {
    return isDarkTheme.value ? 'light' : 'dark';
}

function goHome() {
    router.push('/');
}
</script>

<template>
    <AppConfig simple />
    <div :class="'flex min-h-screen  ' + (isDarkTheme ? 'layout-dark' : 'layout-light')">
        <div v-if="isDarkTheme" class="w-6/12 h-screen hidden md:block shrink" style="max-width: 490px; background-image: url('/demo/images/pages/lock-ondark.png'); background-repeat: no-repeat; background-size: cover"></div>
        <div v-else class="w-6/12 h-screen hidden md:block shrink" style="max-width: 490px; background-image: url('/demo/images/pages/lock-onlight.png'); background-repeat: no-repeat; background-size: cover"></div>
        <div class="w-full" style="background: var(--surface-ground)">
            <Fluid class="Fluid min-h-screen text-center w-full flex items-center md:items-start justify-center flex-col bg-auto md:bg-contain bg-no-repeat" style="padding: 20% 10% 20% 10%; background: var(--exception-pages-image)">
                <div class="flex flex-col">
                    <div class="flex items-center mb-12">
                        <img :src="`/layout/images/logo/logo-${logo()}.png`" style="width: 45px" />
                        <img :src="`/layout/images/logo/appname-${logo()}.png`" class="ml-4" style="width: 100px" />
                    </div>
                    <div class="form-container text-left" style="max-width: 320px; min-width: 270px">
                        <div class="mb-6 flex flex-col items-start">
                            <span class="text-2xl font-semibold m-0">{{ t('auth.screenLocked') }}</span>
                            <span class="text-surface-600 dark:text-surface-200 font-medium mb-8 mt-2">{{ t('auth.unlockHint') }}</span>
                            <img src="/demo/images/pages/avatar.png" class="w-12 h-12 mb-2" alt="Avatar" />
                            <span class="font-medium text-surface-900 dark:text-surface-0">Isabella Andolini</span>
                        </div>
                        <IconField>
                            <InputIcon class="pi pi-key" />
                            <InputText type="password" autocomplete="off" :placeholder="t('auth.password')" class="block mb-4" style="max-width: 320px; min-width: 270px" />
                        </IconField>
                    </div>
                    <div class="mt-6 text-left" style="max-width: 320px; min-width: 270px">
                        <div class="flex items-center gap-4">
                            <Button type="button" @click="goHome" class="block" style="max-width: 320px; margin-bottom: 32px">{{ t('auth.unlock') }}</Button>
                        </div>
                    </div>
                </div>
                <div class="flex items-center absolute" style="bottom: 75px">
                    <div class="flex items-center pr-6 mr-6 border-r border-surface-200 dark:border-surface-700">
                        <img src="/layout/images/logo/logo-gray.png" style="width: 22px" />
                        <img src="/layout/images/logo/appname-gray.png" class="ml-2" style="width: 45px" />
                    </div>
                    <span class="text-sm text-surface-500 dark:text-surface-400 mr-4">{{ t('auth.copyright') }}</span>
                </div>
            </Fluid>
        </div>
    </div>
</template>
