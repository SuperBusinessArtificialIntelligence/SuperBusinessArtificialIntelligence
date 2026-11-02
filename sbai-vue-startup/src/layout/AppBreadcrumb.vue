<script setup>
import { useLayout } from '@/layout/composables/layout';
import { ref, watch, computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { t } from '@/i18n';

const route = useRoute();
const router = useRouter();
const { layoutState } = useLayout();

const breadcrumbRoutes = ref([]);
const searchInput = ref(null);
const searchActive = ref(false);
const searchQuery = ref('');
const searchResults = ref([]);

function setBreadcrumbRoutes() {
    if (route.meta.breadcrumb) {
        breadcrumbRoutes.value = route.meta.breadcrumb;

        return;
    }

    breadcrumbRoutes.value = route.fullPath
        .split('/')
        .filter((item) => item !== '')
        .filter((item) => isNaN(Number(item)))
        .map((item) => item.charAt(0).toUpperCase() + item.slice(1));
}

function activateSearch() {
    searchActive.value = true;
    setTimeout(() => {
        searchInput.value?.$el?.querySelector('input')?.focus();
    }, 100);
}
function deactivateSearch() {
    searchActive.value = false;
    searchQuery.value = '';
    searchResults.value = [];
}

function onSidebarButtonClick() {
    layoutState.rightMenuVisible = true;
}

function collectRoutes(routes, parentPath) {
    const items = [];
    for (const r of routes) {
        const fullPath = parentPath ? `${parentPath}/${r.path}`.replace(/\/+/g, '/') : r.path;
        if (r.name) {
            const breadcrumb = r.meta?.breadcrumb;
            const label = breadcrumb ? breadcrumb[breadcrumb.length - 1] : r.name;
            items.push({ name: r.name, path: fullPath, label });
        }
        if (r.children) {
            items.push(...collectRoutes(r.children, fullPath));
        }
    }
    return items;
}

const flatRoutes = computed(() => {
    return collectRoutes(router.options.routes, '');
});

function onSearch() {
    const q = searchQuery.value.trim().toLowerCase();
    if (!q) {
        searchResults.value = [];
        return;
    }
    searchResults.value = flatRoutes.value.filter((r) => r.label.toLowerCase().includes(q) || r.name.toLowerCase().includes(q)).slice(0, 10);
}

function navigateTo(path) {
    router.push(path);
    deactivateSearch();
}

function onSearchBlur() {
    setTimeout(() => {
        deactivateSearch();
    }, 200);
}

watch(
    route,
    () => {
        setBreadcrumbRoutes();
    },
    { immediate: true }
);
</script>

<template>
    <div class="layout-breadcrumb flex items-center relative h-12">
        <nav>
            <ol class="relative z-20">
                <template v-for="(breadcrumbRoute, i) in breadcrumbRoutes" :key="breadcrumbRoute">
                    <li>{{ breadcrumbRoute }}</li>
                    <li v-if="i !== breadcrumbRoutes.length - 1" class="layout-breadcrumb-chevron">/</li>
                </template>
            </ol>
        </nav>
        <ul class="breadcrumb-menu flex items-center justify-end lg:hidden absolute right-0 top-0 z-40 h-12 w-screen">
            <li class="w-full m-0 ml-4">
                <div class="breadcrumb-search flex justify-end relative" :class="{ 'breadcrumb-search-active': searchActive }">
                    <Button icon="pi pi-search" class="breadcrumb-searchbutton text-surface-500 dark:text-surface-400 flex-shrink-0" type="button" severity="secondary" text rounded @click="activateSearch"></Button>
                    <div class="search-input-wrapper">
                        <InputText ref="searchInput" v-model="searchQuery" type="text" :placeholder="t('topbar.search')" @blur="onSearchBlur" @input="onSearch" @keydown.escape="deactivateSearch" />
                    </div>
                    <ul v-if="searchResults.length > 0" class="absolute top-full right-0 mt-1 w-80 bg-white dark:bg-surface-900 border border-surface-200 dark:border-surface-700 rounded-lg shadow-lg z-50 max-h-80 overflow-y-auto list-none p-0 m-0">
                        <li
                            v-for="item in searchResults"
                            :key="item.path"
                            class="px-4 py-3 cursor-pointer hover:bg-surface-100 dark:hover:bg-surface-800 flex items-center gap-2 border-b border-surface-100 dark:border-surface-800 last:border-none"
                            @mousedown.prevent="navigateTo(item.path)"
                        >
                            <i class="pi pi-arrow-right text-xs text-surface-400"></i>
                            <div>
                                <div class="font-medium text-sm text-surface-900 dark:text-surface-0">{{ item.label }}</div>
                                <div class="text-xs text-surface-500">{{ item.path }}</div>
                            </div>
                        </li>
                    </ul>
                </div>
            </li>
            <li class="right-panel-button relative">
                <Button type="button" :label="t('topbar.today')" style="width: 6.7rem" icon="pi pi-bookmark" class="layout-rightmenu-button !hidden md:!inline-flex font-normal" @click="onSidebarButtonClick()"></Button>
                <Button type="button" style="width: 3.286rem" icon="pi pi-bookmark" class="layout-rightmenu-button !block md:!hidden font-normal" @click="onSidebarButtonClick()"></Button>
            </li>
        </ul>
    </div>
</template>
