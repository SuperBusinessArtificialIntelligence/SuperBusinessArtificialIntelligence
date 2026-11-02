<script setup>
import { useRoute } from 'vue-router';
import DashboardRuntime from '@/components/DashboardRuntime.vue';

const route = useRoute();
</script>

<template>
    <div class="card p-2 md:p-4">
        <DashboardRuntime mode="view" :dashboard-id="route.params.id" />
    </div>
</template>
