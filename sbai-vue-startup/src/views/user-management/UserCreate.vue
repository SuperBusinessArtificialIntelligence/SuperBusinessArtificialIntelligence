<script setup>
import { ref } from 'vue';
import { t } from '@/i18n';

const countries = ref([
    { name: 'Australia', code: 'AU' },
    { name: 'Brazil', code: 'BR' },
    { name: 'China', code: 'CN' },
    { name: 'Egypt', code: 'EG' },
    { name: 'France', code: 'FR' },
    { name: 'Germany', code: 'DE' },
    { name: 'India', code: 'IN' },
    { name: 'Japan', code: 'JP' },
    { name: 'Spain', code: 'ES' },
    { name: 'United States', code: 'US' }
]);
const selectedCountry = ref(null);
</script>

<template>
    <div class="card">
        <span class="text-surface-900 dark:text-surface-0 text-xl font-bold mb-6 block">{{ t('pages.createUser') }}</span>
        <div class="grid grid-cols-12 gap-4">
            <div class="col-span-12 lg:col-span-2">
                <div class="text-surface-900 dark:text-surface-0 font-medium text-xl mb-4">{{ t('pages.profile') }}</div>
                <p class="m-0 p-0 text-surface-600 dark:text-surface-200 leading-normal mr-4">{{ t('pages.profileHint') }}</p>
            </div>
            <div class="col-span-12 lg:col-span-10">
                <div class="grid grid-cols-12 gap-4">
                    <div class="mb-6 col-span-12">
                        <label for="nickname" class="font-medium text-surface-900 dark:text-surface-0"> {{ t('pages.nickname') }} </label>
                        <InputText id="nickname" type="text" fluid />
                    </div>
                    <div class="mb-6 col-span-12 flex flex-col items-start">
                        <label for="avatar" class="font-medium text-surface-900 dark:text-surface-0"> {{ t('pages.avatar') }} </label>
                        <FileUpload mode="basic" name="avatar" customUpload accept="image/*" :maxFileSize="1000000" :chooseLabel="t('pages.uploadImage')" class="p-button-outlined p-button-plain w-unset"></FileUpload>
                    </div>
                    <div class="mb-6 col-span-12">
                        <label for="bio" class="font-medium text-surface-900 dark:text-surface-0"> {{ t('pages.bio') }} </label>
                        <Textarea id="bio" type="text" :rows="5" autoResize fluid></Textarea>
                    </div>
                    <div class="mb-6 col-span-12 md:col-span-6">
                        <label for="email" class="font-medium text-surface-900 dark:text-surface-0"> {{ t('pages.email') }} </label>
                        <InputText id="email" type="text" fluid />
                    </div>
                    <div class="mb-6 col-span-12 md:col-span-6">
                        <label for="country" class="font-medium text-surface-900 dark:text-surface-0"> {{ t('pages.country') }} </label>
                        <Select v-model="selectedCountry" :options="countries" optionLabel="name" filter fluid :placeholder="t('pages.selectCountry')" showClear>
                            <template #value="slotProps">
                                <div class="flex items-center" v-if="slotProps.value">
                                    <span :class="`mr-2 flag flag-${selectedCountry.code.toLowerCase()}`" style="width: 18px; height: 12px" />
                                    <div>{{ slotProps.value.name }}</div>
                                </div>
                                <span v-else>
                                    {{ slotProps.placeholder }}
                                </span>
                            </template>
                            <template #option="slotProps">
                                <div class="flex items-center">
                                    <span :class="`mr-2 flag flag-${slotProps.option.code.toLowerCase()}`" style="width: 18px; height: 12px" />
                                    <div>{{ slotProps.option.name }}</div>
                                </div>
                            </template>
                        </Select>
                    </div>
                    <div class="mb-6 col-span-12 md:col-span-6">
                        <label for="city" class="font-medium text-surface-900 dark:text-surface-0"> {{ t('pages.city') }} </label>
                        <InputText id="city" type="text" fluid />
                    </div>
                    <div class="mb-6 col-span-12 md:col-span-6">
                        <label for="state" class="font-medium text-surface-900 dark:text-surface-0"> {{ t('pages.state') }} </label>
                        <InputText id="state" type="text" fluid />
                    </div>
                    <div class="mb-6 col-span-12">
                        <label for="website" class="font-medium text-surface-900 dark:text-surface-0"> {{ t('pages.website') }} </label>
                        <InputGroup>
                            <InputGroupAddon> www </InputGroupAddon>
                            <InputText id="website" type="text" fluid />
                        </InputGroup>
                    </div>
                    <div class="col-span-12">
                        <Button :label="t('pages.createUser')" class="w-auto mt-4"></Button>
                    </div>
                </div>
            </div>
        </div>
    </div>
</template>
