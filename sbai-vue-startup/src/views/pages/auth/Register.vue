<script setup>
import AppConfig from '@/layout/AppConfig.vue';
import { useLayout } from '@/layout/composables/layout';
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import { t } from '@/i18n';

const { isDarkTheme } = useLayout();
const router = useRouter();

const confirmed = ref(false);
const submit = ref(false);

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
        <div v-if="isDarkTheme" class="w-6/12 h-screen hidden md:block shrink" style="max-width: 490px; background-image: url('/demo/images/pages/register-ondark.png'); background-repeat: no-repeat; background-size: cover"></div>
        <div v-else class="w-6/12 h-screen hidden md:block shrink" style="max-width: 490px; background-image: url('/demo/images/pages/register-onlight.png'); background-repeat: no-repeat; background-size: cover"></div>
        <div class="w-full" style="background: var(--surface-ground)">
            <Fluid class="min-h-screen text-center w-full flex items-center md:items-start justify-center flex-col bg-auto md:bg-contain bg-no-repeat" style="padding: 20% 10% 20% 10%; background: var(--exception-pages-image)">
                <div class="flex flex-col">
                    <div class="flex items-center mb-12">
                        <img :src="`/layout/images/logo/logo-${logo()}.png`" style="width: 45px" />
                        <img :src="`/layout/images/logo/appname-${logo()}.png`" class="ml-4" style="width: 100px" />
                    </div>
                    <div class="form-container text-left" style="max-width: 320px; min-width: 270px">
                        <span class="text-2xl font-semibold m-0 mb-2">{{ t('auth.register') }}</span>
                        <span class="block text-surface-600 dark:text-surface-200 font-medium mb-6">{{ t('auth.registerSubtitle') }}</span>
                        <IconField>
                            <InputIcon class="pi pi-user" />
                            <InputText type="text" autocomplete="off" :placeholder="t('auth.username')" class="block mb-4" style="max-width: 320px; min-width: 270px" />
                        </IconField>
                        <IconField>
                            <InputIcon class="pi pi-envelope" />
                            <InputText type="mail" autocomplete="off" :placeholder="t('auth.email')" class="block mb-4" style="max-width: 320px; min-width: 270px" />
                        </IconField>
                        <IconField>
                            <InputIcon class="pi pi-key" />
                            <InputText type="password" autocomplete="off" :placeholder="t('auth.password')" class="block mb-4" style="max-width: 320px; min-width: 270px" />
                        </IconField>
                        <div class="mt-2 flex flex-wrap">
                            <Checkbox type="checkbox" id="confirmed" v-model="confirmed" :binary="true" class="mr-2" />
                            <label for="confirmed" class="text-surface-900 dark:text-surface-0 font-medium mr-2">{{ t('auth.haveRead') }}</label>
                            <a class="text-surface-600 dark:text-surface-200 hover:text-primary cursor-pointer">{{ t('auth.terms') }}</a>
                        </div>
                    </div>
                    <div class="mt-6 text-left" style="max-width: 320px; min-width: 270px">
                        <div class="flex items-center gap-4">
                            <Button type="button" @click="goHome" class="block" severity="danger" outlined style="max-width: 320px; margin-bottom: 32px">{{ t('common.cancel') }}</Button>
                            <Button type="button" @click="submit" class="block" style="max-width: 320px; margin-bottom: 32px">{{ t('auth.submit') }}</Button>
                        </div>
                        <span class="font-medium text-surface-600 dark:text-surface-200"
                            >{{ t('auth.haveAccount') }} <a class="font-semibold cursor-pointer text-surface-900 dark:text-surface-0 hover:text-primary transition-colors duration-300">{{ t('auth.login') }}</a></span
                        >
                    </div>
                </div>

                <div class="flex items-center mt-6">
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
