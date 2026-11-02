package ai.businessintelligence.olap.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.olap.entity.CubeDefinition;
import ai.businessintelligence.olap.entity.CubeQueryRequest;
import ai.businessintelligence.olap.entity.OlapAnalysis;
import ai.businessintelligence.olap.service.OlapAnalysisService;
import ai.businessintelligence.olap.service.OlapService;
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
@RequestMapping("/api/v1/olap")
public class OlapController {

    @Autowired private OlapService olapService;
    @Autowired private OlapAnalysisService olapAnalysisService;

    @GetMapping
    public ApiResponse<List<CubeDefinition>> list() {
        return ApiResponse.ok(olapService.list());
    }

    @GetMapping("/cubes")
    public ApiResponse<List<CubeDefinition>> listCubes() {
        return ApiResponse.ok(olapService.list());
    }

    @PostMapping("/cubes")
    public ApiResponse<CubeDefinition> createCube(@RequestBody CubeDefinition request) {
        return ApiResponse.ok(olapService.createCube(request));
    }

    @GetMapping("/cubes/{id}")
    public ApiResponse<CubeDefinition> getCube(@PathVariable Long id) {
        return ApiResponse.ok(olapService.getCube(id));
    }

    @GetMapping("/{id}")
    public ApiResponse<CubeDefinition> get(@PathVariable Long id) {
        return ApiResponse.ok(olapService.getCube(id));
    }

    @PostMapping
    public ApiResponse<CubeDefinition> create(@RequestBody CubeDefinition request) {
        return ApiResponse.ok(olapService.createCube(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<CubeDefinition> update(@PathVariable Long id, @RequestBody CubeDefinition request) {
        return ApiResponse.ok(olapService.updateCube(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        olapService.deleteCube(id);
        return ApiResponse.ok();
    }

    @PostMapping("/query")
    public ApiResponse<Map<String, Object>> query(@RequestBody CubeQueryRequest request) {
        return ApiResponse.ok(olapService.query(request));
    }

    @GetMapping("/analyses")
    public ApiResponse<List<OlapAnalysis>> listAnalyses() {
        return ApiResponse.ok(olapAnalysisService.list());
    }

    @GetMapping("/analyses/{id}")
    public ApiResponse<OlapAnalysis> getAnalysis(@PathVariable Long id) {
        return ApiResponse.ok(olapAnalysisService.get(id));
    }

    @PostMapping("/analyses")
    public ApiResponse<OlapAnalysis> createAnalysis(@RequestBody OlapAnalysis request) {
        return ApiResponse.ok(olapAnalysisService.create(request));
    }

    @PutMapping("/analyses/{id}")
    public ApiResponse<OlapAnalysis> updateAnalysis(@PathVariable Long id, @RequestBody OlapAnalysis request) {
        return ApiResponse.ok(olapAnalysisService.update(id, request));
    }

    @DeleteMapping("/analyses/{id}")
    public ApiResponse<Void> deleteAnalysis(@PathVariable Long id) {
        olapAnalysisService.delete(id);
        return ApiResponse.ok();
    }
}
