package ai.businessintelligence.visual.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.visual.entity.VisualDataset;
import ai.businessintelligence.visual.service.DatasetService;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 虚拟数据集（对齐 Superset Virtual Dataset）：SQL 作为数据集，图表可基于其建图。 */
@RestController
@RequestMapping("/api/v1/datasets")
public class DatasetController {

    @Autowired private DatasetService datasetService;

    @GetMapping
    public ApiResponse<List<VisualDataset>> list(@RequestParam(required = false) Long datasourceId) {
        return ApiResponse.ok(datasourceId == null
            ? datasetService.list()
            : datasetService.listByDatasource(datasourceId));
    }

    @GetMapping("/{id}")
    public ApiResponse<VisualDataset> get(@PathVariable Long id) {
        return ApiResponse.ok(datasetService.get(id));
    }

    @PostMapping
    public ApiResponse<VisualDataset> create(@RequestBody VisualDataset dataset) {
        return ApiResponse.ok(datasetService.create(dataset));
    }

    @PutMapping("/{id}")
    public ApiResponse<VisualDataset> update(@PathVariable Long id, @RequestBody VisualDataset dataset) {
        return ApiResponse.ok(datasetService.update(id, dataset));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        datasetService.delete(id);
        return ApiResponse.ok();
    }
}
