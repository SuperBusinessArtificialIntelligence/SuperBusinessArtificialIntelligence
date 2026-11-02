<script setup>
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import { t } from '@/i18n';

const router = useRouter();

router.replace('/profile');

const language = ref('en');
const theme = ref('light');
const timezone = ref('America/New_York');

const notifications = ref({
    email: true,
    inApp: true,
    im: false
});
</script>

<template>
    <div class="card">
        <div class="text-surface-900 dark:text-surface-0 font-bold text-xl mb-4">{{ t('profile.preferences') }}</div>
        <div class="grid grid-cols-12 gap-6">
            <div class="col-span-12 md:col-span-6 flex flex-col gap-4">
                <div class="flex flex-col gap-1">
                    <label class="text-sm text-surface-700 dark:text-surface-200">{{ t('profile.language') }}</label>
                    <Dropdown v-model="language" :options="['en', 'zh', 'jp']" :placeholder="t('profile.selectLanguage')">
                        <template #value="{ value }">{{ value === 'en' ? t('profile.english') : value === 'zh' ? t('profile.chinese') : t('profile.japanese') }}</template>
                        <template #option="{ option }">{{ option === 'en' ? t('profile.english') : option === 'zh' ? t('profile.chinese') : t('profile.japanese') }}</template>
                    </Dropdown>
                </div>
                <div class="flex flex-col gap-1">
                    <label class="text-sm text-surface-700 dark:text-surface-200">{{ t('profile.theme') }}</label>
                    <SelectButton v-model="theme" :options="['light', 'dark', 'system']">
                        <template #option="{ option }">{{ option === 'light' ? t('profile.light') : option === 'dark' ? t('profile.dark') : t('profile.system') }}</template>
                    </SelectButton>
                </div>
                <div class="flex flex-col gap-1">
                    <label class="text-sm text-surface-700 dark:text-surface-200">{{ t('profile.timezone') }}</label>
                    <Dropdown
                        v-model="timezone"
                        :options="['America/New_York', 'America/Chicago', 'America/Los_Angeles', 'Europe/London', 'Europe/Berlin', 'Asia/Shanghai', 'Asia/Tokyo', 'Australia/Sydney']"
                        :placeholder="t('profile.selectTimezone')"
                    ></Dropdown>
                </div>
            </div>
            <div class="col-span-12 md:col-span-6">
                <Panel :header="t('profile.notificationPrefs')">
                    <div class="flex flex-col gap-4">
                        <div class="flex items-center justify-between">
                            <div>
                                <div class="font-medium text-surface-900 dark:text-surface-0">{{ t('profile.emailNotifications') }}</div>
                                <p class="text-sm text-surface-500 m-0">{{ t('profile.emailNotificationsDesc') }}</p>
                            </div>
                            <InputSwitch v-model="notifications.email"></InputSwitch>
                        </div>
                        <Divider class="m-0"></Divider>
                        <div class="flex items-center justify-between">
                            <div>
                                <div class="font-medium text-surface-900 dark:text-surface-0">{{ t('profile.inAppNotifications') }}</div>
                                <p class="text-sm text-surface-500 m-0">{{ t('profile.inAppNotificationsDesc') }}</p>
                            </div>
                            <InputSwitch v-model="notifications.inApp"></InputSwitch>
                        </div>
                        <Divider class="m-0"></Divider>
                        <div class="flex items-center justify-between">
                            <div>
                                <div class="font-medium text-surface-900 dark:text-surface-0">{{ t('profile.imNotifications') }}</div>
                                <p class="text-sm text-surface-500 m-0">{{ t('profile.imNotificationsDesc') }}</p>
                            </div>
                            <InputSwitch v-model="notifications.im"></InputSwitch>
                        </div>
                    </div>
                </Panel>
            </div>
        </div>
    </div>
</template>

<style lang="scss" scoped></style>
