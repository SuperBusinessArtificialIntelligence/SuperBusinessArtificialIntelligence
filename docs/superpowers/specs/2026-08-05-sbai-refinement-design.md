# SBAI 功能完善与细化设计说明书

> 日期：2026-08-05
> 范围：G1-G15 已实现功能的安全加固、存根实现、前端补全、测试覆盖

## 1. 背景与目标

G1-G15 功能已全部实现并通过最终审查。本次完善旨在将实现从"功能可用"提升至"生产就绪"，聚焦安全漏洞修复、存根功能补全、输入校验加强和测试覆盖扩展。

## 2. 模块划分

### 模块 A：安全加固

#### A1: SQL 注入修复

**问题**：`DataEntryService.java:68` 和 `EtlExecutionEngine.java:278,290` 直接拼接表名到 SQL。

**方案**：
- 新增 `SqlSafeUtils.validateTableName(String name)` 工具方法：正则校验 `^[a-zA-Z0-9_]+$`（仅允许字母数字下划线），非法则抛 `IllegalArgumentException`
- 表名用反引号包裹：`` ` + validatedName + ` ``
- `DataEntryService.insertFormData()` 和 `previewTable()` 调用前校验
- `EtlExecutionEngine` 的 `TRUNCATE TABLE` 和 `INSERT INTO` 调用前校验

**文件**：
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/common/SqlSafeUtils.java`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/service/DataEntryService.java`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/etl/engine/EtlExecutionEngine.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/common/SqlSafeUtilsTest.java`

#### A2: 租户隔离

**问题**：所有 Controller 硬编码 `tenantId=1L`，无租户边界。

**方案**：
- 新增 `TenantContext`（ThreadLocal 存储当前租户 ID）
- 新增 `TenantInterceptor`（HandlerInterceptor），从请求头 `X-Tenant-Id` 或 JWT claims 提取 tenantId，存入 TenantContext；请求结束后 clear
- 注册拦截器到 `WebMvcConfigurer`
- 所有 Controller/Service 的 `1L` 改为 `TenantContext.getTenantId()`
- 安全约束：tenantId 不得为 null（未认证请求返回 401）

**文件**：
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/common/TenantContext.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/config/TenantInterceptor.java`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/config/WebConfig.java`（注册拦截器）
- Modify: 所有 Controller（约 15 个）将 `1L` 替换为 `TenantContext.getTenantId()`
- Modify: 需要 tenantId 的 Service（如 TenantUsageService、AiModelService 等）

#### A3: 输入校验

**问题**：Controller 无 `@Valid`，Entity 无校验注解，GlobalExceptionHandler 未被使用。

**方案**：
- Entity 类加 Bean Validation 注解：`@NotBlank`（name 等必填字段）、`@Size`（长度限制）、`@Email`（邮箱格式）
- Controller 方法参数加 `@Valid` 或 `@Validated`
- 确认 `GlobalExceptionHandler` 已处理 `MethodArgumentNotValidException`（若无则补充）

**文件**：
- Modify: Entity 类（TenantUsage、AiModel、MaskingRule、ExcelImport、License 等约 6 个）
- Modify: Controller 类（加 `@Validated`）

### 模块 B：存根实现

#### B1: Excel 解析

**问题**：`ExcelImportService` 仅读行数不解析内容。

**方案**：
- 引入 Apache POI 依赖（`poi-ooxml`，pom.xml）
- `ExcelImportService.importFile(MultipartFile file)`：解析第一个 sheet，提取表头 + 数据行，存入 `t_excel_import_data` 表（新增表：id/import_id/row_num/cell_data JSON）
- 返回导入结果（行数、列数、 preview 数据）

**文件**：
- Modify: `sbai-ai-startup/pom.xml`（加 poi-ooxml 依赖）
- Create: `sbai-ai-startup/src/main/resources/db/mysql/migration_009_excel_import_data.sql`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/config/SchemaInitializer.java`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/service/ExcelImportService.java`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/dataentry/controller/ExcelImportController.java`（preview 端点）
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/dataentry/service/ExcelImportServiceTest.java`（补充）

#### B2: 质量规则执行

**问题**：`QualityService.executeRule()` 永远返回 pass。

**方案**：
- `executeRule(QualityRule rule)` 根据 `ruleType` 执行不同 SQL：
  - `not_null`：`SELECT COUNT(*) FROM {table} WHERE {column} IS NULL`
  - `check_unique`：`SELECT {column}, COUNT(*) c FROM {table} GROUP BY {column} HAVING c > 1`
  - `check_range`：`SELECT COUNT(*) FROM {table} WHERE {column} NOT BETWEEN {min} AND {max}`
  - `custom_sql`：直接执行用户提供的 SQL
- 结果写入 `t_quality_result`（totalCount/errorCount/status/passRate）
- 表名校验用 SqlSafeUtils

**文件**：
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/service/QualityService.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/governance/service/QualityServiceTest.java`

#### B3: 元数据同步

**问题**：`MetadataService.syncMetadata()` 创建假数据。

**方案**：
- `syncMetadata(Long datasourceId)` 通过 DataSourceService 获取连接，查询 `information_schema.tables` 和 `information_schema.columns`
- 同步到 `t_metadata_table`（tableName/columnCount/rowCount）和 `t_metadata_column`（columnName/dataType/isNullable）
- 表名/列名校验用 SqlSafeUtils

**文件**：
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/service/MetadataService.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/governance/service/MetadataServiceTest.java`

### 模块 C：前端补全

#### C1: Chat.vue stub 接线

- `executeSql(sql)`：调用 `src/api/sql-lab.js` 的 execute API，结果显示在消息块中
- `exportChart(chartData)`：用 ECharts 实例的 `getDataURL()` 导出 PNG 并触发下载
- `generateReport(text)`：调用 `src/api/reports.js` 的 generate API
- "搜索知识库"按钮：调用 `src/api/knowledge.js` 的 search API
- "插入模板"按钮：调用 `src/api/templates.js` 的 list API 并弹选择 Dialog
- "附件"和"语音"保持禁用（需外部服务）

**文件**：
- Modify: `sbai-vue-startup/src/views/ai/Chat.vue`

#### C2: i18n 硬编码修复

- `DashboardService.clone()` 中 "(副本)" 改为 `t('dashboard.copy')`
- 其他发现的中文硬编码

**文件**：
- Modify: `sbai-vue-startup/src/locales/zh.json`（追加 dashboard.copy）
- Modify: `sbai-vue-startup/src/views/dashboard/` 相关文件

### 模块 D：测试覆盖

为以下 Service 补充 JUnit 5 纯单测（FakeDao/mock pattern）：

| Service | 测试文件 | 测试数 |
|---------|---------|--------|
| DashboardService | DashboardServiceTest | 5+ |
| AiAgentService | AiAgentServiceTest | 4+ |
| EtlService | EtlServiceTest | 4+ |
| ReportService | ReportServiceTest | 3+ |
| QualityService | QualityServiceTest | 4+ |
| MetadataService | MetadataServiceTest | 3+ |
| LineageService | LineageServiceTest | 3+ |
| DataEntryService | DataEntryServiceTest | 4+ |
| MetricService | MetricServiceTest | 3+ |

## 3. 执行顺序

1. **模块 A**（安全加固）— 优先级最高，安全基础
2. **模块 B**（存根实现）— 功能补全
3. **模块 C**（前端补全）— UX 改善
4. **模块 D**（测试覆盖）— 质量保障

## 4. 约束

- 后端沿用现有 Spring Boot 3.3.5 + JdbcTemplate 分层模式
- 前端沿用 Vue 3.4 + PrimeVue 4 + Tailwind
- 迁移脚本遵循 `CREATE TABLE IF NOT EXISTS` + `INSERT IGNORE` 幂等模式
- 所有改动需通过 `mvn -q test`（后端）+ `npx eslint` + `npm run build`（前端）
- 非 git 仓库，不 commit
