<script setup>
import { ref, onMounted } from 'vue';
import { useToast } from 'primevue/usetoast';
import { getConfigs, updateConfig } from '@/api/system';
import { getSsoStatus, testLdap, testOauth, testSaml, getSamlMetadataUrl, getOauthorizeUrl } from '@/api/sso';
import { t } from '@/i18n';

const toast = useToast();

const loading = ref(false);
const status = ref({});

const saml = ref({
    entityId: 'https://app.example.com/saml/metadata',
    ssoUrl: 'https://idp.example.com/saml/sso',
    certificate: '',
    nameIdFormat: 'urn:oasis:names:tc:SAML:1.1:nameid-format:emailAddress'
});

const oauth = ref({
    authorizationUrl: '',
    tokenUrl: '',
    userinfoUrl: '',
    clientId: '',
    clientSecret: '',
    scope: 'openid profile email',
    redirectUri: ''
});

const ldap = ref({
    enabled: false,
    url: '',
    baseDn: '',
    userDnPattern: 'uid={0},ou=people',
    bindDn: '',
    bindPassword: ''
});

const testResult = ref(null);
const testingLogin = ref(false);

onMounted(async () => {
    await loadSsoConfigs();
    try {
        const res = await getSsoStatus();
        status.value = res.data || {};
    } catch (e) {
        console.error('Failed to load SSO status:', e);
    }
});

async function loadSsoConfigs() {
    loading.value = true;
    try {
        const res = await getConfigs();
        const configs = res.data || [];
        configs.forEach((cfg) => {
            const key = cfg.key || cfg.configKey;
            const val = cfg.value;
            if (typeof key !== 'string') return;
            if (key === 'saml.entityId') saml.value.entityId = val;
            else if (key === 'saml.ssoUrl') saml.value.ssoUrl = val;
            else if (key === 'saml.certificate') saml.value.certificate = val;
            else if (key === 'saml.nameIdFormat') saml.value.nameIdFormat = val;
            else if (key === 'oauth.authorizationUrl') oauth.value.authorizationUrl = val;
            else if (key === 'oauth.tokenUrl') oauth.value.tokenUrl = val;
            else if (key === 'oauth.userinfoUrl') oauth.value.userinfoUrl = val;
            else if (key === 'oauth.clientId') oauth.value.clientId = val;
            else if (key === 'oauth.clientSecret') oauth.value.clientSecret = val;
            else if (key === 'oauth.scope') oauth.value.scope = val;
            else if (key === 'oauth.redirectUri') oauth.value.redirectUri = val;
            else if (key === 'ldap.enabled') ldap.value.enabled = String(val) === 'true';
            else if (key === 'ldap.url') ldap.value.url = val;
            else if (key === 'ldap.baseDn') ldap.value.baseDn = val;
            else if (key === 'ldap.userDnPattern') ldap.value.userDnPattern = val;
        });
    } catch (err) {
        console.error('Failed to load SSO configs:', err);
    } finally {
        loading.value = false;
    }
}

async function handleTestLogin() {
    testResult.value = null;
    testingLogin.value = true;
    try {
        const [samlTest, oauthTest] = await Promise.all([testSaml(), testOauth()]);
        const ok = !!(samlTest.data?.ok || oauthTest.data?.ok);
        testResult.value = {
            status: ok ? 'Success' : 'Failed',
            message: t('admin.ssoValidated'),
            detail: `SAML: ${samlTest.data?.message || '-'} | OAuth: ${oauthTest.data?.message || '-'}`
        };
        toast.add({
            severity: ok ? 'success' : 'error',
            summary: ok ? t('admin.testPassed') : t('admin.testFailed'),
            detail: t('admin.ssoValid'),
            life: 3000
        });
    } catch (err) {
        console.error('SSO test failed:', err);
        testResult.value = {
            status: 'Failed',
            message: t('admin.ssoValidationFailedMsg'),
            detail: err.message || 'Unknown error'
        };
        toast.add({ severity: 'error', summary: t('admin.testFailed'), detail: err?.response?.data?.message || t('admin.ssoValidationFailedMsg'), life: 3000 });
    } finally {
        testingLogin.value = false;
    }
}

async function handleTestLdap() {
    try {
        const res = await testLdap({
            url: ldap.value.url,
            baseDn: ldap.value.baseDn,
            bindDn: ldap.value.bindDn,
            bindPassword: ldap.value.bindPassword
        });
        const ok = !!res.data?.ok;
        toast.add({
            severity: ok ? 'success' : 'error',
            summary: ok ? t('admin.testPassed') : t('admin.testFailed'),
            detail: res.data?.message || 'LDAP test',
            life: 4000
        });
    } catch (err) {
        toast.add({ severity: 'error', summary: t('admin.testFailed'), detail: err?.response?.data?.message || 'LDAP test failed', life: 4000 });
    }
}

async function handleOauthAuthorize() {
    try {
        await Promise.all([
            updateConfig('oauth.authorizationUrl', oauth.value.authorizationUrl),
            updateConfig('oauth.tokenUrl', oauth.value.tokenUrl),
            updateConfig('oauth.userinfoUrl', oauth.value.userinfoUrl || ''),
            updateConfig('oauth.clientId', oauth.value.clientId),
            updateConfig('oauth.clientSecret', oauth.value.clientSecret),
            updateConfig('oauth.scope', oauth.value.scope),
            updateConfig('oauth.redirectUri', oauth.value.redirectUri)
        ]);
        const res = await getOauthorizeUrl();
        const url = res.data?.authorizeUrl;
        if (url) {
            window.open(url, '_blank');
        }
    } catch (err) {
        toast.add({ severity: 'error', summary: t('admin.failed'), detail: err?.response?.data?.message || 'OAuth authorize failed', life: 4000 });
    }
}

async function handleDownloadMetadata() {
    try {
        const meta = await getSamlMetadataUrl();
        const xml = typeof meta === 'string' ? meta : meta?.data || meta;
        const blob = new Blob([xml], { type: 'application/xml' });
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = 'saml-metadata.xml';
        a.click();
        window.URL.revokeObjectURL(url);
        toast.add({ severity: 'success', summary: t('admin.downloaded'), detail: t('admin.metadataDownloaded'), life: 3000 });
    } catch (err) {
        console.error('Failed to download metadata:', err);
        toast.add({ severity: 'error', summary: t('admin.failed'), detail: t('admin.metadataGenerateFailed'), life: 3000 });
    }
}

async function saveSAML() {
    try {
        await Promise.all([updateConfig('saml.entityId', saml.value.entityId), updateConfig('saml.ssoUrl', saml.value.ssoUrl), updateConfig('saml.certificate', saml.value.certificate), updateConfig('saml.nameIdFormat', saml.value.nameIdFormat)]);
        toast.add({ severity: 'success', summary: t('admin.saved'), detail: t('admin.samlSaved'), life: 3000 });
    } catch (err) {
        console.error('Failed to save SAML config:', err);
        toast.add({ severity: 'error', summary: t('admin.failed'), detail: err?.response?.data?.message || t('admin.samlSaveFailed'), life: 3000 });
    }
}

async function saveOAuth() {
    try {
        await Promise.all([
            updateConfig('oauth.authorizationUrl', oauth.value.authorizationUrl),
            updateConfig('oauth.tokenUrl', oauth.value.tokenUrl),
            updateConfig('oauth.userinfoUrl', oauth.value.userinfoUrl || ''),
            updateConfig('oauth.clientId', oauth.value.clientId),
            updateConfig('oauth.clientSecret', oauth.value.clientSecret),
            updateConfig('oauth.scope', oauth.value.scope),
            updateConfig('oauth.redirectUri', oauth.value.redirectUri)
        ]);
        toast.add({ severity: 'success', summary: t('admin.saved'), detail: t('admin.oauthSaved'), life: 3000 });
    } catch (err) {
        console.error('Failed to save OAuth config:', err);
        toast.add({ severity: 'error', summary: t('admin.failed'), detail: err?.response?.data?.message || t('admin.oauthSaveFailed'), life: 3000 });
    }
}

async function saveLdap() {
    try {
        await Promise.all([updateConfig('ldap.enabled', String(ldap.value.enabled)), updateConfig('ldap.url', ldap.value.url), updateConfig('ldap.baseDn', ldap.value.baseDn), updateConfig('ldap.userDnPattern', ldap.value.userDnPattern)]);
        toast.add({ severity: 'success', summary: t('admin.saved'), detail: 'LDAP 已保存', life: 3000 });
    } catch (err) {
        toast.add({ severity: 'error', summary: t('admin.failed'), detail: err?.response?.data?.message || 'LDAP 保存失败', life: 3000 });
    }
}
</script>

<template>
    <div class="sso-page p-4">
        <span class="text-xl font-semibold block mb-3">{{ t('admin.ssoConfig') }}</span>

        <TabView>
            <TabPanel :header="t('admin.tabSAML')">
                <div class="grid formgrid p-fluid">
                    <div class="field col-12 md:col-6">
                        <label>{{ t('admin.entityId') }}</label>
                        <InputText v-model="saml.entityId" />
                    </div>
                    <div class="field col-12 md:col-6">
                        <label>{{ t('admin.ssoUrl') }}</label>
                        <InputText v-model="saml.ssoUrl" />
                    </div>
                    <div class="field col-12">
                        <label>{{ t('admin.x509Cert') }}</label>
                        <InputTextarea v-model="saml.certificate" rows="6" class="w-full" />
                    </div>
                    <div class="field col-12 md:col-6">
                        <label>{{ t('admin.nameIdFormat') }}</label>
                        <Dropdown
                            v-model="saml.nameIdFormat"
                            :options="['urn:oasis:names:tc:SAML:1.1:nameid-format:emailAddress', 'urn:oasis:names:tc:SAML:2.0:nameid-format:persistent', 'urn:oasis:names:tc:SAML:2.0:nameid-format:transient']"
                            class="w-full"
                        />
                    </div>
                    <div class="field col-12 flex gap-2">
                        <Button :label="t('admin.downloadMetadata')" icon="pi pi-download" severity="secondary" @click="handleDownloadMetadata" />
                        <Button :label="t('admin.saveSaml')" icon="pi pi-save" severity="primary" @click="saveSAML" />
                    </div>
                </div>
            </TabPanel>

            <TabPanel :header="t('admin.tabOAuth')">
                <div class="grid formgrid p-fluid">
                    <div class="field col-12 md:col-6">
                        <label>{{ t('admin.authorizationUrl') }}</label>
                        <InputText v-model="oauth.authorizationUrl" />
                    </div>
                    <div class="field col-12 md:col-6">
                        <label>{{ t('admin.tokenUrl') }}</label>
                        <InputText v-model="oauth.tokenUrl" />
                    </div>
                    <div class="field col-12 md:col-6">
                        <label>{{ t('admin.clientId') }}</label>
                        <InputText v-model="oauth.clientId" />
                    </div>
                    <div class="field col-12 md:col-6">
                        <label>{{ t('admin.clientSecret') }}</label>
                        <InputText v-model="oauth.clientSecret" />
                    </div>
                    <div class="field col-12 md:col-6">
                        <label>{{ t('admin.scope') }}</label>
                        <InputText v-model="oauth.scope" />
                    </div>
                    <div class="field col-12 md:col-6">
                        <label>{{ t('admin.redirectUri') }}</label>
                        <InputText v-model="oauth.redirectUri" />
                    </div>
                    <div class="field col-12 md:col-6">
                        <label>Userinfo URL</label>
                        <InputText v-model="oauth.userinfoUrl" placeholder="https://idp.example.com/oauth/userinfo" />
                    </div>
                    <div class="field col-12 flex gap-2">
                        <Button :label="t('admin.saveOauth')" icon="pi pi-save" severity="primary" @click="saveOAuth" />
                        <Button label="生成授权链接" icon="pi pi-external-link" severity="secondary" outlined @click="handleOauthAuthorize" />
                    </div>
                </div>
            </TabPanel>

            <TabPanel header="LDAP">
                <div class="grid formgrid p-fluid">
                    <div class="field col-12 md:col-6">
                        <label>启用 LDAP</label>
                        <InputSwitch v-model="ldap.enabled" />
                    </div>
                    <div class="field col-12 md:col-6">
                        <label>LDAP URL</label>
                        <InputText v-model="ldap.url" placeholder="ldap://ldap.local:389" />
                    </div>
                    <div class="field col-12 md:col-6">
                        <label>Base DN</label>
                        <InputText v-model="ldap.baseDn" placeholder="ou=people,dc=example,dc=com" />
                    </div>
                    <div class="field col-12 md:col-6">
                        <label>User DN Pattern</label>
                        <InputText v-model="ldap.userDnPattern" placeholder="uid={0},ou=people" />
                    </div>
                    <div class="field col-12 md:col-6">
                        <label>Bind DN（测试用）</label>
                        <InputText v-model="ldap.bindDn" />
                    </div>
                    <div class="field col-12 md:col-6">
                        <label>Bind Password（测试用，不落库）</label>
                        <Password v-model="ldap.bindPassword" :feedback="false" />
                    </div>
                    <div class="field col-12 flex gap-2">
                        <Button label="保存 LDAP" icon="pi pi-save" severity="primary" @click="saveLdap" />
                        <Button label="测试 Bind" icon="pi pi-plug" severity="secondary" outlined @click="handleTestLdap" />
                    </div>
                </div>
            </TabPanel>

            <TabPanel :header="t('admin.tabTest')">
                <Message severity="info" icon="pi pi-info-circle">{{ t('admin.testMessage') }}</Message>
                <Divider />
                <Button :label="t('admin.testLogin')" icon="pi pi-play" severity="primary" class="mb-3" :loading="testingLogin" @click="handleTestLogin" />
                <Card v-if="testResult">
                    <template #content>
                        <div class="flex items-center gap-2 mb-2">
                            <Tag :value="testResult.status" :severity="testResult.status === 'Success' ? 'success' : 'danger'" />
                            <span class="font-medium">{{ testResult.message }}</span>
                        </div>
                        <p v-if="testResult.detail" class="text-sm text-color-secondary">{{ testResult.detail }}</p>
                    </template>
                </Card>
            </TabPanel>
        </TabView>
    </div>
</template>

<style lang="scss" scoped>
.sso-page {
    min-height: 100%;
}
</style>
