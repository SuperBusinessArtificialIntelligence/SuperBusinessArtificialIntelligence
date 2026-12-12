import request from './request';

// 虚拟数据集（对齐 Superset Virtual Dataset）：SQL 作为数据集，图表可基于其建图

export function listDatasets(datasourceId) {
    return request.get('/datasets', { params: datasourceId ? { datasourceId } : {} });
}

export function getDataset(id) {
    return request.get(`/datasets/${id}`);
}

export function createDataset(data) {
    return request.post('/datasets', data);
}

export function updateDataset(id, data) {
    return request.put(`/datasets/${id}`, data);
}

export function deleteDataset(id) {
    return request.delete(`/datasets/${id}`);
}

// 图表预览（不落库）：{dataSourceId, datasetId?, datasetConfig, dataRequest}

export function previewChart(payload) {
    return request.post('/charts/preview', payload);
}
