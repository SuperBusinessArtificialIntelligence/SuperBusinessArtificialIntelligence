<script setup>
import { ref, onMounted } from 'vue';
import { useToast } from 'primevue/usetoast';
import { getConfigs, updateConfig, testEmail, uploadLogo } from '@/api/system';
import { t } from '@/i18n';

const toast = useToast();

const loading = ref(false);
const saving = ref(false);
const testingEmail = ref(false);

const themes = ['Light', 'Dark', 'Custom'];
const languages = ['English', 'Chinese', 'Japanese', 'Korean'];

const general = ref({
    systemName: 'Super Business Intelligence',
    theme: 'Light',
    language: 'English'
});

const security = ref({
    password: {
        minLength: 8,
        requireComplexity: true,
        expiryDays: 90
    },
    login: {
        maxAttempts: 5,
        lockoutMinutes: 30
    },
    session: {
        timeout: 60,
        concurrentSessions: 1
    }
});

const email = ref({
    host: 'smtp.example.com',
    port: 587,
    username: 'noreply@example.com',
    password: '',
    fromAddress: 'noreply@example.com'
});

const integrations = ref({
    sso: { enabled: false },
    ldap: {
        url: 'ldap://ldap.example.com:389',
        baseDn: 'dc=example,dc=com',
        bindDn: 'cn=admin,dc=example,dc=com',
        bindPassword: ''
    },
    oauth: {
        provider: 'Google',
        clientId: '',
        clientSecret: '',
        redirectUrl: 'https://app.example.com/auth/callback'
    }
});

onMounted(async () => {
    await loadConfigs();
});

async function loadConfigs() {
    loading.value = true;
    try {
        const res = await getConfigs();
        const configs = res.data || [];
        configs.forEach((cfg) => {
            const key = cfg.key || cfg.configKey;
            const val = cfg.value;
            if (typeof key !== 'string') return;
            const parts = key.split('.');
            if (parts[0] === 'system' && parts[1] === 'name') general.value.systemName = val;
            else if (parts[0] === 'system' && parts[1] === 'theme') general.value.theme = val;
            else if (parts[0] === 'system' && parts[1] === 'language') general.value.language = val;
            else if (key === 'security.password.minLength') security.value.password.minLength = Number(val);
            else if (key === 'security.password.requireComplexity') security.value.password.requireComplexity = String(val) === 'true';
            else if (key === 'security.password.expiryDays') security.value.password.expiryDays = Number(val);
            else if (key === 'security.login.maxAttempts') security.value.login.maxAttempts = Number(val);
            else if (key === 'security.login.lockoutMinutes') security.value.login.lockoutMinutes = Number(val);
            else if (key === 'security.session.timeout') security.value.session.timeout = Number(val);
            else if (key === 'security.session.concurrentSessions') security.value.session.concurrentSessions = Number(val);
            else if (key === 'email.host') email.value.host = val;
            else if (key === 'email.port') email.value.port = Number(val);
            else if (key === 'email.username') email.value.username = val;
            else if (key === 'email.password') email.value.password = val;
            else if (key === 'email.fromAddress') email.value.fromAddress = val;
            else if (key === 'integration.sso.enabled') integrations.value.sso.enabled = String(val) === 'true';
            else if (key === 'integration.ldap.url') integrations.value.ldap.url = val;
            else if (key === 'integration.ldap.baseDn') integrations.value.ldap.baseDn = val;
            else if (key === 'integration.ldap.bindDn') integrations.value.ldap.bindDn = val;
            else if (key === 'integration.ldap.bindPassword') integrations.value.ldap.bindPassword = val;
            else if (key === 'integration.oauth.provider') integrations.value.oauth.provider = val;
            else if (key === 'integration.oauth.clientId') integrations.value.oauth.clientId = val;
            else if (key === 'integration.oauth.clientSecret') integrations.value.oauth.clientSecret = val;
            else if (key === 'integration.oauth.redirectUrl') integrations.value.oauth.redirectUrl = val;
        });
    } catch (err) {
        console.error('Failed to load configs:', err);
    } finally {
        loading.value = false;
    }
}

async function handleSave(key, value) {
    saving.value = true;
    try {
        await updateConfig(key, value);
        toast.add({ severity: 'success', summary: t('admin.saved'), detail: t('admin.configUpdated', { key }), life: 3000 });
    } catch (err) {
        console.error('Failed to save config:', err);
        toast.add({ severity: 'error', summary: t('admin.failed'), detail: err?.response?.data?.message || t('admin.saveFailedMsg'), life: 3000 });
    } finally {
        saving.value = false;
    }
}

function handleUploadLogo(event) {
    const file = event.files?.[0];
    if (!file) return;
    uploadLogo(file)
        .then(() => {
            toast.add({ severity: 'success', summary: t('admin.uploaded'), detail: t('admin.logoUploaded'), life: 3000 });
        })
        .catch((err) => {
            console.error('Failed to upload logo:', err);
            toast.add({ severity: 'error', summary: t('admin.failed'), detail: t('admin.uploadFailedMsg'), life: 3000 });
        });
}

async function handleTestEmail() {
    testingEmail.value = true;
    try {
        await testEmail(email.value);
        toast.add({ severity: 'success', summary: t('admin.emailTest'), detail: t('admin.testEmailSent'), life: 3000 });
    } catch (err) {
        console.error('Failed to test email:', err);
        toast.add({ severity: 'error', summary: t('admin.failed'), detail: err?.response?.data?.message || t('admin.testEmailFailed'), life: 3000 });
    } finally {
        testingEmail.value = false;
    }
}

async function saveGeneral() {
    await handleSave('system.name', general.value.systemName);
    await handleSave('system.theme', general.value.theme);
    await handleSave('system.language', general.value.language);
}

async function saveSecurity() {
    await handleSave('security.password.minLength', String(security.value.password.minLength));
    await handleSave('security.password.requireComplexity', String(security.value.password.requireComplexity));
    await handleSave('security.password.expiryDays', String(security.value.password.expiryDays));
    await handleSave('security.login.maxAttempts', String(security.value.login.maxAttempts));
    await handleSave('security.login.lockoutMinutes', String(security.value.login.lockoutMinutes));
    await handleSave('security.session.timeout', String(security.value.session.timeout));
    await handleSave('security.session.concurrentSessions', String(security.value.session.concurrentSessions));
}

async function saveEmail() {
    await handleSave('email.host', email.value.host);
    await handleSave('email.port', String(email.value.port));
    await handleSave('email.username', email.value.username);
    await handleSave('email.password', email.value.password);
    await handleSave('email.fromAddress', email.value.fromAddress);
}

async function saveIntegrations() {
    await handleSave('integration.sso.enabled', String(integrations.value.sso.enabled));
    await handleSave('integration.ldap.url', integrations.value.ldap.url);
    await handleSave('integration.ldap.baseDn', integrations.value.ldap.baseDn);
    await handleSave('integration.ldap.bindDn', integrations.value.ldap.bindDn);
    await handleSave('integration.ldap.bindPassword', integrations.value.ldap.bindPassword);
    await handleSave('integration.oauth.provider', integrations.value.oauth.provider);
    await handleSave('integration.oauth.clientId', integrations.value.oauth.clientId);
    await handleSave('integration.oauth.clientSecret', integrations.value.oauth.clientSecret);
    await handleSave('integration.oauth.redirectUrl', integrations.value.oauth.redirectUrl);
}
</script>

<template>
    <div class="config-page p-4">
        <span class="text-xl font-semibold block mb-3">{{ t('admin.systemConfiguration') || t('admin.title') }}</span>

        <TabView>
            <TabPanel :header="t('admin.tabGeneral')">
                <div class="grid formgrid p-fluid">
                    <div class="field col-12 md:col-6">
                        <label>{{ t('admin.systemName') }}</label>
                        <InputText v-model="general.systemName" />
                    </div>
                    <div class="field col-12 md:col-6">
                        <label>{{ t('admin.logo') }}</label>
                        <FileUpload mode="basic" :chooseLabel="t('admin.uploadLogo')" accept="image/*" :maxFileSize="2000000" @upload="handleUploadLogo" />
                    </div>
                    <div class="field col-12 md:col-6">
                        <label>{{ t('admin.theme') }}</label>
                        <SelectButton v-model="general.theme" :options="themes" />
                    </div>
                    <div class="field col-12 md:col-6">
                        <label>{{ t('admin.language') }}</label>
                        <Dropdown v-model="general.language" :options="languages" class="w-full" />
                    </div>
                </div>
                <div class="flex justify-content-end mt-4">
                    <Button :label="t('admin.saveGeneral')" icon="pi pi-save" severity="primary" :loading="saving" @click="saveGeneral" />
                </div>
            </TabPanel>

            <TabPanel :header="t('admin.tabSecurity')">
                <Card class="mb-3">
                    <template #title>{{ t('admin.passwordPolicy') }}</template>
                    <template #content>
                        <div class="grid formgrid p-fluid">
                            <div class="field col-12 md:col-4">
                                <label>{{ t('admin.minLength') }}</label>
                                <InputNumber v-model="security.password.minLength" :min="4" :max="64" />
                            </div>
                            <div class="field col-12 md:col-4 flex items-center gap-2">
                                <InputSwitch v-model="security.password.requireComplexity" />
                                <label>{{ t('admin.requireComplexity') }}</label>
                            </div>
                            <div class="field col-12 md:col-4">
                                <label>{{ t('admin.expiryDays') }}</label>
                                <InputNumber v-model="security.password.expiryDays" :min="0" :max="365" />
                            </div>
                        </div>
                    </template>
                </Card>

                <Card class="mb-3">
                    <template #title>{{ t('admin.loginPolicy') }}</template>
                    <template #content>
                        <div class="grid formgrid p-fluid">
                            <div class="field col-12 md:col-6">
                                <label>{{ t('admin.maxLoginAttempts') }}</label>
                                <InputNumber v-model="security.login.maxAttempts" :min="1" :max="10" />
                            </div>
                            <div class="field col-12 md:col-6">
                                <label>{{ t('admin.lockoutDuration') }}</label>
                                <InputNumber v-model="security.login.lockoutMinutes" :min="1" :max="1440" />
                            </div>
                        </div>
                    </template>
                </Card>

                <Card>
                    <template #title>{{ t('admin.sessionMgmt') }}</template>
                    <template #content>
                        <div class="grid formgrid p-fluid">
                            <div class="field col-12 md:col-6">
                                <label>{{ t('admin.sessionTimeout') }}</label>
                                <InputNumber v-model="security.session.timeout" :min="1" :max="1440" />
                            </div>
                            <div class="field col-12 md:col-6">
                                <label>{{ t('admin.concurrentSessions') }}</label>
                                <InputNumber v-model="security.session.concurrentSessions" :min="1" :max="10" />
                            </div>
                        </div>
                    </template>
                </Card>
                <div class="flex justify-content-end mt-4">
                    <Button :label="t('admin.saveSecurity')" icon="pi pi-save" severity="primary" :loading="saving" @click="saveSecurity" />
                </div>
            </TabPanel>

            <TabPanel :header="t('admin.tabEmail')">
                <Card>
                    <template #content>
                        <div class="grid formgrid p-fluid">
                            <div class="field col-12 md:col-6">
                                <label>{{ t('admin.smtpHost') }}</label>
                                <InputText v-model="email.host" />
                            </div>
                            <div class="field col-12 md:col-6">
                                <label>{{ t('admin.smtpPort') }}</label>
                                <InputNumber v-model="email.port" />
                            </div>
                            <div class="field col-12 md:col-6">
                                <label>{{ t('admin.username') }}</label>
                                <InputText v-model="email.username" />
                            </div>
                            <div class="field col-12 md:col-6">
                                <label>{{ t('admin.password') }}</label>
                                <Password v-model="email.password" :feedback="false" />
                            </div>
                            <div class="field col-12 md:col-6">
                                <label>{{ t('admin.fromAddress') }}</label>
                                <InputText v-model="email.fromAddress" />
                            </div>
                            <div class="field col-12 col-6 flex align-items-end">
                                <Button :label="t('admin.testEmail')" icon="pi pi-envelope" severity="secondary" :loading="testingEmail" @click="handleTestEmail" />
                            </div>
                        </div>
                    </template>
                </Card>
                <div class="flex justify-content-end mt-4">
                    <Button :label="t('admin.saveEmail')" icon="pi pi-save" severity="primary" :loading="saving" @click="saveEmail" />
                </div>
            </TabPanel>

            <TabPanel :header="t('admin.tabIntegrations')">
                <Card class="mb-3">
                    <template #title>{{ t('admin.sso') }}</template>
                    <template #content>
                        <div class="flex items-center gap-2">
                            <InputSwitch v-model="integrations.sso.enabled" />
                            <label>{{ t('admin.enableSso') }}</label>
                        </div>
                    </template>
                </Card>

                <Card class="mb-3">
                    <template #title>{{ t('admin.ldap') }}</template>
                    <template #content>
                        <div class="grid formgrid p-fluid">
                            <div class="field col-12 md:col-6">
                                <label>{{ t('admin.ldapUrl') }}</label>
                                <InputText v-model="integrations.ldap.url" />
                            </div>
                            <div class="field col-12 md:col-6">
                                <label>{{ t('admin.baseDn') }}</label>
                                <InputText v-model="integrations.ldap.baseDn" />
                            </div>
                            <div class="field col-12 md:col-6">
                                <label>{{ t('admin.bindDn') }}</label>
                                <InputText v-model="integrations.ldap.bindDn" />
                            </div>
                            <div class="field col-12 md:col-6">
                                <label>{{ t('admin.bindPassword') }}</label>
                                <Password v-model="integrations.ldap.bindPassword" :feedback="false" />
                            </div>
                        </div>
                    </template>
                </Card>

                <Card>
                    <template #title>{{ t('admin.oauth') }}</template>
                    <template #content>
                        <div class="grid formgrid p-fluid">
                            <div class="field col-12 md:col-6">
                                <label>{{ t('admin.provider') }}</label>
                                <Dropdown v-model="integrations.oauth.provider" :options="['Google', 'GitHub', 'Azure AD', 'Okta']" class="w-full" />
                            </div>
                            <div class="field col-12 md:col-6">
                                <label>{{ t('admin.clientId') }}</label>
                                <InputText v-model="integrations.oauth.clientId" />
                            </div>
                            <div class="field col-12 md:col-6">
                                <label>{{ t('admin.clientSecret') }}</label>
                                <Password v-model="integrations.oauth.clientSecret" :feedback="false" />
                            </div>
                            <div class="field col-12 md:col-6">
                                <label>{{ t('admin.redirectUrl') }}</label>
                                <InputText v-model="integrations.oauth.redirectUrl" />
                            </div>
                        </div>
                    </template>
                </Card>
                <div class="flex justify-content-end mt-4">
                    <Button :label="t('admin.saveIntegrations')" icon="pi pi-save" severity="primary" :loading="saving" @click="saveIntegrations" />
                </div>
            </TabPanel>
        </TabView>
    </div>
</template>

<style lang="scss" scoped>
.config-page {
    min-height: 100%;
}
</style>
