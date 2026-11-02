package ai.businessintelligence.datasource.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.ConnectionTestResult;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import ai.businessintelligence.datasource.entity.DataSourceType;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.datasource.service.DataSourceService;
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

@RestController
@RequestMapping("/api/v1/datasources")
public class DataSourceController {

    @Autowired private DataSourceService dataSourceService;

    @GetMapping
    public ApiResponse<List<DataSourceConfig>> list() {
        return ApiResponse.ok(dataSourceService.list());
    }

    @GetMapping("/types")
    public ApiResponse<List<DataSourceType>> types() {
        return ApiResponse.ok(dataSourceService.listTypes());
    }

    @GetMapping("/{id}")
    public ApiResponse<DataSourceConfig> get(@PathVariable Long id) {
        return ApiResponse.ok(dataSourceService.get(id));
    }

    @PostMapping
    public ApiResponse<DataSourceConfig> create(@RequestBody DataSourceConfig request) {
        return ApiResponse.ok(dataSourceService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<DataSourceConfig> update(@PathVariable Long id, @RequestBody DataSourceConfig request) {
        request.setId(id);
        return ApiResponse.ok(dataSourceService.update(request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        dataSourceService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/test")
    public ApiResponse<ConnectionTestResult> test(@PathVariable Long id) {
        return ApiResponse.ok(dataSourceService.test(id));
    }

    @PostMapping("/query")
    public ApiResponse<QueryResult> query(@RequestBody SqlExecuteRequest request) {
        return ApiResponse.ok(dataSourceService.query(request));
    }

    @PostMapping("/{id}/query")
    public ApiResponse<QueryResult> queryById(@PathVariable Long id, @RequestBody SqlExecuteRequest request) {
        request.setDataSourceId(id);
        return ApiResponse.ok(dataSourceService.query(request));
    }

    @GetMapping("/{id}/schemas")
    public ApiResponse<QueryResult> schemas(@PathVariable Long id) {
        SqlExecuteRequest req = new SqlExecuteRequest();
        req.setDataSourceId(id);
        req.setSql("SELECT schema_name FROM information_schema.schemata ORDER BY schema_name");
        return ApiResponse.ok(dataSourceService.query(req));
    }

    @GetMapping("/{id}/tables")
    public ApiResponse<QueryResult> tables(@PathVariable Long id,
                                           @RequestParam(required = false) String schema) {
        SqlExecuteRequest req = new SqlExecuteRequest();
        req.setDataSourceId(id);
        String schemaName = schema == null || schema.isBlank() ? null : schema.replace("'", "");
        req.setSql(schemaName == null
            ? "SELECT table_schema, table_name FROM information_schema.tables WHERE table_schema NOT IN ('information_schema','pg_catalog','mysql','performance_schema','sys') ORDER BY table_schema, table_name"
            : "SELECT table_schema, table_name FROM information_schema.tables WHERE table_schema = '" + schemaName + "' ORDER BY table_name");
        return ApiResponse.ok(dataSourceService.query(req));
    }

    @GetMapping("/{id}/columns")
    public ApiResponse<QueryResult> columns(@PathVariable Long id,
                                            @RequestParam(required = false) String schema,
                                            @RequestParam String table) {
        SqlExecuteRequest req = new SqlExecuteRequest();
        req.setDataSourceId(id);
        String schemaName = schema == null || schema.isBlank() ? "public" : schema.replace("'", "");
        String tableName = table.replace("'", "");
        req.setSql("SELECT column_name, data_type FROM information_schema.columns WHERE table_schema = '"
            + schemaName + "' AND table_name = '" + tableName + "' ORDER BY ordinal_position");
        return ApiResponse.ok(dataSourceService.query(req));
    }
}
