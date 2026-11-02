<script setup>
import { ref } from 'vue';
import { t } from '@/i18n';

const activeTab = ref(0);

const personalInfo = ref({
    name: 'John Smith',
    email: 'john.smith@superbi.com',
    phone: '+1 (555) 123-4567',
    department: 'Data Engineering'
});

const passwordForm = ref({
    current: '',
    newPass: '',
    confirm: ''
});

const language = ref('en');
const theme = ref('light');
const timezone = ref('America/New_York');

const notifications = ref({
    email: true,
    inApp: true,
    im: false
});

const favorites = ref([
    { name: 'Sales Dashboard Q2', type: 'Dashboard', date: '2026-07-20' },
    { name: 'Revenue Analysis', type: 'Analysis', date: '2026-07-18' },
    { name: 'Monthly Executive Report', type: 'Report', date: '2026-07-15' },
    { name: 'Customer Segmentation', type: 'Analysis', date: '2026-07-10' },
    { name: 'Inventory Overview', type: 'Dashboard', date: '2026-07-05' }
]);

const recentAccess = ref([
    { name: 'Sales Dashboard Q2', type: 'Dashboard', accessed: '2026-07-28 14:32' },
    { name: 'ETL Pipeline - Daily Sync', type: 'Pipeline', accessed: '2026-07-28 11:20' },
    { name: 'Revenue Analysis', type: 'Analysis', accessed: '2026-07-27 16:45' },
    { name: 'Data Source - PostgreSQL Prod', type: 'Data Source', accessed: '2026-07-27 10:15' },
    { name: 'User Permission Report', type: 'Report', accessed: '2026-07-26 09:30' },
    { name: 'OLAP Cube - Sales', type: 'Cube', accessed: '2026-07-25 15:00' }
]);

const operationLogs = ref([
    { time: '2026-07-28 14:30:22', action: 'Login', detail: 'Login from Chrome on macOS', ip: '192.168.1.100' },
    { time: '2026-07-28 11:20:15', action: 'Update', detail: 'Modified ETL pipeline "Daily Sync" schedule', ip: '192.168.1.100' },
    { time: '2026-07-27 16:45:33', action: 'Create', detail: 'Created new dashboard "Revenue Analysis 2026"', ip: '192.168.1.100' },
    { time: '2026-07-27 10:15:08', action: 'Delete', detail: 'Removed stale data source "MySQL Test"', ip: '192.168.1.100' },
    { time: '2026-07-26 09:30:44', action: 'Export', detail: 'Exported report "User Permissions" as PDF', ip: '10.0.0.25' },
    { time: '2026-07-25 15:00:12', action: 'Update', detail: 'Updated OLAP cube "Sales" aggregation rules', ip: '192.168.1.100' },
    { time: '2026-07-25 09:00:00', action: 'Login', detail: 'Login from Chrome on macOS', ip: '192.168.1.100' }
]);

function savePersonalInfo() {
    alert(t('profile.personalInfoSaved'));
}

function changePassword() {
    if (passwordForm.value.newPass !== passwordForm.value.confirm) {
        alert(t('profile.passwordsDoNotMatch'));
        return;
    }
    alert(t('profile.passwordChanged'));
    passwordForm.value = { current: '', newPass: '', confirm: '' };
}

function removeFavorite(item) {
    favorites.value = favorites.value.filter((f) => f !== item);
}

const typeSeverity = { Dashboard: 'info', Analysis: 'success', Report: 'warn', Pipeline: 'info', 'Data Source': 'primary', Cube: 'help' };
</script>

<template>
    <div class="card">
        <TabView v-model:activeIndex="activeTab">
            <TabPanel :header="t('profile.personalInfo')">
                <div class="grid grid-cols-12 gap-6">
                    <div class="col-span-12 md:col-span-8">
                        <div class="text-surface-900 dark:text-surface-0 font-bold text-lg mb-4">{{ t('profile.basicInformation') }}</div>
                        <div class="flex flex-col gap-4">
                            <div class="flex items-center gap-3">
                                <Avatar image="/demo/images/avatar/avatar-1.png" shape="circle" size="xlarge"></Avatar>
                                <FileUpload mode="basic" accept="image/*" :maxFileSize="2000000" :chooseLabel="t('profile.changeAvatar')" class="mr-2"></FileUpload>
                            </div>
                            <div class="grid grid-cols-12 gap-4">
                                <div class="col-span-12 md:col-span-6 flex flex-col gap-1">
                                    <label class="text-sm text-surface-700 dark:text-surface-200">{{ t('profile.name') }}</label>
                                    <InputText v-model="personalInfo.name"></InputText>
                                </div>
                                <div class="col-span-12 md:col-span-6 flex flex-col gap-1">
                                    <label class="text-sm text-surface-700 dark:text-surface-200">{{ t('profile.email') }}</label>
                                    <InputText v-model="personalInfo.email" type="email"></InputText>
                                </div>
                                <div class="col-span-12 md:col-span-6 flex flex-col gap-1">
                                    <label class="text-sm text-surface-700 dark:text-surface-200">{{ t('profile.phone') }}</label>
                                    <InputText v-model="personalInfo.phone"></InputText>
                                </div>
                                <div class="col-span-12 md:col-span-6 flex flex-col gap-1">
                                    <label class="text-sm text-surface-700 dark:text-surface-200">{{ t('profile.department') }}</label>
                                    <InputText v-model="personalInfo.department"></InputText>
                                </div>
                            </div>
                            <Button :label="t('profile.saveChanges')" icon="pi pi-check" @click="savePersonalInfo" class="w-fit"></Button>
                        </div>
                        <Divider></Divider>
                        <div class="text-surface-900 dark:text-surface-0 font-bold text-lg mb-4">{{ t('profile.changePassword') }}</div>
                        <div class="grid grid-cols-12 gap-4">
                            <div class="col-span-12 md:col-span-4 flex flex-col gap-1">
                                <label class="text-sm text-surface-700 dark:text-surface-200">{{ t('profile.currentPassword') }}</label>
                                <Password v-model="passwordForm.current" toggleMask :feedback="false"></Password>
                            </div>
                            <div class="col-span-12 md:col-span-4 flex flex-col gap-1">
                                <label class="text-sm text-surface-700 dark:text-surface-200">{{ t('profile.newPassword') }}</label>
                                <Password v-model="passwordForm.newPass" toggleMask></Password>
                            </div>
                            <div class="col-span-12 md:col-span-4 flex flex-col gap-1">
                                <label class="text-sm text-surface-700 dark:text-surface-200">{{ t('profile.confirmPassword') }}</label>
                                <Password v-model="passwordForm.confirm" toggleMask :feedback="false"></Password>
                            </div>
                        </div>
                        <Button :label="t('profile.changePassword')" icon="pi pi-lock" @click="changePassword" class="w-fit mt-4" severity="secondary"></Button>
                    </div>
                    <div class="col-span-12 md:col-span-4">
                        <Panel :header="t('profile.accountSummary')">
                            <div class="flex flex-col gap-3">
                                <div class="flex justify-between">
                                    <span class="text-surface-600 dark:text-surface-300">{{ t('profile.memberSince') }}</span>
                                    <span class="font-medium text-surface-900 dark:text-surface-0">Jan 2024</span>
                                </div>
                                <Divider class="m-0"></Divider>
                                <div class="flex justify-between">
                                    <span class="text-surface-600 dark:text-surface-300">{{ t('profile.plan') }}</span>
                                    <Tag value="Enterprise" severity="info"></Tag>
                                </div>
                                <Divider class="m-0"></Divider>
                                <div class="flex justify-between">
                                    <span class="text-surface-600 dark:text-surface-300">{{ t('profile.role') }}</span>
                                    <span class="font-medium text-surface-900 dark:text-surface-0">Admin</span>
                                </div>
                                <Divider class="m-0"></Divider>
                                <div class="flex justify-between">
                                    <span class="text-surface-600 dark:text-surface-300">{{ t('profile.lastLogin') }}</span>
                                    <span class="text-sm text-surface-900 dark:text-surface-0">2026-07-28 14:30</span>
                                </div>
                            </div>
                        </Panel>
                    </div>
                </div>
            </TabPanel>

            <TabPanel :header="t('profile.preferences')">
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
            </TabPanel>

            <TabPanel :header="t('profile.favorites')">
                <DataTable :value="favorites" stripedRows>
                    <Column field="name" :header="t('profile.name')" sortable></Column>
                    <Column field="type" :header="t('profile.type')" sortable>
                        <template #body="{ data }">
                            <Tag :value="data.type" :severity="typeSeverity[data.type] || 'info'"></Tag>
                        </template>
                    </Column>
                    <Column field="date" :header="t('profile.favoritedDate')" sortable></Column>
                    <Column :header="t('profile.actions')" :exportable="false" style="width: 160px">
                        <template #body="{ data }">
                            <Button icon="pi pi-external-link" text rounded severity="info" v-tooltip.left="t('profile.open')"></Button>
                            <Button icon="pi pi-trash" text rounded severity="danger" v-tooltip.left="t('profile.remove')" @click="removeFavorite(data)"></Button>
                        </template>
                    </Column>
                </DataTable>
            </TabPanel>

            <TabPanel :header="t('profile.recentAccess')">
                <DataTable :value="recentAccess" stripedRows>
                    <Column field="name" :header="t('profile.itemName')" sortable></Column>
                    <Column field="type" :header="t('profile.type')" sortable>
                        <template #body="{ data }">
                            <Tag :value="data.type" :severity="typeSeverity[data.type] || 'info'"></Tag>
                        </template>
                    </Column>
                    <Column field="accessed" :header="t('profile.accessedDate')" sortable></Column>
                    <Column :header="t('profile.actions')" :exportable="false" style="width: 100px">
                        <template #body>
                            <Button icon="pi pi-external-link" text rounded severity="info" v-tooltip.left="t('profile.open')"></Button>
                        </template>
                    </Column>
                </DataTable>
            </TabPanel>

            <TabPanel :header="t('profile.operationLogs')">
                <DataTable :value="operationLogs" stripedRows>
                    <Column field="time" :header="t('profile.time')" sortable></Column>
                    <Column field="action" :header="t('profile.action')" sortable>
                        <template #body="{ data }">
                            <Tag :value="data.action" :severity="data.action === 'Login' ? 'info' : data.action === 'Update' ? 'warn' : data.action === 'Create' ? 'success' : data.action === 'Delete' ? 'danger' : 'secondary'"></Tag>
                        </template>
                    </Column>
                    <Column field="detail" :header="t('profile.detail')"></Column>
                    <Column field="ip" :header="t('profile.ipAddress')"></Column>
                </DataTable>
            </TabPanel>
        </TabView>
    </div>
</template>

<style lang="scss" scoped></style>
