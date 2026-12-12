package ai.businessintelligence.visual.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.visual.dto.ChartDataRequest;
import ai.businessintelligence.visual.dto.ChartDatasetConfig;
import ai.businessintelligence.visual.dto.FilterValuesRequest;
import ai.businessintelligence.visual.entity.Chart;
import ai.businessintelligence.visual.service.ChartService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/charts")
public class ChartController {

    @Autowired private ChartService chartService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping
    public ApiResponse<List<Chart>> list() {
        return ApiResponse.ok(chartService.list());
    }

    @GetMapping("/types")
    public ApiResponse<List<Map<String, Object>>> types() {
        return ApiResponse.ok(chartService.types());
    }

    @GetMapping("/{id}")
    public ApiResponse<Chart> get(@PathVariable Long id) {
        return ApiResponse.ok(chartService.get(id));
    }

    @PostMapping
    public ApiResponse<Chart> create(@RequestBody Chart request) {
        return ApiResponse.ok(chartService.create(request));
    }

    /**
     * 预览不落库（对齐 Superset ad-hoc Explore）：
     * body = {dataSourceId, datasetId?, datasetConfig, dataRequest}，直接取数返回，不创建/更新图表资产。
     */
    @PostMapping("/preview")
    public ApiResponse<Map<String, Object>> preview(@RequestBody Map<String, Object> body) {
        Long dataSourceId = toLong(body.get("dataSourceId"));
        Long datasetId = toLong(body.get("datasetId"));
        String rawSql = body.get("sql") == null ? null : String.valueOf(body.get("sql"));
        ChartDatasetConfig dataset = objectMapper.convertValue(body.get("datasetConfig"), ChartDatasetConfig.class);
        ChartDataRequest dataRequest = objectMapper.convertValue(body.get("dataRequest"), ChartDataRequest.class);
        return ApiResponse.ok(chartService.previewDataset(dataSourceId, datasetId, rawSql, dataset, dataRequest));
    }

    private static Long toLong(Object value) {
        return value == null ? null : Long.valueOf(String.valueOf(value));
    }

    /** 图表结果导出 CSV（真实数据；RLS/列权限/ACL 同链路生效）。 */
    @PostMapping("/{id}/export-csv")
    public org.springframework.http.ResponseEntity<byte[]> exportCsv(
            @PathVariable Long id, @RequestBody(required = false) ChartDataRequest request) {
        byte[] csv = chartService.exportCsv(id, request);
        return org.springframework.http.ResponseEntity.ok()
            .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"chart-" + id + ".csv\"")
            .contentType(org.springframework.http.MediaType.parseMediaType("text/csv;charset=UTF-8"))
            .body(csv);
    }

    @PutMapping("/{id}")
    public ApiResponse<Chart> update(@PathVariable Long id, @RequestBody Chart request) {
        return ApiResponse.ok(chartService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        chartService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/data")
    public ApiResponse<Map<String, Object>> data(@PathVariable Long id, @RequestBody(required = false) ChartDataRequest request) {
        return ApiResponse.ok(chartService.getData(id, request));
    }

    @PostMapping("/filter-values")
    public ApiResponse<Map<String, Object>> filterValues(@RequestBody FilterValuesRequest request) {
        return ApiResponse.ok(chartService.filterValues(request));
    }
}
