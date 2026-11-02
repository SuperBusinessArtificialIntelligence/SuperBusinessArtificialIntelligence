<script setup>
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import AppConfig from '@/layout/AppConfig.vue';
import { useLayout } from '@/layout/composables/layout';
import { useAuthStore } from '@/stores/auth';
import { t } from '@/i18n';

const router = useRouter();
const toast = useToast();
const authStore = useAuthStore();
const { isDarkTheme } = useLayout();

const username = ref('');
const password = ref('');
const loading = ref(false);

function logo() {
    return isDarkTheme.value ? 'light' : 'dark';
}

async function handleLogin() {
    loading.value = true;
    try {
        await authStore.login({ username: username.value, password: password.value });
        await router.push('/');
    } catch (e) {
        toast.add({ severity: 'error', summary: t('auth.loginFailed'), detail: e.response?.data?.message || t('auth.invalidCredentials'), life: 3000 });
    } finally {
        loading.value = false;
    }
}
</script>

<template>
    <AppConfig simple />
    <div :class="'flex min-h-screen ' + (!isDarkTheme ? 'layout-light' : 'layout-dark')">
        <div v-if="isDarkTheme" class="w-6/12 h-screen hidden md:block shrink" style="max-width: 490px; background-image: url('/demo/images/pages/login-ondark.png'); background-repeat: no-repeat; background-size: cover"></div>
        <div v-else class="w-6/12 h-screen hidden md:block shrink" style="max-width: 490px; background-image: url('/demo/images/pages/login-onlight.png'); background-repeat: no-repeat; background-size: cover"></div>
        <div class="w-full" style="background: var(--surface-ground)">
            <Fluid class="min-h-screen text-center w-full flex items-center md:items-start justify-center flex-col bg-auto md:bg-contain bg-no-repeat" style="padding: 20% 10% 20% 10%; background: var(--exception-pages-image)">
                <div class="flex flex-col">
                    <div class="flex items-center mb-12">
                        <img :src="`/layout/images/logo/logo-${logo()}.png`" style="width: 45px" />
                        <img :src="`/layout/images/logo/appname-${logo()}.png`" class="ml-4" style="width: 100px" />
                    </div>
                    <form @submit.prevent="handleLogin" class="form-container">
                        <IconField>
                            <InputIcon class="pi pi-envelope" />
                            <InputText v-model="username" type="text" autocomplete="off" :placeholder="t('auth.email')" class="block mb-4" style="max-width: 320px; min-width: 270px" />
                        </IconField>
                        <IconField>
                            <InputIcon class="pi pi-key" />
                            <InputText v-model="password" type="password" autocomplete="off" :placeholder="t('auth.password')" class="block mb-4" style="max-width: 320px; min-width: 270px" />
                        </IconField>
                        <a href="#" class="flex text-surface-500 dark:text-surface-400 mb-6 text-sm">{{ t('auth.forgotYourPassword') }}</a>
                        <div class="">
                            <Button type="submit" :loading="loading" class="block" style="max-width: 320px; margin-bottom: 32px">{{ t('auth.login') }}</Button>
                            <span class="flex text-sm text-surface-500 dark:text-surface-400"
                                >{{ t('auth.noAccount') }}<a class="cursor-pointer ml-1">{{ t('auth.signUp') }}</a></span
                            >
                        </div>
                    </form>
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
