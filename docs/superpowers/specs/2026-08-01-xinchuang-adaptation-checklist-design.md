# 信创适配测试清单（分层矩阵）— 设计

## Overview
为 Super Business Artificial Intelligence（前端 Vue3+Vite+ECharts，后端 Spring Boot 3 + Java 21 + JDBC 多源适配）制定面向**政企招投标适配测试**的信创适配测试清单。采用**分层矩阵**组织：顶部 4 芯片 × 3 OS × 5 数据库共 60 组覆盖矩阵声明已测组合，主体按信创技术栈 6 层逐层列测试项，每项带步骤/预期结果/状态/证据。交付物为文档化清单（Markdown）+ 同内容 Excel（含状态统计）+ 可复用 JSON 用例库，覆盖二进制与容器化两种部署形态。

## 背景与现状
- 信创无统一 GB 标准，测评主要依据团体标准（`GB/T 15532`、`T/COSOCC 016-2024`、`T/AIA 016-2023`、`T/GXBD 003-2024`）与地方标准
- 认证两步走：先适配测试（国产底座下兼容/功能/性能）→ 再产品认证（凭报告向机构申报拿证书，政企采购凭证）
- 招投标关注点：覆盖了哪些国产环境（芯片/OS/数据库/中间件）、测试内容是否全面、报告是否带 CNAS/CMA 标识
- 本项目现状（已核实）：
  - 前端：Vue 3.4 + Vite 5 + PrimeVue 4 + ECharts 6 + Chart.js + Quill + Tailwind，纯静态 SPA 产物
  - 后端：Spring Boot 3 + Java 21 + Druid/Hikari 连接池 + `DataSourceAdapter` SPI（16 个 adapter）
  - 连接器类型表（`migration_002_connector_types.sql`）已内置国产库：达梦 DM8、金仓 KingbaseES、GBase 8a、OceanBase、TiDB、Doris、StarRocks
  - 中间件：Kafka、RocketMQ、RabbitMQ、Redis、Elasticsearch、MongoDB、Neo4j、对象存储
  - 无 Dockerfile、无 CI；依赖大量云厂商 JDBC（BigQuery、Snowflake、Redshift、Doris 等）

## 决策记录（已与用户逐项确认）
1. **目标场景**：政企招投标适配测试（出具适配测试报告/证书）
2. **覆盖矩阵**：4 芯片（鲲鹏 ARM / 飞腾 ARM / 海光 x86 / 兆芯 x86）× 3 OS（统信 UOS / 麒麟 / 中科方德）× 5 数据库（达梦 DM8 / 金仓 KingbaseES / GBase 8a / OceanBase / TiDB）= 60 组；每组含 JVM 选型、部署方式、状态三属性
3. **清单组织**：方案 A 分层矩阵——顶部覆盖矩阵 + 按技术栈 6 层逐层列条目（不按组合逐组展开，避免矩阵爆炸）
4. **部署形态**：二进制（fat-jar + dist 静态包）与容器化（Dockerfile/镜像）**两者都要**；覆盖 JVM 选型、nginx 配置、容器镜像源
5. **交付物**：Markdown 文档清单 + Excel 表格 + JSON 用例库，三者同源、ID 互引

## 架构

### 1. 覆盖矩阵（文档顶部声明区）
60 组 = 4 芯片 × 3 OS × 5 库。每组格值 ∈ {已测 / 规划 / 不适用}，并附组级属性：

| 属性 | 取值说明 |
|---|---|
| JVM 选型 | ARM：鲲鹏/飞腾 → 毕昇 JDK 或 ARM 版 OpenJDK；x86：海光/兆芯 → x86_64 OpenJDK 或麒麟/统信自带 JDK |
| 部署方式 | 二进制 / 容器 / 双测（本矩阵默认双测） |
| 系统库 | 各组合系统库统一 MySQL（`jdbc:mysql://…sbai_master`），不作为矩阵维度 |
| 状态 | 已测（附报告/证据路径）/ 规划 / 不适用 |

矩阵用途：招投标时直接对照技术需求逐格勾选，证明覆盖度。

### 2. 分层清单（主体，6 层）
每层一个区块，条目顺序 = 被测环境上从下到上的验证顺序。

| 层 | 层级名 | 覆盖内容 | 典型测试项 |
|---|---|---|---|
| L1 | 底座 | 芯片/OS 识别、内核、时区字符集 | `uname -m` 与目标芯片一致；OS 版本/架构识别；`zh_CN.UTF-8` 时区正确 |
| L2 | 运行时 | 国产 JDK、容器、nginx | 目标 JDK 启动无告警；`java -version` 位数正确；容器在 ARM/x86 镜像源可拉取启动；nginx 反代 + 静态托管 |
| L3 | 中间件 | Redis/Kafka/RocketMQ/RabbitMQ/ES/MongoDB/Neo4j | 服务连通、连接池建立、消息收发、索引读写正常 |
| L4 | 数据库 | 达梦/金仓/GBase/OceanBase/TiDB + 系统库 MySQL | JDBC 连接建立；元数据读取（getSchemas/getTables/getColumns）；SQL 方言差异；中文排序与编码 |
| L5 | 应用 | 前端功能、后端 API、BI 核心链路 | 登录/JWT、数据源管理、数据集建模、可视化（ECharts）、报表/大屏、权限、Excel 导入导出、WebSocket |
| L6 | 合规 | 自主可控、供应链 | 依赖清单（SBOM）、开源许可证核对、国产化适配声明、代码溯源（自主可控率） |

### 3. 测试条目结构
```
编号 | 层级 | 测试项 | 前置条件 | 步骤 | 预期结果 | 实际结果 | 是否通过 | 负责人 | 证据路径 | 关联用例ID
```
- 编号规则：`L<层>-<序号>`（如 `L5-012`）
- 证据路径：截图 / 日志 / 录像文件相对路径
- 关联用例ID：引用 JSON 用例库中 `XL-*` 用例，实现"清单 → 用例库"双向追溯

### 4. JSON 用例库（`docs/xinchuang-test-cases.json`）
```
{ "id": "XL-C-001", "layer": "L5", "category": "功能|兼容|性能|安全",
  "title": "...", "preconditions": "...", "steps": [...], "expected": "...",
  "threshold": "查询结果返回 < 5s" }   // 性能类用例特有
```
- 每条用例可被多组合复用；未来可转自动化冒烟（对接后端 smoke 测试）

### 5. 交付物文件
```
docs/superpowers/specs/2026-08-01-xinchuang-adaptation-checklist-design.md  # 本设计文档
docs/信创适配测试清单.md       # 文档化清单：60 格覆盖矩阵 + 6 层条目表
docs/信创适配测试清单.xlsx     # 同内容表格化（下拉：通过/未通过/未测；通过率统计）
docs/xinchuang-test-cases.json # 用例库
```

## 数据流 / 使用流程
1. 招投标场景：拿到技术需求 → 打开覆盖矩阵对照勾选 → 定位缺失组合 → 按分层清单逐条补测
2. 测试执行：执行用例（引用用例库步骤）→ 填实际结果/证据/状态 → Excel 自动统计各层通过率
3. 交付：以覆盖矩阵 + 分层通过率生成适配测试报告摘要

## 错误处理与边界
- 组合内某数据库不适配（如某数据库在特定芯片+OS 下无可用驱动）→ 矩阵标「不适用」，清单注明原因，不强行列入
- 前端为纯静态产物：不涉及编译期平台依赖，适配重点在浏览器端（Chromium 内核国产浏览器）与后端 Java 生态
- Excel 用脚本从 Markdown 结构化数据生成（保证三份交付物同源一致），脚本不入库，仅生成时运行
- 本清单为**测试计划/记录载体**，不替代第三方测评机构测试报告

## 后续（写入本 spec 之外）
- 用 `writing-plans` 生成实施计划：建目录、产出三份交付物骨架、预填已知技术栈映射表（JVM 选型、驱动类名、端口）
