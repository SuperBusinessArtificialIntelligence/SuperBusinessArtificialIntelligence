package ai.businessintelligence.visual.service;

import ai.businessintelligence.common.sql.SqlTokens;
import ai.businessintelligence.datasource.support.SqlGuard;
import ai.businessintelligence.system.service.TenantIsolationService;
import ai.businessintelligence.visual.dao.VisualDatasetDao;
import ai.businessintelligence.visual.entity.VisualDataset;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 虚拟数据集（对齐 Superset Virtual Dataset）：SQL 作为数据集一等公民。
 * 保存时 SqlGuard 只读校验；列元数据/计算列以 JSON 维护（计算列表达式过 SqlTokens.expression 白名单）。
 */
@Service
public class DatasetService {

    @Autowired private VisualDatasetDao datasetDao;
    @Autowired(required = false)
    private TenantIsolationService tenantIsolationService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<VisualDataset> list() {
        List<VisualDataset> datasets = datasetDao.findAll();
        if (tenantIsolationService != null) {
            datasets = datasets.stream()
                .filter(d -> tenantIsolationService.canAccessTenant(d.getTenantId()))
                .collect(Collectors.toList());
        }
        return datasets;
    }

    public List<VisualDataset> listByDatasource(Long datasourceId) {
        return list().stream()
            .filter(d -> datasourceId == null || datasourceId.equals(d.getDatasourceId()))
            .collect(Collectors.toList());
    }

    public VisualDataset get(Long id) {
        VisualDataset dataset = datasetDao.findById(id);
        if (dataset == null) {
            throw new IllegalArgumentException("数据集不存在：" + id);
        }
        return dataset;
    }

    public VisualDataset create(VisualDataset dataset) {
        normalizeAndValidate(dataset);
        if (tenantIsolationService != null && dataset.getTenantId() == null) {
            dataset.setTenantId(tenantIsolationService.currentTenantId());
        }
        datasetDao.insert(dataset);
        return dataset;
    }

    public VisualDataset update(Long id, VisualDataset request) {
        VisualDataset existing = get(id);
        if (request.getName() != null) existing.setName(request.getName());
        if (request.getDescription() != null) existing.setDescription(request.getDescription());
        if (request.getDatasourceId() != null) existing.setDatasourceId(request.getDatasourceId());
        if (request.getSqlText() != null) existing.setSqlText(request.getSqlText());
        if (request.getColumnsJson() != null) existing.setColumnsJson(request.getColumnsJson());
        normalizeAndValidate(existing);
        datasetDao.update(existing);
        return get(id);
    }

    public void delete(Long id) {
        get(id);
        datasetDao.delete(id);
    }

    /** 计算列名称清单（供 SQL 生成端识别合法字段名） */
    public List<String> computedColumnNames(VisualDataset dataset) {
        if (dataset == null || dataset.getColumnsJson() == null || dataset.getColumnsJson().isBlank()) {
            return List.of();
        }
        try {
            Map<String, Object> config = objectMapper.readValue(dataset.getColumnsJson(), new TypeReference<Map<String, Object>>() {});
            if (config.get("computed") instanceof List<?> computed) {
                return computed.stream()
                    .filter(item -> item instanceof Map<?, ?> m && m.get("name") != null)
                    .map(item -> String.valueOf(((Map<?, ?>) item).get("name")))
                    .collect(Collectors.toList());
            }
        } catch (Exception ignored) {
            // 非法 JSON 列配置：视为无计算列
        }
        return List.of();
    }

    private void normalizeAndValidate(VisualDataset dataset) {
        if (dataset == null || dataset.getName() == null || dataset.getName().isBlank()) {
            throw new IllegalArgumentException("数据集名称不能为空");
        }
        if (dataset.getDatasourceId() == null) {
            throw new IllegalArgumentException("数据集必须绑定数据源");
        }
        if (dataset.getSqlText() == null || dataset.getSqlText().isBlank()) {
            throw new IllegalArgumentException("数据集 SQL 不能为空");
        }
        // 只读 + 单语句校验（与 SQL Lab 同一防线）
        SqlGuard.validate(dataset.getSqlText().trim(), false);
        if (dataset.getColumnsJson() != null && !dataset.getColumnsJson().isBlank()) {
            try {
                Map<String, Object> config = objectMapper.readValue(dataset.getColumnsJson(), new TypeReference<Map<String, Object>>() {});
                if (config.get("computed") instanceof List<?> computed) {
                    for (Object item : computed) {
                        if (!(item instanceof Map<?, ?> m)) {
                            throw new IllegalArgumentException("计算列格式非法");
                        }
                        String name = String.valueOf(m.get("name"));
                        SqlTokens.identifier(name, "计算列名");
                        SqlTokens.expression(String.valueOf(m.get("expression")), "计算列表达式");
                    }
                }
            } catch (IllegalArgumentException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalArgumentException("列配置不是合法 JSON：" + e.getMessage());
            }
        }
    }
}
