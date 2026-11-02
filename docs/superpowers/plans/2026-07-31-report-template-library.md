# 报告模板库 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 把 `/reports/edit/new` 左侧硬编码模板面板升级为完整模板库：后端 `t_report_template` 表 + 迁移种子（14 个系统模板，6 分类）+ `report-templates` API（列表/另存为个人模板/删除个人模板），前端面板重构为系统/我的模板切换、分类筛选、搜索、真实内容迷你预览、点击套用完整页面配置。

**Architecture:** 后端新增 ReportTemplate 实体/Dao/Service/Controller（复制既有 Report 模块惯例），模板存 DB（`migration_003_report_templates.sql` 幂等种子，`SchemaInitializer` 在 schema.sql 后执行它）；`ReportTemplateDao.insert` 用 KeyHolder 取回自增 id + tenant 默认 1。前端 `src/views/reports/Editor.vue` 左面板重构（3/6/3 栅格），迷你预览用固定 420×594 基准 + transform scale 缩放到 A4 比例卡片。

**Tech Stack:** Spring Boot 3.3.5 + Spring JDBC（`JdbcTemplate`）+ Vue 3.4 + PrimeVue 4.3.1（PrimeVueResolver 自动导入，模板内不手动 import）+ axios（`@/api`）。

## Global Constraints

- 后端零新增依赖；前端零新增 npm 依赖；不引入 Pinia
- 模板内容 HTML 为语义化标签（h1/h2/h3/p/ul/table），**禁止内联样式**（SchemaInitializer 以 `;` 切分 SQL，内容含 `;` 会破坏脚本）
- 不写代码注释；不执行 git 操作（本项目非 git 仓库）；任务结束写 `.superpowers/sdd/task-N-report.md` 报告文件替代 commit
- 后端验收门：`mvn -q compile`（`sbai-ai-startup` 下，预期 exit 0）+ 重启后端 + API curl 实测
- 前端验收门：`npx vite build`（`sbai-vue-startup` 下，预期约 6.3-6.7s，仅 chunk 体积警告）+ locale 校验脚本（5 语言键集一致、按键排序、无 null）
- i18n 经 `t('namespace.key')` 点路径访问；locale 更新用 Python 脚本（ensure_ascii=False），键集 5 语言必须一致
- 后端运行态：`mvn spring-boot:run`（当前由后台进程持有 :8080，日志 `/tmp/sbai-ai-startup.log`；重启方法见各任务步骤）
- 接口契约：`GET /api/v1/report-templates?category=&search=`；`POST` body 为 camelCase 全配置；`DELETE /{id}` 仅个人模板

---

### Task 1: 后端数据模型（migration + SchemaInitializer + Entity + Dao）

**Files:**
- Create: `sbai-ai-startup/src/main/resources/db/mysql/migration_003_report_templates.sql`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/config/SchemaInitializer.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/report/entity/ReportTemplate.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/report/dao/ReportTemplateDao.java`

**Interfaces:**
- Consumes: `DataSourceContextHolder`/`DruidConfig`（既有）、`ReportTemplate`（本任务建）
- Produces: `ReportTemplate` 实体（字段见下）；`ReportTemplateDao` 方法 `findForTenant(Long tenantId, String category, String search)`、`insert(ReportTemplate)`、`deletePersonal(Long tenantId, Long id)` 返回受影响行数——供 Task 2 的 Service 调用

- [ ] **Step 1: 新建 migration_003_report_templates.sql（DDL + 14 系统模板种子）**

创建 `sbai-ai-startup/src/main/resources/db/mysql/migration_003_report_templates.sql`。DDL 如下（CREATE TABLE IF NOT EXISTS 幂等）：

```sql
-- ============================================================
-- Migration 003: Report Templates
-- Idempotent: CREATE TABLE IF NOT EXISTS + INSERT IGNORE.
-- Content HTML is semantic markup WITHOUT inline styles or
-- semicolons (SchemaInitializer splits statements on ';').
-- ============================================================
CREATE TABLE IF NOT EXISTS t_report_template (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    category VARCHAR(64) NOT NULL COMMENT 'finance/sales/marketing/hr/ops/general',
    name_key VARCHAR(128) COMMENT '系统模板 locale 键；个人模板为 NULL',
    name VARCHAR(128) NOT NULL COMMENT '展示名（个人模板存用户输入）',
    content_html MEDIUMTEXT,
    style_template VARCHAR(32) DEFAULT 'Professional',
    page_size VARCHAR(16) DEFAULT 'A4',
    orientation VARCHAR(16) DEFAULT 'Portrait',
    margin_top INT DEFAULT 25,
    margin_bottom INT DEFAULT 25,
    margin_left INT DEFAULT 20,
    margin_right INT DEFAULT 20,
    header_text VARCHAR(256),
    footer_text VARCHAR(256),
    is_system TINYINT DEFAULT 1,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_tenant_cat (tenant_id, category),
    UNIQUE KEY uk_name_key (name_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

种子数据（14 个系统模板，`name_key` 为 locale 键，`name` 为英文回退标签；全部 `;` 免费、无内联样式；`INSERT IGNORE` 依赖 `uk_name_key` 幂等）。追加到同一文件：

```sql
-- finance
INSERT IGNORE INTO t_report_template (tenant_id, category, name_key, name, content_html, style_template, page_size, orientation, margin_top, margin_bottom, margin_left, margin_right, header_text, footer_text, is_system) VALUES
(1, 'finance', 'tplFinanceMonthly', 'Finance Monthly', '<h1>Finance Monthly Report</h1><h3>Period</h3><p>Month placeholder</p><h3>Key Metrics</h3><table border="1" cellpadding="6"><tr><th>Metric</th><th>This Month</th><th>Last Month</th><th>Change</th></tr><tr><td>Revenue</td><td>1,200,000</td><td>1,050,000</td><td>+14.3%</td></tr><tr><td>Gross Profit</td><td>680,000</td><td>590,000</td><td>+15.3%</td></tr><tr><td>Net Profit</td><td>420,000</td><td>360,000</td><td>+16.7%</td></tr></table><h3>Summary</h3><p>Placeholder text for financial highlights and variance analysis</p>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Finance Monthly', 'Confidential', 1),
(1, 'finance', 'tplFinanceProfit', 'Profit Statement', '<h1>Profit Statement</h1><h3>Period</h3><p>Quarter placeholder</p><table border="1" cellpadding="6"><tr><th>Item</th><th>Amount</th></tr><tr><td>Revenue</td><td>5,600,000</td></tr><tr><td>Cost of Sales</td><td>3,200,000</td></tr><tr><td>Gross Profit</td><td>2,400,000</td></tr><tr><td>Operating Expenses</td><td>1,100,000</td></tr><tr><td>Net Profit</td><td>1,300,000</td></tr></table><h3>Notes</h3><ul><li>Placeholder for margin analysis</li><li>Placeholder for cost drivers</li></ul>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Profit Statement', 'Confidential', 1),
(1, 'finance', 'tplFinanceBudget', 'Budget Review', '<h1>Budget Review</h1><h3>Overview</h3><p>Placeholder for budget period and review scope</p><table border="1" cellpadding="6"><tr><th>Department</th><th>Budget</th><th>Actual</th><th>Variance</th></tr><tr><td>Sales</td><td>500,000</td><td>520,000</td><td>+4%</td></tr><tr><td>Marketing</td><td>300,000</td><td>290,000</td><td>-3.3%</td></tr><tr><td>R&D</td><td>400,000</td><td>410,000</td><td>+2.5%</td></tr></table><h3>Action Items</h3><ul><li>Placeholder for over-budget departments</li><li>Placeholder for reallocation proposal</li></ul>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Budget Review', 'Confidential', 1),
-- sales
INSERT IGNORE INTO t_report_template (tenant_id, category, name_key, name, content_html, style_template, page_size, orientation, margin_top, margin_bottom, margin_left, margin_right, header_text, footer_text, is_system) VALUES
(1, 'sales', 'tplSalesWeekly', 'Sales Weekly', '<h1>Sales Weekly Report</h1><h3>Week</h3><p>Week placeholder</p><h3>Highlights</h3><ul><li>Placeholder for top deals closed</li><li>Placeholder for pipeline changes</li></ul><table border="1" cellpadding="6"><tr><th>Rep</th><th>Quota</th><th>Achieved</th><th>Achievement</th></tr><tr><td>Rep A</td><td>100,000</td><td>118,000</td><td>118%</td></tr><tr><td>Rep B</td><td>100,000</td><td>92,000</td><td>92%</td></tr><tr><td>Rep C</td><td>100,000</td><td>105,000</td><td>105%</td></tr></table>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Sales Weekly', 'Internal', 1),
(1, 'sales', 'tplSalesFunnel', 'Sales Funnel', '<h1>Sales Funnel</h1><h3>Stage Breakdown</h3><table border="1" cellpadding="6"><tr><th>Stage</th><th>Count</th><th>Value</th><th>Conversion</th></tr><tr><td>Lead</td><td>1,200</td><td>2,400,000</td><td>-</td></tr><tr><td>Qualified</td><td>640</td><td>1,500,000</td><td>53%</td></tr><tr><td>Proposal</td><td>310</td><td>920,000</td><td>48%</td></tr><tr><td>Closed Won</td><td>140</td><td>460,000</td><td>45%</td></tr></table><h3>Insights</h3><ul><li>Placeholder for bottleneck stage</li><li>Placeholder for conversion improvement</li></ul>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Sales Funnel', 'Internal', 1),
-- marketing
INSERT IGNORE INTO t_report_template (tenant_id, category, name_key, name, content_html, style_template, page_size, orientation, margin_top, margin_bottom, margin_left, margin_right, header_text, footer_text, is_system) VALUES
(1, 'marketing', 'tplMarketingCampaign', 'Campaign Review', '<h1>Marketing Campaign Review</h1><h3>Campaign</h3><p>Campaign name placeholder</p><h3>Performance</h3><table border="1" cellpadding="6"><tr><th>Channel</th><th>Impressions</th><th>Clicks</th><th>CTR</th><th>Cost</th><th>ROI</th></tr><tr><td>Paid Search</td><td>800,000</td><td>32,000</td><td>4.0%</td><td>45,000</td><td>3.1</td></tr><tr><td>Social</td><td>620,000</td><td>18,600</td><td>3.0%</td><td>28,000</td><td>2.4</td></tr><tr><td>Email</td><td>210,000</td><td>12,600</td><td>6.0%</td><td>6,000</td><td>5.2</td></tr></table><h3>Learnings</h3><ul><li>Placeholder for winning creative</li><li>Placeholder for budget reallocation</li></ul>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Campaign Review', 'Internal', 1),
(1, 'marketing', 'tplMarketingChannel', 'Channel Analysis', '<h1>Channel Analysis</h1><h3>Channel Mix</h3><table border="1" cellpadding="6"><tr><th>Channel</th><th>Sessions</th><th>Conversion</th><th>Revenue</th></tr><tr><td>Organic</td><td>45,000</td><td>2.1%</td><td>320,000</td></tr><tr><td>Direct</td><td>28,000</td><td>3.0%</td><td>285,000</td></tr><tr><td>Referral</td><td>12,000</td><td>1.8%</td><td>72,000</td></tr><tr><td>Paid</td><td>36,000</td><td>2.4%</td><td>290,000</td></tr></table><h3>Recommendations</h3><ul><li>Placeholder for channel optimization</li><li>Placeholder for budget shift</li></ul>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Channel Analysis', 'Internal', 1),
-- hr
INSERT IGNORE INTO t_report_template (tenant_id, category, name_key, name, content_html, style_template, page_size, orientation, margin_top, margin_bottom, margin_left, margin_right, header_text, footer_text, is_system) VALUES
(1, 'hr', 'tplHrMonthly', 'HR Monthly', '<h1>HR Monthly Overview</h1><h3>Month</h3><p>Month placeholder</p><h3>Headcount</h3><table border="1" cellpadding="6"><tr><th>Department</th><th>Headcount</th><th>New Hires</th><th>Leavers</th></tr><tr><td>Engineering</td><td>180</td><td>8</td><td>3</td></tr><tr><td>Sales</td><td>120</td><td>6</td><td>4</td></tr><tr><td>Marketing</td><td>60</td><td>2</td><td>1</td></tr></table><h3>Attrition</h3><p>Placeholder for turnover rate and reasons</p>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'HR Monthly', 'Internal', 1),
(1, 'hr', 'tplHrRecruiting', 'Recruitment Status', '<h1>Recruitment Status</h1><h3>Open Positions</h3><table border="1" cellpadding="6"><tr><th>Position</th><th>Openings</th><th>Applied</th><th>Interviewed</th><th>Offered</th></tr><tr><td>Engineer</td><td>12</td><td>340</td><td>82</td><td>9</td></tr><tr><td>Product</td><td>4</td><td>110</td><td>28</td><td>3</td></tr><tr><td>Design</td><td>3</td><td>95</td><td>22</td><td>2</td></tr></table><h3>Time to Fill</h3><p>Placeholder for average days and bottleneck stages</p>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Recruitment Status', 'Internal', 1),
-- ops
INSERT IGNORE INTO t_report_template (tenant_id, category, name_key, name, content_html, style_template, page_size, orientation, margin_top, margin_bottom, margin_left, margin_right, header_text, footer_text, is_system) VALUES
(1, 'ops', 'tplOpsDaily', 'Ops Daily', '<h1>Operations Daily</h1><h3>Day</h3><p>Date placeholder</p><h3>Key Metrics</h3><table border="1" cellpadding="6"><tr><th>Metric</th><th>Today</th><th>Target</th><th>Status</th></tr><tr><td>Orders</td><td>1,240</td><td>1,200</td><td>On Track</td></tr><tr><td>Fulfillment Rate</td><td>96.2%</td><td>95%</td><td>On Track</td></tr><tr><td>Escalations</td><td>14</td><td>10</td><td>Watch</td></tr></table><h3>Notes</h3><ul><li>Placeholder for incidents</li><li>Placeholder for follow-ups</li></ul>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Ops Daily', 'Internal', 1),
(1, 'ops', 'tplOpsInventory', 'Inventory Review', '<h1>Inventory Review</h1><h3>Warehouse</h3><p>Warehouse placeholder</p><table border="1" cellpadding="6"><tr><th>SKU</th><th>On Hand</th><th>Reserved</th><th>Available</th><th>Stock Level</th></tr><tr><td>SKU-1001</td><td>520</td><td>80</td><td>440</td><td>Healthy</td></tr><tr><td>SKU-1002</td><td>120</td><td>30</td><td>90</td><td>Low</td></tr><tr><td>SKU-1003</td><td>860</td><td>60</td><td>800</td><td>Healthy</td></tr></table><h3>Action Items</h3><ul><li>Placeholder for reorder list</li><li>Placeholder for slow movers</li></ul>', 'Professional', 'A4', 'Landscape', 20, 20, 15, 15, 'Inventory Review', 'Internal', 1),
-- general
INSERT IGNORE INTO t_report_template (tenant_id, category, name_key, name, content_html, style_template, page_size, orientation, margin_top, margin_bottom, margin_left, margin_right, header_text, footer_text, is_system) VALUES
(1, 'general', 'tplBlank', 'Blank Report', '<h1>Report Title</h1><p>Start writing your report here</p>', 'Minimal', 'A4', 'Portrait', 25, 25, 20, 20, '', '', 1),
(1, 'general', 'tplExecutive', 'Executive Summary', '<h1>Executive Summary</h1><h3>Highlights</h3><ul><li>Placeholder for top achievement</li><li>Placeholder for key risk</li><li>Placeholder for strategic recommendation</li></ul><h3>KPIs</h3><table border="1" cellpadding="6"><tr><th>KPI</th><th>Value</th><th>Target</th><th>Status</th></tr><tr><td>Revenue</td><td>5.6M</td><td>5.0M</td><td>On Track</td></tr><tr><td>Profit Margin</td><td>23%</td><td>22%</td><td>On Track</td></tr></table>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Executive Summary', 'Confidential', 1),
(1, 'general', 'tplProjectWeekly', 'Project Weekly', '<h1>Project Weekly</h1><h3>Week</h3><p>Week placeholder</p><h3>Progress</h3><ul><li>Placeholder for completed milestones</li><li>Placeholder for in-flight work</li></ul><h3>Risks</h3><table border="1" cellpadding="6"><tr><th>Risk</th><th>Impact</th><th>Mitigation</th></tr><tr><td>Placeholder</td><td>High</td><td>Placeholder</td></tr></table><h3>Next Steps</h3><ul><li>Placeholder for next week focus</li><li>Placeholder for decisions needed</li></ul>', 'Professional', 'A4', 'Portrait', 25, 25, 20, 20, 'Project Weekly', 'Internal', 1);
```

（合计 14 个：finance 3、sales 2、marketing 2、hr 2、ops 2、general 3。注意 content 与 header_text 中不含 `;`。）

- [ ] **Step 2: SchemaInitializer 增强（schema.sql 后执行 migration_003）**

修改 `sbai-ai-startup/src/main/java/ai/businessintelligence/config/SchemaInitializer.java`，重构出 `executeScript(String path)` 辅助方法并在 `init()` 中依次调用 schema.sql 与 migration_003。整体替换文件内容为：

```java
package ai.businessintelligence.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
public class SchemaInitializer {

    private static final Logger log = LoggerFactory.getLogger(SchemaInitializer.class);

    private final JdbcTemplate jdbcTemplate;

    public SchemaInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void init() {
        try {
            DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
            executeScript("db/mysql/schema.sql");
            executeScript("db/mysql/migration_003_report_templates.sql");
        } catch (Exception e) {
            log.error("Failed to initialize schema", e);
        } finally {
            DataSourceContextHolder.clear();
        }
    }

    private void executeScript(String path) throws IOException {
        ClassPathResource resource = new ClassPathResource(path);
        String sql = StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
        String[] statements = sql.split(";");
        int count = 0;
        for (String stmt : statements) {
            String trimmed = stmt.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("--")) continue;
            try {
                jdbcTemplate.execute(trimmed);
                count++;
            } catch (Exception e) {
                log.warn("Statement skipped (likely already exists): {}", e.getMessage());
            }
        }
        log.info("Schema script executed: {} ({} statements).", path, count);
    }
}
```

- [ ] **Step 3: 新建 ReportTemplate 实体**

创建 `sbai-ai-startup/src/main/java/ai/businessintelligence/report/entity/ReportTemplate.java`：

```java
package ai.businessintelligence.report.entity;

import java.time.LocalDateTime;

public class ReportTemplate {
    private Long id;
    private Long tenantId;
    private String category;
    private String nameKey;
    private String name;
    private String contentHtml;
    private String styleTemplate;
    private String pageSize;
    private String orientation;
    private Integer marginTop;
    private Integer marginBottom;
    private Integer marginLeft;
    private Integer marginRight;
    private String headerText;
    private String footerText;
    private Integer isSystem;
    private String createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer deleted;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getNameKey() { return nameKey; }
    public void setNameKey(String nameKey) { this.nameKey = nameKey; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getContentHtml() { return contentHtml; }
    public void setContentHtml(String contentHtml) { this.contentHtml = contentHtml; }
    public String getStyleTemplate() { return styleTemplate; }
    public void setStyleTemplate(String styleTemplate) { this.styleTemplate = styleTemplate; }
    public String getPageSize() { return pageSize; }
    public void setPageSize(String pageSize) { this.pageSize = pageSize; }
    public String getOrientation() { return orientation; }
    public void setOrientation(String orientation) { this.orientation = orientation; }
    public Integer getMarginTop() { return marginTop; }
    public void setMarginTop(Integer marginTop) { this.marginTop = marginTop; }
    public Integer getMarginBottom() { return marginBottom; }
    public void setMarginBottom(Integer marginBottom) { this.marginBottom = marginBottom; }
    public Integer getMarginLeft() { return marginLeft; }
    public void setMarginLeft(Integer marginLeft) { this.marginLeft = marginLeft; }
    public Integer getMarginRight() { return marginRight; }
    public void setMarginRight(Integer marginRight) { this.marginRight = marginRight; }
    public String getHeaderText() { return headerText; }
    public void setHeaderText(String headerText) { this.headerText = headerText; }
    public String getFooterText() { return footerText; }
    public void setFooterText(String footerText) { this.footerText = footerText; }
    public Integer getIsSystem() { return isSystem; }
    public void setIsSystem(Integer isSystem) { this.isSystem = isSystem; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
}
```

- [ ] **Step 4: 新建 ReportTemplateDao（insert 用 KeyHolder 取回 id）**

创建 `sbai-ai-startup/src/main/java/ai/businessintelligence/report/dao/ReportTemplateDao.java`：

```java
package ai.businessintelligence.report.dao;

import ai.businessintelligence.config.DataSourceContextHolder;
import ai.businessintelligence.config.DruidConfig;
import ai.businessintelligence.report.entity.ReportTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Repository
public class ReportTemplateDao {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<ReportTemplate> rowMapper = (rs, rowNum) -> {
        ReportTemplate t = new ReportTemplate();
        t.setId(rs.getLong("id"));
        t.setTenantId(rs.getLong("tenant_id"));
        t.setCategory(rs.getString("category"));
        t.setNameKey(rs.getString("name_key"));
        t.setName(rs.getString("name"));
        t.setContentHtml(rs.getString("content_html"));
        t.setStyleTemplate(rs.getString("style_template"));
        t.setPageSize(rs.getString("page_size"));
        t.setOrientation(rs.getString("orientation"));
        t.setMarginTop(rs.getInt("margin_top"));
        t.setMarginBottom(rs.getInt("margin_bottom"));
        t.setMarginLeft(rs.getInt("margin_left"));
        t.setMarginRight(rs.getInt("margin_right"));
        t.setHeaderText(rs.getString("header_text"));
        t.setFooterText(rs.getString("footer_text"));
        t.setIsSystem(rs.getInt("is_system"));
        t.setCreatedBy(rs.getString("created_by"));
        t.setCreatedAt(rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null);
        t.setUpdatedAt(rs.getTimestamp("updated_at") != null ? rs.getTimestamp("updated_at").toLocalDateTime() : null);
        t.setDeleted(rs.getInt("deleted"));
        return t;
    };

    public ReportTemplateDao(JdbcTemplate jdbcTemplate) { this.jdbcTemplate = jdbcTemplate; }

    public List<ReportTemplate> findForTenant(Long tenantId, String category, String search) {
        DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
        try {
            StringBuilder sql = new StringBuilder(
                    "SELECT * FROM t_report_template WHERE deleted = 0 AND (is_system = 1 OR tenant_id = ?) ");
            List<Object> args = new ArrayList<>();
            args.add(tenantId);
            if (category != null && !category.isEmpty()) {
                sql.append("AND category = ? ");
                args.add(category);
            }
            if (search != null && !search.isEmpty()) {
                sql.append("AND name LIKE ? ");
                args.add("%" + search + "%");
            }
            sql.append("ORDER BY is_system DESC, id DESC");
            return jdbcTemplate.query(sql.toString(), rowMapper, args.toArray());
        } finally { DataSourceContextHolder.clear(); }
    }

    public void insert(ReportTemplate template) {
        DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
        try {
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO t_report_template (tenant_id, category, name_key, name, content_html, style_template, page_size, orientation, margin_top, margin_bottom, margin_left, margin_right, header_text, footer_text, is_system, created_by, created_at, deleted) " +
                                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, NOW(), 0)",
                        Statement.RETURN_GENERATED_KEYS);
                ps.setLong(1, template.getTenantId() != null ? template.getTenantId() : 1L);
                ps.setString(2, template.getCategory());
                ps.setString(3, template.getNameKey());
                ps.setString(4, template.getName());
                ps.setString(5, template.getContentHtml());
                ps.setString(6, template.getStyleTemplate());
                ps.setString(7, template.getPageSize());
                ps.setString(8, template.getOrientation());
                ps.setObject(9, template.getMarginTop());
                ps.setObject(10, template.getMarginBottom());
                ps.setObject(11, template.getMarginLeft());
                ps.setObject(12, template.getMarginRight());
                ps.setString(13, template.getHeaderText());
                ps.setString(14, template.getFooterText());
                ps.setString(15, template.getCreatedBy());
                return ps;
            }, keyHolder);
            if (keyHolder.getKey() != null) {
                template.setId(keyHolder.getKey().longValue());
            }
        } finally { DataSourceContextHolder.clear(); }
    }

    public int deletePersonal(Long tenantId, Long id) {
        DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
        try {
            return jdbcTemplate.update(
                    "UPDATE t_report_template SET deleted = 1, updated_at = NOW() WHERE id = ? AND is_system = 0 AND tenant_id = ?",
                    id, tenantId);
        } finally { DataSourceContextHolder.clear(); }
    }
}
```

- [ ] **Step 5: 编译**

在 `sbai-ai-startup` 目录执行 `mvn -q compile`。预期：exit 0，无输出。

- [ ] **Step 6: 写报告文件**

创建 `.superpowers/sdd/task-8-report.md`，记录完成内容与编译结果。

---

### Task 2: 后端 Service + Controller + API 实测

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/report/service/ReportTemplateService.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/report/controller/ReportTemplateController.java`

**Interfaces:**
- Consumes: `ReportTemplateDao`（Task 1 产出的 3 个方法）、`ErrorCode`/`BusinessException`（既有）、`SecurityUtils.getCurrentUserId()`（既有）
- Produces: `GET/POST/DELETE /api/v1/report-templates` 三端点；JSON 字段为 camelCase（`nameKey`/`contentHtml`/`isSystem` 等）——Task 4 前端 API 依赖此契约

- [ ] **Step 1: 新建 ReportTemplateService**

创建 `sbai-ai-startup/src/main/java/ai/businessintelligence/report/service/ReportTemplateService.java`：

```java
package ai.businessintelligence.report.service;

import ai.businessintelligence.common.BusinessException;
import ai.businessintelligence.common.ErrorCode;
import ai.businessintelligence.report.dao.ReportTemplateDao;
import ai.businessintelligence.report.entity.ReportTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ReportTemplateService {

    private final ReportTemplateDao reportTemplateDao;

    public ReportTemplateService(ReportTemplateDao reportTemplateDao) {
        this.reportTemplateDao = reportTemplateDao;
    }

    public List<ReportTemplate> list(Long tenantId, String category, String search) {
        return reportTemplateDao.findForTenant(tenantId, category, search);
    }

    public ReportTemplate create(ReportTemplate template) {
        if (template.getName() == null || template.getName().trim().isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "模板名称不能为空");
        }
        if (template.getCategory() == null || template.getCategory().isEmpty()) {
            template.setCategory("general");
        }
        if (template.getStyleTemplate() == null || template.getStyleTemplate().isEmpty()) {
            template.setStyleTemplate("Professional");
        }
        if (template.getPageSize() == null || template.getPageSize().isEmpty()) {
            template.setPageSize("A4");
        }
        if (template.getOrientation() == null || template.getOrientation().isEmpty()) {
            template.setOrientation("Portrait");
        }
        if (template.getMarginTop() == null) template.setMarginTop(25);
        if (template.getMarginBottom() == null) template.setMarginBottom(25);
        if (template.getMarginLeft() == null) template.setMarginLeft(20);
        if (template.getMarginRight() == null) template.setMarginRight(20);
        if (template.getTenantId() == null) template.setTenantId(1L);
        template.setNameKey(null);
        template.setIsSystem(0);
        reportTemplateDao.insert(template);
        return template;
    }

    public void delete(Long tenantId, Long id) {
        int affected = reportTemplateDao.deletePersonal(tenantId, id);
        if (affected == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "模板不存在或系统模板不可删除");
        }
    }
}
```

- [ ] **Step 2: 新建 ReportTemplateController**

创建 `sbai-ai-startup/src/main/java/ai/businessintelligence/report/controller/ReportTemplateController.java`：

```java
package ai.businessintelligence.report.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.common.SecurityUtils;
import ai.businessintelligence.report.entity.ReportTemplate;
import ai.businessintelligence.report.service.ReportTemplateService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/report-templates")
public class ReportTemplateController {

    private final ReportTemplateService reportTemplateService;

    public ReportTemplateController(ReportTemplateService reportTemplateService) {
        this.reportTemplateService = reportTemplateService;
    }

    @GetMapping
    public ApiResponse<List<ReportTemplate>> list(@RequestParam(required = false) String category,
                                                   @RequestParam(required = false) String search) {
        Long userId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(reportTemplateService.list(1L, category, search));
    }

    @PostMapping
    public ApiResponse<ReportTemplate> create(@RequestBody ReportTemplate template) {
        Long userId = SecurityUtils.getCurrentUserId();
        template.setCreatedBy(String.valueOf(userId));
        return ApiResponse.success(reportTemplateService.create(template));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        reportTemplateService.delete(1L, id);
        return ApiResponse.success();
    }
}
```

- [ ] **Step 3: 编译 + 重启 + API 实测**

在 `sbai-ai-startup` 下执行（一条命令内完成重启与验证，后台进程跨 bash 调用会失效）：

```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence/sbai-ai-startup && mvn -q compile && \
for p in $(ps aux | grep -E 'SbaiApplication|spring-boot:run' | grep -v grep | awk '{print $2}'); do kill $p 2>/dev/null; done; \
sleep 3; nohup mvn -q spring-boot:run > /tmp/sbai-ai-startup.log 2>&1 & \
for i in $(seq 1 60); do code=$(curl -s -o /dev/null -w "%{http_code}" -X POST http://localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' -d '{}' 2>/dev/null); if [ "$code" != "000" ]; then echo "up after ${i}s"; break; fi; sleep 1; done; \
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' -d '{"username":"diag","password":"Diag12345!"}' | python3 -c 'import sys,json;print(json.load(sys.stdin)["data"]["token"])'); \
echo "== GET templates (expect 14) =="; curl -s "http://localhost:8080/api/v1/report-templates" -H "Authorization: Bearer $TOKEN" | python3 -c 'import sys,json;d=json.load(sys.stdin);print("code",d["code"],"count",len(d["data"]));from collections import Counter;print(Counter(x["category"] for x in d["data"]))'; \
echo "== POST personal template =="; curl -s -X POST http://localhost:8080/api/v1/report-templates -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d '{"name":"My Test","category":"finance","contentHtml":"<h1>Hello</h1><p>test</p>","styleTemplate":"Professional","pageSize":"A4","orientation":"Portrait","marginTop":25,"marginBottom":25,"marginLeft":20,"marginRight":20,"headerText":"H","footerText":"F"}' | python3 -c 'import sys,json;d=json.load(sys.stdin);print("code",d["code"],"id",d["data"].get("id"),"isSystem",d["data"].get("isSystem"))'
```

预期：GET 返回 count 14（6 分类数量与种子一致）、POST 返回 id 且 isSystem=0。

- [ ] **Step 4: 删除保护实测**

沿用 Step 3 的 TOKEN（若已失效重新登录），执行：

```bash
SYS_ID=$(curl -s "http://localhost:8080/api/v1/report-templates?category=general" -H "Authorization: Bearer $TOKEN" | python3 -c 'import sys,json;d=json.load(sys.stdin)["data"];print([x for x in d if x["isSystem"]==1][0]["id"])')
MINE_ID=$(curl -s "http://localhost:8080/api/v1/report-templates?category=finance" -H "Authorization: Bearer $TOKEN" | python3 -c 'import sys,json;d=json.load(sys.stdin)["data"];print([x for x in d if x["isSystem"]==0][0]["id"])')
echo "== DELETE system (expect 400) =="; curl -s -o /dev/null -w "%{http_code}\n" -X DELETE "http://localhost:8080/api/v1/report-templates/$SYS_ID" -H "Authorization: Bearer $TOKEN"
echo "== DELETE personal (expect 200) =="; curl -s -o /dev/null -w "%{http_code}\n" -X DELETE "http://localhost:8080/api/v1/report-templates/$MINE_ID" -H "Authorization: Bearer $TOKEN"
```

预期：系统模板 DELETE → 400；个人模板 DELETE → 200。

- [ ] **Step 5: 写报告文件**

追加 `.superpowers/sdd/task-8-report.md`，记录 API 实测结果（count/category 分布/删除状态码）。

---

### Task 3: ReportDao insert 修复（id 取回 + tenant 默认）

**Files:**
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/report/dao/ReportDao.java:39-47`

**Interfaces:**
- Consumes: `ReportDefinition`（既有）
- Produces: 修复后 `ReportDao.insert` 回填 `ReportDefinition.id` 且 `tenant_id` 存 1——报告保存链路 `router.replace('/reports/edit/<id>')` 依赖

- [ ] **Step 1: 替换 insert 方法**

将 `sbai-ai-startup/src/main/java/ai/businessintelligence/report/dao/ReportDao.java` 的 `insert` 方法整体替换为（与 ChartDao/DashboardDao 同款修复）：

```java
    public void insert(ReportDefinition report) {
        DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
        try {
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO t_report_definition (tenant_id, name, description, report_type, data_source_id, template_config_json, schedule_cron, export_format, status, created_by, created_at, deleted) " +
                                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0, ?, NOW(), 0)",
                        Statement.RETURN_GENERATED_KEYS);
                ps.setObject(1, report.getTenantId() != null ? report.getTenantId() : 1L);
                ps.setString(2, report.getName());
                ps.setString(3, report.getDescription());
                ps.setString(4, report.getReportType());
                ps.setObject(5, report.getDataSourceId());
                ps.setString(6, report.getTemplateConfigJson());
                ps.setString(7, report.getScheduleCron());
                ps.setString(8, report.getExportFormat());
                ps.setString(9, report.getCreatedBy() != null ? report.getCreatedBy() : "system");
                return ps;
            }, keyHolder);
            if (keyHolder.getKey() != null) {
                report.setId(keyHolder.getKey().longValue());
            }
        } finally { DataSourceContextHolder.clear(); }
    }
```

同时更新文件头 import，追加：

```java
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import java.sql.PreparedStatement;
import java.sql.Statement;
```

- [ ] **Step 2: 编译 + 重启 + 报告保存链路实测**

```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence/sbai-ai-startup && mvn -q compile && \
for p in $(ps aux | grep -E 'SbaiApplication|spring-boot:run' | grep -v grep | awk '{print $2}'); do kill $p 2>/dev/null; done; \
sleep 3; nohup mvn -q spring-boot:run > /tmp/sbai-ai-startup.log 2>&1 & \
for i in $(seq 1 60); do code=$(curl -s -o /dev/null -w "%{http_code}" -X POST http://localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' -d '{}' 2>/dev/null); if [ "$code" != "000" ]; then echo "up after ${i}s"; break; fi; sleep 1; done; \
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' -d '{"username":"diag","password":"Diag12345!"}' | python3 -c 'import sys,json;print(json.load(sys.stdin)["data"]["token"])'); \
echo "== POST /reports (expect real id) =="; REPORT=$(curl -s -X POST http://localhost:8080/api/v1/reports -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' -d '{"name":"diag-report","description":"diag","reportType":"PDF","templateConfigJson":"{\"content\":\"<p>hi</p>\"}"}'); echo "$REPORT" | python3 -c 'import sys,json;d=json.load(sys.stdin);print("code",d["code"],"id",d["data"].get("id") if d.get("data") else None)'; \
echo "== GET /reports (expect visible) =="; curl -s "http://localhost:8080/api/v1/reports" -H "Authorization: Bearer $TOKEN" | python3 -c 'import sys,json;d=json.load(sys.stdin)["data"];print("count",len(d),[ (x["id"],x["name"]) for x in d[:3]])'
```

预期：POST 返回非 null id；GET 列表可见该报告。

- [ ] **Step 3: 写报告文件**

追加 `.superpowers/sdd/task-8-report.md`，记录报告保存链路实测结果。

---

### Task 4: 前端 locale 键 + reportTemplates API 模块

**Files:**
- Modify: `src/locales/zh.json` / `en.json` / `ko.json` / `ja.json` / `zh-TW.json`（`reports` 命名空间追加 39 键 ×5）
- Create: `src/api/reportTemplates.js`

**Interfaces:**
- Consumes: `request`（`@/api/request`，既有 axios 实例，baseURL `http://localhost:8080/api/v1`，响应拦截返回 `response.data`）
- Produces: `list(params)`、`create(data)`、`deleteTemplate(id)` 三个函数（Task 5 使用）；`t('reports.tplCategory*')` / `t('reports.tpl*')` / `t('reports.template*')` 键（Task 5 使用）

- [ ] **Step 1: 插入 locale 键**

在 `src/views/reports` 所在项目根执行以下 Python 脚本（`ensure_ascii=False`，键按字典序插入 `reports` 命名空间，5 语言值见下表，JSON 尾部追加换行）：

```python
import json, collections

KEYS = {
    # (键, zh, en, ko, ja, zh-TW)
    ("tplBlank", "空白报告", "Blank Report", "빈 보고서", "空白レポート", "空白報告"),
    ("tplExecutive", "执行摘要", "Executive Summary", "경영 요약", "エグゼクティブサマリー", "執行摘要"),
    ("tplProjectWeekly", "项目周报", "Project Weekly", "프로젝트 주간 보고", "プロジェクト週報", "專案週報"),
    ("tplFinanceMonthly", "财务月报", "Finance Monthly", "재무 월보", "財務月報", "財務月報"),
    ("tplFinanceProfit", "利润表", "Profit Statement", "손익계산서", "損益計算書", "損益表"),
    ("tplFinanceBudget", "预算执行", "Budget Review", "예산 집행", "予算執行", "預算執行"),
    ("tplSalesWeekly", "销售周报", "Sales Weekly", "영업 주보", "営業週報", "銷售週報"),
    ("tplSalesFunnel", "销售漏斗", "Sales Funnel", "세일즈 퍼널", "セールスファネル", "銷售漏斗"),
    ("tplMarketingCampaign", "营销复盘", "Campaign Review", "캠페인 리뷰", "キャンペーン振り返り", "行銷復盤"),
    ("tplMarketingChannel", "渠道分析", "Channel Analysis", "채널 분석", "チャネル分析", "渠道分析"),
    ("tplHrMonthly", "人力月报", "HR Monthly", "인사 월보", "人事月報", "人資月報"),
    ("tplHrRecruiting", "招聘进度", "Recruitment Status", "채용 현황", "採用状況", "招募進度"),
    ("tplOpsDaily", "运营日报", "Ops Daily", "운영 일보", "運用日報", "營運日報"),
    ("tplOpsInventory", "库存盘点", "Inventory Review", "재고 조사", "在庫棚卸", "庫存盤點"),
    ("tplCategoryAll", "全部", "All", "전체", "すべて", "全部"),
    ("tplCategoryFinance", "财务", "Finance", "재무", "財務", "財務"),
    ("tplCategorySales", "销售", "Sales", "영업", "営業", "銷售"),
    ("tplCategoryMarketing", "营销", "Marketing", "마케팅", "マーケティング", "行銷"),
    ("tplCategoryHr", "人力", "HR", "인사", "人事", "人資"),
    ("tplCategoryOps", "运营", "Operations", "운영", "運用", "營運"),
    ("tplCategoryGeneral", "通用", "General", "일반", "汎用", "通用"),
    ("templateLibrary", "报告模板", "Report Templates", "보고서 템플릿", "レポートテンプレート", "報告範本"),
    ("systemTemplates", "系统模板", "System", "시스템", "システム", "系統範本"),
    ("myTemplates", "我的模板", "My Templates", "내 템플릿", "マイテンプレート", "我的範本"),
    ("searchTemplates", "搜索模板", "Search templates", "템플릿 검색", "テンプレート検索", "搜尋範本"),
    ("saveAsTemplate", "另存为模板", "Save as Template", "템플릿으로 저장", "テンプレートとして保存", "另存為範本"),
    ("templateName", "模板名称", "Template name", "템플릿 이름", "テンプレート名", "範本名稱"),
    ("selectCategory", "选择分类", "Select category", "카테고리 선택", "カテゴリ選択", "選擇分類"),
    ("templateSaved", "已保存", "Saved", "저장됨", "保存済み", "已儲存"),
    ("templateSavedMsg", "模板已保存", "Template saved", "템플릿이 저장되었습니다", "テンプレートを保存しました", "範本已儲存"),
    ("templateSaveFailed", "保存失败", "Save Failed", "저장 실패", "保存失敗", "儲存失敗"),
    ("templateSaveFailedMsg", "无法保存模板", "Unable to save template", "템플릿을 저장할 수 없습니다", "テンプレートを保存できません", "無法儲存範本"),
    ("templateDeleted", "已删除", "Deleted", "삭제됨", "削除済み", "已刪除"),
    ("templateDeletedMsg", "模板已删除", "Template deleted", "템플릿이 삭제되었습니다", "テンプレートを削除しました", "範本已刪除"),
    ("templateDeleteFailed", "删除失败", "Delete Failed", "삭제 실패", "削除失敗", "刪除失敗"),
    ("templateDeleteFailedMsg", "无法删除模板", "Unable to delete template", "템플릿을 삭제할 수 없습니다", "テンプレートを削除できません", "無法刪除範本"),
    ("templateDeleteConfirm", "确定删除该模板？", "Delete this template?", "이 템플릿을 삭제하시겠습니까?", "このテンプレートを削除しますか?", "確定刪除該範本？"),
    ("applyTemplateConfirm", "应用模板将覆盖当前内容，继续？", "Applying will overwrite current content. Continue?", "적용하면 현재 내용이 덮어써집니다. 계속할까요?", "適用すると現在の内容を上書きします。続行しますか?", "套用範本將覆蓋目前內容，繼續？"),
    ("templateEmpty", "暂无模板", "No templates", "템플릿 없음", "テンプレートなし", "暫無範本"),
    ("templateLoadFailed", "加载失败", "Load Failed", "불러오기 실패", "読み込み失敗", "載入失敗"),
    ("templateLoadFailedMsg", "无法加载模板", "Unable to load templates", "템플릿을 불러올 수 없습니다", "テンプレートを読み込めません", "無法載入範本"),
}

LANGS = ["zh", "en", "ko", "ja", "zh-TW"]
FILES = {l: f"src/locales/{l}.json" for l in LANGS}

for lang in LANGS:
    d = json.load(open(FILES[lang]), object_pairs_hook=collections.OrderedDict)
    ns = d["reports"]
    for key, zh, en, ko, ja, tw in KEYS:
        vals = {"zh": zh, "en": en, "ko": ko, "ja": ja, "zh-TW": tw}
        assert key not in ns, key
        ns[key] = vals[lang]
    d["reports"] = collections.OrderedDict(sorted(ns.items()))
    with open(FILES[lang], "w") as f:
        json.dump(d, f, ensure_ascii=False, indent=4)
        f.write("\n")
print("done")
```

- [ ] **Step 2: 校验 locale 键集一致 + 无 null + 排序**

```bash
python3 -c "
import json
keysets = []
for f in ['src/locales/zh.json','src/locales/en.json','src/locales/ko.json','src/locales/ja.json','src/locales/zh-TW.json']:
    d = json.load(open(f))
    ks = sorted(d['reports'].keys())
    keysets.append(ks)
    assert all(v is not None for v in d['reports'].values()), f
    assert ks == sorted(ks), f
assert len(set(tuple(k) for k in keysets)) == 1
print('OK', len(keysets[0]), 'keys aligned across 5 langs, sorted, no nulls')
"
```

预期输出：`OK 84 keys aligned across 5 langs, sorted, no nulls`（原 reports 43 键 + 新 41 键 = 84；若原键数与记录不符以实际为准，只需 5 语言一致）。

- [ ] **Step 3: 新建 src/api/reportTemplates.js**

创建 `src/api/reportTemplates.js`：

```js
import request from './request';

export function list(params) {
    return request.get('/report-templates', { params });
}

export function create(data) {
    return request.post('/report-templates', data);
}

export function deleteTemplate(id) {
    return request.delete(`/report-templates/${id}`);
}
```

- [ ] **Step 4: 前端构建**

在 `sbai-vue-startup` 执行 `npx vite build`。预期：约 6.3-6.7s 通过，仅 chunk 体积警告。

- [ ] **Step 5: 写报告文件**

追加 `.superpowers/sdd/task-8-report.md`，记录 locale 校验与构建结果。

---

### Task 5: Editor.vue 左面板重构

**Files:**
- Modify: `src/views/reports/Editor.vue`（整体重写 script 与左侧模板区，栅格 2/7/3 → 3/6/3）

**Interfaces:**
- Consumes: `src/api/reportTemplates.js`（Task 4 的 `list`/`create`/`deleteTemplate`）、`t('reports.tpl*')`/`t('reports.template*')`（Task 4）、PrimeVue 自动导入组件（`SelectButton`/`InputText`/`Dropdown`/`Dialog`/`Button`/`ConfirmDialog`）、`useConfirm` from `primevue/useconfirm`、`useToast` from `primevue/usetoast`
- Produces: 重构后的 `/reports/edit/new` 左侧模板面板（系统/我的切换、分类筛选、搜索、迷你预览、应用、另存为、删除）

- [ ] **Step 1: 重写 `<script setup>`**

将 `src/views/reports/Editor.vue` 的 `<script setup>` 整体替换为：

```vue
<script setup>
import { ref, computed, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { useConfirm } from 'primevue/useconfirm';
import Dialog from 'primevue/dialog';
import PrimeEditor from 'primevue/editor';
import { getById, create, update, generate, exportReport } from '@/api/reports';
import { list as listTemplates, create as createTemplate, deleteTemplate as deleteTemplateApi } from '@/api/reportTemplates';
import { t } from '@/i18n';

const route = useRoute();
const router = useRouter();
const toast = useToast();
const confirm = useConfirm();
const previewVisible = ref(false);
const previewContent = ref('');

const loading = ref(false);
const saving = ref(false);
const reportId = route.params.id ? Number(route.params.id) : null;

const reportTitle = ref(t('reports.untitled'));

const CATEGORIES = ['finance', 'sales', 'marketing', 'hr', 'ops', 'general'];
const categoryLabel = (c) => t(`reports.tplCategory${c.charAt(0).toUpperCase()}${c.slice(1)}`);

const templates = ref([]);
const templateLoading = ref(false);
const templateTab = ref('system');
const templateCategory = ref('all');
const templateSearch = ref('');
const selectedTemplateId = ref(null);
const saveAsVisible = ref(false);
const newTemplateName = ref('');
const newTemplateCategory = ref('finance');

const pageSize = ref('A4');
const pageSizes = ref(['A4', 'A3', 'Letter', 'Legal']);
const orientation = ref('Portrait');
const orientations = ref(['Portrait', 'Landscape']);
const marginTop = ref(25);
const marginBottom = ref(25);
const marginLeft = ref(20);
const marginRight = ref(20);
const headerText = ref('');
const footerText = ref('');
const styleTemplate = ref('Professional');

const content = ref('');

const exportFormats = ref(['PDF', 'Word', 'PPT']);
const selectedFormat = ref('PDF');

const templateNameOf = (tpl) => (tpl.nameKey ? t(tpl.nameKey) : tpl.name);

const filteredTemplates = computed(() => {
    const q = templateSearch.value.trim().toLowerCase();
    return templates.value.filter((tpl) => {
        if (templateTab.value === 'system' ? !tpl.isSystem : tpl.isSystem) return false;
        if (templateCategory.value !== 'all' && tpl.category !== templateCategory.value) return false;
        const name = templateNameOf(tpl).toLowerCase();
        if (q && !name.includes(q)) return false;
        return true;
    });
});

async function loadTemplates() {
    templateLoading.value = true;
    try {
        const res = await listTemplates();
        templates.value = res.data || [];
        const selected = templates.value.find((x) => x.id === selectedTemplateId.value);
        if (selectedTemplateId.value && !selected) selectedTemplateId.value = null;
    } catch (e) {
        console.error('Failed to load templates', e);
        toast.add({ severity: 'error', summary: t('reports.templateLoadFailed'), detail: t('reports.templateLoadFailedMsg'), life: 3000 });
    } finally {
        templateLoading.value = false;
    }
}

onMounted(async () => {
    if (reportId) {
        loading.value = true;
        try {
            const res = await getById(reportId);
            const report = res.data;
            reportTitle.value = report.name || report.title || t('reports.untitled');
            let config = report.templateConfigJson;
            if (typeof config === 'string') {
                try {
                    config = JSON.parse(config);
                } catch (e) {
                    config = {};
                }
            }
            content.value = config?.content || report.content || '';
            if (config) {
                pageSize.value = config.pageSize || 'A4';
                orientation.value = config.orientation || 'Portrait';
                marginTop.value = config.marginTop ?? 25;
                marginBottom.value = config.marginBottom ?? 25;
                marginLeft.value = config.marginLeft ?? 20;
                marginRight.value = config.marginRight ?? 20;
                headerText.value = config.headerText || '';
                footerText.value = config.footerText || '';
                styleTemplate.value = config.styleTemplate || 'Professional';
            }
        } catch (err) {
            console.error('Failed to load report:', err);
        } finally {
            loading.value = false;
        }
    }
    loadTemplates();
});

function applyTemplate(tpl) {
    const doApply = () => {
        content.value = tpl.contentHtml || '';
        styleTemplate.value = tpl.styleTemplate || 'Professional';
        pageSize.value = tpl.pageSize || 'A4';
        orientation.value = tpl.orientation || 'Portrait';
        marginTop.value = tpl.marginTop ?? 25;
        marginBottom.value = tpl.marginBottom ?? 25;
        marginLeft.value = tpl.marginLeft ?? 20;
        marginRight.value = tpl.marginRight ?? 20;
        headerText.value = tpl.headerText || '';
        footerText.value = tpl.footerText || '';
        reportTitle.value = templateNameOf(tpl);
        selectedTemplateId.value = tpl.id;
    };
    if (content.value && tpl.contentHtml !== content.value) {
        confirm.require({
            message: t('reports.applyTemplateConfirm'),
            header: t('common.confirm'),
            icon: 'pi pi-exclamation-triangle',
            acceptLabel: t('common.yes'),
            rejectLabel: t('common.no'),
            accept: doApply
        });
    } else {
        doApply();
    }
}

function confirmDeleteTemplate(tpl) {
    confirm.require({
        message: t('reports.templateDeleteConfirm'),
        header: t('common.confirm'),
        icon: 'pi pi-exclamation-triangle',
        acceptLabel: t('common.delete'),
        rejectLabel: t('common.cancel'),
        accept: async () => {
            try {
                await deleteTemplateApi(tpl.id);
                await loadTemplates();
                toast.add({ severity: 'success', summary: t('reports.templateDeleted'), detail: t('reports.templateDeletedMsg'), life: 2500 });
            } catch (e) {
                console.error('Failed to delete template', e);
                toast.add({ severity: 'error', summary: t('reports.templateDeleteFailed'), detail: e?.response?.data?.message || t('reports.templateDeleteFailedMsg'), life: 3000 });
            }
        }
    });
}

async function handleSaveAsTemplate() {
    const name = newTemplateName.value.trim();
    if (!name) {
        toast.add({ severity: 'warn', summary: t('reports.saveAsTemplate'), detail: t('reports.templateName'), life: 2500 });
        return;
    }
    try {
        const payload = {
            name,
            category: newTemplateCategory.value,
            contentHtml: content.value,
            styleTemplate: styleTemplate.value,
            pageSize: pageSize.value,
            orientation: orientation.value,
            marginTop: marginTop.value,
            marginBottom: marginBottom.value,
            marginLeft: marginLeft.value,
            marginRight: marginRight.value,
            headerText: headerText.value,
            footerText: footerText.value
        };
        const res = await createTemplate(payload);
        if (res?.data?.id) {
            toast.add({ severity: 'success', summary: t('reports.templateSaved'), detail: t('reports.templateSavedMsg'), life: 2500 });
            saveAsVisible.value = false;
            newTemplateName.value = '';
            templateTab.value = 'mine';
            await loadTemplates();
        } else {
            toast.add({ severity: 'error', summary: t('reports.templateSaveFailed'), detail: t('reports.templateSaveFailedMsg'), life: 3000 });
        }
    } catch (e) {
        console.error('Failed to save template', e);
        toast.add({ severity: 'error', summary: t('reports.templateSaveFailed'), detail: e?.response?.data?.message || t('reports.templateSaveFailedMsg'), life: 3000 });
    }
}

async function handleSave() {
    saving.value = true;
    try {
        const config = {
            pageSize: pageSize.value,
            orientation: orientation.value,
            marginTop: marginTop.value,
            marginBottom: marginBottom.value,
            marginLeft: marginLeft.value,
            marginRight: marginRight.value,
            headerText: headerText.value,
            footerText: footerText.value,
            styleTemplate: styleTemplate.value,
            content: content.value
        };
        const data = {
            name: reportTitle.value,
            description: reportTitle.value,
            reportType: 'PDF',
            templateConfigJson: JSON.stringify(config)
        };
        if (reportId) {
            await update(reportId, data);
        } else {
            const res = await create(data);
            if (res && res.data && res.data.id) {
                router.replace(`/reports/edit/${res.data.id}`);
            }
        }
        toast.add({ severity: 'success', summary: t('reports.saved'), detail: t('reports.savedMsg'), life: 3000 });
    } catch (err) {
        console.error('Failed to save report:', err);
        toast.add({ severity: 'error', summary: t('reports.saveFailed'), detail: err.message || t('reports.saveFailedMsg'), life: 3000 });
    } finally {
        saving.value = false;
    }
}

function handlePreview() {
    previewContent.value = content.value || t('reports.noContent');
    previewVisible.value = true;
}

async function handleGenerate() {
    if (!reportId) {
        toast.add({ severity: 'warn', summary: t('reports.saveFirst'), detail: t('reports.saveFirstGenerate'), life: 3000 });
        return;
    }
    try {
        await generate(reportId);
        toast.add({ severity: 'success', summary: t('reports.generated'), detail: t('reports.generatedMsg'), life: 3000 });
    } catch (err) {
        console.error('Failed to generate report:', err);
        toast.add({ severity: 'error', summary: t('reports.generationFailed'), detail: err.message || t('reports.generationFailedMsg'), life: 3000 });
    }
}

async function handleExport(format) {
    if (!reportId) {
        toast.add({ severity: 'warn', summary: t('reports.saveFirst'), detail: t('reports.saveFirstExport'), life: 3000 });
        return;
    }
    try {
        const blob = await exportReport(reportId, format);
        const url = window.URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.setAttribute('download', `report.${format.toLowerCase()}`);
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        window.URL.revokeObjectURL(url);
        toast.add({ severity: 'success', summary: t('reports.exported'), detail: t('reports.exportedAs', { format }), life: 3000 });
    } catch (err) {
        console.error('Failed to export report:', err);
        toast.add({ severity: 'error', summary: t('reports.exportFailed'), detail: err.message || t('reports.exportFailedMsg'), life: 3000 });
    }
}
</script>
```

- [ ] **Step 2: 替换 `<template>` 布局（栅格 3/6/3 + 新左面板）**

将 `Editor.vue` 的 `<template>` 中 `grid grid-cols-12` 三个面板容器的 class 与左面板整体替换。具体：

(a) 栅格行 `style="height: 600px"` 的容器 class 由 `grid grid-cols-12 gap-4` 不变；左面板 `lg:col-span-2` → `lg:col-span-3`；中间编辑器 `lg:col-span-7` → `lg:col-span-6`；右设置面板 `lg:col-span-3` 不变。

(b) 左面板内容整体替换为（从 `<div class="col-span-12 lg:col-span-3 ...">` 到对应闭合 `</div>`，即原 200-209 行的模板区）：

```html
            <div class="col-span-12 lg:col-span-3 flex flex-col gap-3 border border-surface-200 dark:border-surface-700 rounded-lg p-3 overflow-y-auto">
                <div class="flex items-center justify-between gap-2">
                    <span class="text-sm font-medium text-surface-600">{{ t('reports.templateLibrary') }}</span>
                    <Button :label="t('reports.saveAsTemplate')" icon="pi pi-save" size="small" text severity="secondary" @click="saveAsVisible = true" />
                </div>
                <SelectButton v-model="templateTab" :options="[{ label: t('reports.systemTemplates'), value: 'system' }, { label: t('reports.myTemplates'), value: 'mine' }]" optionLabel="label" optionValue="value" class="w-full" />
                <InputText v-model="templateSearch" :placeholder="t('reports.searchTemplates')" class="w-full" size="small" />
                <div class="flex flex-wrap gap-1">
                    <Button :label="t('reports.tplCategoryAll')" size="small" text rounded :class="templateCategory === 'all' ? 'text-primary font-medium' : 'text-surface-500'" @click="templateCategory = 'all'" />
                    <Button v-for="c in CATEGORIES" :key="c" :label="categoryLabel(c)" size="small" text rounded :class="templateCategory === c ? 'text-primary font-medium' : 'text-surface-500'" @click="templateCategory = c" />
                </div>
                <div v-if="templateLoading" class="text-sm text-surface-400 p-3 text-center">{{ t('common.loading') }}</div>
                <div v-else-if="!filteredTemplates.length" class="text-sm text-surface-400 p-3 text-center">{{ t('reports.templateEmpty') }}</div>
                <div v-else class="grid grid-cols-2 gap-3">
                    <div v-for="tpl in filteredTemplates" :key="tpl.id" class="cursor-pointer group" @click="applyTemplate(tpl)">
                        <div class="relative rounded-lg border overflow-hidden" :class="selectedTemplateId === tpl.id ? 'border-primary' : 'border-surface-200 dark:border-surface-700'">
                            <div class="w-[150px] h-[212px] mx-auto bg-white overflow-hidden">
                                <div class="a4-preview" v-html="tpl.contentHtml || ''"></div>
                            </div>
                            <i v-if="selectedTemplateId === tpl.id" class="pi pi-check absolute top-1 right-1 text-primary bg-white rounded-full text-xs p-0.5"></i>
                            <Button v-if="!tpl.isSystem" icon="pi pi-times" rounded text severity="danger" size="small" class="absolute top-1 left-1 opacity-0 group-hover:opacity-100" @click.stop="confirmDeleteTemplate(tpl)" />
                        </div>
                        <div class="text-xs text-center mt-1 truncate">{{ templateNameOf(tpl) }}</div>
                    </div>
                </div>
            </div>
```

- [ ] **Step 3: 添加样式与 ConfirmDialog、另存为 Dialog**

(a) 在 `Editor.vue` `<style lang="scss" scoped>` 中写入：

```scss
.a4-preview {
    width: 420px;
    height: 594px;
    transform: scale(0.357);
    transform-origin: top left;
    padding: 24px 20px;
    overflow: hidden;
    font-size: 12px;
    color: #1e1e2e;
    background: #fff;
}

.a4-preview h1 { font-size: 20px; margin: 0 0 8px; }
.a4-preview h2 { font-size: 16px; margin: 8px 0 4px; }
.a4-preview h3 { font-size: 14px; margin: 8px 0 4px; }
.a4-preview p { margin: 4px 0; }
.a4-preview ul { margin: 4px 0; padding-left: 18px; }
.a4-preview table { border-collapse: collapse; width: 100%; margin: 4px 0; font-size: 11px; }
.a4-preview th, .a4-preview td { border: 1px solid #d1d5db; padding: 3px 6px; text-align: left; }
.a4-preview th { background: #f3f4f6; }
```

(b) 在 `<template>` 根部（`<div class="card">` 内顶部）加 `<ConfirmDialog />`；在页面底部（`</div>` 闭合后、`<Dialog v-model:visible="previewVisible" ...>` 之前）加另存为 Dialog：

```html
    <Dialog v-model:visible="saveAsVisible" :header="t('reports.saveAsTemplate')" :modal="true" :style="{ width: '420px' }">
        <div class="flex flex-col gap-3">
            <div>
                <label class="text-xs text-surface-500 block mb-1">{{ t('reports.templateName') }}</label>
                <InputText v-model="newTemplateName" class="w-full" />
            </div>
            <div>
                <label class="text-xs text-surface-500 block mb-1">{{ t('reports.selectCategory') }}</label>
                <Dropdown v-model="newTemplateCategory" :options="CATEGORIES" optionLabel="label" optionValue="value" class="w-full">
                    <template #option="{ option }">
                        <span>{{ categoryLabel(option.value) }}</span>
                    </template>
                </Dropdown>
            </div>
        </div>
        <template #footer>
            <Button :label="t('common.cancel')" icon="pi pi-times" severity="secondary" @click="saveAsVisible = false" />
            <Button :label="t('reports.saveAsTemplate')" icon="pi pi-save" severity="primary" @click="handleSaveAsTemplate" />
        </template>
    </Dialog>
```

注意 `Dropdown` 的 `:options` 用对象数组 `{ label, value }`（`CATEGORIES` 是字符串数组，直接作为 options 即可，无需 optionLabel/optionValue——PrimeVue 对字符串数组原生支持）。**修正**：把 Dropdown 简化为：

```html
                <Dropdown v-model="newTemplateCategory" :options="CATEGORIES" class="w-full">
                    <template #option="{ option }">
                        <span>{{ categoryLabel(option) }}</span>
                    </template>
                </Dropdown>
```

- [ ] **Step 4: 前端构建**

在 `sbai-vue-startup` 执行 `npx vite build`。预期：约 6.3-6.7s 通过，仅 chunk 体积警告。

- [ ] **Step 5: 硬编码字符串扫描**

```bash
rg -n "'(Blank Report|Sales Summary|Financial Report|Marketing Deck|HR Overview|Executive Summary)'" src/views/reports/Editor.vue
```

预期：无输出（旧模板数组与 selectTemplate 已移除）。

- [ ] **Step 6: 写报告文件**

追加 `.superpowers/sdd/task-8-report.md`，记录构建结果与待手动验收清单（模板面板展示/切换/搜索/应用/另存为/删除）。

---

## Self-Review 备注

- Spec 覆盖：数据模型(T1)、API(T2)、ReportDao 修复(T3)、locale+api(T4)、面板重构(T5) 全覆盖。
- 类型一致性：`ReportTemplate` 字段名（`nameKey`/`contentHtml`/`isSystem`/`marginTop` 等）在 T1 实体、T2 JSON、T4/T5 前端消费处一致；`deleteTemplate`（api）与 `deleteTemplateApi`（Editor import 别名）一致。
- 模板内容全部 `;` 免费、无内联样式（SchemaInitializer 切分约束）。
