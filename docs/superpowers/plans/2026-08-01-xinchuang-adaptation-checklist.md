# 信创适配测试清单（分层矩阵）实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 产出三份同源的信创适配测试交付物——Markdown 清单（60 格覆盖矩阵 + 6 层测试项表）、Excel 表格（下拉状态 + 各层通过率统计）、JSON 用例库（`XL-*` 可复用用例）。

**Architecture:** 技术栈映射（JVM 选型、国产库驱动类名与端口）预填进 Markdown 清单（Task 1）；JSON 用例库独立成文件、与清单通过 `关联用例ID` 互引（Task 2）；Excel 由 Python 脚本（openpyxl，系统已有 3.1.5）读取 JSON + 内嵌矩阵/层元数据生成，保证三份交付物一致（Task 3）；最后跑一致性校验脚本核对矩阵=60 格、JSON 合法、ID 全被引用、Excel 行数=清单行数（Task 4）。

**Tech Stack:** Markdown · JSON · Python 3 + openpyxl 3.1.5（仅生成期使用，不入库）

## Global Constraints

- 工作目录：`/Users/caosunliu/Documents/Super Business Artificial Intelligence`（下文所有命令均在该目录执行，简称 ROOT）
- **本项目无 git 仓库**，所有任务末尾的验证步骤**不执行 git commit**
- 覆盖矩阵固定 60 格 = 4 芯片（鲲鹏 ARM / 飞腾 ARM / 海光 x86 / 兆芯 x86）× 3 OS（统信 UOS / 麒麟 / 中科方德）× 5 数据库（达梦 DM8 / 金仓 KingbaseES / GBase 8a / OceanBase / TiDB）
- 状态值仅三种：`已测` / `规划` / `不适用`；当前全部为 `规划`（尚无测试资源），由现场测试后勾选
- 测试项编号：`L<层>-<两位序号>`（如 `L5-012`）；用例库 ID：`XL-<C|P|S>-<三位序号>`（C=兼容、P=性能、S=安全）
- 清单中 `关联用例ID` 必须能在 `docs/xinchuang-test-cases.json` 找到；反之每个用例至少被清单引用一次
- 技术栈映射预填（来自已核实代码）：
  - 国产库 JDBC 驱动：达梦 `dm.jdbc.driver.DmDriver`（端口 5236，`jdbc:dm://{host}:{port}`）；金仓 `com.kingbase8.Driver`（54321，`jdbc:kingbase8://{host}:{port}/{database}`）；GBase 8a `com.gbase.jdbc.Driver`（5258）；OceanBase/TiDB 走 `com.mysql.cj.jdbc.Driver`（2883 / 4000）
  - 系统库：MySQL（`com.mysql.cj.jdbc.Driver`，3306，`jdbc:mysql://…sbai_master`）
  - 系统库主数据源池：Druid（`druid-spring-boot-3-starter`）；业务查询池：HikariCP（`GenericJdbcAdapter.createPool`）
  - 前端静态产物：`sbai-vue-startup/dist`（Vite build）；后端产物：`sbai-ai-startup/target/sbai-ai-startup-*.jar`（Spring Boot 3 + Java 21）
  - nginx 反代：`/api` → 后端 8080，静态 → dist
- 后端依赖的云厂商 JDBC（BigQuery/Snowflake/Redshift 等）在国产内网环境下可能无法连通——清单 L4/L5 相关项预期结果注明「外网受限则记录 N/A」，不判失败
- 前端为纯静态产物，无编译期平台依赖；浏览器侧适配重点是国产浏览器（Chromium 内核：奇安信/360/红莲花等）渲染 ECharts

---

### Task 1: 创建 Markdown 清单 `docs/信创适配测试清单.md`

**Files:**
- Create: `docs/信创适配测试清单.md`

**Interfaces:**
- Produces: 覆盖矩阵（60 格）+ 6 层测试项表，每行含 `编号 | 层级 | 测试项 | 前置条件 | 步骤 | 预期结果 | 实际结果 | 是否通过 | 负责人 | 证据路径 | 关联用例ID`（实际结果/是否通过/负责人留空待填）
- Produces: 技术栈映射表（JVM 选型、驱动类名、端口），供 L2/L4 层引用
- Consumes: 无（本任务先于 Task 2/3，但列出的 `XL-*` ID 必须与 Task 2 完全一致）

- [x] **Step 1: 写入清单文件**

Write 完整内容到 `docs/信创适配测试清单.md`（内容见下方代码块，直接落盘）：

```markdown
# Super Business Artificial Intelligence 信创适配测试清单

> 面向政企招投标适配测试。覆盖矩阵声明已测组合；分层清单按技术栈自下而上逐项验证。
> 依据：GB/T 15532、T/COSOCC 016-2024、T/AIA 016-2023、T/GXBD 003-2024。
> 部署形态：二进制（fat-jar + dist）与容器化双测。本清单为测试计划/记录载体，不替代第三方测评报告。

## 一、覆盖矩阵（4 芯片 × 3 OS × 5 数据库 = 60 格）

**状态取值：** `已测` / `规划` / `不适用`。当前全为 `规划`，现场测试后逐格勾选并附证据路径。

### 矩阵 A — 统信 UOS（专业版，aarch64 / x86_64）

| 数据库 \ 芯片 | 鲲鹏 920（ARM） | 飞腾 FT-2000+（ARM） | 海光 3000（x86） | 兆芯 KX-6000（x86） |
|---|---|---|---|---|
| 达梦 DM8 | 规划 | 规划 | 规划 | 规划 |
| 金仓 KingbaseES | 规划 | 规划 | 规划 | 规划 |
| GBase 8a | 规划 | 规划 | 规划 | 规划 |
| OceanBase | 规划 | 规划 | 规划 | 规划 |
| TiDB | 规划 | 规划 | 规划 | 规划 |

### 矩阵 B — 麒麟（银河 V10 / 中标，aarch64 / x86_64）

| 数据库 \ 芯片 | 鲲鹏 920（ARM） | 飞腾 FT-2000+（ARM） | 海光 3000（x86） | 兆芯 KX-6000（x86） |
|---|---|---|---|---|
| 达梦 DM8 | 规划 | 规划 | 规划 | 规划 |
| 金仓 KingbaseES | 规划 | 规划 | 规划 | 规划 |
| GBase 8a | 规划 | 规划 | 规划 | 规划 |
| OceanBase | 规划 | 规划 | 规划 | 规划 |
| TiDB | 规划 | 规划 | 规划 | 规划 |

### 矩阵 C — 中科方德（4.0，aarch64 / x86_64）

| 数据库 \ 芯片 | 鲲鹏 920（ARM） | 飞腾 FT-2000+（ARM） | 海光 3000（x86） | 兆芯 KX-6000（x86） |
|---|---|---|---|---|
| 达梦 DM8 | 规划 | 规划 | 规划 | 规划 |
| 金仓 KingbaseES | 规划 | 规划 | 规划 | 规划 |
| GBase 8a | 规划 | 规划 | 规划 | 规划 |
| OceanBase | 规划 | 规划 | 规划 | 规划 |
| TiDB | 规划 | 规划 | 规划 | 规划 |

**组级属性（每组适用）：**

| 属性 | 取值 |
|---|---|
| JVM 选型 | ARM：毕昇 JDK 或 ARM 版 OpenJDK；x86：x86_64 OpenJDK 或麒麟/统信自带 JDK（本项目需 Java 21，选型时确认国产 JDK 支持 Java 21；若仅 LTS 17 则记录并评估升级路径） |
| 部署方式 | 二进制（fat-jar + dist）+ 容器（Dockerfile/镜像）双测 |
| 系统库 | 统一 MySQL 8（sbai_master），不作为矩阵维度 |
| 浏览器 | Chromium 内核国产浏览器（奇安信/360 安全/红莲花等）+ Chrome 对照 |

## 二、技术栈映射（预填，供各层引用）

| 项 | 值 |
|---|---|
| 前端构建产物 | `sbai-vue-startup/dist`（Vite 5 静态 SPA） |
| 后端产物 | `sbai-ai-startup/target/sbai-ai-startup-*.jar`（Spring Boot 3 / Java 21） |
| 系统库 JDBC | `com.mysql.cj.jdbc.Driver` :3306 `jdbc:mysql://…/sbai_master` |
| 系统库连接池 | Druid（`druid-spring-boot-3-starter`） |
| 业务查询池 | HikariCP（`GenericJdbcAdapter.createPool`） |
| 达梦 DM8 | `dm.jdbc.driver.DmDriver` :5236 `jdbc:dm://{host}:{port}` |
| 金仓 KingbaseES | `com.kingbase8.Driver` :54321 `jdbc:kingbase8://{host}:{port}/{database}` |
| GBase 8a | `com.gbase.jdbc.Driver` :5258 |
| OceanBase | `com.mysql.cj.jdbc.Driver` :2883 |
| TiDB | `com.mysql.cj.jdbc.Driver` :4000 |
| 中间件 | Redis(:6379) / Kafka(:9092) / RocketMQ(:9876) / RabbitMQ(:5672) / Elasticsearch(:9200) / MongoDB(:27017) / Neo4j(:7687) |
| nginx | `/api` 反代 → 后端 8080；`/` 静态 → dist |

## 三、分层测试项清单

### L1 底座层（芯片 / OS）

| 编号 | 层级 | 测试项 | 前置条件 | 步骤 | 预期结果 | 实际结果 | 是否通过 | 负责人 | 证据路径 | 关联用例ID |
|---|---|---|---|---|---|---|---|---|---|
| L1-001 | L1 | 芯片识别 | 目标主机就绪 | 执行 `uname -m`；`lscpu` 查看 vendor | 架构与目标芯片一致（aarch64/x86_64），vendor 正确 | | | | | XL-C-001 |
| L1-002 | L1 | OS 版本识别 | 目标主机就绪 | 执行 `cat /etc/os-release` | 显示目标 OS（UOS/麒麟/方德）版本与架构 | | | | | XL-C-001 |
| L1-003 | L1 | 内核版本 | 目标主机就绪 | 执行 `uname -r` | 内核可识别，无已知不兼容告警 | | | | | XL-C-002 |
| L1-004 | L1 | 时区设置 | 目标主机就绪 | `timedatectl set-timezone Asia/Shanghai`；`date` | 输出 Asia/Shanghai 时间 | | | | | XL-C-002 |
| L1-005 | L1 | 字符集 | 目标主机就绪 | `echo $LANG`；`locale` | `zh_CN.UTF-8`，无 `Locale not supported` | | | | | XL-C-003 |
| L1-006 | L1 | 资源确认 | 目标主机就绪 | `free -h`；`nproc`；`df -h` | 内存/CPU/磁盘满足部署基线（≥8G/≥4 核/≥20G） | | | | | XL-C-003 |

### L2 运行时层（JDK / 容器 / nginx）

| 编号 | 层级 | 测试项 | 前置条件 | 步骤 | 预期结果 | 实际结果 | 是否通过 | 负责人 | 证据路径 | 关联用例ID |
|---|---|---|---|---|---|---|---|---|---|
| L2-001 | L2 | 国产 JDK 安装 | JDK 包就绪 | 安装目标 JDK；`java -version` | 版本与位数正确（如 17/21 aarch64 或 x86_64） | | | | | XL-C-004 |
| L2-002 | L2 | JVM 启动 | fat-jar 就绪 | `java -jar sbai-ai-startup-*.jar` | 正常启动，无致命异常 | | | | | XL-C-004 |
| L2-003 | L2 | 启动参数 | 配置就绪 | 设 `-Xms/-Xmx` 等参数重启 | 参数生效（`jcmd VM.flags`） | | | | | XL-C-005 |
| L2-004 | L2 | nginx 静态托管 | dist 就绪 | nginx 指向 dist；浏览器访问 `/` | 前端页面正常加载，无资源 404 | | | | | XL-C-005 |
| L2-005 | L2 | nginx 反代 | 后端运行中 | 访问 `/api/**` | 正确转发到后端 8080，CORS 正常 | | | | | XL-C-006 |
| L2-006 | L2 | 容器镜像拉取 | 目标 OS 有镜像源 | `docker pull` 基础镜像 | ARM/x86 镜像可拉取（内置源或配置镜像源） | | | | | XL-C-006 |
| L2-007 | L2 | 容器启动 | Dockerfile/镜像就绪 | `docker run` 后端 + 前端容器 | 容器正常启动，健康检查通过 | | | | | XL-C-007 |
| L2-008 | L2 | 容器网络 | 容器就绪 | 前端容器访问后端容器名 | 容器间通信正常 | | | | | XL-C-007 |

### L3 中间件层

| 编号 | 层级 | 测试项 | 前置条件 | 步骤 | 预期结果 | 实际结果 | 是否通过 | 负责人 | 证据路径 | 关联用例ID |
|---|---|---|---|---|---|---|---|---|---|
| L3-001 | L3 | Redis 连通 | Redis 运行中 | 数据源管理新建 Redis 源并测试连接 | 连接成功 | | | | | XL-C-008 |
| L3-002 | L3 | Redis 读写 | 连接已建 | 缓存写入/读取一组键值 | 读写一致，TTL 正常 | | | | | XL-C-008 |
| L3-003 | L3 | Kafka 连通 | Kafka 运行中 | 新建 Kafka 源；主题列表可读 | 连接成功，主题枚举正常 | | | | | XL-C-009 |
| L3-004 | L3 | Kafka 消息 | 生产者配置就绪 | 生产/消费一组消息 | 消息不丢失、顺序一致 | | | | | XL-C-009 |
| L3-005 | L3 | RocketMQ 连通 | RocketMQ 运行中 | 新建 RocketMQ 源并测试连接 | 连接成功 | | | | | XL-C-010 |
| L3-006 | L3 | RabbitMQ 连通 | RabbitMQ 运行中 | 新建 RabbitMQ 源；声明队列 | 连接与队列声明成功 | | | | | XL-C-010 |
| L3-007 | L3 | ES 索引读写 | ES 运行中 | 建索引 → 写入 → 查询 | 索引创建、文档写入与检索正常 | | | | | XL-C-011 |
| L3-008 | L3 | MongoDB 连通 | MongoDB 运行中 | 新建 Mongo 源；集合列表可读 | 连接成功，元数据可读 | | | | | XL-C-011 |
| L3-009 | L3 | Neo4j 连通 | Neo4j 运行中 | 新建 Neo4j 源；执行简单查询 | 连接成功，图查询正常 | | | | | XL-C-012 |

### L4 数据库层（国产库适配核心）

| 编号 | 层级 | 测试项 | 前置条件 | 步骤 | 预期结果 | 实际结果 | 是否通过 | 负责人 | 证据路径 | 关联用例ID |
|---|---|---|---|---|---|---|---|---|---|
| L4-001 | L4 | 达梦 JDBC 连接 | 达梦实例就绪 | 新建达梦源（DmDriver:5236）并测试 | 连接成功 | | | | | XL-C-013 |
| L4-002 | L4 | 达梦元数据读取 | 连接已建 | 在 Explore 中 `getSchemas/getTables/getColumns` | 三张元数据表正确返回列信息 | | | | | XL-C-013 |
| L4-003 | L4 | 达梦查询与中文 | 有测试表 | 跑维度/度量聚合查询；含中文排序 | 查询结果正确，中文排序与编码无乱码 | | | | | XL-C-014 |
| L4-004 | L4 | 金仓 JDBC 连接 | 金仓实例就绪 | 新建金仓源（kingbase8:54321）并测试 | 连接成功 | | | | | XL-C-015 |
| L4-005 | L4 | 金仓元数据读取 | 连接已建 | `getSchemas/getTables/getColumns` | 元数据正确返回 | | | | | XL-C-015 |
| L4-006 | L4 | GBase JDBC 连接 | GBase 实例就绪 | 新建 GBase 源（gbase:5258）并测试 | 连接成功 | | | | | XL-C-016 |
| L4-007 | L4 | OceanBase 连接 | OceanBase 就绪 | 新建 OB 源（mysql driver:2883）并测试 | 连接成功 | | | | | XL-C-017 |
| L4-008 | L4 | TiDB 连接 | TiDB 就绪 | 新建 TiDB 源（mysql driver:4000）并测试 | 连接成功 | | | | | XL-C-017 |
| L4-009 | L4 | 系统库迁移 | 目标环境 MySQL 就绪 | 执行 `schema.sql` + `migration_*.sql` | 表结构与种子数据正确 | | | | | XL-C-018 |
| L4-010 | L4 | SQL 方言差异 | 各库连接已建 | 对同一逻辑查询在各库执行 | 达梦/金仓/GBase 方言差异处理正确 | | | | | XL-P-001 |
| L4-011 | L4 | 查询性能 | 数据量 ≥10 万行 | 计时典型聚合查询 | 各库返回 ≤5s（记录实测值） | | | | | XL-P-001 |
| L4-012 | L4 | 外网云厂商驱动 | 内网环境 | 尝试连接 BigQuery/Snowflake/Redshift | 外网受限则记录 N/A，不判失败 | | | | | XL-C-018 |

### L5 应用层（BI 核心链路）

| 编号 | 层级 | 测试项 | 前置条件 | 步骤 | 预期结果 | 实际结果 | 是否通过 | 负责人 | 证据路径 | 关联用例ID |
|---|---|---|---|---|---|---|---|---|---|
| L5-001 | L5 | 登录与 JWT | 后端运行中 | 正确账号登录；刷新页面 | 登录成功，会话保持，鉴权 401 正确处理 | | | | | XL-C-019 |
| L5-002 | L5 | 数据源管理 | 已配库源 | 列表/新建/编辑/删除数据源 | CRUD 正常 | | | | | XL-C-019 |
| L5-003 | L5 | 数据集建模 | 有表可查 | Explore 拖字段做维度/度量聚合 | 聚合结果正确 | | | | | XL-C-020 |
| L5-004 | L5 | 可视化渲染 | 数据集就绪 | 创建各类图表（Bar/Line/Pie/Map 等） | ECharts 在国产浏览器渲染正常 | | | | | XL-C-020 |
| L5-005 | L5 | 仪表盘编辑 | 有图表 | 编辑页拖入控件、保存 | 布局保存并重载一致 | | | | | XL-C-021 |
| L5-006 | L5 | 仪表盘预览/查看 | 已发布盘 | 预览 Dialog + 查看页 | 两处渲染一致 | | | | | XL-C-021 |
| L5-007 | L5 | 报表模板 | 模板存在 | 套用模板生成报表 | 模板填充正确 | | | | | XL-C-022 |
| L5-008 | L5 | 权限体系 | 配置角色 | 以受限账号访问越权资源 | 越权被拒 | | | | | XL-S-001 |
| L5-009 | L5 | Excel 导入导出 | 有 Excel 文件 | 导入数据、导出报表为 Excel | 文件解析/生成正确 | | | | | XL-C-022 |
| L5-010 | L5 | WebSocket 推送 | 服务端推送配置 | 打开通知/实时刷新页 | 实时消息正常到达 | | | | | XL-C-023 |
| L5-011 | L5 | AI 助手（如有） | 模型配置 | 触发一次问答 | 响应正常（外网受限则记录 N/A） | | | | | XL-C-023 |
| L5-012 | L5 | 调度任务 | Quartz 配置 | 运行一次定时报表任务 | 按时触发并产出 | | | | | XL-C-024 |

### L6 合规层（自主可控 / 供应链）

| 编号 | 层级 | 测试项 | 前置条件 | 步骤 | 预期结果 | 实际结果 | 是否通过 | 负责人 | 证据路径 | 关联用例ID |
|---|---|---|---|---|---|---|---|---|---|
| L6-001 | L6 | 依赖清单 SBOM | 源码就绪 | 导出 `pom.xml` 与 `package.json` 全量依赖 | 形成可核查依赖清单 | | | | | XL-S-002 |
| L6-002 | L6 | 开源许可证核对 | SBOM 就绪 | 逐项查许可证类型 | 无高危/传染性许可合规风险 | | | | | XL-S-002 |
| L6-003 | L6 | 国产化适配声明 | 适配完成 | 编写软件国产化适配声明 | 声明与实际测试覆盖一致 | | | | | XL-S-003 |
| L6-004 | L6 | 代码溯源 | 源码就绪 | 自研代码与第三方组件来源标注 | 自研/第三方边界清晰 | | | | | XL-S-003 |

## 四、填录说明

- 「是否通过」三值：`通过` / `未通过` / `未测`；未测时「实际结果」留空
- 「证据路径」填相对路径（截图/日志/录像），如 `evidence/L4-002/dm_metadata.png`
- 每条测试项对应用例库 ID 见「关联用例ID」列；用例库文件 `docs/xinchuang-test-cases.json`
- Excel 版同名文件 `docs/信创适配测试清单.xlsx`，含下拉与各层通过率统计，内容与本文件同源
```

- [x] **Step 2: 验证文件结构**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence && python3 - <<'EOF'
import re
src = open('docs/信创适配测试清单.md', encoding='utf-8').read()
rows = re.findall(r'\| (L\d-\d{3}) \|', src)
cells = 0
for b in src.split('### 矩阵')[1:]:
    for line in b.splitlines():
        vals = [c.strip() for c in line.strip().strip('|').split('|')]
        cells += sum(1 for v in vals if v in ('已测', '规划', '不适用'))
assert len(rows) == 51 and len(set(rows)) == 51, f'测试项应为 51 且唯一，实际 {len(rows)}/{len(set(rows))}'
assert cells == 60, f'矩阵格数应为 60，实际 {cells}'
print('OK: 测试项', len(rows), '矩阵格', cells)
EOF
```
Expected: 末行 `OK: 测试项 51 矩阵格 60`，0 退出码

### Task 2: 创建 JSON 用例库 `docs/xinchuang-test-cases.json`

**Files:**
- Create: `docs/xinchuang-test-cases.json`

**Interfaces:**
- Consumes: Task 1 的 `关联用例ID`（本文件用例 ID 必须覆盖清单全部引用）
- Produces: 用例库，Task 3 Excel 脚本读取本文件生成各层条目

- [x] **Step 1: 写入用例库**

Write 完整内容到 `docs/xinchuang-test-cases.json`（与 Task 1 引用的 `XL-*` ID 一一对应）：

```json
{
  "meta": {
    "product": "Super Business Artificial Intelligence",
    "purpose": "信创适配测试用例库（政企招投标场景）",
    "category_label": { "C": "兼容", "P": "性能", "S": "安全" },
    "schema_version": "1.0"
  },
  "cases": [
    { "id": "XL-C-001", "layer": "L1", "category": "C", "title": "芯片与 OS 识别", "preconditions": "目标国产主机就绪", "steps": ["执行 uname -m 与 lscpu", "执行 cat /etc/os-release"], "expected": "架构与目标芯片一致，OS 版本正确" },
    { "id": "XL-C-002", "layer": "L1", "category": "C", "title": "内核与时区", "preconditions": "目标国产主机就绪", "steps": ["执行 uname -r", "timedatectl set-timezone Asia/Shanghai 后 date"], "expected": "内核无兼容告警，时区为 Asia/Shanghai" },
    { "id": "XL-C-003", "layer": "L1", "category": "C", "title": "字符集与资源", "preconditions": "目标国产主机就绪", "steps": ["echo $LANG", "free -h && nproc && df -h"], "expected": "zh_CN.UTF-8，资源满足部署基线" },
    { "id": "XL-C-004", "layer": "L2", "category": "C", "title": "国产 JDK 安装与后端启动", "preconditions": "目标 JDK 包与 fat-jar 就绪", "steps": ["java -version", "java -jar sbai-ai-startup-*.jar"], "expected": "JDK 版本/位数正确，后端正常启动" },
    { "id": "XL-C-005", "layer": "L2", "category": "C", "title": "JVM 参数与 nginx 静态托管", "preconditions": "配置与 dist 就绪", "steps": ["配置 -Xms/-Xmx 重启并 jcmd 校验", "nginx 指向 dist 后浏览器访问 /"], "expected": "参数生效，前端无 404" },
    { "id": "XL-C-006", "layer": "L2", "category": "C", "title": "nginx 反代与镜像拉取", "preconditions": "后端运行中，镜像源可用", "steps": ["访问 /api/** 验证转发", "docker pull 基础镜像"], "expected": "反代与 CORS 正常，镜像可拉取" },
    { "id": "XL-C-007", "layer": "L2", "category": "C", "title": "容器启动与网络", "preconditions": "Dockerfile/镜像就绪", "steps": ["docker run 后端与前端容器", "前端容器访问后端容器名"], "expected": "容器启动健康，容器间通信正常" },
    { "id": "XL-C-008", "layer": "L3", "category": "C", "title": "Redis 连通与读写", "preconditions": "Redis 运行中", "steps": ["数据源管理新建 Redis 源并测试", "写入/读取一组键值"], "expected": "连接成功，读写与 TTL 正常" },
    { "id": "XL-C-009", "layer": "L3", "category": "C", "title": "Kafka 连通与消息", "preconditions": "Kafka 运行中", "steps": ["新建 Kafka 源并枚举主题", "生产/消费一组消息"], "expected": "连接成功，消息不丢失且顺序一致" },
    { "id": "XL-C-010", "layer": "L3", "category": "C", "title": "RocketMQ / RabbitMQ 连通", "preconditions": "两 MQ 运行中", "steps": ["新建 RocketMQ 源并测试", "新建 RabbitMQ 源并声明队列"], "expected": "两 MQ 连接与声明成功" },
    { "id": "XL-C-011", "layer": "L3", "category": "C", "title": "ES 与 MongoDB 读写", "preconditions": "ES/Mongo 运行中", "steps": ["ES 建索引写入查询", "Mongo 连接并读集合列表"], "expected": "ES 检索与 Mongo 元数据正常" },
    { "id": "XL-C-012", "layer": "L3", "category": "C", "title": "Neo4j 连通", "preconditions": "Neo4j 运行中", "steps": ["新建 Neo4j 源", "执行简单图查询"], "expected": "连接成功，图查询正常" },
    { "id": "XL-C-013", "layer": "L4", "category": "C", "title": "达梦连接与元数据", "preconditions": "达梦实例就绪", "steps": ["新建达梦源（DmDriver:5236）并测试", "getSchemas/getTables/getColumns"], "expected": "连接成功，元数据正确返回" },
    { "id": "XL-C-014", "layer": "L4", "category": "C", "title": "达梦查询与中文", "preconditions": "达梦有测试表", "steps": ["执行维度/度量聚合查询", "含中文排序字段"], "expected": "结果正确，中文无乱码" },
    { "id": "XL-C-015", "layer": "L4", "category": "C", "title": "金仓连接与元数据", "preconditions": "金仓实例就绪", "steps": ["新建金仓源（kingbase8:54321）并测试", "getSchemas/getTables/getColumns"], "expected": "连接成功，元数据正确返回" },
    { "id": "XL-C-016", "layer": "L4", "category": "C", "title": "GBase 连接", "preconditions": "GBase 实例就绪", "steps": ["新建 GBase 源（gbase:5258）并测试"], "expected": "连接成功" },
    { "id": "XL-C-017", "layer": "L4", "category": "C", "title": "OceanBase / TiDB 连接", "preconditions": "OB/TiDB 就绪", "steps": ["新建 OB 源（mysql driver:2883）", "新建 TiDB 源（mysql driver:4000）"], "expected": "两者连接成功" },
    { "id": "XL-C-018", "layer": "L4", "category": "C", "title": "系统库迁移与云驱动", "preconditions": "目标环境 MySQL 就绪", "steps": ["执行 schema.sql 与 migration_*.sql", "尝试云厂商驱动连接"], "expected": "表结构与种子数据正确；外网受限则记录 N/A" },
    { "id": "XL-C-019", "layer": "L5", "category": "C", "title": "登录与数据源管理", "preconditions": "后端运行中", "steps": ["正确账号登录并刷新页面", "数据源 CRUD"], "expected": "登录与鉴权正常，数据源 CRUD 正常" },
    { "id": "XL-C-020", "layer": "L5", "category": "C", "title": "数据集建模与可视化", "preconditions": "有表可查", "steps": ["Explore 拖字段聚合", "创建 Bar/Line/Pie/Map 等图表"], "expected": "聚合正确，ECharts 在国产浏览器渲染正常" },
    { "id": "XL-C-021", "layer": "L5", "category": "C", "title": "仪表盘编辑与预览", "preconditions": "有图表", "steps": ["编辑页拖入控件保存重载", "预览 Dialog 与查看页对比"], "expected": "布局保存一致，两处渲染一致" },
    { "id": "XL-C-022", "layer": "L5", "category": "C", "title": "报表模板与 Excel 导入导出", "preconditions": "模板存在，有 Excel 文件", "steps": ["套用模板生成报表", "导入数据与导出 Excel"], "expected": "模板填充与文件解析/生成正确" },
    { "id": "XL-C-023", "layer": "L5", "category": "C", "title": "WebSocket 与 AI 助手", "preconditions": "推送配置与模型配置就绪", "steps": ["打开通知/实时刷新页", "触发一次 AI 问答"], "expected": "实时消息到达；AI 响应正常（外网受限记录 N/A）" },
    { "id": "XL-C-024", "layer": "L5", "category": "C", "title": "调度任务", "preconditions": "Quartz 配置", "steps": ["运行一次定时报表任务"], "expected": "按时触发并产出" },
    { "id": "XL-P-001", "layer": "L4", "category": "P", "title": "国产库查询性能", "preconditions": "数据量≥10 万行", "steps": ["对典型聚合查询计时"], "expected": "各库返回 ≤5s", "threshold": "查询返回 < 5s" },
    { "id": "XL-S-001", "layer": "L5", "category": "S", "title": "越权访问拦截", "preconditions": "配置角色与受限账号", "steps": ["以受限账号访问越权资源"], "expected": "越权被拒，返回 403" },
    { "id": "XL-S-002", "layer": "L6", "category": "S", "title": "SBOM 与许可证", "preconditions": "源码就绪", "steps": ["导出 pom.xml 与 package.json 依赖", "逐项核对许可证"], "expected": "依赖清单可核查，无合规风险" },
    { "id": "XL-S-003", "layer": "L6", "category": "S", "title": "国产化声明与代码溯源", "preconditions": "适配完成、源码就绪", "steps": ["编写适配声明", "标注自研/第三方组件来源"], "expected": "声明与测试覆盖一致，边界清晰" }
  ]
}
```

- [x] **Step 2: 校验 JSON 合法 + ID 与清单互引**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence && python3 - <<'EOF'
import json, re
cases = json.load(open('docs/xinchuang-test-cases.json'))['cases']
ids = {c['id'] for c in cases}
assert len(ids) == len(cases), 'ID 重复'
src = open('docs/信创适配测试清单.md', encoding='utf-8').read()
refs = set(re.findall(r'\| (XL-\w-\d{3}) \|', src))
missing = refs - ids
unused = ids - refs
assert not missing, f'清单引用但用例库缺失: {missing}'
assert not unused, f'用例库存在但清单未引用: {unused}'
for c in cases:
    assert all(k in c for k in ('id','layer','category','title','preconditions','steps','expected')), c['id']
print('OK: 用例', len(cases), '引用', len(refs), '缺失', missing or '无', '未引用', unused or '无')
EOF
```
Expected: 末行 `OK: 用例 28 引用 28 缺失 无 未引用 无`，0 退出码

### Task 3: 生成 Excel `docs/信创适配测试清单.xlsx`

**Files:**
- Create: `docs/信创适配测试清单.xlsx`（由脚本生成，openpyxl 3.1.5 系统已装）
- 生成脚本放 `/tmp/gen_xinchuang_xlsx.py`（不入库）

**Interfaces:**
- Consumes: `docs/xinchuang-test-cases.json`（Task 2）+ `docs/信创适配测试清单.md`（Task 1，正则解析矩阵与分层表）
- Produces: 三个 Sheet——`覆盖矩阵`（3 子矩阵 + 图例）、`分层清单`（51 条目 + H 列状态下拉）、`统计`（6 层通过率 + 合计）

- [x] **Step 1: 写生成脚本 `/tmp/gen_xinchuang_xlsx.py`**

Write 完整内容到 `/tmp/gen_xinchuang_xlsx.py`：

```python
import json, re
from openpyxl import Workbook
from openpyxl.styles import Font, PatternFill, Alignment, Border, Side
from openpyxl.worksheet.datavalidation import DataValidation

ROOT = '/Users/caosunliu/Documents/Super Business Artificial Intelligence'
MD = f'{ROOT}/docs/信创适配测试清单.md'
XLSX = f'{ROOT}/docs/信创适配测试清单.xlsx'

md = open(MD, encoding='utf-8').read()
cases = {c['id']: c for c in json.load(open(f'{ROOT}/docs/xinchuang-test-cases.json'))['cases']}

HEAD = ['编号', '层级', '测试项', '前置条件', '步骤', '预期结果', '实际结果', '是否通过', '负责人', '证据路径', '关联用例ID']
WIDTHS = [10, 6, 22, 20, 40, 30, 20, 10, 10, 18, 12]
HDR_FILL = PatternFill('solid', fgColor='2F5597')
HDR_FONT = Font(color='FFFFFF', bold=True)
CENTER = Alignment(horizontal='center', vertical='center', wrap_text=True)
LEFT = Alignment(vertical='center', wrap_text=True)
THIN = Border(*[Side(style='thin', color='D9D9D9')]*4)

wb = Workbook()

# ---------- Sheet1 覆盖矩阵 ----------
ws = wb.active
ws.title = '覆盖矩阵'
ws['A1'] = 'Super Business Artificial Intelligence 信创适配测试清单 — 覆盖矩阵（4芯片×3OS×5库=60格）'
ws['A1'].font = Font(bold=True, size=14)
ws['A2'] = '状态：已测 / 规划 / 不适用。当前全为「规划」，现场测试后逐格勾选并附证据路径。'
ws['A2'].font = Font(size=9, color='808080')

matrices = re.findall(r'### 矩阵 ([A-C]) — (.+?)\n+\| 数据库[^\n]*\n((?:\|[^\n]*\n)+)', md, re.S)
row = 4
for m in matrices:
    letter, osname, body = m
    ws.cell(row, 1, f'矩阵 {letter} — {osname}').font = Font(bold=True, size=11)
    row += 1
    for j, h in enumerate(['数据库 \\ 芯片', '鲲鹏 920（ARM）', '飞腾 FT-2000+（ARM）', '海光 3000（x86）', '兆芯 KX-6000（x86）'], 1):
        c = ws.cell(row, j, h)
        c.font = Font(bold=True)
        c.alignment = CENTER
        c.border = THIN
        c.fill = PatternFill('solid', fgColor='D9E1F2')
    row += 1
    for line in body.strip().splitlines():
        cells = [x.strip() for x in line.strip().strip('|').split('|')]
        if len(cells) < 2:
            continue
        ws.cell(row, 1, cells[0])
        for j, v in enumerate(cells[1:], 2):
            c = ws.cell(row, j, v)
            c.alignment = CENTER
            c.border = THIN
        row += 1
    row += 1

legend = row + 1
ws.cell(legend, 1, '图例：').font = Font(bold=True)
for i, v in enumerate(['已测（附报告/证据路径）', '规划（待测）', '不适用（注明原因）']):
    ws.cell(legend + 1 + i, 1, v).font = Font(size=9, color='808080')
for col, w in zip('ABCDE', [18, 18, 20, 16, 16]):
    ws.column_dimensions[col].width = w

# ---------- Sheet2 分层清单 ----------
ws2 = wb.create_sheet('分层清单')
for j, (h, w) in enumerate(zip(HEAD, WIDTHS), 1):
    c = ws2.cell(1, j, h)
    c.fill, c.font, c.alignment, c.border = HDR_FILL, HDR_FONT, CENTER, THIN
    ws2.column_dimensions[chr(64 + j)].width = w

layer_name = {'1': '底座', '2': '运行时', '3': '中间件', '4': '数据库', '5': '应用', '6': '合规'}
layers = re.findall(r'### L(\d) \S+?层(?:（.*?）)?\n+\| 编号[^\n]*\n((?:\|[^\n]*\n)+)', md, re.S)
r = 2
layer_ranges = {}
for num, body in layers:
    title_row = r
    ws2.cell(r, 1, f'L{num} {layer_name[num]}层').font = Font(bold=True, size=11)
    r += 1
    first_data_row = r
    for line in body.strip().splitlines():
        cells = [x.strip() for x in line.strip().strip('|').split('|')]
        if len(cells) != len(HEAD):
            continue
        case = cases.get(cells[-1], {})
        vals = list(cells)
        if case:
            vals[3] = case.get('preconditions', cells[3])
            vals[4] = '\n'.join(f'{i+1}. {s}' for i, s in enumerate(case.get('steps', [])))
            vals[5] = case.get('expected', cells[5])
        for j, v in enumerate(vals, 1):
            c = ws2.cell(r, j, v)
            c.alignment = LEFT if j != 1 and j != 8 else CENTER
            c.border = THIN
            if j == 1:
                c.font = Font(name='Consolas', size=10)
            if j == 11:
                c.font = Font(name='Consolas', size=10)
        r += 1
    layer_ranges[num] = (first_data_row, r - 1)
    r += 1

dv = DataValidation(type='list', formula1='"通过,未通过,未测"', allow_blank=True)
dv.error, dv.errorTitle = '请输入：通过 / 未通过 / 未测', '取值受限'
dv.showErrorMessage = True
ws2.add_data_validation(dv)
dv.add(f'H2:H{r}')
ws2.freeze_panes = 'A2'

# ---------- Sheet3 统计 ----------
ws3 = wb.create_sheet('统计')
ws3['A1'] = '各层通过率统计（自动计算）'
ws3['A1'].font = Font(bold=True, size=12)
for j, h in enumerate(['层级', '总项数', '通过', '未通过', '未测', '通过率'], 1):
    c = ws3.cell(2, j, h)
    c.fill, c.font, c.border, c.alignment = HDR_FILL, HDR_FONT, THIN, CENTER
rr = 3
for num, name in layer_name.items():
    start, end = layer_ranges[num]
    ws3.cell(rr, 1, f'L{num} {name}层')
    ws3.cell(rr, 2).value = f'=COUNTA(分层清单!H{start}:H{end})'
    ws3.cell(rr, 3).value = f'=COUNTIF(分层清单!H{start}:H{end},"通过")'
    ws3.cell(rr, 4).value = f'=COUNTIF(分层清单!H{start}:H{end},"未通过")'
    ws3.cell(rr, 5).value = f'=COUNTIF(分层清单!H{start}:H{end},"未测")'
    ws3.cell(rr, 6).value = f'=IF(B{rr}=0,"",ROUND(C{rr}/B{rr},2))'
    for j in range(1, 7):
        ws3.cell(rr, j).border = THIN
    rr += 1
ws3.cell(rr, 1, '合计')
for j, col in zip(range(2, 7), ['B', 'C', 'D', 'E']):
    ws3.cell(rr, j).value = f'=SUM({col}3:{col}{rr-1})'
ws3.cell(rr, 6).value = f'=IF(B{rr}=0,"",ROUND(C{rr}/B{rr},2))'
for j in range(1, 7):
    ws3.cell(rr, j).font = Font(bold=True)
    ws3.cell(rr, j).border = THIN
for col, w in zip('ABCDEF', [14, 8, 8, 8, 8, 8]):
    ws3.column_dimensions[col].width = w

wb.save(XLSX)
print('saved:', XLSX)
```

- [x] **Step 2: 运行脚本**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence && python3 /tmp/gen_xinchuang_xlsx.py
```
Expected: 打印 `saved: /Users/caosunliu/Documents/Super Business Artificial Intelligence/docs/信创适配测试清单.xlsx`，0 退出码

- [x] **Step 3: 校验 Excel 结构**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence && python3 - <<'EOF'
import openpyxl
wb = openpyxl.load_workbook('docs/信创适配测试清单.xlsx')
assert wb.sheetnames == ['覆盖矩阵', '分层清单', '统计'], wb.sheetnames
ws2 = wb['分层清单']
rows = [r for r in ws2.values if r and r[0] and str(r[0]).startswith('L') and '-' in str(r[0])]
assert len(rows) == 51, f'条目数 {len(rows)} 应为 51'
assert ws2.data_validations.dataValidation, '缺少数据校验'
sq = str(ws2.data_validations.dataValidation[0].sqref)
assert 'H' in sq, f'下拉应作用于 H 列，实际 {sq}'
ws3 = wb['统计']
assert ws3.max_row == 9, f'统计表应为 9 行（标题+表头+6层+合计），实际 {ws3.max_row}'
print('OK: sheets', wb.sheetnames, '| 条目', len(rows), '| 统计行', ws3.max_row, '| 下拉', sq)
EOF
```
Expected: `OK: sheets ['覆盖矩阵', '分层清单', '统计'] | 条目 51 | 统计行 9 | 下拉 H2:H<n>`，0 退出码

---

### Task 4: 全量一致性校验

**Files:**
- 无新增文件（只读校验三份交付物）

**Interfaces:**
- Consumes: `docs/信创适配测试清单.md`（Task 1）、`docs/xinchuang-test-cases.json`（Task 2）、`docs/信创适配测试清单.xlsx`（Task 3）

- [x] **Step 1: 三源一致性校验**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence && python3 - <<'EOF'
import json, re
import openpyxl

md = open('docs/信创适配测试清单.md', encoding='utf-8').read()
cases = json.load(open('docs/xinchuang-test-cases.json'))['cases']
case_ids = {c['id'] for c in cases}
wb = openpyxl.load_workbook('docs/信创适配测试清单.xlsx')

# 1. 矩阵 60 格
cells = 0
for b in md.split('### 矩阵')[1:]:
    for line in b.splitlines():
        vals = [c.strip() for c in line.strip().strip('|').split('|')]
        cells += sum(1 for v in vals if v in ('已测', '规划', '不适用'))
assert cells == 60, f'矩阵格数 {cells} != 60'

# 2. MD 条目与引用
md_rows = re.findall(r'\| (L\d-\d{3}) \|', md)
md_refs = set(re.findall(r'\| (XL-\w-\d{3}) \|', md))
assert len(md_rows) == 51 and len(set(md_rows)) == 51
assert md_refs <= case_ids, f'MD 引用缺失: {md_refs - case_ids}'

# 3. Excel 条目与 MD 一致（编号集相等）
xl = wb['分层清单']
xl_rows = [r[0] for r in xl.values if r and r[0] and str(r[0]).startswith('L') and '-' in str(r[0])]
assert set(xl_rows) == set(md_rows), f'Excel 与 MD 编号不一致: {set(md_rows) ^ set(xl_rows)}'

# 4. Excel 每行关联用例ID 存在于用例库
xl_refs = {r[10] for r in xl.values if r and r[0] and str(r[0]).startswith('L') and '-' in str(r[0])}
assert xl_refs <= case_ids, f'Excel 引用缺失: {xl_refs - case_ids}'

print('OK: 矩阵 60 | MD 51 项 | Excel 51 项 | 引用全部落在用例库 | Excel==MD')
EOF
```
Expected: 末行 `OK: 矩阵 60 | MD 51 项 | Excel 51 项 | 引用全部落在用例库 | Excel==MD`，0 退出码
