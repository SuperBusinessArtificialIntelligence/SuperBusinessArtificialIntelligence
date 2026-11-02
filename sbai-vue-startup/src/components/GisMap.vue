<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue';
import L from 'leaflet';

defineProps({
    dataSourceId: { type: Number, default: null },
    height: { type: String, default: '500px' }
});

const mapContainer = ref(null);
let map = null;

const searchAddress = ref('');
const selectedOverlay = ref('scatter');
const overlays = [
    { label: 'Scatter', value: 'scatter' },
    { label: 'Heatmap', value: 'heatmap' },
    { label: 'Cluster', value: 'cluster' }
];

onMounted(() => {
    initMap();
});

onBeforeUnmount(() => {
    if (map) {
        map.remove();
        map = null;
    }
});

function initMap() {
    if (!mapContainer.value) return;

    map = L.map(mapContainer.value).setView([35.8617, 104.1954], 5);

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '&copy; OpenStreetMap contributors',
        maxZoom: 18
    }).addTo(map);

    L.layerGroup().addTo(map);
}

async function searchLocation() {
    if (!searchAddress.value.trim()) return;

    try {
        const response = await fetch('/api/v1/viz/geocoding', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ address: searchAddress.value })
        });
        const result = await response.json();

        if (result.code === 200 && result.data) {
            const { lat, lng } = result.data;
            map.setView([lat, lng], 12);
            L.marker([lat, lng]).addTo(map).bindPopup(searchAddress.value).openPopup();
        }
    } catch (error) {
        console.error('Geocoding failed:', error);
    }
}

function changeOverlay(value) {
    selectedOverlay.value = value;
}
</script>

<template>
    <div class="gis-map-wrapper">
        <div class="gis-map-toolbar">
            <input v-model="searchAddress" type="text" placeholder="Search address..." class="gis-map-search" @keyup.enter="searchLocation" />
            <button class="gis-map-btn" @click="searchLocation">Search</button>
            <select v-model="selectedOverlay" @change="changeOverlay" class="gis-map-select">
                <option v-for="o in overlays" :key="o.value" :value="o.value">{{ o.label }}</option>
            </select>
        </div>
        <div ref="mapContainer" class="gis-map-container" :style="{ height }"></div>
    </div>
</template>

<style scoped>
.gis-map-wrapper {
    width: 100%;
    border: 1px solid var(--surface-border);
    border-radius: 8px;
    overflow: hidden;
}

.gis-map-toolbar {
    display: flex;
    gap: 8px;
    padding: 8px 12px;
    background: var(--surface-card);
    border-bottom: 1px solid var(--surface-border);
}

.gis-map-search {
    flex: 1;
    padding: 6px 12px;
    border: 1px solid var(--surface-border);
    border-radius: 4px;
    font-size: 14px;
}

.gis-map-btn {
    padding: 6px 16px;
    background: var(--p-primary-color);
    color: white;
    border: none;
    border-radius: 4px;
    cursor: pointer;
    font-size: 14px;
}

.gis-map-btn:hover {
    opacity: 0.9;
}

.gis-map-select {
    padding: 6px 12px;
    border: 1px solid var(--surface-border);
    border-radius: 4px;
    font-size: 14px;
}

.gis-map-container {
    width: 100%;
}
</style>
