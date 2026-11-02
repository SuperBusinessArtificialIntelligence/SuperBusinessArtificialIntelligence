import { describe, it, expect, vi, beforeEach } from 'vitest';
import request from '@/api/request';

vi.mock('@/api/request', () => ({
    default: { get: vi.fn(), post: vi.fn(), put: vi.fn(), delete: vi.fn() }
}));

const { list: listCharts, create: createChart, getData: getChartData, getTypes } = await import('@/api/charts');
const { list: listDashboards, publish: publishDash, clone: cloneDash } = await import('@/api/dashboards');
const { testConnection, executeQuery, getTables } = await import('@/api/datasources');
const { listPipelines, runPipeline, getRuns } = await import('@/api/etl');
const { listMetadata, getLineage, listQualityRules } = await import('@/api/governance');
const { list: listMetrics, getValues: getMetricValues, calculate } = await import('@/api/metrics');
const { generate: generateReport, exportReport } = await import('@/api/reports');
const { uploadDocument, listDocuments, searchKnowledge } = await import('@/api/knowledge');
const { importExcel, listImports, fusionQuery } = await import('@/api/excel');
const { list: listNotifs, countUnread, markAllRead } = await import('@/api/notifications');
const { createSession, sendMessage, nl2sql } = await import('@/api/ai');

describe('业务 API 端点契约回归', () => {
    beforeEach(() => {
        vi.clearAllMocks();
    });

    it('charts: 列表/创建/取数/类型', () => {
        listCharts();
        expect(request.get).toHaveBeenCalledWith('/charts');

        createChart({ name: 'n1', chartType: 'Bar' });
        expect(request.post).toHaveBeenCalledWith('/charts', { name: 'n1', chartType: 'Bar' });

        getChartData(5, { filters: [] });
        expect(request.post).toHaveBeenCalledWith('/charts/5/data', { filters: [] });

        getTypes();
        expect(request.get).toHaveBeenCalledWith('/charts/types');
    });

    it('dashboards: 列表带搜索参数、发布、克隆', () => {
        listDashboards('销售');
        expect(request.get).toHaveBeenCalledWith('/dashboards', { params: { search: '销售' } });

        publishDash(3);
        expect(request.post).toHaveBeenCalledWith('/dashboards/3/publish');

        cloneDash(3);
        expect(request.post).toHaveBeenCalledWith('/dashboards/3/clone');
    });

    it('datasources: 连接测试、SQL 执行、表清单', () => {
        testConnection(1);
        expect(request.post).toHaveBeenCalledWith('/datasources/1/test');

        executeQuery(1, 'SELECT 1');
        expect(request.post).toHaveBeenCalledWith('/datasources/1/query', { sql: 'SELECT 1' });

        getTables(1, 'public');
        expect(request.get).toHaveBeenCalledWith('/datasources/1/tables', { params: { schema: 'public' } });
    });

    it('etl: 管道列表、运行、运行历史', () => {
        listPipelines();
        expect(request.get).toHaveBeenCalledWith('/etl/pipelines');

        runPipeline(9);
        expect(request.post).toHaveBeenCalledWith('/etl/pipelines/9/run');

        getRuns(9);
        expect(request.get).toHaveBeenCalledWith('/etl/pipelines/9/runs');
    });

    it('governance: 元数据、血缘、质量规则', () => {
        listMetadata();
        expect(request.get).toHaveBeenCalledWith('/governance/metadata');

        getLineage(12);
        expect(request.get).toHaveBeenCalledWith('/governance/lineage/12');

        listQualityRules();
        expect(request.get).toHaveBeenCalledWith('/governance/quality/rules');
    });

    it('metrics: 列表、计算、值查询带期间参数', () => {
        listMetrics();
        expect(request.get).toHaveBeenCalledWith('/metrics');

        calculate(4);
        expect(request.post).toHaveBeenCalledWith('/metrics/4/calculate');

        getMetricValues(4, 'month', '2026-01-01', '2026-06-30');
        expect(request.get).toHaveBeenCalledWith('/metrics/4/values', {
            params: { periodType: 'month', start: '2026-01-01', end: '2026-06-30' }
        });
    });

    it('reports: 生成与 blob 导出', () => {
        generateReport(2);
        expect(request.post).toHaveBeenCalledWith('/reports/2/generate');

        exportReport(2, 'pdf');
        expect(request.get).toHaveBeenCalledWith('/reports/2/export', { params: { format: 'pdf' }, responseType: 'blob' });
    });

    it('knowledge: 上传为 multipart、检索带 q 参数', () => {
        const file = new File(['x'], '手册.pdf');
        uploadDocument(file);
        const [url, body, config] = request.post.mock.calls[0];
        expect(url).toBe('/knowledge/upload');
        expect(body).toBeInstanceOf(FormData);
        expect(config.headers['Content-Type']).toBe('multipart/form-data');

        searchKnowledge('报销');
        expect(request.get).toHaveBeenCalledWith('/knowledge/search', { params: { q: '报销' } });
    });

    it('excel: 导入 multipart、融合、导入列表', () => {
        importExcel(new FormData());
        expect(request.post).toHaveBeenCalledWith('/excel/import', expect.any(FormData), {
            headers: { 'Content-Type': 'multipart/form-data' }
        });

        fusionQuery({ importIds: [1, 2] });
        expect(request.post).toHaveBeenCalledWith('/excel/fusion', { importIds: [1, 2] });

        listImports();
        expect(request.get).toHaveBeenCalledWith('/excel/imports');
    });

    it('notifications: 未读数、全部已读', () => {
        countUnread();
        expect(request.get).toHaveBeenCalledWith('/notifications/unread/count');

        markAllRead();
        expect(request.put).toHaveBeenCalledWith('/notifications/read-all');

        listNotifs();
        expect(request.get).toHaveBeenCalledWith('/notifications');
    });

    it('ai: 会话创建、消息发送、NL2SQL', () => {
        createSession({ title: '分析', agentType: 'copilot' });
        expect(request.post).toHaveBeenCalledWith('/ai/sessions', { title: '分析', agentType: 'copilot' });

        sendMessage(1, { content: '销售额' });
        expect(request.post).toHaveBeenCalledWith('/ai/sessions/1/messages', { content: '销售额' });

        nl2sql({ question: '上月销量', dataSourceId: 1 });
        expect(request.post).toHaveBeenCalledWith('/ai/nl2sql', { question: '上月销量', dataSourceId: 1 });
    });

    it('listDocuments 委托 GET /knowledge/documents', () => {
        listDocuments();
        expect(request.get).toHaveBeenCalledWith('/knowledge/documents');
    });
});
