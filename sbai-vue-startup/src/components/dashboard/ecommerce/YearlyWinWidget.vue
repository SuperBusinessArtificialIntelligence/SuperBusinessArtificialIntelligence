<script setup>
import { CustomerService } from '@/service/CustomerService';
import { onMounted, ref } from 'vue';

const selectedOrderYear = ref(null);
const selectedCustomers = ref(null);

const customersTable = ref(null);
const customersTable1 = ref(null);
const customersTable2 = ref(null);

const orderYear = ref([
    { name: '2025', code: '0' },
    { name: '2024', code: '1' }
]);

const recentSales = (event) => {
    if (event.value.code === '0') {
        customersTable.value = customersTable1.value;
    } else {
        customersTable.value = customersTable2.value;
    }
};

function formatDate(value) {
    return value.toLocaleDateString('en-US', {
        day: '2-digit',
        month: '2-digit',
        year: 'numeric'
    });
}

function formatCurrency(value) {
    return value.toLocaleString('en-US', { style: 'currency', currency: 'USD' });
}

onMounted(() => {
    CustomerService.getCustomersLarge().then((data) => {
        customersTable.value = data;
        customersTable1.value = data;
        customersTable2.value = [...data].reverse();

        customersTable.value.forEach((customer) => (customer.date = new Date(customer.date)));
        customersTable1.value.forEach((customer) => (customer.date = new Date(customer.date)));
        customersTable2.value.forEach((customer) => (customer.date = new Date(customer.date)));
    });

    selectedOrderYear.value = orderYear.value[0];
});
</script>

<template>
    <div class="card widget-table">
        <div class="card-header">
            <span>Customers</span>
            <Select :options="orderYear" v-model="selectedOrderYear" optionLabel="name" @change="recentSales($event)"></Select>
        </div>
        <DataTable ref="dt" :value="customersTable" :selection="selectedCustomers" dataKey="id" :rowHover="true" :rows="10" :paginator="true">
            <Column field="agent" header="Agent" sortable style="min-width: 14rem">
                <template #body="{ data }">
                    <img :alt="data.representative.name" :src="'/demo/images/avatar/' + data.representative.image" width="24" class="inline-block mr-2" style="vertical-align: middle" />
                    <span class="image-text">{{ data.representative.name }}</span>
                </template></Column
            >
            <Column field="country.name" header="Country" sortable style="min-width: 10rem">
                <template #body="{ data }">
                    <span class="ml-2" style="vertical-align: middle">{{ data.country.name }}</span>
                </template>
            </Column>
            <Column field="date" header="Date" sortable>
                <template #body="{ data }">
                    {{ formatDate(data.date) }}
                </template></Column
            >
            <Column field="balance" header="Balance" sortable>
                <template #body="{ data }">
                    {{ formatCurrency(data.balance) }}
                </template>
            </Column>
            <Column headerStyle="width: 9em" bodyStyle="text-align: center">
                <template #body>
                    <Button text icon="pi pi-copy" class="!w-6 !h-6 mr-2"></Button>
                    <Button text icon="pi pi-pencil" class="!w-6 !h-6 mr-2"></Button>
                    <Button text icon="pi pi-ellipsis-h" class="!w-6 !h-6"></Button>
                </template>
            </Column>
        </DataTable>
    </div>
</template>
