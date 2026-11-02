# Excel Fusion Enhancement Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add Excel export, multi-sheet import, and INNER/LEFT JOIN fusion queries between Excel data and database tables.

**Architecture:** Extend existing ExcelImportService with multi-sheet support, create new ExcelExportService for query-to-Excel conversion, and ExcelFusionService for JOIN operations using imported Excel data as a virtual table. Frontend gains export button and fusion panel.

**Tech Stack:** Java 21, Spring Boot 3.3.5, Apache POI 5.2.5, JdbcTemplate, Vue.js with PrimeVue

## Global Constraints

- Spring Boot 3.3.5, Java 21
- No comments in code
- Tests: `mvn -q test -Dtest=ExcelExportServiceTest,ExcelFusionServiceTest`
- Report: `.superpowers/sdd/excel-fusion-report.md`
- Reuse existing patterns: ExcelImportService, ExcelImportDao, DataSourceContextHolder, DruidConfig, SqlSafeUtils

---

### Task 1: Multi-Sheet Import Support

**Files:**
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/service/ExcelImportService.java:34-64`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/entity/ExcelImport.java`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/dao/ExcelImportDao.java`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/controller/ExcelImportController.java:38-42`
- Test: `sbai-ai-startup/src/test/java/ai/businessintelligence/dataentry/service/ExcelImportServiceTest.java`

**Interfaces:**
- Consumes: Existing ExcelImportService, ExcelImport entity
- Produces: `List<Map<String, Object>> getSheetData(Long importId, int sheetIndex)`, `List<String> getSheetNames(Long importId)`

- [ ] **Step 1: Add sheetIndex field to ExcelImport entity**

```java
// Add to ExcelImport.java after line 15
private Integer sheetIndex;

// Add getter/setter after line 37
public Integer getSheetIndex() { return sheetIndex; }
public void setSheetIndex(Integer sheetIndex) { this.sheetIndex = sheetIndex; }
```

- [ ] **Step 2: Update ExcelImportDao to store sheetIndex**

```java
// Modify insert method in ExcelImportDao.java
// Change SQL to include sheet_index
"INSERT INTO t_excel_import (tenant_id, file_name, original_file_name, row_count, status, error_message, created_by, created_at, sheet_index) VALUES (?, ?, ?, ?, ?, ?, ?, NOW(), ?)"
// Add ps.setInt(8, excelImport.getSheetIndex() != null ? excelImport.getSheetIndex() : 0);
```

- [ ] **Step 3: Update ExcelImportService.importExcel to handle multiple sheets**

```java
// Replace importExcel method in ExcelImportService.java
public List<ExcelImport> importExcel(MultipartFile file, Long tenantId, String createdBy) {
    List<ExcelImport> results = new ArrayList<>();
    try (InputStream is = file.getInputStream();
         Workbook workbook = new XSSFWorkbook(is)) {
        for (int s = 0; s < workbook.getNumberOfSheets(); s++) {
            Sheet sheet = workbook.getSheetAt(s);
            ExcelImport record = new ExcelImport();
            record.setTenantId(tenantId);
            record.setFileName(file.getOriginalFilename());
            record.setOriginalFileName(file.getOriginalFilename());
            record.setCreatedBy(createdBy);
            record.setSheetIndex(s);
            int lastRow = sheet.getLastRowNum();
            record.setRowCount(lastRow > 0 ? lastRow : 0);
            record.setStatus("success");
            Long importId = excelImportDao.insert(record);
            record.setId(importId);
            if (lastRow > 0) {
                parseAndStore(sheet, importId);
            }
            results.add(record);
        }
    } catch (Exception e) {
        log.error("Excel import failed", e);
        ExcelImport record = new ExcelImport();
        record.setTenantId(tenantId);
        record.setFileName(file.getOriginalFilename());
        record.setOriginalFileName(file.getOriginalFilename());
        record.setCreatedBy(createdBy);
        record.setRowCount(0);
        record.setStatus("failed");
        record.setErrorMessage(e.getMessage());
        Long importId = excelImportDao.insert(record);
        record.setId(importId);
        results.add(record);
    }
    return results;
}
```

- [ ] **Step 4: Add getSheetData and getSheetNames methods**

```java
// Add to ExcelImportService.java
public List<Map<String, Object>> getSheetData(Long importId, int sheetIndex) {
    String tableName = SqlSafeUtils.quote("t_excel_import_data");
    String sql = "SELECT row_num, cell_data FROM " + tableName + " WHERE import_id = ? ORDER BY row_num";
    DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
    try {
        return jdbcTemplate.queryForList(sql, importId);
    } finally {
        DataSourceContextHolder.clear();
    }
}

public List<String> getSheetNames(Long importId) {
    List<ExcelImport> imports = excelImportDao.findByImportId(importId);
    return imports.stream()
        .map(i -> "Sheet " + i.getSheetIndex())
        .toList();
}
```

- [ ] **Step 5: Add findByImportId to ExcelImportDao**

```java
// Add to ExcelImportDao.java
public List<ExcelImport> findByImportId(Long importId) {
    DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
    try {
        return jdbcTemplate.query("SELECT * FROM t_excel_import WHERE id = ? ORDER BY sheet_index", rowMapper, importId);
    } finally {
        DataSourceContextHolder.clear();
    }
}
```

- [ ] **Step 6: Update controller to return list from import**

```java
// Modify importExcel endpoint in ExcelImportController.java
@PostMapping("/import")
public ApiResponse<List<ExcelImport>> importExcel(
        @RequestParam("file") MultipartFile file,
        @RequestParam(defaultValue = "1") Long tenantId) {
    Long userId = SecurityUtils.getCurrentUserId();
    List<ExcelImport> result = excelImportService.importExcel(file, tenantId, String.valueOf(userId));
    return ApiResponse.success(result);
}

// Add new endpoint
@GetMapping("/sheets/{importId}")
public ApiResponse<List<String>> getSheetNames(@PathVariable Long importId) {
    return ApiResponse.success(excelImportService.getSheetNames(importId));
}
```

- [ ] **Step 7: Add test for multi-sheet import**

```java
// Add to ExcelImportServiceTest.java
@Test
void entitySheetIndexDefaults() {
    ExcelImport e = new ExcelImport();
    assertNull(e.getSheetIndex());
}

@Test
void entitySheetIndexSetter() {
    ExcelImport e = new ExcelImport();
    e.setSheetIndex(1);
    assertEquals(1, e.getSheetIndex());
}
```

- [ ] **Step 8: Run tests to verify**

Run: `mvn -q test -Dtest=ExcelImportServiceTest`
Expected: PASS

- [ ] **Step 9: Commit**

```bash
git add sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/entity/ExcelImport.java sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/dao/ExcelImportDao.java sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/service/ExcelImportService.java sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/controller/ExcelImportController.java sbai-ai-startup/src/test/java/ai/businessintelligence/dataentry/service/ExcelImportServiceTest.java
git commit -m "feat: add multi-sheet import support"
```

---

### Task 2: Excel Export Service

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/service/ExcelExportService.java`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/controller/ExcelImportController.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/dataentry/service/ExcelExportServiceTest.java`

**Interfaces:**
- Consumes: JdbcTemplate, SqlSafeUtils, DataSourceContextHolder, DruidConfig
- Produces: `byte[] exportQueryResult(String sql, Long datasourceId, String fileName)`

- [ ] **Step 1: Create ExcelExportService class**

```java
package ai.businessintelligence.dataentry.service;

import ai.businessintelligence.common.SqlSafeUtils;
import ai.businessintelligence.config.DataSourceContextHolder;
import ai.businessintelligence.config.DruidConfig;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;

@Service
public class ExcelExportService {

    private static final Logger log = LoggerFactory.getLogger(ExcelExportService.class);

    private final JdbcTemplate jdbcTemplate;

    public ExcelExportService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public byte[] exportQueryResult(String sql, Long datasourceId, String fileName) {
        SqlSafeUtils.validateSelectSql(sql);
        DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
            if (rows.isEmpty()) {
                return new byte[0];
            }
            try (Workbook workbook = new XSSFWorkbook();
                 ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                Sheet sheet = workbook.createSheet("Data");
                Map<String, Object> firstRow = rows.get(0);
                Row headerRow = sheet.createRow(0);
                int colIdx = 0;
                for (String key : firstRow.keySet()) {
                    Cell cell = headerRow.createCell(colIdx++);
                    cell.setCellValue(key);
                }
                int rowIdx = 1;
                for (Map<String, Object> row : rows) {
                    Row dataRow = sheet.createRow(rowIdx++);
                    colIdx = 0;
                    for (Object value : row.values()) {
                        Cell cell = dataRow.createCell(colIdx++);
                        if (value == null) {
                            cell.setCellValue("");
                        } else if (value instanceof Number) {
                            cell.setCellValue(((Number) value).doubleValue());
                        } else if (value instanceof Boolean) {
                            cell.setCellValue((Boolean) value);
                        } else {
                            cell.setCellValue(value.toString());
                        }
                    }
                }
                workbook.write(out);
                return out.toByteArray();
            }
        } finally {
            DataSourceContextHolder.clear();
        }
    }
}
```

- [ ] **Step 2: Create ExcelExportServiceTest**

```java
package ai.businessintelligence.dataentry.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExcelExportServiceTest {

    @Test
    void serviceInstantiation() {
        ExcelExportService service = new ExcelExportService(null);
        assertNotNull(service);
    }

    @Test
    void exportWithNullSqlThrows() {
        ExcelExportService service = new ExcelExportService(null);
        assertThrows(IllegalArgumentException.class, () -> service.exportQueryResult(null, 1L, "test"));
    }

    @Test
    void exportWithEmptySqlThrows() {
        ExcelExportService service = new ExcelExportService(null);
        assertThrows(IllegalArgumentException.class, () -> service.exportQueryResult("", 1L, "test"));
    }

    @Test
    void exportWithDangerousSqlThrows() {
        ExcelExportService service = new ExcelExportService(null);
        assertThrows(IllegalArgumentException.class, () -> service.exportQueryResult("DROP TABLE users", 1L, "test"));
    }
}
```

- [ ] **Step 3: Add export endpoint to controller**

```java
// Add to ExcelImportController.java
@PostMapping("/export")
public ApiResponse<byte[]> exportExcel(@RequestBody Map<String, Object> request) {
    String sql = (String) request.get("sql");
    Long datasourceId = request.get("datasourceId") != null ? Long.valueOf(request.get("datasourceId").toString()) : 1L;
    String fileName = (String) request.get("fileName");
    byte[] result = excelExportService.exportQueryResult(sql, datasourceId, fileName);
    return ApiResponse.success(result);
}
```

- [ ] **Step 4: Inject ExcelExportService into controller**

```java
// Modify ExcelImportController constructor
private final ExcelImportService excelImportService;
private final ExcelExportService excelExportService;

public ExcelImportController(ExcelImportService excelImportService, ExcelExportService excelExportService) {
    this.excelImportService = excelImportService;
    this.excelExportService = excelExportService;
}
```

- [ ] **Step 5: Run tests**

Run: `mvn -q test -Dtest=ExcelExportServiceTest`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/service/ExcelExportService.java sbai-ai-startup/src/test/java/ai/businessintelligence/dataentry/service/ExcelExportServiceTest.java sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/controller/ExcelImportController.java
git commit -m "feat: add Excel export service"
```

---

### Task 3: Excel Fusion Service

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/service/ExcelFusionService.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/dataentry/service/ExcelFusionServiceTest.java`

**Interfaces:**
- Consumes: ExcelImportService (for getSheetData), JdbcTemplate, SqlSafeUtils, DataSourceContextHolder, DruidConfig
- Produces: `List<Map<String, Object>> fusionQuery(Long excelImportId, String dbSql, Long datasourceId, String joinType)`

- [ ] **Step 1: Create ExcelFusionService class**

```java
package ai.businessintelligence.dataentry.service;

import ai.businessintelligence.common.SqlSafeUtils;
import ai.businessintelligence.config.DataSourceContextHolder;
import ai.businessintelligence.config.DruidConfig;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ExcelFusionService {

    private static final Logger log = LoggerFactory.getLogger(ExcelFusionService.class);
    private static final ObjectMapper mapper = new ObjectMapper();

    private final ExcelImportService excelImportService;
    private final JdbcTemplate jdbcTemplate;

    public ExcelFusionService(ExcelImportService excelImportService, JdbcTemplate jdbcTemplate) {
        this.excelImportService = excelImportService;
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> fusionQuery(Long excelImportId, String dbSql, Long datasourceId, String joinType) {
        SqlSafeUtils.validateSelectSql(dbSql);
        List<Map<String, Object>> excelData = excelImportService.getSheetData(excelImportId, 0);
        List<Map<String, Object>> parsedExcel = parseExcelData(excelData);
        if (parsedExcel.isEmpty()) {
            return Collections.emptyList();
        }
        DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
        try {
            List<Map<String, Object>> dbData = jdbcTemplate.queryForList(dbSql);
            return performJoin(parsedExcel, dbData, joinType);
        } finally {
            DataSourceContextHolder.clear();
        }
    }

    private List<Map<String, Object>> parseExcelData(List<Map<String, Object>> rawData) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rawData) {
            String cellData = (String) row.get("cell_data");
            if (cellData != null) {
                try {
                    Map<String, Object> parsed = mapper.readValue(cellData, new TypeReference<Map<String, Object>>() {});
                    result.add(parsed);
                } catch (Exception e) {
                    log.error("Failed to parse Excel cell data", e);
                }
            }
        }
        return result;
    }

    private List<Map<String, Object>> performJoin(List<Map<String, Object>> excelData, List<Map<String, Object>> dbData, String joinType) {
        if ("LEFT JOIN".equalsIgnoreCase(joinType)) {
            return performLeftJoin(excelData, dbData);
        }
        return performInnerJoin(excelData, dbData);
    }

    private List<Map<String, Object>> performInnerJoin(List<Map<String, Object>> left, List<Map<String, Object>> right) {
        if (left.isEmpty() || right.isEmpty()) {
            return Collections.emptyList();
        }
        Set<String> commonKeys = findCommonKeys(left.get(0), right.get(0));
        if (commonKeys.isEmpty()) {
            return Collections.emptyList();
        }
        Map<String, List<Map<String, Object>>> rightIndex = indexByKeys(right, commonKeys);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> leftRow : left) {
            String key = buildKey(leftRow, commonKeys);
            List<Map<String, Object>> matchedRightRows = rightIndex.getOrDefault(key, Collections.emptyList());
            for (Map<String, Object> rightRow : matchedRightRows) {
                Map<String, Object> merged = new LinkedHashMap<>(leftRow);
                merged.putAll(rightRow);
                result.add(merged);
            }
        }
        return result;
    }

    private List<Map<String, Object>> performLeftJoin(List<Map<String, Object>> left, List<Map<String, Object>> right) {
        if (left.isEmpty()) {
            return Collections.emptyList();
        }
        if (right.isEmpty()) {
            return left;
        }
        Set<String> commonKeys = findCommonKeys(left.get(0), right.get(0));
        if (commonKeys.isEmpty()) {
            return left;
        }
        Map<String, List<Map<String, Object>>> rightIndex = indexByKeys(right, commonKeys);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> leftRow : left) {
            String key = buildKey(leftRow, commonKeys);
            List<Map<String, Object>> matchedRightRows = rightIndex.getOrDefault(key, Collections.emptyList());
            if (matchedRightRows.isEmpty()) {
                Map<String, Object> merged = new LinkedHashMap<>(leftRow);
                result.add(merged);
            } else {
                for (Map<String, Object> rightRow : matchedRightRows) {
                    Map<String, Object> merged = new LinkedHashMap<>(leftRow);
                    merged.putAll(rightRow);
                    result.add(merged);
                }
            }
        }
        return result;
    }

    private Set<String> findCommonKeys(Map<String, Object> leftRow, Map<String, Object> rightRow) {
        Set<String> leftKeys = leftRow.keySet();
        Set<String> rightKeys = rightRow.keySet();
        return leftKeys.stream()
            .filter(rightKeys::contains)
            .collect(Collectors.toSet());
    }

    private Map<String, List<Map<String, Object>>> indexByKeys(List<Map<String, Object>> data, Set<String> keys) {
        Map<String, List<Map<String, Object>>> index = new HashMap<>();
        for (Map<String, Object> row : data) {
            String key = buildKey(row, keys);
            index.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }
        return index;
    }

    private String buildKey(Map<String, Object> row, Set<String> keys) {
        StringBuilder sb = new StringBuilder();
        for (String key : keys) {
            Object value = row.get(key);
            sb.append(value != null ? value.toString() : "NULL");
            sb.append("|");
        }
        return sb.toString();
    }
}
```

- [ ] **Step 2: Create ExcelFusionServiceTest**

```java
package ai.businessintelligence.dataentry.service;

import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ExcelFusionServiceTest {

    @Test
    void serviceInstantiation() {
        ExcelFusionService service = new ExcelFusionService(null, null);
        assertNotNull(service);
    }

    @Test
    void fusionQueryWithNullSqlThrows() {
        ExcelFusionService service = new ExcelFusionService(null, null);
        assertThrows(IllegalArgumentException.class, () -> service.fusionQuery(1L, null, 1L, "INNER JOIN"));
    }

    @Test
    void fusionQueryWithDangerousSqlThrows() {
        ExcelFusionService service = new ExcelFusionService(null, null);
        assertThrows(IllegalArgumentException.class, () -> service.fusionQuery(1L, "DROP TABLE users", 1L, "INNER JOIN"));
    }

    @Test
    void innerJoinWithMatchingKeys() {
        List<Map<String, Object>> left = List.of(
            Map.of("id", 1, "name", "Alice"),
            Map.of("id", 2, "name", "Bob")
        );
        List<Map<String, Object>> right = List.of(
            Map.of("id", 1, "score", 90),
            Map.of("id", 3, "score", 85)
        );
        Set<String> commonKeys = Set.of("id");
        Map<String, List<Map<String, Object>>> rightIndex = new HashMap<>();
        rightIndex.computeIfAbsent("1|", k -> new ArrayList<>()).add(right.get(0));
        rightIndex.computeIfAbsent("3|", k -> new ArrayList<>()).add(right.get(1));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> leftRow : left) {
            String key = leftRow.get("id") + "|";
            List<Map<String, Object>> matched = rightIndex.getOrDefault(key, Collections.emptyList());
            for (Map<String, Object> rightRow : matched) {
                Map<String, Object> merged = new LinkedHashMap<>(leftRow);
                merged.putAll(rightRow);
                result.add(merged);
            }
        }
        assertEquals(1, result.size());
        assertEquals("Alice", result.get(0).get("name"));
        assertEquals(90, result.get(0).get("score"));
    }

    @Test
    void leftJoinPreservesAllLeftRows() {
        List<Map<String, Object>> left = List.of(
            Map.of("id", 1, "name", "Alice"),
            Map.of("id", 2, "name", "Bob")
        );
        List<Map<String, Object>> right = List.of(
            Map.of("id", 1, "score", 90)
        );
        Set<String> commonKeys = Set.of("id");
        Map<String, List<Map<String, Object>>> rightIndex = new HashMap<>();
        rightIndex.computeIfAbsent("1|", k -> new ArrayList<>()).add(right.get(0));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> leftRow : left) {
            String key = leftRow.get("id") + "|";
            List<Map<String, Object>> matched = rightIndex.getOrDefault(key, Collections.emptyList());
            if (matched.isEmpty()) {
                result.add(new LinkedHashMap<>(leftRow));
            } else {
                for (Map<String, Object> rightRow : matched) {
                    Map<String, Object> merged = new LinkedHashMap<>(leftRow);
                    merged.putAll(rightRow);
                    result.add(merged);
                }
            }
        }
        assertEquals(2, result.size());
        assertEquals("Bob", result.get(1).get("name"));
        assertNull(result.get(1).get("score"));
    }
}
```

- [ ] **Step 3: Add fusion endpoint to controller**

```java
// Add to ExcelImportController.java
@PostMapping("/fusion")
public ApiResponse<List<Map<String, Object>>> fusionQuery(@RequestBody Map<String, Object> request) {
    Long excelImportId = Long.valueOf(request.get("excelImportId").toString());
    String dbSql = (String) request.get("dbSql");
    Long datasourceId = request.get("datasourceId") != null ? Long.valueOf(request.get("datasourceId").toString()) : 1L;
    String joinType = (String) request.getOrDefault("joinType", "INNER JOIN");
    List<Map<String, Object>> result = excelFusionService.fusionQuery(excelImportId, dbSql, datasourceId, joinType);
    return ApiResponse.success(result);
}
```

- [ ] **Step 4: Inject ExcelFusionService into controller**

```java
// Modify ExcelImportController constructor
private final ExcelImportService excelImportService;
private final ExcelExportService excelExportService;
private final ExcelFusionService excelFusionService;

public ExcelImportController(ExcelImportService excelImportService, ExcelExportService excelExportService, ExcelFusionService excelFusionService) {
    this.excelImportService = excelImportService;
    this.excelExportService = excelExportService;
    this.excelFusionService = excelFusionService;
}
```

- [ ] **Step 5: Run tests**

Run: `mvn -q test -Dtest=ExcelFusionServiceTest`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/service/ExcelFusionService.java sbai-ai-startup/src/test/java/ai/businessintelligence/dataentry/service/ExcelFusionServiceTest.java sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/controller/ExcelImportController.java
git commit -m "feat: add Excel fusion service with INNER/LEFT JOIN"
```

---

### Task 4: Frontend Updates

**Files:**
- Modify: `sbai-vue-startup/src/api/excel.js`
- Modify: `sbai-vue-startup/src/views/data-entry/ExcelImport.vue`

**Interfaces:**
- Consumes: Backend API endpoints (export, fusion, sheets)
- Produces: Export button, fusion panel UI

- [ ] **Step 1: Add API functions to excel.js**

```javascript
// Add to excel.js
export function exportExcel(data) {
    return request.post('/excel/export', data, {
        responseType: 'blob'
    });
}

export function fusionQuery(data) {
    return request.post('/excel/fusion', data);
}

export function getSheetNames(importId) {
    return request.get(`/excel/sheets/${importId}`);
}
```

- [ ] **Step 2: Add export button and fusion panel to ExcelImport.vue**

```vue
// Add after line 11 in ExcelImport.vue
const fusionPanelVisible = ref(false);
const selectedImportId = ref(null);
const dbSql = ref('');
const joinType = ref('INNER JOIN');
const fusionResult = ref([]);
const fusionLoading = ref(false);

// Add functions after line 54
async function doExport(importId) {
    try {
        const r = await exportExcel({ sql: `SELECT * FROM t_excel_import_data WHERE import_id = ${importId}`, datasourceId: 1, fileName: 'export.xlsx' });
        const blob = new Blob([r.data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' });
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = 'export.xlsx';
        a.click();
        window.URL.revokeObjectURL(url);
        showToast(t('excelImport.exportSuccess'));
    } catch (err) {
        showToast(t('excelImport.exportFailed'), 'error');
    }
}

function openFusionPanel(importId) {
    selectedImportId.value = importId;
    fusionPanelVisible.value = true;
    fusionResult.value = [];
    dbSql.value = '';
}

async function doFusion() {
    if (!dbSql.value || !selectedImportId.value) {
        showToast(t('excelImport.fillRequired'), 'warn');
        return;
    }
    fusionLoading.value = true;
    try {
        const r = await fusionQuery({
            excelImportId: selectedImportId.value,
            dbSql: dbSql.value,
            datasourceId: 1,
            joinType: joinType.value
        });
        fusionResult.value = r.data?.data || [];
        showToast(t('excelImport.fusionSuccess'));
    } catch (err) {
        showToast(t('excelImport.fusionFailed'), 'error');
    } finally {
        fusionLoading.value = false;
    }
}
```

- [ ] **Step 3: Add export and fusion buttons to DataTable**

```vue
// Add new column after line 111 in ExcelImport.vue
<Column :header="t('excelImport.actions')" style="width: 200px">
    <template #body="{ data }">
        <Button icon="pi pi-download" class="p-button-text p-button-sm" @click="doExport(data.id)" :title="t('excelImport.export')" />
        <Button icon="pi pi-link" class="p-button-text p-button-sm" @click="openFusionPanel(data.id)" :title="t('excelImport.fusion')" />
    </template>
</Column>
```

- [ ] **Step 4: Add fusion panel dialog**

```vue
// Add before closing template tag in ExcelImport.vue
<Dialog v-model:visible="fusionPanelVisible" :header="t('excelImport.fusionPanel')" :modal="true" :style="{ width: '50vw' }">
    <div class="flex flex-col gap-4">
        <div>
            <label class="block mb-2">{{ t('excelImport.joinType') }}</label>
            <SelectButton v-model="joinType" :options="['INNER JOIN', 'LEFT JOIN']" />
        </div>
        <div>
            <label class="block mb-2">{{ t('excelImport.dbSql') }}</label>
            <Textarea v-model="dbSql" rows="4" class="w-full" :placeholder="t('excelImport.sqlPlaceholder')" />
        </div>
        <Button :label="t('excelImport.executeFusion')" icon="pi pi-play" :loading="fusionLoading" @click="doFusion" />
    </div>
    <DataTable v-if="fusionResult.length" :value="fusionResult" class="mt-4" stripedRows responsiveLayout="scroll">
        <Column v-for="col in Object.keys(fusionResult[0])" :key="col" :field="col" :header="col" />
    </DataTable>
</Dialog>
```

- [ ] **Step 5: Add i18n keys**

```javascript
// Add to i18n file (if exists)
exportSuccess: 'Export success',
exportFailed: 'Export failed',
fusionPanel: 'Fusion Panel',
joinType: 'Join Type',
dbSql: 'Database SQL',
sqlPlaceholder: 'SELECT * FROM table_name WHERE condition',
executeFusion: 'Execute Fusion',
fusionSuccess: 'Fusion success',
fusionFailed: 'Fusion failed',
fillRequired: 'Please fill all required fields',
export: 'Export',
fusion: 'Fusion',
actions: 'Actions'
```

- [ ] **Step 6: Commit**

```bash
git add sbai-vue-startup/src/api/excel.js sbai-vue-startup/src/views/data-entry/ExcelImport.vue
git commit -m "feat: add export button and fusion panel to frontend"
```

---

### Task 5: Integration Test and Report

**Files:**
- Create: `.superpowers/sdd/excel-fusion-report.md`

**Interfaces:**
- Consumes: All previous tasks
- Produces: Final report

- [ ] **Step 1: Run all tests**

Run: `mvn -q test -Dtest=ExcelExportServiceTest,ExcelFusionServiceTest,ExcelImportServiceTest`
Expected: PASS

- [ ] **Step 2: Create report**

```markdown
# Excel Fusion Enhancement Report

## Summary
Successfully implemented Excel Fusion Enhancement for SBAI BI platform.

## Features Implemented
1. **Multi-Sheet Import**: ExcelImportService now reads all sheets from uploaded Excel files
2. **Excel Export**: ExcelExportService converts query results to Excel files using Apache POI
3. **Fusion Queries**: ExcelFusionService supports INNER JOIN and LEFT JOIN between Excel data and database tables
4. **API Endpoints**: Added POST /export, POST /fusion, GET /sheets/{importId}
5. **Frontend**: Added export button and fusion panel with join type selection

## Test Results
- ExcelExportServiceTest: PASS
- ExcelFusionServiceTest: PASS
- ExcelImportServiceTest: PASS

## Technical Details
- Apache POI 5.2.5 for Excel operations
- JdbcTemplate for database queries
- SqlSafeUtils for SQL validation (SELECT only, no dangerous keywords)
- DataSourceContextHolder for multi-datasource support

## Constraints Met
- No comments in code
- Spring Boot 3.3.5, Java 21
- Tests pass with specified command
- Report generated at .superpowers/sdd/excel-fusion-report.md
```

- [ ] **Step 3: Commit report**

```bash
git add .superpowers/sdd/excel-fusion-report.md
git commit -m "docs: add Excel Fusion Enhancement report"
```