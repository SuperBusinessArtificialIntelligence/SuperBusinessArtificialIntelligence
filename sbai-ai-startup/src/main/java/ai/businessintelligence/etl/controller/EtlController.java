package ai.businessintelligence.etl.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.etl.dto.EtlRunRequest;
import ai.businessintelligence.etl.entity.EtlPipeline;
import ai.businessintelligence.etl.entity.EtlTaskRun;
import ai.businessintelligence.etl.service.EtlService;
import java.util.List;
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
@RequestMapping("/api/v1/etl/pipelines")
public class EtlController {

    @Autowired private EtlService etlService;

    @GetMapping
    public ApiResponse<List<EtlPipeline>> list() {
        return ApiResponse.ok(etlService.list());
    }

    @GetMapping("/{id}")
    public ApiResponse<EtlPipeline> get(@PathVariable Long id) {
        return ApiResponse.ok(etlService.get(id));
    }

    @PostMapping
    public ApiResponse<EtlPipeline> create(@RequestBody EtlPipeline request) {
        return ApiResponse.ok(etlService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<EtlPipeline> update(@PathVariable Long id, @RequestBody EtlPipeline request) {
        request.setId(id);
        return ApiResponse.ok(etlService.update(request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        etlService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/run")
    public ApiResponse<EtlTaskRun> run(@PathVariable Long id, @RequestBody(required = false) EtlRunRequest request) {
        return ApiResponse.ok(etlService.run(id, request));
    }

    @GetMapping("/{id}/runs")
    public ApiResponse<List<EtlTaskRun>> runs(@PathVariable Long id) {
        return ApiResponse.ok(etlService.history(id));
    }
}
