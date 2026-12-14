package ai.businessintelligence.datasource.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.datasource.dao.DataSourceAclDao;
import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.ConnectionTestResult;
import ai.businessintelligence.datasource.entity.DataSourceAcl;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import ai.businessintelligence.datasource.entity.DataSourceType;
import ai.businessintelligence.datasource.entity.QueryColumn;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.datasource.service.AsyncQueryService;
import ai.businessintelligence.datasource.service.DataSourceService;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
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
    @Autowired private AsyncQueryService asyncQueryService;
    @Autowired private DataSourceAclDao dataSourceAclDao;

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
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<DataSourceConfig> create(@RequestBody DataSourceConfig request) {
        return ApiResponse.ok(dataSourceService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<DataSourceConfig> update(@PathVariable Long id, @RequestBody DataSourceConfig request) {
        request.setId(id);
        return ApiResponse.ok(dataSourceService.update(request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        dataSourceService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/test")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ConnectionTestResult> test(@PathVariable Long id) {
        return ApiResponse.ok(dataSourceService.test(id));
    }

@PostMapping("/query")
    public ApiResponse<QueryResult> query(@RequestBody SqlExecuteRequest request) {
        return ApiResponse.ok(dataSourceService.query(request));
    }

    /** 异步查询：提交即返回 jobId，适合长查询；GET /query/async/{id} 轮询取结果。 */
    @PostMapping("/query/async")
    public ApiResponse<?> queryAsync(@RequestBody SqlExecuteRequest request) {
        return ApiResponse.ok(asyncQueryService.submit(request));
    }

    @GetMapping("/query/async/{jobId}")
    public ApiResponse<?> queryAsyncResult(@PathVariable String jobId) {
        return ApiResponse.ok(asyncQueryService.get(jobId));
    }

    @PostMapping("/{id}/query")
    public ApiResponse<QueryResult> queryById(@PathVariable Long id, @RequestBody SqlExecuteRequest request) {
        request.setDataSourceId(id);
        return ApiResponse.ok(dataSourceService.query(request));
    }

    /** SQL Lab 结果导出 CSV（服务端全量真实数据，遵守列权限/RLS/ACL）。 */
    @PostMapping("/query/export-csv")
    public org.springframework.http.ResponseEntity<byte[]> exportQueryCsv(@RequestBody SqlExecuteRequest request) {
        QueryResult result = dataSourceService.query(request);
        List<String> headers = new java.util.ArrayList<>();
        for (QueryColumn column : result.getColumns()) {
            headers.add(column.getName());
        }
        byte[] csv = ai.businessintelligence.common.CsvUtil.toCsvBytes(headers, result.getRows());
        return org.springframework.http.ResponseEntity.ok()
            .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"query-result.csv\"")
            .contentType(org.springframework.http.MediaType.parseMediaType("text/csv;charset=UTF-8"))
            .body(csv);
    }

    @GetMapping("/{id}/schemas")
    public ApiResponse<QueryResult> schemas(@PathVariable Long id) {
        SqlExecuteRequest req = new SqlExecuteRequest();
        req.setDataSourceId(id);
        if (isMysqlFamily(id)) {
            req.setSql("SELECT schema_name FROM information_schema.schemata WHERE schema_name NOT IN ('information_schema','mysql','performance_schema','sys') ORDER BY schema_name");
        } else {
            req.setSql("SELECT schema_name FROM information_schema.schemata WHERE schema_name NOT IN ('pg_catalog','information_schema','pg_toast') ORDER BY schema_name");
        }
        return ApiResponse.ok(dataSourceService.query(req));
    }

    @GetMapping("/{id}/tables")
    public ApiResponse<QueryResult> tables(@PathVariable Long id,
                                           @RequestParam(required = false) String schema) {
        SqlExecuteRequest req = new SqlExecuteRequest();
        req.setDataSourceId(id);
        String schemaName = schema == null || schema.isBlank() ? null : schema.replace("'", "");
        if (isMysqlFamily(id)) {
            String schemaFilter = schemaName == null
                ? "table_schema NOT IN ('information_schema','mysql','performance_schema','sys')"
                : "table_schema = '" + schemaName + "'";
            req.setSql("SELECT table_schema, table_name, table_rows, data_length, engine FROM information_schema.tables WHERE "
                + schemaFilter + " ORDER BY table_schema, table_name");
        } else {
            req.setSql(schemaName == null
                ? "SELECT table_schema, table_name FROM information_schema.tables WHERE table_schema NOT IN ('information_schema','pg_catalog','mysql','performance_schema','sys') ORDER BY table_schema, table_name"
                : "SELECT table_schema, table_name FROM information_schema.tables WHERE table_schema = '" + schemaName + "' ORDER BY table_name");
        }
        return ApiResponse.ok(dataSourceService.query(req));
    }

    @GetMapping("/{id}/columns")
    public ApiResponse<QueryResult> columns(@PathVariable Long id,
                                            @RequestParam(required = false) String schema,
                                            @RequestParam String table) {
        SqlExecuteRequest req = new SqlExecuteRequest();
        req.setDataSourceId(id);
        String schemaName = schema == null || schema.isBlank() ? defaultSchema(id) : schema.replace("'", "");
        String tableName = table.replace("'", "");
        if (isMysqlFamily(id)) {
            req.setSql("SELECT column_name, data_type, is_nullable, column_key, column_default, column_comment FROM information_schema.columns WHERE table_schema = '"
                + schemaName + "' AND table_name = '" + tableName + "' ORDER BY ordinal_position");
        } else {
            req.setSql("SELECT column_name, data_type, is_nullable, column_default FROM information_schema.columns WHERE table_schema = '"
                + schemaName + "' AND table_name = '" + tableName + "' ORDER BY ordinal_position");
        }
        return ApiResponse.ok(dataSourceService.query(req));
    }

    /** MySQL 协议家族（information_schema 提供 table_rows/engine/column_key/column_comment） */
    private boolean isMysqlFamily(Long id) {
        try {
            DataSourceConfig ds = dataSourceService.get(id);
            String code = ds == null ? null : ds.getTypeCode();
            return code != null && code.toLowerCase().matches(
                "(mysql|mariadb|tidb|oceanbase|polardb|greatsql|singlestore|aurora|cloud_sql|aliyun_rds|tencent_cdb|huawei_rds|baidu_bch|doris|starrocks)");
        } catch (Exception e) {
            return false;
        }
    }

    /** 未显式传 schema 时的默认 Schema：MySQL 家族用配置的库名，其余用 public */
    private String defaultSchema(Long id) {
        if (isMysqlFamily(id)) {
            try {
                DataSourceConfig ds = dataSourceService.get(id);
                com.fasterxml.jackson.databind.JsonNode node =
                    new com.fasterxml.jackson.databind.ObjectMapper().readTree(ds.getConnConfigJson());
                String db = node.path("database").asText("");
                return db.isBlank() ? null : db;
            } catch (Exception e) {
                return null;
            }
        }
        return "public";
    }

    // ==================== 数据源访问控制（ACL，仅管理员） ====================

    /** 查看某数据源的访问规则（角色/用户白名单） */
    @GetMapping("/{id}/acl")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<DataSourceAcl>> listAcl(@PathVariable Long id) {
        return ApiResponse.ok(dataSourceAclDao.findByDatasource(id));
    }

    /** 新增访问规则：{roleCode} 或 {userId}，至少一项；配置规则后该数据源仅命中用户/角色（及管理员、创建者）可查询 */
    @PostMapping("/{id}/acl")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<DataSourceAcl> addAcl(@PathVariable Long id, @RequestBody DataSourceAcl acl) {
        if (id == null) {
            throw new IllegalArgumentException("缺少数据源 ID");
        }
        if ((acl.getRoleCode() == null || acl.getRoleCode().isBlank()) && acl.getUserId() == null) {
            throw new IllegalArgumentException("roleCode 与 userId 至少配置一项");
        }
        acl.setDatasourceId(id);
        dataSourceAclDao.insert(acl);
        return ApiResponse.ok(acl);
    }

    /** 删除某条访问规则 */
    @DeleteMapping("/{id}/acl/{aclId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> deleteAcl(@PathVariable Long id, @PathVariable Long aclId) {
        dataSourceAclDao.deleteById(aclId);
        return ApiResponse.ok();
    }
}
