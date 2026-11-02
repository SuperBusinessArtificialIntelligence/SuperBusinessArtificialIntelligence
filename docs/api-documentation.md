# SBAI API Documentation

> Super Business Artificial Intelligence Backend API Reference
> Base URL: `http://localhost:8080/api/v1`

---

## Module: AuthController

Base path: `/api/v1/auth`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| POST | /login | @RequestBody LoginRequest | ApiResponse\<LoginResponse\> | User login |
| POST | /register | @RequestBody RegisterRequest | ApiResponse\<Void\> | User registration |
| POST | /refresh | @RequestBody Map (refreshToken) | ApiResponse\<LoginResponse\> | Refresh access token |
| POST | /logout | - | ApiResponse\<Void\> | User logout |

---

## Module: UserController

Base path: `/api/v1/users`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| GET | /me | - | ApiResponse\<User\> | Get current user info |
| GET | / | @RequestParam page (default 1), @RequestParam size (default 20) | ApiResponse\<PageResult\<User\>\> | List all users (ADMIN only) |
| GET | /roles | - | ApiResponse\<List\<Role\>\> | List all roles |
| GET | /permissions | - | ApiResponse\<List\<Permission\>\> | List all permissions |

---

## Module: AiController

Base path: `/api/v1/ai`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| POST | /sessions | @RequestBody Map (title, agentType) | ApiResponse\<AiSession\> | Create AI chat session |
| GET | /sessions | - | ApiResponse\<List\<AiSession\>\> | List user sessions |
| GET | /sessions/{id} | @PathVariable Long id | ApiResponse\<Map\> | Get session with messages |
| DELETE | /sessions/{id} | @PathVariable Long id | ApiResponse\<Void\> | Delete session |
| POST | /sessions/{id}/messages | @PathVariable Long id, @RequestBody AiQueryRequest | ApiResponse\<AiQueryResponse\> | Send message to session |
| GET | /sessions/{id}/messages | @PathVariable Long id | ApiResponse\<List\<AiMessage\>\> | Get session messages |
| POST | /query | @RequestBody AiQueryRequest | ApiResponse\<AiQueryResponse\> | Quick query (auto-creates session) |
| GET | /forecast | @RequestParam points (default 12) | ApiResponse\<List\<Map\>\> | Generate forecast data |
| GET | /attribution | @RequestParam dimensions, @RequestParam total (1.0), @RequestParam base (1.0) | ApiResponse\<Map\<String, Double\>\> | Compute attribution analysis |

---

## Module: AiModelController

Base path: `/api/v1/ai/models`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| GET | / | - | ApiResponse\<List\<AiModel\>\> | List all AI models |
| POST | / | @RequestBody AiModel | ApiResponse\<AiModel\> | Create AI model |
| PUT | /{id} | @PathVariable Long id, @RequestBody AiModel | ApiResponse\<AiModel\> | Update AI model |
| DELETE | /{id} | @PathVariable Long id | ApiResponse\<Void\> | Delete AI model |

---

## Module: VersionController

Base path: `/api/v1/system/version`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| GET | / | - | ApiResponse\<Map\<String, String\>\> | Get system version info |

---

## Module: TenantController

Base path: `/api/v1/system/tenants`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| POST | / | @RequestBody Tenant | ApiResponse\<Long\> | Create tenant |
| GET | / | - | ApiResponse\<List\<Tenant\>\> | List all tenants |
| GET | /{id} | @PathVariable Long id | ApiResponse\<Tenant\> | Get tenant by ID |
| PUT | /{id} | @PathVariable Long id, @RequestBody Tenant | ApiResponse\<Void\> | Update tenant |

---

## Module: TenantUsageController

Base path: `/api/v1/system/usage`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| GET | / | - | ApiResponse\<List\<TenantUsage\>\> | List tenant usage records |
| POST | /{resourceType} | @PathVariable String resourceType | ApiResponse\<Void\> | Increment resource usage |
| POST | /{resourceType}/dec | @PathVariable String resourceType | ApiResponse\<Void\> | Decrement resource usage |

---

## Module: ConfigController

Base path: `/api/v1/system/configs`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| GET | / | - | ApiResponse\<List\<SystemConfig\>\> | List all system configs |
| GET | /{key} | @PathVariable String key | ApiResponse\<SystemConfig\> | Get config by key |
| PUT | /{key} | @PathVariable String key, @RequestBody SystemConfig | ApiResponse\<Void\> | Update config |
| GET | /group/{group} | @PathVariable String group | ApiResponse\<List\<SystemConfig\>\> | Get configs by group |

---

## Module: LicenseController

Base path: `/api/v1/license`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| GET | / | @RequestParam tenantId (default 1) | ApiResponse\<Map\> | Get license info (edition, validity, daysLeft) |

---

## Module: DataSourceController

Base path: `/api/v1/datasources`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| GET | / | @RequestParam tenantId (default 1) | ApiResponse\<List\<DataSourceConfig\>\> | List data sources |
| POST | / | @RequestBody DataSourceConfig | ApiResponse\<DataSourceConfig\> | Create data source |
| GET | /{id} | @PathVariable Long id | ApiResponse\<DataSourceConfig\> | Get data source by ID |
| PUT | /{id} | @PathVariable Long id, @RequestBody DataSourceConfig | ApiResponse\<Void\> | Update data source |
| DELETE | /{id} | @PathVariable Long id | ApiResponse\<Void\> | Delete data source |
| POST | /{id}/test | @PathVariable Long id | ApiResponse\<Boolean\> | Test connection |
| GET | /{id}/schemas | @PathVariable Long id | ApiResponse\<List\<String\>\> | List schemas |
| GET | /{id}/tables | @PathVariable Long id, @RequestParam schema (default "public") | ApiResponse\<List\<String\>\> | List tables |
| GET | /{id}/columns | @PathVariable Long id, @RequestParam schema, @RequestParam table | ApiResponse\<List\<ColumnInfo\>\> | List columns |
| POST | /{id}/query | @PathVariable Long id, @RequestBody Map (sql) | ApiResponse\<List\<Map\>\> | Execute SQL query |
| GET | /types | - | ApiResponse\<List\<DataSourceType\>\> | List supported data source types |

---

## Module: DashboardController

Base path: `/api/v1/dashboards`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| GET | / | @RequestParam tenantId (default 1), @RequestParam search (optional) | ApiResponse\<List\<Dashboard\>\> | List dashboards |
| POST | / | @RequestBody Dashboard | ApiResponse\<Dashboard\> | Create dashboard |
| GET | /{id} | @PathVariable Long id | ApiResponse\<Map\> | Get dashboard with charts |
| PUT | /{id} | @PathVariable Long id, @RequestBody Dashboard | ApiResponse\<Void\> | Update dashboard |
| DELETE | /{id} | @PathVariable Long id | ApiResponse\<Void\> | Delete dashboard |
| POST | /{id}/publish | @PathVariable Long id | ApiResponse\<Void\> | Publish dashboard |
| POST | /{id}/clone | @PathVariable Long id | ApiResponse\<Dashboard\> | Clone dashboard |

---

## Module: ChartController

Base path: `/api/v1/charts`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| GET | / | @RequestParam tenantId (default 1) | ApiResponse\<List\<Chart\>\> | List charts |
| POST | / | @RequestBody Chart | ApiResponse\<Chart\> | Create chart |
| GET | /{id} | @PathVariable Long id | ApiResponse\<Chart\> | Get chart by ID |
| PUT | /{id} | @PathVariable Long id, @RequestBody Chart | ApiResponse\<Void\> | Update chart |
| DELETE | /{id} | @PathVariable Long id | ApiResponse\<Void\> | Delete chart |
| POST | /{id}/data | @PathVariable Long id | ApiResponse\<List\<Map\>\> | Execute chart data query |
| GET | /types | - | ApiResponse\<List\<Map\<String, String\>\>\> | List chart types |

---

## Module: ReportController

Base path: `/api/v1/reports`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| GET | / | @RequestParam tenantId (default 1) | ApiResponse\<List\<ReportDefinition\>\> | List reports |
| POST | / | @RequestBody ReportDefinition | ApiResponse\<ReportDefinition\> | Create report |
| GET | /{id} | @PathVariable Long id | ApiResponse\<ReportDefinition\> | Get report by ID |
| PUT | /{id} | @PathVariable Long id, @RequestBody ReportDefinition | ApiResponse\<Void\> | Update report |
| DELETE | /{id} | @PathVariable Long id | ApiResponse\<Void\> | Delete report |
| POST | /{id}/generate | @PathVariable Long id | ApiResponse\<String\> | Generate report |
| GET | /{id}/export | @PathVariable Long id, @RequestParam format (default "pdf") | ResponseEntity\<byte[]\> | Export report (PDF/Excel) |

---

## Module: ReportTemplateController

Base path: `/api/v1/report-templates`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| GET | / | @RequestParam category (optional), @RequestParam search (optional) | ApiResponse\<List\<ReportTemplate\>\> | List templates |
| POST | / | @RequestBody ReportTemplate | ApiResponse\<ReportTemplate\> | Create template |
| DELETE | /{id} | @PathVariable Long id | ApiResponse\<Void\> | Delete template |

---

## Module: MetricController

Base path: `/api/v1/metrics`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| GET | / | @RequestParam tenantId (default 1) | ApiResponse\<List\<MetricDefinition\>\> | List metrics |
| POST | / | @RequestBody MetricDefinition | ApiResponse\<MetricDefinition\> | Create metric |
| GET | /{id} | @PathVariable Long id | ApiResponse\<MetricDefinition\> | Get metric by ID |
| PUT | /{id} | @PathVariable Long id, @RequestBody MetricDefinition | ApiResponse\<Void\> | Update metric |
| DELETE | /{id} | @PathVariable Long id | ApiResponse\<Void\> | Delete metric |
| POST | /{id}/calculate | @PathVariable Long id | ApiResponse\<MetricValue\> | Calculate metric value |
| GET | /{id}/values | @PathVariable Long id, @RequestParam periodType (default "daily"), @RequestParam start, @RequestParam end | ApiResponse\<List\<MetricValue\>\> | Get metric values |

---

## Module: MetadataController

Base path: `/api/v1/governance/metadata`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| GET | / | - | ApiResponse\<List\<MetadataTable\>\> | List metadata tables |
| GET | /{id} | @PathVariable Long id | ApiResponse\<Map\> | Get table detail with columns |
| GET | /search | @RequestParam q (keyword) | ApiResponse\<List\<MetadataTable\>\> | Search metadata |
| POST | /sync/{datasourceId} | @PathVariable Long datasourceId | ApiResponse\<Void\> | Sync metadata from data source |

---

## Module: QualityController

Base path: `/api/v1/governance/quality`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| POST | /rules | @RequestBody QualityRule | ApiResponse\<Long\> | Create quality rule |
| GET | /rules | - | ApiResponse\<List\<QualityRule\>\> | List quality rules |
| PUT | /rules/{id} | @PathVariable Long id, @RequestBody QualityRule | ApiResponse\<Void\> | Update quality rule |
| DELETE | /rules/{id} | @PathVariable Long id | ApiResponse\<Void\> | Delete quality rule |
| POST | /rules/{id}/execute | @PathVariable Long id | ApiResponse\<QualityResult\> | Execute quality rule |
| GET | /rules/{id}/results | @PathVariable Long id, @RequestParam limit (default 20) | ApiResponse\<List\<QualityResult\>\> | Get rule execution results |

---

## Module: MaskingController

Base path: `/api/v1/governance/masking`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| GET | / | - | ApiResponse\<List\<MaskingRule\>\> | List masking rules |
| POST | / | @RequestBody MaskingRule | ApiResponse\<Void\> | Create masking rule |
| PUT | /{id} | @PathVariable Long id, @RequestBody MaskingRule | ApiResponse\<Void\> | Update masking rule |
| DELETE | /{id} | @PathVariable Long id | ApiResponse\<Void\> | Delete masking rule |

---

## Module: LineageController

Base path: `/api/v1/governance/lineage`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| GET | /{tableId} | @PathVariable Long tableId | ApiResponse\<Map\> | Get full lineage graph |
| GET | /{tableId}/upstream | @PathVariable Long tableId | ApiResponse\<List\<LineageEdge\>\> | Get upstream lineage |
| GET | /{tableId}/downstream | @PathVariable Long tableId | ApiResponse\<List\<LineageEdge\>\> | Get downstream lineage |

---

## Module: MonitorController

Base path: `/api/v1/monitor`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| GET | /health | - | ApiResponse\<SystemHealth\> | Get system health |
| GET | /stats | @RequestParam startDate, @RequestParam endDate | ApiResponse\<Map\> | Get monitoring stats |
| GET | /cluster | - | ApiResponse\<List\<ClusterNode\>\> | Get cluster node status |

---

## Module: AuditController

Base path: `/api/v1/monitor/audit-logs`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| GET | / | @RequestParam userId, action, startDate, endDate, page (default 1), size (default 20) | ApiResponse\<PageResult\<AuditLog\>\> | Query audit logs |
| GET | /stats | @RequestParam startDate, endDate | ApiResponse\<Map\> | Get audit log stats |

---

## Module: EtlController

Base path: `/api/v1/etl`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| POST | /pipelines | @RequestBody EtlPipeline | ApiResponse\<EtlPipeline\> | Create ETL pipeline |
| GET | /pipelines | @RequestParam tenantId (default 1) | ApiResponse\<List\<EtlPipeline\>\> | List pipelines |
| GET | /pipelines/{id} | @PathVariable Long id | ApiResponse\<EtlPipeline\> | Get pipeline by ID |
| PUT | /pipelines/{id} | @PathVariable Long id, @RequestBody EtlPipeline | ApiResponse\<Void\> | Update pipeline |
| DELETE | /pipelines/{id} | @PathVariable Long id | ApiResponse\<Void\> | Delete pipeline |
| POST | /pipelines/{id}/run | @PathVariable Long id | ApiResponse\<EtlTaskRun\> | Run pipeline |
| GET | /pipelines/{id}/runs | @PathVariable Long id | ApiResponse\<List\<EtlTaskRun\>\> | Get pipeline run history |

---

## Module: OlapController

Base path: `/api/v1/olap`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| POST | /cubes | @RequestBody CubeDefinition | ApiResponse\<CubeDefinition\> | Create OLAP cube |
| GET | /cubes | @RequestParam tenantId (default 1) | ApiResponse\<List\<CubeDefinition\>\> | List cubes |
| GET | /cubes/{id} | @PathVariable Long id | ApiResponse\<CubeDefinition\> | Get cube by ID |
| POST | /query | @RequestBody CubeQueryRequest | ApiResponse\<List\<Map\>\> | Execute cube query |

---

## Module: KnowledgeController

Base path: `/api/v1/knowledge`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| POST | /upload | @RequestParam file, @RequestParam tenantId (default 1) | ApiResponse\<KnowledgeDocument\> | Upload knowledge document |
| GET | /documents | @RequestParam tenantId (default 1) | ApiResponse\<List\<KnowledgeDocument\>\> | List documents |
| DELETE | /documents/{id} | @PathVariable Long id | ApiResponse\<Void\> | Delete document |
| POST | /documents/{id}/reindex | @PathVariable Long id | ApiResponse\<Void\> | Reindex document |
| GET | /search | @RequestParam q, @RequestParam tenantId (default 1), @RequestParam limit (default 20) | ApiResponse\<List\<SearchResult\>\> | Search knowledge base |
| GET | /settings | @RequestParam tenantId (default 1) | ApiResponse\<KnowledgeSetting\> | Get knowledge settings |
| PUT | /settings | @RequestBody KnowledgeSetting | ApiResponse\<Void\> | Update knowledge settings |

---

## Module: ExcelImportController

Base path: `/api/v1/excel`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| POST | /import | @RequestParam file, @RequestParam tenantId (default 1) | ApiResponse\<ExcelImport\> | Import Excel file |
| GET | /imports | @RequestParam tenantId (default 1) | ApiResponse\<List\<ExcelImport\>\> | List imports |
| GET | /preview/{importId} | @PathVariable Long importId | ApiResponse\<List\<Map\>\> | Preview import data |

---

## Module: DataEntryController

Base path: `/api/v1/data-entry`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| POST | /forms | @RequestBody DataEntryForm | ApiResponse\<DataEntryForm\> | Create data entry form |
| GET | /forms | @RequestParam tenantId (default 1) | ApiResponse\<List\<DataEntryForm\>\> | List forms |
| GET | /forms/{id} | @PathVariable Long id | ApiResponse\<DataEntryForm\> | Get form by ID |
| DELETE | /forms/{id} | @PathVariable Long id | ApiResponse\<Void\> | Delete form |
| POST | /records | @RequestBody DataEntryRecord | ApiResponse\<DataEntryRecord\> | Submit data entry record |
| GET | /records/{formId} | @PathVariable Long formId | ApiResponse\<List\<DataEntryRecord\>\> | Get records for form |

---

## Module: NotificationController

Base path: `/api/v1/notifications`

| Method | Path | Parameters | Return | Description |
|--------|------|------------|--------|-------------|
| GET | / | @RequestParam page (default 1), @RequestParam size (default 20) | ApiResponse\<PageResult\<NotificationRecord\>\> | List notifications |
| GET | /unread/count | - | ApiResponse\<Map\<String, Long\>\> | Get unread count |
| PUT | /{id}/read | @PathVariable Long id | ApiResponse\<Void\> | Mark as read |
| PUT | /read-all | - | ApiResponse\<Void\> | Mark all as read |
| DELETE | /{id} | @PathVariable Long id | ApiResponse\<Void\> | Delete notification |

---

## Common Response Format

```json
{
  "code": 200,
  "message": "success",
  "data": { ... }
}
```

Error codes:
- `990002` — Not found
- `404` — Resource not found
- Other codes follow HTTP semantics
