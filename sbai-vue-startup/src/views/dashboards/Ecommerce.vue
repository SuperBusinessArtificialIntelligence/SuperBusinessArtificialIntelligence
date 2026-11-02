<script setup>
import CountryDistributionsWidget from '@/components/dashboard/ecommerce/CountryDistributionsWidget.vue';
import MonthtlyRevenueWidget from '@/components/dashboard/ecommerce/MonthtlyRevenueWidget.vue';
import StatsWidget from '@/components/dashboard/ecommerce/StatsWidget.vue';
import TopCustomersWidget from '@/components/dashboard/ecommerce/TopCustomersWidget.vue';
import TransactionHistoryWidget from '@/components/dashboard/ecommerce/TransactionHistoryWidget.vue';
import UniqueVisitorWidget from '@/components/dashboard/ecommerce/UniqueVisitorWidget.vue';
import WeekklyNewCustomersWidget from '@/components/dashboard/ecommerce/WeekklyNewCustomersWidget.vue';
import WeeklyTargetWidget from '@/components/dashboard/ecommerce/WeeklyTargetWidget.vue';
import YearlyWinWidget from '@/components/dashboard/ecommerce/YearlyWinWidget.vue';
</script>

<template>
    <div class="grid grid-cols-12 gap-8">
        <StatsWidget />

        <div class="col-span-12 md:col-span-8">
            <UniqueVisitorWidget />
        </div>

        <div class="col-span-12 md:col-span-4">
            <TransactionHistoryWidget />
        </div>

        <div class="col-span-12 md:col-span-4">
            <CountryDistributionsWidget />
        </div>

        <div class="col-span-12 md:col-span-8">
            <MonthtlyRevenueWidget />
        </div>

        <div class="col-span-12">
            <YearlyWinWidget />
        </div>

        <div class="col-span-12 lg:col-span-8">
            <WeekklyNewCustomersWidget />
        </div>

        <div class="col-span-12 lg:col-span-4">
            <WeeklyTargetWidget />
        </div>

        <div class="col-span-12 widget-customer-carousel">
            <TopCustomersWidget />
        </div>
    </div>
</template>
