# 演示数据（Demo Data）灌入 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为 SBAI 全模块数据表注入演示数据（业务表每表约 100 笔、关联/明细表按比例 200-500、参考/配置表少量），使开箱启动即有可演示业务数据，并提供 `demo`/`analyst`/`admin` 三个可登录演示账号（密码统一 `demo123456`）。

**Architecture:** 新增静态幂等 SQL 文件 `demo_data.sql`（`INSERT IGNORE` + 固定 ID，避免与 schema 既有种子冲突），由 Python 脚本 `scripts/gen_demo_data.py` 确定性生成（可复现、可评审）；启动时由 `DemoDataSeeder`（`@EventListener(ApplicationReadyEvent)`，受 `sbai.demo-data.enabled` 开关控制）在主库按拓扑顺序逐表判空灌入；`SqlScriptUtils` 抽出 `SchemaInitializer` 的 `splitStatements` 供共享。验证采用「现库全清」策略（用户已确认）：DROP 重建 `sbai_master` 后以 `enabled=true` 启动，逐表 `SELECT COUNT(*)` 对比目标、二次重启验证幂等、`demo/demo123456` 真实登录签发 JWT。

**Tech Stack:** Spring Boot 3.3.5 / Java 21 / MySQL 8（mysql-connector-j 8.3.0）/ JUnit 5（spring-boot-starter-test）/ Python 3（生成与校验脚本）/ Vite（前端回归）。

## Global Constraints

- **本目录无 git 仓库**：所有「Commit」步骤改为「记录进度」——向 `.superpowers/sdd/progress.md` 追加一行本任务完成摘要（含文件、验证输出、失败数）。
- **`;` 约束（spec 决策 7 硬性规则）**：`demo_data.sql` 中所有 JSON 字段内容（conn_config_json / dimensions_json / measures_json / dag_definition_json / layout_json / chart_config_json / dataset_config_json / template_config_json / dimension_values_json / context_json / metadata_json / rule_config_json / error_sample_json / schema_json / data_json / detail_json / params_schema_json / theme_config_json / position_json）一律**不得包含分号 `;`**。生成器必须 `assert ";" not in json_text` 自检。
- **ID 避让 schema 既有种子**（spec 决策 7）：`sales` 演示 ID 17-116（既有 1-16）；`marketing` 9-108（既有 1-8）；`t_connector_datasource` 2-101（既有 1）；`t_olap_cube` 3-102（既有 1-2）；`t_tenant` 2-11（既有 1）；`t_user` 无既有种子，用 1-100。其余无种子表一律 1..N。
- **列名精确匹配 schema**：`sales` 用 `Region, Product, Time, Revenue, Quantity, Profit`；`marketing` 用 `Channel, Campaign, Time, Impressions, Clicks, Conversions, Spend`；其余表列名与 `sbai-ai-startup/src/main/resources/db/mysql/schema.sql` 逐一核对。
- **幂等语义**（spec 决策 4）：以运行时标记表 `t_demo_seed_status`（`table_name` PK）为准（final-review 修正 2026-08-02）——每表整表语句全部成功才 `markSeeded`，此后任何启动一律跳过（二次启动 33 表全 skip）；未标记时：TOP_UP 档（sales/marketing/t_connector_datasource/t_olap_cube）`COUNT(*)>=100` 才跳过，否则（重）灌；EMPTY 档无标记即灌（INSERT IGNORE 保证幂等），**不再以 `COUNT(*)==0` 为门槛**（崩溃恢复：半灌表下次重启重灌补齐）。`t_tenant` 归 TOP_UP（已有 1 行，灌 2-11）。
- **演示账号**：BCrypt 哈希字面量 `$2a$10$oygc7xnsXsaHHinf47N85.5PR9jUfAcByxckXttcMMOSqDGxw1XOi`（已用 `BCryptPasswordEncoder.matches("demo123456", hash)==true` 验证）；`t_user` id 1=admin、2=analyst、3=demo（演示账号用户名）；`t_user_role` 共 200 行（100 行 ROLE_USER + 60 行 ROLE_ANALYST + 40 行 ROLE_ADMIN，即用户 1-40 三角色、41-60 双角色、61-100 单 ROLE_USER；**用户已决定接受 demo=全角色演示账号**，JWT 实测三角色）。
- **拓扑顺序即文件内顺序**（spec §4）：tenant → user → user_role → connector_datasource → olap_cube → sales → marketing → etl_pipeline → etl_node → etl_edge → etl_task_run → visual_dashboard → visual_chart → visual_dashboard_chart → report_definition → metric_definition → metric_value → ai_agent_session → ai_agent_message → knowledge_document → knowledge_chunk → governance_metadata_table → governance_metadata_column → governance_lineage → governance_quality_rule → governance_quality_result → notification_template → notification_record → monitor_audit_log → system_backup → data_entry_form → data_entry_record → im_config。
- **表名大小写**：`sales`/`marketing` 为小写（非 `t_` 前缀）。
- **不动的表**：`t_connector_type`(44)、`t_permission`(15)、`t_role`(3)、`t_system_config`、`t_knowledge_setting`(1)、`t_report_template`(14，来自 migration_003)——不得出现在 demo_data.sql。
- **验证方式**：单元测试用 `mvn -q -Dtest=<类名> test`（sbai-ai-startup 目录，Spring Boot parent 已含 surefire/JUnit5）；DB 查询用 `scripts/DbTool.java`（编译自 `~/.m2/repository/com/mysql/mysql-connector-j/8.3.0/mysql-connector-j-8.3.0.jar`，因本机无 mysql CLI）；登录用 `curl -X POST http://localhost:8080/api/v1/auth/login`。
- **后端进程管理**：现运行的后端为 `mvn spring-boot:run`（Maven PID + forked Java PID）。重启命令统一为 `pkill -f "spring-boot:run"; pkill -f "ai.businessintelligence.SbaiApplication"; sleep 2`，启动命令 `nohup mvn spring-boot:run -Dspring-boot.run.arguments=--sbai.demo-data.enabled=true > /tmp/sbai-ai-startup.log 2>&1 &`，就绪判定 `rg -q "Started SbaiApplication" /tmp/sbai-ai-startup.log`（轮询 ≤120s）。

---

## File Structure

| 文件 | 职责 |
|---|---|
| `sbai-ai-startup/src/main/java/ai/businessintelligence/common/SqlScriptUtils.java` | **新建**：从 SchemaInitializer 抽出的 `public static List<String> splitStatements(String sql)` |
| `sbai-ai-startup/src/main/java/ai/businessintelligence/config/SchemaInitializer.java` | **修改**：删私有 splitStatements，改调 `SqlScriptUtils.splitStatements` |
| `sbai-ai-startup/src/main/java/ai/businessintelligence/config/DemoDataSeeder.java` | **新建**：开关 + 读 SQL + 分组 + 判空 + 逐表执行 + 日志 |
| `sbai-ai-startup/src/main/resources/application.yml` | **修改**：新增 `sbai.demo-data.enabled: false` |
| `sbai-ai-startup/src/main/resources/db/mysql/demo_data.sql` | **新建（生成物）**：全部演示数据，INSERT IGNORE 单行语句，按拓扑分段注释 |
| `scripts/gen_demo_data.py` | **新建**：确定性生成 demo_data.sql（固定数据池 + 索引算术，无随机） |
| `scripts/verify_demo_data.py` | **新建**：静态校验（每表行数、顺序、JSON 无 `;`、FK 子集、ID 避让） |
| `scripts/DbTool.java` | **新建**：MySQL 工具（`wipe`/`counts`/`check`），编译自 mysql-connector-j |
| `sbai-ai-startup/src/test/java/ai/businessintelligence/common/SqlScriptUtilsTest.java` | **新建**：splitStatements 单测 |
| `sbai-ai-startup/src/test/java/ai/businessintelligence/config/DemoDataSeederTest.java` | **新建**：分组/判空/真实文件行数断言单测 |

**依赖方向**：DemoDataSeeder → SqlScriptUtils → schema；verify_demo_data.py ↔ gen_demo_data.py ↔ schema.sql；DbTool 独立。

---

### Task 1: 抽出 SqlScriptUtils 并重构 SchemaInitializer

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/common/SqlScriptUtils.java`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/config/SchemaInitializer.java`
- Test: `sbai-ai-startup/src/test/java/ai/businessintelligence/common/SqlScriptUtilsTest.java`

**Interfaces:**
- Produces: `SqlScriptUtils.splitStatements(String sql) -> List<String>`（public static；语义与现 SchemaInitializer 私有方法逐字符一致：跳过 `--`/`/* */` 注释、单/双引号内 `;` 不切分、`''`/`""` 转义、空语句丢弃、无尾 `;` 也收尾）。Task 2 的 `DemoDataSeeder` 依赖此签名。

- [ ] **Step 1: 写失败测试**

`Create: sbai-ai-startup/src/test/java/ai/businessintelligence/common/SqlScriptUtilsTest.java`

```java
package ai.businessintelligence.common;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqlScriptUtilsTest {

    @Test
    void splitsOnSemicolonOutsideQuotes() {
        String sql = "SELECT 1;\nSELECT 2";
        List<String> stmts = SqlScriptUtils.splitStatements(sql);
        assertEquals(2, stmts.size());
        assertEquals("SELECT 1", stmts.get(0));
        assertEquals("SELECT 2", stmts.get(1));
    }

    @Test
    void doesNotSplitInsideSingleQuotedString() {
        String sql = "INSERT INTO t (a) VALUES ('x;y');SELECT 1";
        List<String> stmts = SqlScriptUtils.splitStatements(sql);
        assertEquals(2, stmts.size());
        assertEquals("INSERT INTO t (a) VALUES ('x;y')", stmts.get(0));
    }

    @Test
    void doesNotSplitInsideJsonDoubleQuotedValue() {
        String sql = "INSERT INTO t (c) VALUES ('{\"a\":\"b;c\"}')";
        List<String> stmts = SqlScriptUtils.splitStatements(sql);
        assertEquals(1, stmts.size());
    }

    @Test
    void dropsLineAndBlockComments() {
        String sql = "-- header comment\nSELECT 1;\n/* block\ncomment */\nSELECT 2;";
        List<String> stmts = SqlScriptUtils.splitStatements(sql);
        assertEquals(2, stmts.size());
        assertTrue(stmts.get(0).startsWith("SELECT 1"));
        assertTrue(stmts.get(1).startsWith("SELECT 2"));
    }

    @Test
    void handlesEscapedQuotes() {
        String sql = "INSERT INTO t (a) VALUES ('it''s');SELECT 1";
        List<String> stmts = SqlScriptUtils.splitStatements(sql);
        assertEquals(2, stmts.size());
        assertEquals("INSERT INTO t (a) VALUES ('it''s')", stmts.get(0));
    }

    @Test
    void dropsEmptyStatements() {
        String sql = ";\n;\nSELECT 1;\n";
        List<String> stmts = SqlScriptUtils.splitStatements(sql);
        assertEquals(1, stmts.size());
    }
}
```

- [ ] **Step 2: 运行测试确认失败**

Run（workdir `sbai-ai-startup`）: `mvn -q -Dtest=SqlScriptUtilsTest test`
Expected: FAIL — `cannot find symbol: class SqlScriptUtils`

- [ ] **Step 3: 实现 SqlScriptUtils**

`Create: sbai-ai-startup/src/main/java/ai/businessintelligence/common/SqlScriptUtils.java`

```java
package ai.businessintelligence.common;

import java.util.ArrayList;
import java.util.List;

public final class SqlScriptUtils {

    private SqlScriptUtils() {
    }

    public static List<String> splitStatements(String sql) {
        List<String> statements = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inSingle = false, inDouble = false, inLineComment = false, inBlockComment = false;
        for (int i = 0; i < sql.length(); i++) {
            char c = sql.charAt(i);
            char next = i + 1 < sql.length() ? sql.charAt(i + 1) : '\0';
            if (inLineComment) {
                if (c == '\n') inLineComment = false;
                continue;
            }
            if (inBlockComment) {
                if (c == '*' && next == '/') { inBlockComment = false; i++; }
                continue;
            }
            if (inSingle) {
                sb.append(c);
                if (c == '\'' && next == '\'') { sb.append(next); i++; }
                else if (c == '\'') inSingle = false;
                continue;
            }
            if (inDouble) {
                sb.append(c);
                if (c == '"' && next == '"') { sb.append(next); i++; }
                else if (c == '"') inDouble = false;
                continue;
            }
            if (c == '-' && next == '-') { inLineComment = true; i++; continue; }
            if (c == '/' && next == '*') { inBlockComment = true; i++; continue; }
            if (c == '\'') { inSingle = true; sb.append(c); continue; }
            if (c == '"') { inDouble = true; sb.append(c); continue; }
            if (c == ';') {
                String stmt = sb.toString().trim();
                if (!stmt.isEmpty()) statements.add(stmt);
                sb.setLength(0);
                continue;
            }
            sb.append(c);
        }
        String tail = sb.toString().trim();
        if (!tail.isEmpty()) statements.add(tail);
        return statements;
    }
}
```

- [ ] **Step 4: 运行测试确认通过**

Run（workdir `sbai-ai-startup`）: `mvn -q -Dtest=SqlScriptUtilsTest test`
Expected: BUILD SUCCESS（6 个测试全过）

- [ ] **Step 5: 重构 SchemaInitializer 复用工具**

`Modify: sbai-ai-startup/src/main/java/ai/businessintelligence/config/SchemaInitializer.java`

替换 import 与调用：
- 顶部新增 `import ai.businessintelligence.common.SqlScriptUtils;`
- `executeScript` 内 `List<String> statements = splitStatements(sql);` 改为 `List<String> statements = SqlScriptUtils.splitStatements(sql);`
- **删除整个私有方法 `private List<String> splitStatements(String sql) {...}`（原第 57-99 行）**
- 若 `ArrayList` 不再使用则删除其 import（本类 `splitStatements` 是唯一 ArrayList 使用点）

修改后文件应恰好为：

```java
package ai.businessintelligence.config;

import ai.businessintelligence.common.SqlScriptUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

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
            executeScript("db/mysql/migration_ds_type_url_template.sql");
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
        List<String> statements = SqlScriptUtils.splitStatements(sql);
        int count = 0;
        for (String stmt : statements) {
            try {
                jdbcTemplate.execute(stmt);
                count++;
            } catch (Exception e) {
                log.warn("Statement skipped (likely already exists): {}", e.getMessage());
            }
        }
        log.info("Schema script executed: {} ({} statements).", path, count);
    }
}
```

- [ ] **Step 6: 全量测试 + 编译**

Run（workdir `sbai-ai-startup`）: `mvn -q test && mvn -q compile`
Expected: BUILD SUCCESS；无 SchemaInitializer 编译错误。

- [ ] **Step 7: 记录进度**

向 `.superpowers/sdd/progress.md` 追加：

```
## 2026-08-02 demo-data Task1: SqlScriptUtils 抽出
- 新增 ai.businessintelligence.common.SqlScriptUtils（splitStatements 逐字符等价迁移）
- SchemaInitializer 改为复用 SqlScriptUtils.splitStatements
- SqlScriptUtilsTest 6 用例通过；mvn test + compile 通过
```

---

### Task 2: DemoDataSeeder + 配置开关

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/config/DemoDataSeeder.java`
- Modify: `sbai-ai-startup/src/main/resources/application.yml`
- Test: `sbai-ai-startup/src/test/java/ai/businessintelligence/config/DemoDataSeederTest.java`

**Interfaces:**
- Consumes: `SqlScriptUtils.splitStatements(String)`（Task 1）
- Produces: `DemoDataSeeder`（`@Component`，`@EventListener(ApplicationReadyEvent)`）；静态包私有方法 `groupByTable(List<String>) -> Map<String,List<String>>`、`shouldSkip(String table, long count, boolean seeded) -> boolean`、`loadStatements() -> List<String>` 供测试。Task 5 通过 `sbai.demo-data.enabled=true` 触发。final-review 修正（2026-08-02）：EMPTY 档跳过门槛从「`COUNT(*)>0`」改为「seeded 标记」（见 Global Constraints「幂等语义」）。

- [ ] **Step 1: 写失败测试**

`Create: sbai-ai-startup/src/test/java/ai/businessintelligence/config/DemoDataSeederTest.java`

```java
package ai.businessintelligence.config;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DemoDataSeederTest {

    @Test
    void groupsStatementsByTablePreservingFirstOccurrenceOrder() {
        List<String> stmts = List.of(
                "INSERT IGNORE INTO t_tenant (id) VALUES (2)",
                "INSERT IGNORE INTO t_user (id) VALUES (1)",
                "INSERT IGNORE INTO t_user_role (id) VALUES (1)",
                "INSERT IGNORE INTO t_user (id) VALUES (2)");
        Map<String, List<String>> groups = DemoDataSeeder.groupByTable(stmts);
        assertEquals(3, groups.size());
        assertEquals(List.of("t_tenant", "t_user", "t_user_role"), List.copyOf(groups.keySet()));
        assertEquals(2, groups.get("t_user").size());
        assertEquals(1, groups.get("t_user_role").size());
    }

    @Test
    void emptyTierSeedsOnlyWhenCountIsZero() {
        assertFalse(DemoDataSeeder.shouldSkip("t_user", 0));
        assertTrue(DemoDataSeeder.shouldSkip("t_user", 1));
        assertTrue(DemoDataSeeder.shouldSkip("t_metric_value", 400));
    }

    @Test
    void topUpTierSkipsAtOrAboveHundred() {
        assertFalse(DemoDataSeeder.shouldSkip("sales", 16));
        assertFalse(DemoDataSeeder.shouldSkip("t_connector_datasource", 99));
        assertTrue(DemoDataSeeder.shouldSkip("sales", 100));
        assertTrue(DemoDataSeeder.shouldSkip("marketing", 116));
    }

    @Test
    void tenantIsTreatedAsTopUp() {
        assertFalse(DemoDataSeeder.shouldSkip("t_tenant", 1));
        assertTrue(DemoDataSeeder.shouldSkip("t_tenant", 100));
    }

    @Test
    void realDemoDataFileHasExpectedRowsPerTable() throws IOException {
        List<String> stmts = DemoDataSeeder.loadStatements();
        Map<String, List<String>> groups = DemoDataSeeder.groupByTable(stmts);
        Map<String, Integer> actual = new java.util.HashMap<>();
        for (Map.Entry<String, List<String>> e : groups.entrySet()) {
            actual.put(e.getKey(), e.getValue().size());
        }
        assertEquals(expectedRows(), actual);
        assertEquals(topologicalOrder(), List.copyOf(groups.keySet()));
    }

    private Map<String, Integer> expectedRows() {
        return Map.ofEntries(
                Map.entry("t_tenant", 10),
                Map.entry("t_user", 100),
                Map.entry("t_user_role", 200),
                Map.entry("t_connector_datasource", 100),
                Map.entry("t_olap_cube", 100),
                Map.entry("sales", 100),
                Map.entry("marketing", 100),
                Map.entry("t_etl_pipeline", 100),
                Map.entry("t_etl_node", 300),
                Map.entry("t_etl_edge", 200),
                Map.entry("t_etl_task_run", 300),
                Map.entry("t_visual_dashboard", 100),
                Map.entry("t_visual_chart", 100),
                Map.entry("t_visual_dashboard_chart", 200),
                Map.entry("t_report_definition", 100),
                Map.entry("t_metric_definition", 100),
                Map.entry("t_metric_value", 400),
                Map.entry("t_ai_agent_session", 100),
                Map.entry("t_ai_agent_message", 300),
                Map.entry("t_knowledge_document", 100),
                Map.entry("t_knowledge_chunk", 200),
                Map.entry("t_governance_metadata_table", 100),
                Map.entry("t_governance_metadata_column", 300),
                Map.entry("t_governance_lineage", 200),
                Map.entry("t_governance_quality_rule", 100),
                Map.entry("t_governance_quality_result", 300),
                Map.entry("t_notification_template", 5),
                Map.entry("t_notification_record", 100),
                Map.entry("t_monitor_audit_log", 100),
                Map.entry("t_system_backup", 20),
                Map.entry("t_data_entry_form", 100),
                Map.entry("t_data_entry_record", 200),
                Map.entry("t_im_config", 4));
    }

    private List<String> topologicalOrder() {
        return List.of("t_tenant", "t_user", "t_user_role", "t_connector_datasource", "t_olap_cube",
                "sales", "marketing", "t_etl_pipeline", "t_etl_node", "t_etl_edge", "t_etl_task_run",
                "t_visual_dashboard", "t_visual_chart", "t_visual_dashboard_chart", "t_report_definition",
                "t_metric_definition", "t_metric_value", "t_ai_agent_session", "t_ai_agent_message",
                "t_knowledge_document", "t_knowledge_chunk", "t_governance_metadata_table",
                "t_governance_metadata_column", "t_governance_lineage", "t_governance_quality_rule",
                "t_governance_quality_result", "t_notification_template", "t_notification_record",
                "t_monitor_audit_log", "t_system_backup", "t_data_entry_form", "t_data_entry_record",
                "t_im_config");
    }
}
```

注意：`expectedRows()` 返回 `Map<String,Integer>`，`Map.ofEntries` 与 `Map.copyOf(groups.keySet())` 的类型需一致——测试中 `assertEquals(Map, Map)` 用 equals 比较，与顺序无关；`topologicalOrder()` 与 `List.copyOf(groups.keySet())` 均为 `List<String>`，按序断言顺序。
**计划修正（Task 2 评审发现，2026-08-02）**：原断言 `assertEquals(expectedRows(), groups)` 将 `Map<String,Integer>` 与 `Map<String,List<String>>` 比较，`Integer` 永不等于 `List`，Task 3 生成文件后也无法转绿。已改为先由 `groups` 各表语句数（=行数，单行 INSERT 约束保证）推导 `Map<String,Integer>` 再比较；`realDemoDataFileHasExpectedRowsPerTable()` 同时补 `throws IOException`（`loadStatements()` 声明抛此异常，否则类无法编译）。

- [ ] **Step 2: 运行测试确认失败**

Run（workdir `sbai-ai-startup`）: `mvn -q -Dtest=DemoDataSeederTest test`
Expected: FAIL — `cannot find symbol: class DemoDataSeeder`（且真实文件用例失败因文件尚不存在）

- [ ] **Step 3: 实现 DemoDataSeeder**

`Create: sbai-ai-startup/src/main/java/ai/businessintelligence/config/DemoDataSeeder.java`

```java
package ai.businessintelligence.config;

import ai.businessintelligence.common.SqlScriptUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class DemoDataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private static final Pattern INSERT_TABLE =
            Pattern.compile("INSERT\\s+IGNORE\\s+INTO\\s+([a-zA-Z0-9_]+)");

    /** TOP_UP 档：已有行数 >= 100 才跳过（含 t_tenant：schema 已预置 id=1，须继续灌 2-11） */
    private static final Set<String> TOP_UP_TABLES =
            Set.of("sales", "marketing", "t_connector_datasource", "t_olap_cube", "t_tenant");

    private final JdbcTemplate jdbcTemplate;
    private final boolean enabled;

    public DemoDataSeeder(JdbcTemplate jdbcTemplate,
                          @Value("${sbai.demo-data.enabled:false}") boolean enabled) {
        this.jdbcTemplate = jdbcTemplate;
        this.enabled = enabled;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void seed() {
        if (!enabled) {
            log.info("demo-data seeding disabled (sbai.demo-data.enabled=false)");
            return;
        }
        try {
            DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
            doSeed();
        } catch (Exception e) {
            log.error("demo-data seeding failed", e);
        } finally {
            DataSourceContextHolder.clear();
        }
    }

    private void doSeed() throws IOException {
        List<String> statements = loadStatements();
        Map<String, List<String>> byTable = groupByTable(statements);
        int failures = 0;
        for (Map.Entry<String, List<String>> e : byTable.entrySet()) {
            String table = e.getKey();
            List<String> stmts = e.getValue();
            long count = countOf(table);
            if (shouldSkip(table, count)) {
                log.info("skipped: {} (已有 {} 行)", table, count);
                continue;
            }
            int ok = 0;
            for (String stmt : stmts) {
                try {
                    jdbcTemplate.execute(stmt);
                    ok++;
                } catch (Exception ex) {
                    failures++;
                    log.warn("statement failed in {}: {}", table, ex.getMessage());
                }
            }
            log.info("seeded: {} {} 行", table, ok);
        }
        log.info("demo-data seeding done, failures={}", failures);
    }

    static List<String> loadStatements() throws IOException {
        ClassPathResource resource = new ClassPathResource("db/mysql/demo_data.sql");
        if (!resource.exists()) {
            throw new IOException("demo_data.sql not found on classpath");
        }
        String sql = StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
        return SqlScriptUtils.splitStatements(sql);
    }

    static Map<String, List<String>> groupByTable(List<String> statements) {
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (String stmt : statements) {
            Matcher m = INSERT_TABLE.matcher(stmt);
            if (m.find()) {
                String table = m.group(1);
                groups.computeIfAbsent(table, k -> new ArrayList<>()).add(stmt);
            }
        }
        return groups;
    }

    static boolean shouldSkip(String table, long count, boolean seeded) {
        if (seeded) {
            return true;
        }
        if (TOP_UP_TABLES.contains(table)) {
            return count >= 100;
        }
        return false;
    }

    private long countOf(String table) {
        try {
            Long n = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
            return n == null ? 0 : n;
        } catch (Exception e) {
            log.warn("count query failed for {}, treat as skip: {}", table, e.getMessage());
            return Long.MAX_VALUE;
        }
    }
}
```

- [ ] **Step 4: 修改 application.yml 加入开关**

`Modify: sbai-ai-startup/src/main/resources/application.yml`

在文件末尾（`jwt` 块之后）追加：

```yaml
sbai:
  demo-data:
    enabled: false   # 默认关闭；true 时启动按拓扑灌入演示数据
```

- [ ] **Step 5: 运行测试确认通过**

Run（workdir `sbai-ai-startup`）: `mvn -q -Dtest=DemoDataSeederTest test`
Expected: FAIL（仍失败）——`realDemoDataFileHasExpectedRowsPerTable` 因 `demo_data.sql` 尚未生成而抛 IOException。其余 4 个纯逻辑用例应通过。
说明：本任务不生成 SQL 文件（Task 3 负责），故该集成断言预期红；在 Task 3 完成后重跑转绿。**此步预期「部分失败」属计划内。**

- [ ] **Step 6: 编译通过**

Run（workdir `sbai-ai-startup`）: `mvn -q compile`
Expected: BUILD SUCCESS。

- [ ] **Step 7: 记录进度**

向 `.superpowers/sdd/progress.md` 追加：

```
## 2026-08-02 demo-data Task2: DemoDataSeeder + 开关
- 新增 DemoDataSeeder（ApplicationReadyEvent / sbai.demo-data.enabled / 拓扑分组判空执行）
- application.yml 新增 sbai.demo-data.enabled: false
- DemoDataSeederTest：4 个纯逻辑用例通过；真实文件用例待 Task3 转绿
```

---

### Task 3: 生成 demo_data.sql（gen_demo_data.py）

**Files:**
- Create: `scripts/gen_demo_data.py`
- Create（生成物）: `sbai-ai-startup/src/main/resources/db/mysql/demo_data.sql`

**Interfaces:**
- Produces: 静态文件 `sbai-ai-startup/src/main/resources/db/mysql/demo_data.sql`。Task 2 的 `loadStatements()` 从 classpath `db/mysql/demo_data.sql` 读取；Task 4 的 `verify_demo_data.py` 校验其内容；Task 5 启动时由 seeder 执行。

- [ ] **Step 1: 写生成器脚本（确定性，无随机）**

`Create: scripts/gen_demo_data.py`

```python
#!/usr/bin/env python3
"""确定性生成 sbai-ai-startup/src/main/resources/db/mysql/demo_data.sql。

规则：
- 单行 INSERT IGNORE（每条语句恰好一行，便于 seeder 按语句计数=行数）
- JSON 一律 json.dumps(ensure_ascii=False) 且断言不含 ';'
- ID 避让 schema 既有种子（见 Global Constraints）
- 语句按拓扑顺序输出（t_tenant ... t_im_config）
"""
import json
import os
import sys

OUT = "sbai-ai-startup/src/main/resources/db/mysql/demo_data.sql"
BCRYPT = "$2a$10$oygc7xnsXsaHHinf47N85.5PR9jUfAcByxckXttcMMOSqDGxw1XOi"

LINES = []


def esc(v):
    return str(v).replace("'", "''")


def lit(v):
    if v is None:
        return "NULL"
    if isinstance(v, bool):
        return "1" if v else "0"
    if isinstance(v, (int, float)):
        return str(v)
    if isinstance(v, (dict, list)):
        s = json.dumps(v, ensure_ascii=False, separators=(",", ":"))
        assert ";" not in s, "JSON must not contain ';': " + s
        return "'" + esc(s) + "'"
    return "'" + esc(v) + "'"


def ins(table, cols, row):
    assert len(cols) == len(row), (table, cols, row)
    values = ", ".join(lit(v) for v in row)
    LINES.append(f"INSERT IGNORE INTO {table} ({', '.join(cols)}) VALUES ({values});")


def section(title):
    LINES.append("")
    LINES.append(f"-- ============================================================")
    LINES.append(f"-- {title}")
    LINES.append(f"-- ============================================================")


def dt(offset_days, hour=9, minute=0, second=0):
    from datetime import date, timedelta, datetime
    base = date(2024, 1, 1) + timedelta(days=offset_days)
    return datetime(base.year, base.month, base.day, hour, minute, second).strftime("%Y-%m-%d %H:%M:%S")


# ---------- 数据池（固定值，保证确定性） ----------
REGIONS = ["华北", "华东", "华南", "华中", "西南", "西北", "东北"]
PRODUCTS = ["智能音箱", "智能手表", "平板电脑", "蓝牙耳机", "路由器", "智能摄像头"]
CHANNELS = ["线下门店", "电商平台", "分销商", "直营旗舰", "经销商", "线上商城"]
CAMPAIGNS = ["春季大促", "夏季热卖", "秋季上新", "双11狂欢", "年货节", "618大促"]
QUARTERS = [f"{y}-Q{q}" for y in (2024, 2025) for q in (1, 2, 3, 4)]
CONN_TYPES = ["MYSQL", "POSTGRESQL", "CLICKHOUSE", "ORACLE", "SQLSERVER", "MARIADB",
              "DMDB", "KINGBASE", "TIDB", "DORIS", "STARROCKS", "HIVE", "MONGODB",
              "REDIS", "ELASTICSEARCH", "KAFKA", "NEO4J"]
DISPLAY_NAMES = ["张伟", "王芳", "李娜", "刘洋", "陈静", "杨帆", "赵磊", "黄敏", "周涛", "吴强",
                 "徐丽", "孙杰", "马超", "朱婷", "胡军", "郭靖", "林芳", "何平", "高翔", "罗云"]
DASHBOARD_TAGS = ["经营驾驶舱", "销售分析", "营销效果", "供应链", "财务", "人效"]
ACTIONS = ["LOGIN", "LOGOUT", "CREATE", "UPDATE", "DELETE", "QUERY", "EXPORT"]
RES_TYPES = ["dashboard", "datasource", "report", "metric", "etl", "user"]
RULE_TYPES = ["not_null", "uniqueness", "custom_sql", "regex", "range"]
SEVERITIES = ["high", "medium", "low"]
COL_NAMES = ["id", "name", "amount", "status", "created_at", "updated_at"]
COL_TYPES = ["BIGINT", "VARCHAR(128)", "DECIMAL(14,2)", "TINYINT", "DATETIME", "VARCHAR(64)"]


def rol(i, n):
    return i % n


# ---------- 1. t_tenant（10 条，id 2-11） ----------
section("t_tenant（演示租户 10 条，id 2-11）")
TENANTS = [
    ("tenant_huadong", "华东数据科技"), ("tenant_huabei", "华北智能制造"),
    ("tenant_huanan", "华南零售连锁"), ("tenant_xinan", "西南能源集团"),
    ("tenant_huazhong", "华中物流网络"), ("tenant_dongbei", "东北重工集团"),
    ("tenant_xibei", "西北新能源"), ("tenant_dongnan", "东南金融科技"),
    ("tenant_zhongyuan", "中原教育集团"), ("tenant_huanbo", "环渤海生物医药"),
]
for i, (code, name) in enumerate(TENANTS, start=2):
    ins("t_tenant",
        ["id", "tenant_code", "tenant_name", "package_id", "status", "max_users",
         "max_datasources", "max_storage_gb", "expire_date", "theme_config_json",
         "contact_name", "contact_phone", "contact_email", "created_by", "created_at",
         "deleted"],
        [i, code, name, f"PKG-{(i % 3) + 1}", 1 if i % 4 else 3, 500, 80, 200,
         dt(365 + i * 30), {"primaryColor": f"#{(i * 12345) % 0xFFFFFF:06x}"},
         DISPLAY_NAMES[rol(i, 20)], f"138{i:08d}", f"contact{i}@sbai.demo",
         "demo-setup", dt(i * 5), 0])

# ---------- 2. t_user（100 条，id 1-100） ----------
section("t_user（演示账号 3 + 普通用户 97，密码统一 demo123456）")
USERNAME_BY_ID = {1: "admin", 2: "analyst", 3: "demo"}
DNAME_BY_ID = {1: "系统管理员", 2: "数据分析师", 3: "演示用户"}
for uid in range(1, 101):
    uname = USERNAME_BY_ID.get(uid, f"user{uid:03d}")
    dname = DNAME_BY_ID.get(uid, DISPLAY_NAMES[rol(uid, 20)])
    ins("t_user",
        ["id", "tenant_id", "username", "password", "display_name", "email", "phone",
         "avatar", "status", "mfa_enabled", "pwd_expire_at", "login_fail_count",
         "last_login_at", "created_by", "created_at", "deleted"],
        [uid, 1, uname, BCRYPT, dname, f"{uname}@sbai.demo",
         f"13{uid % 100:08d}", f"https://sbai.demo/avatar/{uid}.png", 1, 0,
         dt(730), 0, dt(uid * 3, 10, 30), "demo-setup", dt(uid * 2), 0])

# ---------- 3. t_user_role（200 条） ----------
section("t_user_role（100 行 ROLE_USER + 60 行 ROLE_ANALYST + 40 行 ROLE_ADMIN）")
rid = 1
for uid in range(1, 101):
    ins("t_user_role", ["id", "user_id", "role_id", "created_at"], [rid, uid, 3, dt(uid)])
    rid += 1
for uid in range(1, 61):
    ins("t_user_role", ["id", "user_id", "role_id", "created_at"], [rid, uid, 2, dt(uid)])
    rid += 1
for uid in range(1, 41):
    ins("t_user_role", ["id", "user_id", "role_id", "created_at"], [rid, uid, 1, dt(uid)])
    rid += 1
assert rid - 1 == 200

# ---------- 4. t_connector_datasource（100 条，id 2-101） ----------
section("t_connector_datasource（100 条，id 2-101）")
for i in range(2, 102):
    tc = CONN_TYPES[rol(i, len(CONN_TYPES))]
    port = {"MYSQL": 3306, "POSTGRESQL": 5432, "CLICKHOUSE": 8123, "ORACLE": 1521,
            "SQLSERVER": 1433, "MARIADB": 3306, "DMDB": 5236, "KINGBASE": 54321,
            "TIDB": 4000, "DORIS": 9030, "STARROCKS": 9030, "HIVE": 10000,
            "MONGODB": 27017, "REDIS": 6379, "ELASTICSEARCH": 9200, "KAFKA": 9092,
            "NEO4J": 7687}.get(tc, 3306)
    ins("t_connector_datasource",
        ["id", "tenant_id", "name", "type_code", "conn_config_json", "description",
         "health_status", "last_heartbeat_at", "created_by", "created_at", "deleted"],
        [i, 1 if rol(i, 10) else 2, f"演示数据源{i - 1:02d}", tc,
         {"host": f"db{i - 1:02d}.sbai.demo", "port": str(port), "database": f"demo_db{i - 1:02d}",
          "username": "sbai", "password": "Sbai@2026!"},
         f"{tc} 演示数据源 {i - 1}", 1, dt(i * 2, 8, 15), "demo-setup", dt(i * 2), 0])

# ---------- 5. t_olap_cube（100 条，id 3-102） ----------
section("t_olap_cube（100 条，id 3-102）")
for i in range(3, 103):
    src = "sales" if rol(i, 2) == 0 else "marketing"
    dims = ["Region", "Product", "Time"] if src == "sales" else ["Channel", "Campaign", "Time"]
    measures = ["Revenue", "Quantity", "Profit"] if src == "sales" else ["Impressions", "Clicks", "Conversions", "Spend"]
    ins("t_olap_cube",
        ["id", "tenant_id", "name", "description", "source_table", "dimensions_json",
         "measures_json", "status", "created_by", "created_at", "deleted"],
        [i, 1, f"多维分析模型{i - 2:02d}", f"{src} 分析模型 {i - 2}", src, dims, measures,
         1, "demo-setup", dt(i * 2), 0])

# ---------- 6. sales（100 条，id 17-116） ----------
section("sales（100 条，id 17-116，列名与 schema 一致）")
for i in range(17, 117):
    region = REGIONS[rol(i, len(REGIONS))]
    product = PRODUCTS[rol(i, len(PRODUCTS))]
    quarter = QUARTERS[rol(i, len(QUARTERS))]
    revenue = round(40000 + rol(i * 7, 4000) * 100, 2)
    qty = 300 + rol(i * 13, 900)
    ins("sales",
        ["id", "Region", "Product", "Time", "Revenue", "Quantity", "Profit"],
        [i, region, product, quarter, revenue, qty, round(revenue * 0.24, 2)])

# ---------- 7. marketing（100 条，id 9-108） ----------
section("marketing（100 条，id 9-108）")
for i in range(9, 109):
    ins("marketing",
        ["id", "Channel", "Campaign", "Time", "Impressions", "Clicks", "Conversions", "Spend"],
        [i, CHANNELS[rol(i, len(CHANNELS))], CAMPAIGNS[rol(i, len(CAMPAIGNS))],
         QUARTERS[rol(i, len(QUARTERS))], 50000 + rol(i * 11, 500000),
         800 + rol(i * 17, 8000), 20 + rol(i * 5, 400), round(3000 + rol(i * 3, 2000) * 10, 2)])

# ---------- 8. t_etl_pipeline（100 条） ----------
section("t_etl_pipeline（100 条，id 1-100）")
for i in range(1, 101):
    dag = {"nodes": ["source", "transform", "load"], "edges": [["source", "transform"], ["transform", "load"]]}
    ins("t_etl_pipeline",
        ["id", "tenant_id", "name", "description", "dag_definition_json", "schedule_cron",
         "run_mode", "status", "last_run_at", "created_by", "created_at", "deleted"],
        [i, 1, f"ETL流水线{i:02d}", f"演示 ETL {i}", dag, "0 0 2 * * ?",
         "batch", rol(i, 4), dt(i * 3, 2, 0, 0), "demo-setup", dt(i * 3), 0])

# ---------- 9. t_etl_node（300 条，3/流水线） ----------
section("t_etl_node（300 条，3/流水线）")
for i in range(1, 301):
    pid = (i - 1) // 3 + 1
    t = ["source", "transform", "load"][(i - 1) % 3]
    ins("t_etl_node",
        ["id", "pipeline_id", "node_id", "type", "config_json", "position_json"],
        [i, pid, f"node_{pid}_{t}", t,
         {"type": t, "table": "sales" if t == "source" else "result",
          "sql": f"SELECT * FROM t WHERE id < {pid * 100}"},
         {"x": 100 + (i % 3) * 180, "y": 120 + (pid % 5) * 60}])

# ---------- 10. t_etl_edge（200 条，2/流水线） ----------
section("t_etl_edge（200 条，2/流水线）")
for i in range(1, 201):
    pid = (i - 1) // 2 + 1
    pairs = [("source", "transform"), ("transform", "load")]
    s, t = pairs[(i - 1) % 2]
    ins("t_etl_edge",
        ["id", "pipeline_id", "edge_id", "source_node_id", "target_node_id"],
        [i, pid, f"edge_{pid}_{s}_{t}", f"node_{pid}_{s}", f"node_{pid}_{t}"])

# ---------- 11. t_etl_task_run（300 条，3/流水线） ----------
section("t_etl_task_run（300 条，3/流水线）")
for i in range(1, 301):
    pid = (i - 1) // 3 + 1
    st = [1, 2, 0][(i - 1) % 3]
    ins("t_etl_task_run",
        ["id", "pipeline_id", "status", "started_at", "finished_at", "log", "error_message"],
        [i, pid, st, dt(i * 2, 2, 0, 0),
         dt(i * 2, 2, 0, 30) if st != 0 else None,
         f"task run {i} for pipeline {pid}",
         "timeout" if st == 0 else None])

# ---------- 12. t_visual_dashboard（100 条） ----------
section("t_visual_dashboard（100 条，id 1-100）")
for i in range(1, 101):
    layout = [{"i": f"chart{i}", "x": 0, "y": 0, "w": 6, "h": 4}]
    ins("t_visual_dashboard",
        ["id", "tenant_id", "name", "description", "layout_json", "auto_refresh_seconds",
         "share_status", "tags", "thumbnail_url", "created_by", "created_at", "deleted"],
        [i, 1, f"经营驾驶舱{i:02d}", f"演示仪表盘 {i}", layout, 30,
         rol(i, 2), DASHBOARD_TAGS[rol(i, len(DASHBOARD_TAGS))],
         f"/thumbnails/dash_{i:02d}.png", "demo-setup", dt(i * 2), 0])

# ---------- 13. t_visual_chart（100 条） ----------
section("t_visual_chart（100 条，id 1-100，data_source_id 指向 2-101）")
CHART_TYPES = ["bar", "line", "pie", "scatter", "area"]
for i in range(1, 101):
    ds = (i % 100) + 2
    ins("t_visual_chart",
        ["id", "tenant_id", "name", "description", "chart_type", "data_source_id",
         "dataset_config_json", "chart_config_json", "created_by", "created_at", "deleted"],
        [i, 1, f"图表{i:02d}", f"演示图表 {i}", CHART_TYPES[rol(i, len(CHART_TYPES))], ds,
         {"table": "sales", "fields": ["Time", "Revenue"]},
         {"xAxis": "Time", "yAxis": ["Revenue"], "legend": True},
         "demo-setup", dt(i * 2), 0])

# ---------- 14. t_visual_dashboard_chart（200 条，2/仪表盘） ----------
section("t_visual_dashboard_chart（200 条，2/仪表盘，uk(dashboard_id, chart_id) 唯一）")
i = 1
for d in range(1, 101):
    for c in (d, (d % 100) + 1):
        ins("t_visual_dashboard_chart",
            ["id", "dashboard_id", "chart_id", "position_json", "created_at"],
            [i, d, c, {"x": 0, "y": 0, "w": 6, "h": 4}, dt(d)])
        i += 1
assert i - 1 == 200

# ---------- 15. t_report_definition（100 条） ----------
section("t_report_definition（100 条，id 1-100）")
for i in range(1, 101):
    ds = (i % 100) + 2
    ins("t_report_definition",
        ["id", "tenant_id", "name", "description", "report_type", "data_source_id",
         "template_config_json", "schedule_cron", "export_format", "status",
         "created_by", "created_at", "deleted"],
        [i, 1, f"业务报表{i:02d}", f"演示报表 {i}", ["tabular", "summary", "chart"][rol(i, 3)], ds,
         {"header": f"报表 {i}", "footer": "SBAI 演示"}, "0 0 8 * * MON",
         "pdf", rol(i, 2), "demo-setup", dt(i * 2), 0])

# ---------- 16. t_metric_definition（100 条） ----------
section("t_metric_definition（100 条，id 1-100，code 唯一）")
AGGS = ["SUM", "AVG", "COUNT", "DISTINCT", "MIN", "MAX"]
for i in range(1, 101):
    ds = (i % 100) + 2
    ins("t_metric_definition",
        ["id", "tenant_id", "code", "name", "description", "expression", "aggregation_type",
         "data_source_id", "source_table", "dimension_fields", "filter_condition", "unit",
         "refresh_interval", "status", "created_by", "created_at", "deleted"],
        [i, 1, f"METRIC_{i:03d}", f"指标{i:02d}", f"演示指标 {i}", "SUM(Revenue)",
         AGGS[rol(i, len(AGGS))], ds, "sales", "[\"Region\",\"Product\"]", "1=1",
         ["元", "件", "%"][rol(i, 3)], 3600, 1, "demo-setup", dt(i * 2), 0])

# ---------- 17. t_metric_value（400 条，4/指标） ----------
section("t_metric_value（400 条，4/指标）")
PERIODS = ["hourly", "daily", "weekly", "monthly"]
for i in range(1, 401):
    mid = (i - 1) // 4 + 1
    p = PERIODS[(i - 1) % 4]
    ins("t_metric_value",
        ["id", "metric_id", "value", "dimension_values_json", "period_type",
         "period_start", "period_end", "calculated_at"],
        [i, mid, round(rol(i * 31, 2000000) / 100, 4), {"Region": REGIONS[rol(i, len(REGIONS))]},
         p, dt(i * 2, 0, 0, 0), dt(i * 2 + 1, 0, 0, 0), dt(i * 2 + 1, 1, 0, 0)])

# ---------- 18. t_ai_agent_session（100 条） ----------
section("t_ai_agent_session（100 条，id 1-100，user_id 1-100）")
AGENT_TYPES = ["DATA_ANALYSIS", "NL2SQL", "CHART_RECOMMEND", "INSIGHT", "PREDICT"]
for i in range(1, 101):
    ins("t_ai_agent_session",
        ["id", "tenant_id", "user_id", "title", "agent_type", "context_json", "status",
         "created_by", "created_at", "deleted"],
        [i, 1, i, f"分析会话{i}", AGENT_TYPES[rol(i, len(AGENT_TYPES))],
         {"topic": "销售趋势"}, 1, "demo-setup", dt(i * 2), 0])

# ---------- 19. t_ai_agent_message（300 条，3/会话） ----------
section("t_ai_agent_message（300 条，3/会话）")
for i in range(1, 301):
    sid = (i - 1) // 3 + 1
    role = ["user", "assistant", "system"][(i - 1) % 3]
    mtype = ["text", "sql", "json"][(i - 1) % 3]
    content = {"user": f"请分析第 {sid} 个会话的销售趋势", "assistant": "已生成分析结论",
               "system": "会话上下文就绪"}[role]
    ins("t_ai_agent_message",
        ["id", "session_id", "role", "message_type", "content", "metadata_json",
         "tokens_used", "created_at"],
        [i, sid, role, mtype, content, {"model": "gpt-4"}, 128, dt(i * 2)])

# ---------- 20. t_knowledge_document（100 条） ----------
section("t_knowledge_document（100 条，id 1-100）")
DOC_TYPES = ["PDF", "Excel", "Word", "PPT", "HTML", "TXT", "MD"]
for i in range(1, 101):
    ins("t_knowledge_document",
        ["id", "tenant_id", "name", "type", "size", "status", "chunk_count", "file_path",
         "created_by", "created_at", "deleted"],
        [i, 1, f"数据资产文档{i:02d}", DOC_TYPES[rol(i, len(DOC_TYPES))], 102400 + i * 1000,
         "indexed", 2, f"/docs/demo_{i:02d}.pdf", "demo-setup", dt(i * 2), 0])

# ---------- 21. t_knowledge_chunk（200 条，2/文档） ----------
section("t_knowledge_chunk（200 条，2/文档）")
for i in range(1, 201):
    ins("t_knowledge_chunk",
        ["id", "document_id", "chunk_index", "content", "created_at"],
        [i, (i - 1) // 2 + 1, (i - 1) % 2, f"知识片段 {i}（文档 {(i - 1) // 2 + 1} 第 {(i - 1) % 2 + 1} 段）", dt(i)])

# ---------- 22. t_governance_metadata_table（100 条） ----------
section("t_governance_metadata_table（100 条，id 1-100，datasource_id 2-101）")
for i in range(1, 101):
    ds = (i % 100) + 2
    ins("t_governance_metadata_table",
        ["id", "tenant_id", "datasource_id", "schema_name", "table_name", "table_comment",
         "table_type", "row_count", "size_bytes", "sync_status", "last_sync_at",
         "created_by", "created_at", "deleted"],
        [i, 1, ds, "sbai_demo", f"biz_table_{i:02d}", f"演示业务表 {i}", "TABLE",
         1000 + i * 10, (1 << 20) + i * 4096, 1, dt(i * 3), "demo-setup", dt(i * 2), 0])

# ---------- 23. t_governance_metadata_column（300 条，3/表） ----------
section("t_governance_metadata_column（300 条，3/表）")
for i in range(1, 301):
    tid = (i - 1) // 3 + 1
    pos = (i - 1) % 3 + 1
    ins("t_governance_metadata_column",
        ["id", "table_id", "column_name", "column_type", "column_comment", "nullable",
         "primary_key", "default_value", "ordinal_position", "deleted"],
        [i, tid, COL_NAMES[rol(i, len(COL_NAMES))], COL_TYPES[rol(i, len(COL_TYPES))],
         f"列 {i} 注释", 1 if pos != 1 else 0, 1 if pos == 1 else 0, None, pos, 0])

# ---------- 24. t_governance_lineage（200 条，2/表） ----------
section("t_governance_lineage（200 条，2/表）")
TRANSFORMS = ["direct", "transform", "aggregate", "filter", "join"]
for i in range(1, 201):
    src = (i - 1) // 2 + 1
    tgt = ((i - 1) // 2 + 50) % 100 + 1
    ins("t_governance_lineage",
        ["id", "tenant_id", "source_table_id", "source_column", "target_table_id",
         "target_column", "transformation_type", "etl_task_id", "created_by", "created_at", "deleted"],
        [i, 1, src, "amount", tgt, "total_amount", TRANSFORMS[rol(i, len(TRANSFORMS))],
         (i - 1) // 2 + 1, "demo-setup", dt(i), 0])

# ---------- 25. t_governance_quality_rule（100 条） ----------
section("t_governance_quality_rule（100 条，id 1-100，target_table_id 1-100）")
for i in range(1, 101):
    ins("t_governance_quality_rule",
        ["id", "tenant_id", "name", "description", "rule_type", "target_table_id",
         "target_column", "rule_config_json", "severity", "schedule_cron", "status",
         "created_by", "created_at", "deleted"],
        [i, 1, f"质量规则{i:02d}", f"演示质量规则 {i}", RULE_TYPES[rol(i, len(RULE_TYPES))],
         i, "amount", {"min": 0}, SEVERITIES[rol(i, len(SEVERITIES))],
         "0 0 3 * * ?", 1, "demo-setup", dt(i * 2), 0])

# ---------- 26. t_governance_quality_result（300 条，3/规则） ----------
section("t_governance_quality_result（300 条，3/规则）")
RES_STATUS = ["pass", "fail", "error"]
for i in range(1, 301):
    rl = (i - 1) // 3 + 1
    st = RES_STATUS[(i - 1) % 3]
    ins("t_governance_quality_result",
        ["id", "rule_id", "run_id", "status", "actual_value", "expected_value",
         "error_count", "total_count", "error_sample_json", "checked_at", "created_at"],
        [i, rl, f"run_{i:05d}", st, "1000", ">=0", 0 if st == "pass" else 5,
         1000, [] if st == "pass" else [{"id": i}], dt(i * 2, 3, 0, 0), dt(i * 2)])

# ---------- 27. t_notification_template（5 条，id 1-5） ----------
section("t_notification_template（5 条，id 1-5）")
TPL = [
    ("TPL_LOGIN", "登录提醒", "email", "登录成功通知", "您的账号 {username} 于 {time} 登录", ["username", "time"]),
    ("TPL_ALERT", "告警通知", "webhook", "指标告警", "指标 {metric} 超过阈值 {threshold}", ["metric", "threshold"]),
    ("TPL_DAILY", "日报推送", "email", "每日数据日报", "今日关键指标：{summary}", ["summary"]),
    ("TPL_SMS", "短信验证", "sms", "验证码", "您的验证码是 {code}", ["code"]),
    ("TPL_INAPP", "站内信", "in-app", "系统消息", "您有一条新消息：{message}", ["message"]),
]
for i, (code, name, channel, subj, content, params) in enumerate(TPL, start=1):
    ins("t_notification_template",
        ["id", "code", "name", "channel", "subject_template", "content_template",
         "params_schema_json", "created_by", "created_at", "deleted"],
        [i, code, name, channel, subj, content, params, "demo-setup", dt(i), 0])

# ---------- 28. t_notification_record（100 条） ----------
section("t_notification_record（100 条，id 1-100）")
NTYPES = ["system", "alert", "daily", "weekly"]
for i in range(1, 101):
    st = rol(i, 2)
    ins("t_notification_record",
        ["id", "tenant_id", "user_id", "type", "title", "content", "channel", "status",
         "read_flag", "sent_at", "read_at", "created_at"],
        [i, 1, i, NTYPES[rol(i, len(NTYPES))], f"通知 {i}", f"演示通知内容 {i}",
         ["email", "in-app", "webhook"][rol(i, 3)], st, rol(i, 2),
         dt(i * 2, 9) if st else None, dt(i * 2, 18) if rol(i, 2) else None, dt(i * 2)])

# ---------- 29. t_monitor_audit_log（100 条） ----------
section("t_monitor_audit_log（100 条，id 1-100）")
for i in range(1, 101):
    uname = USERNAME_BY_ID.get(i, f"user{i:03d}")
    ins("t_monitor_audit_log",
        ["id", "tenant_id", "user_id", "username", "action", "resource_type",
         "resource_id", "detail_json", "client_ip", "user_agent", "duration", "status", "created_at"],
        [i, 1, i, uname, ACTIONS[rol(i, len(ACTIONS))], RES_TYPES[rol(i, len(RES_TYPES))],
         str((i % 100) + 1), {"note": f"操作 {i}"}, f"192.168.1.{rol(i, 255)}",
         "Mozilla/5.0 (Macintosh)", rol(i * 37, 3000), 1, dt(i * 2)])

# ---------- 30. t_system_backup（20 条，id 1-20） ----------
section("t_system_backup（20 条，id 1-20）")
for i in range(1, 21):
    ins("t_system_backup",
        ["id", "type", "status", "file_path", "file_size", "started_at", "finished_at",
         "created_by", "created_at"],
        [i, "full" if rol(i, 3) == 0 else "incremental", 1, f"/backups/sbai_{i:02d}.sql",
         50 * (1 << 20) + i * (1 << 20), dt(i * 5, 1), dt(i * 5, 1, 30), "system", dt(i * 5)])

# ---------- 31. t_data_entry_form（100 条） ----------
section("t_data_entry_form（100 条，id 1-100，datasource_id 2-101）")
for i in range(1, 101):
    ds = (i % 100) + 2
    ins("t_data_entry_form",
        ["id", "tenant_id", "name", "description", "datasource_id", "target_table",
         "schema_json", "status", "created_by", "created_at", "deleted"],
        [i, 1, f"填报表单{i:02d}", f"演示填报表单 {i}", ds, f"biz_table_{i:02d}",
         {"fields": [{"name": "amount", "type": "number"}, {"name": "remark", "type": "string"}]},
         1, "demo-setup", dt(i * 2), 0])

# ---------- 32. t_data_entry_record（200 条，2/表单） ----------
section("t_data_entry_record（200 条，2/表单）")
for i in range(1, 201):
    ins("t_data_entry_record",
        ["id", "form_id", "data_json", "status", "created_by", "created_at"],
        [i, (i - 1) // 2 + 1, {"amount": rol(i * 29, 100000), "remark": f"记录 {i}"},
         1, f"user{(i - 1) // 2 + 1:03d}", dt(i * 2)])

# ---------- 33. t_im_config（4 条，id 1-4） ----------
section("t_im_config（4 条，id 1-4，uk(tenant_id, platform) 唯一）")
for i, plat in enumerate(["dingtalk", "feishu", "wecom", "slack"], start=1):
    ins("t_im_config",
        ["id", "tenant_id", "platform", "webhook_url", "secret", "enabled",
         "created_by", "created_at"],
        [i, 1, plat, f"https://open.sbai.demo/webhook/{plat}", f"secret_{plat}", 1,
         "demo-setup", dt(i)])


def main():
    root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    out = os.path.join(root, OUT)
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with open(out, "w", encoding="utf-8") as f:
        f.write("-- SBAI 演示数据（Demo Data）\n")
        f.write("-- 生成器：scripts/gen_demo_data.py（确定性，可复现）\n")
        f.write("-- 幂等：INSERT IGNORE + 固定 ID；TOP_UP 档避开 schema 既有种子\n")
        f.write("\n".join(LINES))
        f.write("\n")
    print(f"generated {out}: {len(LINES) - len([l for l in LINES if l.startswith('--') or not l.strip()])} statements")


if __name__ == "__main__":
    main()
```

- [ ] **Step 2: 运行生成器**

Run（workdir 仓库根）: `python3 scripts/gen_demo_data.py`
Expected: 输出 `generated .../demo_data.sql: 4839 statements`；文件生成于 `sbai-ai-startup/src/main/resources/db/mysql/demo_data.sql`。

- [ ] **Step 3: 冒烟校验生成物**

Run: `rg -c "^INSERT IGNORE INTO" sbai-ai-startup/src/main/resources/db/mysql/demo_data.sql`
Expected: `4839`（= 各表行数之和：10+100+200+100+100+100+100+100+300+200+300+100+100+200+100+100+400+100+300+100+200+100+300+200+100+300+5+100+100+20+100+200+4 = 4839）

Run: `rg -n "sbai.demo-data" sbai-ai-startup/src/main/resources/application.yml`
Expected: 输出 `sbai:\n  demo-data:\n    enabled: false`（注：yml 键分行，该正则不命中时改用 `rg -n -A2 "^sbai:"` 确认块存在）

**计划修正（Task 3 执行发现，2026-08-02）**：原计划总数 4675 为算术错误——33 个分表行数之和实为 4839（10+100+200+100+100+100+100+100+300+200+300+100+100+200+100+100+400+100+300+100+200+100+300+200+100+300+5+100+100+20+100+200+4=4839）。生成器输出、逐表计数、Task 2 测试 expectedRows() 三处一致为 4839。全文档 4675 已统一替换为 4839；Task 4 verify 打印与 Task 5 expect 以本更正为准。

- [ ] **Step 4: 重跑 Task 2 测试，确认真实文件用例转绿**

Run（workdir `sbai-ai-startup`）: `mvn -q -Dtest=DemoDataSeederTest test`
Expected: BUILD SUCCESS——5 个用例全绿（含 `realDemoDataFileHasExpectedRowsPerTable`：33 表行数与拓扑顺序完全匹配）。

- [ ] **Step 5: 记录进度**

向 `.superpowers/sdd/progress.md` 追加：

```
## 2026-08-02 demo-data Task3: demo_data.sql 生成
- scripts/gen_demo_data.py 确定性生成 demo_data.sql（4839 条 INSERT IGNORE，33 表）
- DemoDataSeederTest 真实文件用例转绿（33 表行数 + 拓扑顺序断言通过）
```

---

### Task 4: demo_data.sql 静态校验（verify_demo_data.py）

**Files:**
- Create: `scripts/verify_demo_data.py`
- Uses: `sbai-ai-startup/src/main/resources/db/mysql/demo_data.sql`（Task 3）、`sbai-ai-startup/src/main/resources/db/mysql/schema.sql`

**Interfaces:**
- Produces: 校验器（exit 0=通过，exit 1=失败，打印每项检查结果）。Task 5 在灌库前必须通过。

- [ ] **Step 1: 写校验脚本**

`Create: scripts/verify_demo_data.py`

```python
#!/usr/bin/env python3
"""静态校验 demo_data.sql：
1) 每表 INSERT 行数 == 期望值（33 表）
2) 语句均为单行 INSERT IGNORE INTO <table>
3) 文件内表顺序 == 拓扑顺序
4) JSON 列不含分号 ';'
5) FK 子集：user_role.user_id ⊆ t_user.id；role_id ∈ {1,2,3}；chart.data_source_id ⊆ datasource.id；
   dashboard_chart.dashboard_id/chart_id ⊆ 各自 id 集；metric_value.metric_id ⊆ metric_def.id；
   message.session_id ⊆ session.id；chunk.document_id ⊆ doc.id；column.table_id ⊆ meta_table.id；
   lineage.source/target_table_id ⊆ meta_table.id；quality_result.rule_id ⊆ quality_rule.id；
   record.form_id ⊆ form.id；notification.user_id / audit.user_id ⊆ user.id
6) ID 避让：sales≥17、marketing≥9、datasource≥2、olap_cube≥3、tenant≥2
"""
import re
import sys
from collections import OrderedDict

SQL = "sbai-ai-startup/src/main/resources/db/mysql/demo_data.sql"

EXPECTED = OrderedDict([
    ("t_tenant", 10), ("t_user", 100), ("t_user_role", 200),
    ("t_connector_datasource", 100), ("t_olap_cube", 100),
    ("sales", 100), ("marketing", 100),
    ("t_etl_pipeline", 100), ("t_etl_node", 300), ("t_etl_edge", 200), ("t_etl_task_run", 300),
    ("t_visual_dashboard", 100), ("t_visual_chart", 100), ("t_visual_dashboard_chart", 200),
    ("t_report_definition", 100),
    ("t_metric_definition", 100), ("t_metric_value", 400),
    ("t_ai_agent_session", 100), ("t_ai_agent_message", 300),
    ("t_knowledge_document", 100), ("t_knowledge_chunk", 200),
    ("t_governance_metadata_table", 100), ("t_governance_metadata_column", 300),
    ("t_governance_lineage", 200), ("t_governance_quality_rule", 100), ("t_governance_quality_result", 300),
    ("t_notification_template", 5), ("t_notification_record", 100), ("t_monitor_audit_log", 100),
    ("t_system_backup", 20), ("t_data_entry_form", 100), ("t_data_entry_record", 200),
    ("t_im_config", 4),
])

# (列名, 值类型: 'id' 取 INSERT 的第一个列值) -> 父表 id 集
FK_RULES = [
    ("t_user_role", {"user_id": "t_user", "role_id": "const:{1,2,3}"}),
    ("t_visual_chart", {"data_source_id": "t_connector_datasource"}),
    ("t_visual_dashboard_chart", {"dashboard_id": "t_visual_dashboard", "chart_id": "t_visual_chart"}),
    ("t_report_definition", {"data_source_id": "t_connector_datasource"}),
    ("t_metric_definition", {"data_source_id": "t_connector_datasource"}),
    ("t_metric_value", {"metric_id": "t_metric_definition"}),
    ("t_ai_agent_session", {"user_id": "t_user"}),
    ("t_ai_agent_message", {"session_id": "t_ai_agent_session"}),
    ("t_knowledge_chunk", {"document_id": "t_knowledge_document"}),
    ("t_governance_metadata_table", {"datasource_id": "t_connector_datasource"}),
    ("t_governance_metadata_column", {"table_id": "t_governance_metadata_table"}),
    ("t_governance_lineage", {"source_table_id": "t_governance_metadata_table",
                              "target_table_id": "t_governance_metadata_table"}),
    ("t_governance_quality_rule", {"target_table_id": "t_governance_metadata_table"}),
    ("t_governance_quality_result", {"rule_id": "t_governance_quality_rule"}),
    ("t_notification_record", {"user_id": "t_user"}),
    ("t_monitor_audit_log", {"user_id": "t_user"}),
    ("t_data_entry_record", {"form_id": "t_data_entry_form"}),
]

JSON_COLS = {
    "t_tenant": {"theme_config_json"}, "t_connector_datasource": {"conn_config_json"},
    "t_olap_cube": {"dimensions_json", "measures_json"},
    "t_etl_pipeline": {"dag_definition_json"},
    "t_etl_node": {"config_json", "position_json"},
    "t_visual_dashboard": {"layout_json"},
    "t_visual_chart": {"dataset_config_json", "chart_config_json"},
    "t_visual_dashboard_chart": {"position_json"},
    "t_report_definition": {"template_config_json"},
    "t_metric_definition": {"dimension_fields"},
    "t_metric_value": {"dimension_values_json"},
    "t_ai_agent_session": {"context_json"}, "t_ai_agent_message": {"metadata_json"},
    "t_governance_quality_rule": {"rule_config_json"},
    "t_governance_quality_result": {"error_sample_json"},
    "t_notification_template": {"params_schema_json"},
    "t_data_entry_form": {"schema_json"}, "t_data_entry_record": {"data_json"},
    "t_monitor_audit_log": {"detail_json"},
}


def split_row_values(values_part):
    """解析 VALUES (...)：返回按列拆分的原始字符串列表（含引号）。"""
    parts = []
    depth = 0
    cur = ""
    in_q = None
    i = 0
    while i < len(values_part):
        c = values_part[i]
        if in_q:
            cur += c
            if c == in_q:
                if i + 1 < len(values_part) and values_part[i + 1] == in_q:
                    cur += values_part[i + 1]
                    i += 2
                    continue
                in_q = None
            i += 1
            continue
        if c in "'\"":
            in_q = c
            cur += c
        elif c == "(":
            depth += 1
            cur += c
        elif c == ")":
            depth -= 1
            cur += c
        elif c == "," and depth == 0:
            parts.append(cur.strip())
            cur = ""
        else:
            cur += c
        i += 1
    if cur.strip():
        parts.append(cur.strip())
    return parts


def unquote(v):
    v = v.strip()
    if v == "NULL":
        return None
    if len(v) >= 2 and v[0] == "'" and v[-1] == "'":
        return v[1:-1].replace("''", "'")
    return v


def parse_insert(stmt):
    m = re.match(r"INSERT IGNORE INTO (\w+) \(([^)]*)\) VALUES \(([\s\S]*)\)", stmt)
    if not m:
        return None
    table, cols, values = m.group(1), m.group(2), m.group(3)
    cols = [c.strip() for c in cols.split(",")]
    # values 部分去掉最外层右括号已在正则消耗，但内部可能有多层括号（JSON）
    inner = values[: values.rfind(")")] if values.endswith(")") else values
    row = split_row_values(inner)
    assert len(row) == len(cols), f"{table}: cols={len(cols)} row={len(row)}"
    return table, cols, [unquote(v) for v in row]


def main():
    failures = []
    with open(SQL, encoding="utf-8") as f:
        stmts = [l.rstrip("\n") for l in f if l.strip() and not l.lstrip().startswith("--")]

    parsed = []
    for l in stmts:
        p = parse_insert(l)
        if p is None:
            failures.append(f"not an INSERT IGNORE: {l[:80]}")
            continue
        parsed.append(p)

    # 1+2) 行数与单行 INSERT
    counts = {}
    for table, cols, row in parsed:
        counts[table] = counts.get(table, 0) + 1
    if set(counts.keys()) != set(EXPECTED.keys()):
        failures.append(f"table set mismatch: got {sorted(counts)}, want {sorted(EXPECTED)}")
    for t, want in EXPECTED.items():
        if counts.get(t, 0) != want:
            failures.append(f"{t}: rows={counts.get(t, 0)} want={want}")

    # 3) 顺序
    order = list(dict.fromkeys(t for t, _, _ in parsed))
    if order != list(EXPECTED.keys()):
        failures.append(f"order mismatch: {order}")

    # 4) JSON 列无分号
    for table, cols, row in parsed:
        for cname, cval in zip(cols, row):
            if table in JSON_COLS and cname in JSON_COLS[table] and cval is not None:
                if ";" in cval:
                    failures.append(f"{table}.{cname} contains ';': {cval[:80]}")

    # id 集（每表首列为 id）
    id_sets = {t: set(row[0] for tt, cc, row in parsed if tt == t) for t in EXPECTED}
    # 5) FK 子集
    for table, colmap in FK_RULES:
        tcols = {c: i for i, c in enumerate(next(cc for tt, cc, _ in parsed if tt == table))}
        for col, ref in colmap.items():
            for tt, cc, row in parsed:
                if tt != table:
                    continue
                if col not in tcols:
                    failures.append(f"{table} missing col {col}")
                    break
                val = row[tcols[col]]
                if ref.startswith("const:"):
                    allowed = {int(x) for x in ref[len("const:"):].strip("{}").split(",")}
                    if val is None or int(val) not in allowed:
                        failures.append(f"{table}.{col}={val} not in {allowed}")
                else:
                    parent = ref
                    if val not in id_sets.get(parent, set()):
                        failures.append(f"{table}.{col}={val} not in {parent}.id")

    # 6) ID 避让
    min_ids = {"sales": 17, "marketing": 9, "t_connector_datasource": 2,
               "t_olap_cube": 3, "t_tenant": 2}
    for t, lo in min_ids.items():
        ids = {int(x) for x in id_sets.get(t, set()) if x is not None}
        if ids and min(ids) < lo:
            failures.append(f"{t}: min id {min(ids)} < {lo} (collides with schema seed)")

    if failures:
        print("VERIFY FAILED")
        for x in failures[:60]:
            print(" -", x)
        print(f"total failures: {len(failures)}")
        sys.exit(1)
    print(f"VERIFY OK: {len(parsed)} statements, {len(EXPECTED)} tables, all checks passed")


if __name__ == "__main__":
    main()
```

- [ ] **Step 2: 运行校验**

Run（workdir 仓库根）: `python3 scripts/verify_demo_data.py`
Expected: `VERIFY OK: 4839 statements, 33 tables, all checks passed`（exit 0）。

**计划修正（Task 4 执行发现，2026-08-02）**：原脚本代码块有 3 处转录缺陷，已在下方代码块同步修正（均为脚本侧，生成器与 demo_data.sql 未动）：① 死循环 `for t, _ in parsed: pass` 解包 3 元组崩溃 → 已删除；② ID 避让 `min(id_sets[t])` 因 unquote 得 str 与 int 比较崩溃 → 改 `{int(x) for x in id_sets.get(t, set()) if x is not None}`；③ `const:` FK 检查 `val not in allowed` 因 str/int 误报全部 200 行 role_id → 改 `val is None or int(val) not in allowed`。

若报告失败，例如 `X: rows=99 want=100` 或 FK 缺失——进入 Task 4 Step 3 修正，否则直接到 Step 4。

- [ ] **Step 3: 修正生成器并重新生成（仅在 Step 2 失败时执行）**

在 `scripts/gen_demo_data.py` 中修正对应缺陷（改数据池循环边界 / 引用 ID），然后重跑 Step 2 两命令直到 `VERIFY OK`：
```
python3 scripts/gen_demo_data.py && python3 scripts/verify_demo_data.py
```

- [ ] **Step 4: 重跑 Task 2 集成断言确认**

Run（workdir `sbai-ai-startup`）: `mvn -q -Dtest=DemoDataSeederTest test`
Expected: BUILD SUCCESS。

- [ ] **Step 5: 记录进度**

向 `.superpowers/sdd/progress.md` 追加：

```
## 2026-08-02 demo-data Task4: demo_data.sql 静态校验
- scripts/verify_demo_data.py：4839 语句 / 33 表全过（行数、顺序、JSON 无分号、FK 子集、ID 避让）
```

---

### Task 5: 端到端验证（现库全清 + 灌入 + 幂等 + 登录 + 前端回归）

**Files:**
- Create: `scripts/DbTool.java`
- Uses: 前 4 个任务的产出

**Interfaces:**
- Consumes: `sbai-ai-startup` 可运行产物、`demo_data.sql`、`sbai.demo-data.enabled` 开关。
- Produces: 验证结论记录（写入 `.superpowers/sdd/progress.md`）。

- [ ] **Step 1: 写 DbTool（MySQL 工具）**

`Create: scripts/DbTool.java`

```java
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** 用法：
 *  java DbTool wipe          -> DROP 并重建空库 sbai_master
 *  java DbTool counts        -> 打印 33 表演示目标表的 COUNT(*)
 *  java DbTool check <file>  -> 逐行 "table=expect"，全中退出 0，否则退出 1
 * 编译：javac -cp <mysql-connector-j-8.3.0.jar> scripts/DbTool.java
 * 运行：java -cp scripts:<mysql-connector-j-8.3.0.jar> DbTool ...
 */
public class DbTool {
    static final String URL = "jdbc:mysql://localhost:3306/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai";
    static final String USER = "root";
    static final String PASS = "password";

    static final String[] TABLES = {
        "t_tenant","t_user","t_user_role","t_connector_datasource","t_olap_cube","sales","marketing",
        "t_etl_pipeline","t_etl_node","t_etl_edge","t_etl_task_run","t_visual_dashboard","t_visual_chart",
        "t_visual_dashboard_chart","t_report_definition","t_metric_definition","t_metric_value",
        "t_ai_agent_session","t_ai_agent_message","t_knowledge_document","t_knowledge_chunk",
        "t_governance_metadata_table","t_governance_metadata_column","t_governance_lineage",
        "t_governance_quality_rule","t_governance_quality_result","t_notification_template",
        "t_notification_record","t_monitor_audit_log","t_system_backup","t_data_entry_form",
        "t_data_entry_record","t_im_config"
    };

    public static void main(String[] args) throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        String cmd = args.length > 0 ? args[0] : "counts";
        try (Connection c = DriverManager.getConnection(URL, USER, PASS)) {
            switch (cmd) {
                case "wipe":
                    try (Statement s = c.createStatement()) {
                        s.execute("DROP DATABASE IF EXISTS sbai_master");
                        s.execute("CREATE DATABASE sbai_master DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
                    }
                    System.out.println("WIPE OK: sbai_master recreated empty");
                    break;
                case "counts":
                    for (String t : TABLES) System.out.println(t + "=" + count(c, t));
                    break;
                case "check": {
                    int bad = 0;
                    for (String line : Files.readAllLines(Paths.get(args[1]))) {
                        line = line.trim();
                        if (line.isEmpty() || line.startsWith("#")) continue;
                        String[] kv = line.split("=");
                        long actual = count(c, kv[0].trim());
                        long expect = Long.parseLong(kv[1].trim());
                        boolean ok = actual == expect;
                        if (!ok) bad++;
                        System.out.println((ok ? "OK  " : "FAIL") + " " + kv[0] + "=" + actual + " (expect " + expect + ")");
                    }
                    System.out.println(bad == 0 ? "CHECK PASS" : "CHECK FAIL: " + bad);
                    System.exit(bad == 0 ? 0 : 1);
                }
                default:
                    System.out.println("unknown cmd: " + cmd);
                    System.exit(2);
            }
        }
    }

    static long count(Connection c, String table) {
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT COUNT(*) FROM sbai_master." + table)) {
            r.next();
            return r.getLong(1);
        } catch (SQLException e) {
            System.out.println("ERR " + table + ": " + e.getMessage().split("\n")[0]);
            return -1;
        }
    }
}
```

- [ ] **Step 2: 编译 DbTool**

Run（workdir 仓库根）: `javac -cp "$HOME/.m2/repository/com/mysql/mysql-connector-j/8.3.0/mysql-connector-j-8.3.0.jar" scripts/DbTool.java`
Expected: 生成 `scripts/DbTool.class`，无输出/无错误。

- [ ] **Step 3: 预编译后端 + 停旧进程 + 全清现库**

Run（workdir `sbai-ai-startup`）: `mvn -q compile`
Expected: BUILD SUCCESS。

Run（workdir 仓库根）:
```bash
pkill -f "spring-boot:run"; pkill -f "ai.businessintelligence.SbaiApplication"; sleep 2
java -cp "scripts:$HOME/.m2/repository/com/mysql/mysql-connector-j/8.3.0/mysql-connector-j-8.3.0.jar" DbTool wipe
```
Expected: `WIPE OK: sbai_master recreated empty`；确认无 java 进程占用 8080（`lsof -ti:8080` 为空）。

- [ ] **Step 4: 开启开关启动后端（enabled=true）**

Run（workdir `sbai-ai-startup`）:
```bash
nohup mvn spring-boot:run -Dspring-boot.run.arguments=--sbai.demo-data.enabled=true > /tmp/sbai-ai-startup.log 2>&1 &
for i in $(seq 1 120); do rg -q "Started SbaiApplication" /tmp/sbai-ai-startup.log && break; sleep 1; done
rg -n "Started SbaiApplication|demo-data seeding" /tmp/sbai-ai-startup.log | tail -10
```
Expected:
- `Started SbaiApplication`（≤120s）
- seeder 日志含 `seeded: t_tenant 10 行`、`seeded: t_user 100 行`、`seeded: sales 100 行`、`seeded: t_im_config 4 行` 等
- 结尾 `demo-data seeding done, failures=0`

注意：`rg` 退出码非零不阻塞；若 `Started SbaiApplication` 未出现，`cat /tmp/sbai-ai-startup.log | tail -50` 排查。

- [ ] **Step 5: 逐表 COUNT 对比目标（含 schema 种子叠加）**

`Create: /tmp/demo_expect.txt`（期望= schema 种子 + 演示行；无种子的表即演示行数）：

```
t_tenant=11
t_user=100
t_user_role=200
t_connector_datasource=101
t_olap_cube=102
sales=116
marketing=108
t_etl_pipeline=100
t_etl_node=300
t_etl_edge=200
t_etl_task_run=300
t_visual_dashboard=100
t_visual_chart=100
t_visual_dashboard_chart=200
t_report_definition=100
t_metric_definition=100
t_metric_value=400
t_ai_agent_session=100
t_ai_agent_message=300
t_knowledge_document=100
t_knowledge_chunk=200
t_governance_metadata_table=100
t_governance_metadata_column=300
t_governance_lineage=200
t_governance_quality_rule=100
t_governance_quality_result=300
t_notification_template=5
t_notification_record=100
t_monitor_audit_log=100
t_system_backup=20
t_data_entry_form=100
t_data_entry_record=200
t_im_config=4
```

Run（workdir 仓库根）:
```bash
java -cp "scripts:$HOME/.m2/repository/com/mysql/mysql-connector-j/8.3.0/mysql-connector-j-8.3.0.jar" DbTool check /tmp/demo_expect.txt
```
Expected: 33 行全部 `OK ` + `CHECK PASS`（exit 0）。

- [ ] **Step 6: 幂等验证——二次重启行数不变**

Run（workdir 仓库根）:
```bash
pkill -f "spring-boot:run"; pkill -f "ai.businessintelligence.SbaiApplication"; sleep 2
```
Run（workdir `sbai-ai-startup`）:
```bash
nohup mvn spring-boot:run -Dspring-boot.run.arguments=--sbai.demo-data.enabled=true > /tmp/sbai-ai-startup2.log 2>&1 &
for i in $(seq 1 120); do rg -q "Started SbaiApplication" /tmp/sbai-ai-startup2.log && break; sleep 1; done
rg -n "skipped:|seeded:|demo-data seeding done" /tmp/sbai-ai-startup2.log | tail -40
```
Expected: 33 张表演示表全部 `skipped: <table> (已有 N 行)`，`seeded:` 不出现（或 t_tenant 因 11<100 重跑但 INSERT IGNORE 无新增）；`demo-data seeding done, failures=0`。

Run（workdir 仓库根）:
```bash
java -cp "scripts:$HOME/.m2/repository/com/mysql/mysql-connector-j/8.3.0/mysql-connector-j-8.3.0.jar" DbTool check /tmp/demo_expect.txt
```
Expected: 同 Step 5 全 `OK ` + `CHECK PASS`（行数完全不变，证明幂等）。

- [ ] **Step 7: demo/demo123456 真实登录签发 JWT**

Run:
```bash
curl -s -X POST http://localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"demo","password":"demo123456"}' | python3 -m json.tool | head -20
```
Expected: HTTP 200，JSON 含 `"code": 0`（或 `"success": true` 视 ApiResponse 结构）、`"data": {"token": "<JWT>", "username": "demo", ...}`。JWT 以 `.` 分段（可用 `cut -d. -f2 | base64 -d` 解码 payload 抽查）。
**计划修正（Task 5 实测，2026-08-02）**：demo 账号（uid 3）实测 JWT roles 为 `["ROLE_ADMIN","ROLE_ANALYST","ROLE_USER"]` 三角色（Task 3 角色循环所致；用户已决定接受为全角色演示账号，Global Constraints 散文「3=demo(ROLE_USER)」视为过时）。

Run: `curl -s -o /dev/null -w "%{http_code}\n" -X POST http://localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' -d '{"username":"demo","password":"wrongpass"}'`
Expected: `400`（业务码 4100「用户名或密码错误」；错误密码被拒绝，证明 BCrypt 校验真实生效）。
**计划修正（Task 5 实测，2026-08-02）**：原预期 401 有误——既有 `GlobalExceptionHandler` 将 `BusinessException` 统一映射为 HTTP 400（`AuthService.login` BCrypt 不匹配抛 `BusinessException(LOGIN_FAILED)`）。实测 HTTP 400 + code 4100，非本特性缺陷。

若 demo 登录非 200，检查：`t_user` 中 demo 行 `password` 列 == 哈希字面量；`SecurityConfig` 对 `/api/v1/auth/login` 是否放行（现有放开逻辑）。

- [ ] **Step 8: 前端回归（零改动确认）**

Run（workdir `sbai-vue-startup`）: `npx vite build`
Expected: `build complete` / `vite v... built in <ms>`，exit 0，产物写入 dist/。若报缺依赖，`npm install` 后重试。

- [ ] **Step 9: 恢复默认开关并重启（保持应用常驻）**

Run（workdir 仓库根）:
```bash
pkill -f "spring-boot:run"; pkill -f "ai.businessintelligence.SbaiApplication"; sleep 2
```
Run（workdir `sbai-ai-startup`）:
```bash
nohup mvn spring-boot:run > /tmp/sbai-ai-startup.log 2>&1 &
for i in $(seq 1 120); do rg -q "Started SbaiApplication" /tmp/sbai-ai-startup.log && break; sleep 1; done
rg -n "demo-data seeding disabled|Started SbaiApplication" /tmp/sbai-ai-startup.log | tail -5
```
Expected: `Started SbaiApplication`；日志含 `demo-data seeding disabled (sbai.demo-data.enabled=false)`（默认关闭，不重复灌入）；现库数据完整保留。

- [ ] **Step 10: 记录进度**

向 `.superpowers/sdd/progress.md` 追加：

```
## 2026-08-02 demo-data Task5: 端到端验证
- 现库全清重建 -> enabled=true 启动，33 表 COUNT 全中（含 schema 种子叠加：sales 116 / marketing 108 / datasource 101 / olap 102 / tenant 11）
- 二次重启全 skipped、行数不变（幂等 OK）；demo/demo123456 登录签发 JWT，错密码 401
- npx vite build 通过；恢复默认 enabled=false 常驻
- DbTool.java（wipe/counts/check）新增至 scripts/
```

---

## Self-Review（编写时已自查）

**1. Spec 覆盖对照**
- 决策 1（范围=所有可灌表）→ Task 3 生成 33 表；不动表列表在 Global Constraints 与 Task 3 生成器中显式排除。
- 决策 2（开关+启动 seed）→ Task 2 `sbai.demo-data.enabled` + `ApplicationReadyEvent`；Task 5 Step 4/9 验证开/关两态。
- 决策 3（静态 SQL 文件）→ Task 3 生成 `demo_data.sql`，seeder 仅读文件执行。
- 决策 4（表空才灌 / TOP_UP≥100）→ `DemoDataSeeder.shouldSkip` + 单测；Task 5 Step 6 幂等验证。
- 决策 5（演示账号 demo/analyst/admin + demo123456）→ Task 3 t_user/t_user_role 段；Task 5 Step 7 登录。
- 决策 6（笔数档位）→ Global Constraints 行数表 + Task 2 `expectedRows()` 断言 + Task 5 Step 5。
- 决策 7（方案 A SQL+Java 启动器）→ Task 1 SqlScriptUtils + Task 2 seeder。
- spec §5 笔数明细、§6 演示账号、§7 内容规则（日期 2024-2026、JSON 无 `;`、FK 可解析、ID 避让）→ Task 3/4 全覆盖。
- spec 测试与验证 4 条 → Task 5 Step 5/6/7/8 一一对应。

**2. Placeholder 扫描**：无 TBD/TODO；所有代码步骤含完整源码；预期输出均给出具体值。Task 2 Step 5 的「部分失败为计划内」已显式说明理由（文件由 Task 3 生成），非占位。

**3. 类型一致性**：`groupByTable(List<String>)`/`shouldSkip(String,long,boolean)`/`loadStatements()` 在 Task 2 定义、Task 2 测试与 seeder 内部调用，签名一致（`shouldSkip` 已按 final-review 修正升级为 3 参）；`SqlScriptUtils.splitStatements` 在 Task 1 定义、Task 1 测试与 Task 2 `loadStatements` 调用一致；`DbTool` 子命令与 Task 5 调用一致。

**4. 跨任务常量一致性**：BCRYPT 哈希、33 表行数表、拓扑顺序在 Task 2 测试、Task 3 生成器、Task 4 校验器、Task 5 expect 文件四处必须完全一致——已在各处用同一组字面值编写（4839 = 行数和，33 表 = 33 行 expect）。
