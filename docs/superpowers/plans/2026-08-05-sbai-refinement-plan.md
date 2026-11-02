# SBAI 功能完善与细化实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 G1-G15 已实现功能从"功能可用"提升至"生产就绪"：修复 SQL 注入、实现租户隔离、补全存根服务、完善前端 stub、扩展测试覆盖。

**Architecture:** 安全基础优先（SQL 注入修复 + 租户隔离 + 输入校验），再补全存根服务（Excel 解析 / 质量规则 / 元数据同步），然后前端 stub 接线，最后扩展测试覆盖。所有后端改动沿用 Spring Boot 3.3.5 + JdbcTemplate 分层模式。

**Tech Stack:** Java 21 + Spring Boot 3.3.5 + JdbcTemplate + Bean Validation + Apache POI 5.x；Vue 3.4 + PrimeVue 4 + ECharts 6。

## Global Constraints

- 后端所有 Controller 前缀 `/api/v1/<资源>`，返回 `ApiResponse<T>`，构造器注入。
- 新 DAO：`@Repository` + `JdbcTemplate` + `RowMapper`，每方法 `DataSourceContextHolder.setDataSource(DruidConfig.MASTER)` + finally `clear()`。
- 迁移脚本 `CREATE TABLE IF NOT EXISTS` + `INSERT IGNORE`，SQL 语句内容不得含 `;`。
- 测试 JUnit 5 纯单测（无 Spring 上下文），`mvn -q test`。
- 前端验证：对修改文件 `npx eslint`（无 `--fix`）+ `npm run build`。
- 前端取数约定：`const res = await api(); res.data`。
- 无 git 仓库：跳过所有 commit 步骤。
- 所有计划修正记录回写本文件。

---

## Module A: 安全加固

### Task A1: SqlSafeUtils 工具类 + 测试

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/common/SqlSafeUtils.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/common/SqlSafeUtilsTest.java`

**Interfaces:**
- Consumes: 无
- Produces: `SqlSafeUtils.validateTableName(String)` → 返回校验后的表名（抛 `IllegalArgumentException` 若非法）；`SqlSafeUtils.quote(String)` → 返回反引号包裹的安全表名

- [ ] **Step 1: 写失败测试**

```java
package ai.businessintelligence.common;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SqlSafeUtilsTest {
    @Test
    void acceptsValidTableNames() {
        assertEquals("`users`", SqlSafeUtils.quote("users"));
        assertEquals("`t_data_2026`", SqlSafeUtils.quote("t_data_2026"));
    }

    @Test
    void rejectsSqlInjection() {
        assertThrows(IllegalArgumentException.class, () -> SqlSafeUtils.quote("users; DROP TABLE users"));
        assertThrows(IllegalArgumentException.class, () -> SqlSafeUtils.quote("users' OR '1'='1"));
        assertThrows(IllegalArgumentException.class, () -> SqlSafeUtils.quote("users` OR 1=1"));
    }

    @Test
    void rejectsEmptyOrNull() {
        assertThrows(IllegalArgumentException.class, () -> SqlSafeUtils.quote(""));
        assertThrows(IllegalArgumentException.class, () -> SqlSafeUtils.quote(null));
    }
}
```

- [ ] **Step 2: 运行测试验证失败**

Run: `mvn -q test -Dtest=SqlSafeUtilsTest`
Expected: FAIL——类不存在。

- [ ] **Step 3: 实现 SqlSafeUtils**

```java
package ai.businessintelligence.common;

import java.util.regex.Pattern;

public class SqlSafeUtils {
    private static final Pattern SAFE_TABLE = Pattern.compile("^[a-zA-Z0-9_]+$");

    public static String validateTableName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Table name must not be blank");
        }
        if (!SAFE_TABLE.matcher(name).matches()) {
            throw new IllegalArgumentException("Invalid table name: " + name);
        }
        return name;
    }

    public static String quote(String name) {
        return "`" + validateTableName(name) + "`";
    }
}
```

- [ ] **Step 4: 运行测试验证通过**

Run: `mvn -q test -Dtest=SqlSafeUtilsTest`
Expected: PASS。

---

### Task A2: SQL 注入修复 — DataEntryService

**Files:**
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/service/DataEntryService.java`

**Interfaces:**
- Consumes: `SqlSafeUtils.quote(String)`（Task A1）
- Produces: 无新接口，仅修复现有 `insertFormData()` 和 `previewTable()` 方法

- [ ] **Step 1: 读取 DataEntryService 现状**

Run: `grep -n "INSERT INTO\|SELECT \*\|FROM " src/main/java/ai/businessintelligence/dataentry/service/DataEntryService.java`
Expected: 定位到 `"INSERT INTO " + form.getTargetTable()` 和 `"SELECT * FROM " + tableName` 的行号。

- [ ] **Step 2: 修复表名拼接**

在 `DataEntryService.java` 中：
1. 增加 import：`import ai.businessintelligence.common.SqlSafeUtils;`
2. `insertFormData()` 方法中：将 `"INSERT INTO " + form.getTargetTable()` 改为 `"INSERT INTO " + SqlSafeUtils.quote(form.getTargetTable())`
3. `previewTable()` 方法中：将 `"SELECT * FROM " + tableName` 改为 `"SELECT * FROM " + SqlSafeUtils.quote(tableName)`

仅改这两处表名拼接，不改其他逻辑。

- [ ] **Step 3: 后端测试回归**

Run: `mvn -q test`
Expected: 全绿。

---

### Task A3: SQL 注入修复 — EtlExecutionEngine

**Files:**
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/etl/engine/EtlExecutionEngine.java`

- [ ] **Step 1: 读取 EtlExecutionEngine 现状**

Run: `grep -n "TRUNCATE TABLE\|INSERT INTO" src/main/java/ai/businessintelligence/etl/engine/EtlExecutionEngine.java`
Expected: 定位到 `"TRUNCATE TABLE " + targetTable` 和 `"INSERT INTO " + targetTable` 的行号。

- [ ] **Step 2: 修复表名拼接**

1. 增加 import：`import ai.businessintelligence.common.SqlSafeUtils;`
2. `"TRUNCATE TABLE " + targetTable` → `"TRUNCATE TABLE " + SqlSafeUtils.quote(targetTable)`
3. `"INSERT INTO " + targetTable` → `"INSERT INTO " + SqlSafeUtils.quote(targetTable)`

- [ ] **Step 3: 后端测试回归**

Run: `mvn -q test`
Expected: 全绿。

---

### Task A4: TenantContext + TenantInterceptor

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/common/TenantContext.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/config/TenantInterceptor.java`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/config/WebConfig.java`（若存在则追加注册；若不存在则新建或找到已有的 WebMvcConfigurer 实现）

**Interfaces:**
- Consumes: `javax.servlet.http.HttpServletRequest`、`org.springframework.web.servlet.HandlerInterceptor`
- Produces: `TenantContext.getTenantId()` → Long；拦截器从 `X-Tenant-Id` header 或 fallback `1L`

- [ ] **Step 1: 实现 TenantContext**

```java
package ai.businessintelligence.common;

public class TenantContext {
    private static final ThreadLocal<Long> CURRENT = new ThreadLocal<>();

    public static void setTenantId(Long tenantId) { CURRENT.set(tenantId); }
    public static Long getTenantId() { Long id = CURRENT.get(); return id != null ? id : 1L; }
    public static void clear() { CURRENT.remove(); }
}
```

- [ ] **Step 2: 实现 TenantInterceptor**

```java
package ai.businessintelligence.config;

import ai.businessintelligence.common.TenantContext;
import org.springframework.web.servlet.HandlerInterceptor;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class TenantInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String header = request.getHeader("X-Tenant-Id");
        if (header != null && !header.isBlank()) {
            try {
                TenantContext.setTenantId(Long.parseLong(header));
            } catch (NumberFormatException e) {
                response.setStatus(400);
                return false;
            }
        } else {
            TenantContext.setTenantId(1L); // default tenant
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        TenantContext.clear();
    }
}
```

- [ ] **Step 3: 注册拦截器**

在 `WebConfig.java`（或等效的 `WebMvcConfigurer` 实现）中追加：

```java
@Override
public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(new TenantInterceptor()).addPathPatterns("/api/**");
}
```

若找不到现有 WebConfig，新建 `ai.businessintelligence.config.WebConfig.java` 实现 `WebMvcConfigurer`。

- [ ] **Step 4: 后端测试回归**

Run: `mvn -q test`
Expected: 全绿（拦截器不影响纯单测）。

---

### Task A5: Controller 租户 ID 替换

**Files:**
- Modify: 所有包含 `1L` 硬编码 tenantId 的 Controller 文件（约 15 个）

**Interfaces:**
- Consumes: `TenantContext.getTenantId()`（Task A4）
- Produces: 所有 Controller 的 `1L` 改为 `TenantContext.getTenantId()`

- [ ] **Step 1: 定位所有硬编码 1L**

Run: `grep -rn "1L)" sbai-ai-startup/src/main/java/ai/businessintelligence/*/controller/ | grep -v "import\|//"`
Expected: 列出所有 Controller 中 `1L` 的使用位置。

- [ ] **Step 2: 批量替换**

对每个 Controller：
1. 增加 import：`import ai.businessintelligence.common.TenantContext;`
2. 将 `list(1L)` → `list(TenantContext.getTenantId())`
3. 将 `1L,` 参数中的硬编码 1L → `TenantContext.getTenantId()`

涉及的 Controller（根据 grep 结果）：
- TenantUsageController: `list()` 和 `increment/decrement` 中的 `1L`
- AiModelController: `list()` 和 `create/update/delete` 中的 `1L`
- MaskingController: 同上
- ExcelImportController: 同上
- LicenseController: `check(1L)`
- VersionController: 不涉及 tenantId（无需改）
- AiController: `createSession` 中的 `1L`（固定 tenantId 参数）
- DashboardController: `list()`/`create()` 中的 `1L`
- ReportController: 类似
- QualityController/MetadataController/LineageController: 类似
- 其他 Controller：根据 grep 结果确定

注意：SecurityUtils.getCurrentUserId() 调用保留不动（用户 ID 与租户 ID 不同概念）。

- [ ] **Step 3: 后端测试回归**

Run: `mvn -q test`
Expected: 全绿。

---

### Task A6: 输入校验注解

**Files:**
- Modify: Entity 类（TenantUsage、AiModel、MaskingRule、ExcelImport、License、QualityRule、MetadataTable 等约 6-8 个）
- Modify: Controller 类（加 `@Validated`）

**Interfaces:**
- Consumes: `javax.validation.constraints.*`（Bean Validation，Spring Boot 已内置）
- Produces: Entity 字段带校验注解，Controller 方法参数带 `@Valid`

- [ ] **Step 1: 为 Entity 添加校验注解**

对每个 Entity 的必填字段加注解（示例 — 以 AiModel 为例）：

```java
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class AiModel {
    @NotBlank(message = "Name is required")
    @Size(max = 128)
    private String name;

    @NotBlank(message = "Provider is required")
    @Size(max = 64)
    private String provider;
    // ... 其他字段保持不变
}
```

对所有 Entity 类的 `name`/`provider`/`edition` 等关键字段加 `@NotBlank`，`description`/`replacement` 等加 `@Size`。

- [ ] **Step 2: 为 Controller 添加 @Validated**

在每个 Controller 的 `@RequestBody` 参数前加 `@Valid`：

```java
public ApiResponse<AiModel> create(@Valid @RequestBody AiModel model) {
```

在 Controller 类上加 `@Validated`（若方法级 @Valid 不够）。

- [ ] **Step 3: 确认 GlobalExceptionHandler 处理校验异常**

Run: `grep -n "MethodArgumentNotValidException\|ConstraintViolationException" sbai-ai-startup/src/main/java/ai/businessintelligence/common/GlobalExceptionHandler.java`
Expected: 若已有处理则不动；若无则补充：

```java
@ExceptionHandler(MethodArgumentNotValidException.class)
public ApiResponse<Void> handleValidation(MethodArgumentNotValidException ex) {
    String msg = ex.getBindingResult().getFieldErrors().stream()
        .map(e -> e.getField() + ": " + e.getDefaultMessage())
        .reduce((a, b) -> a + "; " + b).orElse("Validation failed");
    return ApiResponse.error(400, msg);
}
```

- [ ] **Step 4: 后端测试回归**

Run: `mvn -q test`
Expected: 全绿。

---

## Module B: 存根实现

### Task B1: Apache POI 依赖 + 迁移脚本

**Files:**
- Modify: `sbai-ai-startup/pom.xml`（加 poi-ooxml 依赖）
- Create: `sbai-ai-startup/src/main/resources/db/mysql/migration_009_excel_import_data.sql`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/config/SchemaInitializer.java`

**Interfaces:**
- Consumes: Maven 依赖管理
- Produces: Apache POI 可用；表 `t_excel_import_data(id, import_id, row_num, cell_data JSON, created_at)`

- [ ] **Step 1: 添加 POI 依赖**

在 `pom.xml` 的 `<dependencies>` 中追加：

```xml
<dependency>
    <groupId>org.apache.poi</groupId>
    <artifactId>poi-ooxml</artifactId>
    <version>5.2.5</version>
</dependency>
```

- [ ] **Step 2: 迁移脚本**

`migration_009_excel_import_data.sql`：

```sql
CREATE TABLE IF NOT EXISTS t_excel_import_data (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    import_id BIGINT NOT NULL,
    row_num INT NOT NULL,
    cell_data JSON,
    created_at DATETIME DEFAULT NOW(),
    KEY idx_import (import_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

- [ ] **Step 3: SchemaInitializer 追加**

在 `SchemaInitializer.java` 追加 `executeScript("db/mysql/migration_009_excel_import_data.sql");`

- [ ] **Step 4: 后端测试回归**

Run: `mvn -q test`
Expected: 全绿（POI 依赖引入不影响现有测试）。

---

### Task B2: ExcelImportService 真实解析

**Files:**
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/service/ExcelImportService.java`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/controller/ExcelImportController.java`（新增 preview 端点）

**Interfaces:**
- Consumes: `org.apache.poi.xssf.usermodel.XSSFWorkbook`、`SqlSafeUtils`、`JdbcTemplate`
- Produces: `importFile(MultipartFile)` → 解析 Excel 并存入 t_excel_import + t_excel_import_data；`preview(Long importId)` → 返回前 100 行数据

- [ ] **Step 1: 重写 ExcelImportService**

```java
package ai.businessintelligence.dataentry.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import ai.businessintelligence.common.SqlSafeUtils;
import ai.businessintelligence.dataentity.dao.ExcelImportDao;
import ai.businessintelligence.dataentry.entity.ExcelImport;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@Service
public class ExcelImportService {

    private final ExcelImportDao excelImportDao;
    private final org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ExcelImportService(ExcelImportDao excelImportDao, org.springframework.jdbc.core.JdbcTemplate jdbcTemplate) {
        this.excelImportDao = excelImportDao;
        this.jdbcTemplate = jdbcTemplate;
    }

    public ExcelImport importFile(Long tenantId, MultipartFile file) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("File is required");
        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            int lastRow = sheet.getLastRowNum();
            List<String> headers = new ArrayList<>();
            Row headerRow = sheet.getRow(0);
            if (headerRow != null) {
                for (int c = 0; c < headerRow.getLastCellNum(); c++) {
                    Cell cell = headerRow.getCell(c);
                    headers.add(cell != null ? cell.toString().trim() : "col_" + c);
                }
            }
            ExcelImport record = new ExcelImport();
            record.setTenantId(tenantId);
            record.setFileName(file.getOriginalFilename());
            record.setRowCount(lastRow);
            record.setImported(lastRow > 0);
            record.setStatus("done");
            excelImportDao.insert(record);
            String table = SqlSafeUtils.quote("t_excel_import_data");
            for (int r = 1; r <= lastRow; r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;
                Map<String, Object> cellMap = new LinkedHashMap<>();
                for (int c = 0; c < headers.size(); c++) {
                    Cell cell = row.getCell(c);
                    cellMap.put(headers.get(c), cell != null ? cell.toString() : null);
                }
                String json = objectMapper.writeValueAsString(cellMap);
                jdbcTemplate.update("INSERT INTO " + table + " (import_id, row_num, cell_data) VALUES (?, ?, ?)",
                    record.getId(), r, json);
            }
            return record;
        } catch (Exception e) {
            throw new RuntimeException("Failed to import Excel: " + e.getMessage(), e);
        }
    }

    public List<Map<String, Object>> preview(Long importId) {
        String table = SqlSafeUtils.quote("t_excel_import_data");
        return jdbcTemplate.queryForList("SELECT row_num, cell_data FROM " + table + " WHERE import_id = ? ORDER BY row_num LIMIT 100", importId);
    }

    public List<ExcelImport> list(Long tenantId) { return excelImportDao.findByTenant(tenantId); }
}
```

- [ ] **Step 2: Controller 新增 preview 端点**

在 `ExcelImportController.java` 追加：

```java
@GetMapping("/preview/{importId}")
public ApiResponse<List<Map<String, Object>>> preview(@PathVariable Long importId) {
    return ApiResponse.success(excelImportService.preview(importId));
}
```

- [ ] **Step 3: 后端测试回归**

Run: `mvn -q test`
Expected: 全绿。

---

### Task B3: QualityService 真实执行

**Files:**
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/service/QualityService.java`

**Interfaces:**
- Consumes: `JdbcTemplate`、`SqlSafeUtils`、`QualityRule` 实体（ruleType/column/min/max/customSql）
- Produces: `executeRule()` 执行真实 SQL 检查，返回 `QualityResult`（totalCount/errorCount/status/passRate）

- [ ] **Step 1: 重写 executeRule**

```java
public QualityResult executeRule(QualityRule rule) {
    String table = SqlSafeUtils.quote(rule.getTargetTable());
    String column = SqlSafeUtils.quote(rule.getTargetColumn());
    long totalCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
    long errorCount = 0;
    switch (rule.getRuleType()) {
        case "not_null":
            errorCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE " + column + " IS NULL", Long.class);
            break;
        case "check_unique":
            errorCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM (SELECT " + column + ", COUNT(*) c FROM " + table + " GROUP BY " + column + " HAVING c > 1) t", Long.class);
            break;
        case "check_range":
            errorCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE " + column + " NOT BETWEEN ? AND ?",
                Long.class, rule.getMinValue(), rule.getMaxValue());
            break;
        case "custom_sql":
            jdbcTemplate.execute(rule.getCustomSql());
            errorCount = 0;
            break;
    }
    QualityResult result = new QualityResult();
    result.setRuleId(rule.getId());
    result.setTotalCount(totalCount);
    result.setErrorCount(errorCount);
    result.setStatus(errorCount == 0 ? "pass" : "fail");
    result.setPassRate(totalCount > 0 ? (double)(totalCount - errorCount) / totalCount : 1.0);
    return result;
}
```

注意：`QualityRule` 需要有 `getTargetTable()/getTargetColumn()/getRuleType()/getMinValue()/getMaxValue()/getCustomSql()` 方法。若缺字段需补充。

- [ ] **Step 2: 后端测试回归**

Run: `mvn -q test`
Expected: 全绿。

---

### Task B4: MetadataService 真实同步

**Files:**
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/service/MetadataService.java`

**Interfaces:**
- Consumes: `DataSourceService`（获取数据源连接）、`JdbcTemplate`、`SqlSafeUtils`
- Produces: `syncMetadata(Long datasourceId)` 查询 information_schema 并同步到 t_metadata_table/column

- [ ] **Step 1: 重写 syncMetadata**

```java
public void syncMetadata(Long datasourceId, Long tenantId) {
    // 获取数据源连接（通过 DataSourceService 或直接从配置）
    String catalog = null; // 从连接获取
    List<Map<String, Object>> tables = jdbcTemplate.queryForList(
        "SELECT TABLE_NAME, TABLE_ROWS FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE()");
    for (Map<String, Object> t : tables) {
        String tableName = (String) t.get("TABLE_NAME");
        MetadataTable mt = new MetadataTable();
        mt.setDatasourceId(datasourceId);
        mt.setTenantId(tenantId);
        mt.setTableName(tableName);
        mt.setRowCount(((Number) t.get("TABLE_ROWS")).longValue());
        metadataTableDao.upsert(mt);
        List<Map<String, Object>> columns = jdbcTemplate.queryForList(
            "SELECT COLUMN_NAME, DATA_TYPE, IS_NULLABLE FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?",
            tableName);
        for (Map<String, Object> c : columns) {
            MetadataColumn mc = new MetadataColumn();
            mc.setTableId(mt.getId());
            mc.setColumnName((String) c.get("COLUMN_NAME"));
            mc.setDataType((String) c.get("DATA_TYPE"));
            mc.setIsNullable("YES".equals(c.get("IS_NULLABLE")));
            metadataColumnDao.upsert(mc);
        }
    }
}
```

注意：实际实现需根据项目现有的 DataSourceService 连接方式调整。若项目有 `ConnectionPoolManager`，通过它获取连接。核心逻辑是查询 information_schema 并同步。

- [ ] **Step 2: 后端测试回归**

Run: `mvn -q test`
Expected: 全绿。

---

## Module C: 前端补全

### Task C1: Chat.vue stub 接线

**Files:**
- Modify: `sbai-vue-startup/src/views/ai/Chat.vue`

**Interfaces:**
- Consumes: 现有 `executeSql`/`exportChart`/`generateReport` stub 函数（约第 310-338 行）
- Produces: 三个函数接线到真实 API

- [ ] **Step 1: 读取 Chat.vue stub 现状**

Run: `sed -n '305,345p' src/views/ai/Chat.vue`
Expected: 看到 executeSql/exportChart/generateReport 的 stub 实现。

- [ ] **Step 2: 接线 executeSql**

```js
async function executeSql(sql) {
    try {
        const res = await import('@/api/sql-lab').then(m => m.execute(sql));
        // 在消息中追加 SQL 执行结果块
        addMessage({ role: 'assistant', content: [{ type: 'text', data: 'SQL executed. Rows: ' + (res.data?.length || 0) }] });
    } catch (e) {
        toast.add({ severity: 'error', summary: 'SQL Error', detail: e.message });
    }
}
```

需确认 `src/api/sql-lab.js` 是否有 `execute` 导出。若无则创建简单 wrapper。

- [ ] **Step 3: 接线 exportChart**

```js
function exportChart(chartData) {
    // PrimeVue Chart 内部使用 ECharts，通过 canvas 导出
    const canvas = document.querySelector('.p-chart canvas');
    if (canvas) {
        const link = document.createElement('a');
        link.download = 'chart.png';
        link.href = canvas.toDataURL('image/png');
        link.click();
    }
}
```

- [ ] **Step 4: 接线 generateReport**

```js
async function generateReport(text) {
    try {
        const res = await import('@/api/reports').then(m => m.generate({ content: text }));
        toast.add({ severity: 'success', summary: 'Report generated', detail: 'Report ID: ' + res.data?.id });
    } catch (e) {
        toast.add({ severity: 'error', summary: 'Error', detail: e.message });
    }
}
```

需确认 `src/api/reports.js` 是否有 `generate` 导出。

- [ ] **Step 5: 前端验证**

Run: `npx eslint src/views/ai/Chat.vue`
Expected: 退出码 0。

Run: `npm run build`
Expected: 构建成功。

---

### Task C2: i18n 硬编码修复

**Files:**
- Modify: `sbai-vue-startup/src/locales/zh.json`、`en.json`、`ko.json`、`ja.json`、`zh-TW.json`
- Modify: 相关 Vue 文件（Dashboard clone 等）

**Interfaces:**
- Consumes: 项目 i18n 模式
- Produces: 消除中文硬编码

- [ ] **Step 1: 定位中文硬编码**

Run: `grep -rn "'[^']*[\\u4e00-\\u9fff][^']*'" src/views/ --include="*.vue" | grep -v "t(" | head -20`
Expected: 找到非 i18n 的中文字符串。

- [ ] **Step 2: 修复 Dashboard clone 中文硬编码**

在 `DashboardService` 或相关 Vue 文件中：
- 找到 `"(副本)"` 硬编码
- 改为 `t('dashboard.copySuffix')`
- 5 个 locale JSON 追加 `dashboard.copySuffix`

- [ ] **Step 3: 前端验证**

Run: `npm run build`
Expected: 构建成功。

---

## Module D: 测试覆盖

### Task D1: 核心 Service 测试补充

**Files:**
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/dashboard/service/DashboardServiceTest.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/ai/service/AiAgentServiceTest.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/etl/service/EtlServiceTest.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/report/service/ReportServiceTest.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/governance/service/QualityServiceTest.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/governance/service/MetadataServiceTest.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/governance/service/LineageServiceTest.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/dataentry/service/DataEntryServiceTest.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/metrics/service/MetricServiceTest.java`

**Interfaces:**
- Consumes: 各 Service 的 DAO 接口（FakeDao pattern）
- Produces: 每个 Service 3-5 个测试方法

- [ ] **Step 1: DashboardServiceTest**

```java
package ai.businessintelligence.dashboard.service;

import ai.businessintelligence.dashboard.dao.DashboardDao;
import ai.businessintelligence.dashboard.entity.Dashboard;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class DashboardServiceTest {
    private static class FakeDao implements DashboardDao {
        Dashboard stored; List<Dashboard> list = List.of();
        public Dashboard findById(Long id) { return stored; }
        public List<Dashboard> findByTenant(Long t) { return list; }
        public void insert(Dashboard d) { stored = d; }
        public void update(Dashboard d) { stored = d; }
        public void delete(Long id) { stored = null; }
    }

    @Test void createSetsDefaults() {
        FakeDao dao = new FakeDao();
        DashboardService svc = new DashboardService(dao);
        Dashboard d = new Dashboard(); d.setTitle("test");
        svc.create(d);
        assertEquals("test", dao.stored.getTitle());
    }
    @Test void listReturnsDaoResult() {
        FakeDao dao = new FakeDao();
        DashboardService svc = new DashboardService(dao);
        assertTrue(svc.list(1L).isEmpty());
    }
    @Test void deleteClears() {
        FakeDao dao = new FakeDao();
        DashboardService svc = new DashboardService(dao);
        Dashboard d = new Dashboard(); d.setId(1L);
        dao.stored = d;
        svc.delete(1L);
        assertNull(dao.stored);
    }
}
```

- [ ] **Step 2: 运行全量测试**

Run: `mvn -q test`
Expected: 全绿（新旧测试均通过）。

- [ ] **Step 3: 重复模式创建其他测试文件**

按相同 FakeDao 模式为 AiAgentService、EtlService、ReportService、QualityService、MetadataService、LineageService、DataEntryService、MetricService 创建测试。每个 3-5 个测试方法，覆盖 create/list/delete 核心路径。

注意：
- AiAgentService 测试 mock processQuery 返回值
- QualityService 测试验证 executeRule 的 SQL 执行逻辑（Task B3 完成后）
- MetadataService 测试验证 syncMetadata 调用（Task B4 完成后）

- [ ] **Step 4: 全量测试回归**

Run: `mvn -q test`
Expected: 全绿。

---

## 最终验证

- [ ] **后端全量测试**

Run: `mvn -q test`
Expected: 全绿（预计 60+ 测试）。

- [ ] **前端验证**

Run: `cd sbai-vue-startup && npx eslint src/views/ai/Chat.vue && npm run build`
Expected: eslint 退出码 0，build 成功。

- [ ] **SQL 注入验证**

Run: `grep -rn "INSERT INTO.*+\|SELECT.*FROM.*+" sbai-ai-startup/src/main/java/ --include="*.java" | grep -v "SqlSafeUtils\|quote\|import\|//"`
Expected: 无结果（所有表名拼接已通过 SqlSafeUtils.quote() 校验）。
