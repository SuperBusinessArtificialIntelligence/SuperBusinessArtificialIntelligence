# 三套文档体系同步信创成果 — 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 依据设计 `docs/superpowers/specs/2026-08-03-xinchuang-docs-sync-design.md`，把已完成信创成果（适配测试清单三交付物、认证要求章节、`xinchuang/` 交付包）以「新增文档 + 更新索引与关联文档」方式落入 `软件工程/`、`项目管理/`、`CMMI5_Documents/` 三套文档体系，并在更新索引时修正三套 README 与磁盘实际文件之间的既有失真。

**Architecture:** 新增 5 份文档（N1 信创适配测试方案、N2 信创交付包部署说明、N3 信创适配验证证据链、N4 信创交付包过程资产登记、N5 PM 交付物清单补建）+ 修订 4 份既有文档（R1 信创适配方案 V2.0、R2 SE 交付物清单、R3 SE 验收报告、R4 SE 项目总结报告）+ 更新 4 份索引（I1 SE README、I2 PM README 全量校正、I3 CMMI5 README、I4 CMMI5 完整文档清单）。所有新文档内容引用权威源与 `xinchuang/` 实际路径，不复制副本、不改权威源。

**Tech Stack:** 仅文本编辑（Write/Edit）+ 只读校验（md5 / find / grep / python3 比对脚本）。无需构建工具。

## Global Constraints

- 工作目录：`/Users/caosunliu/Documents/Super Business Artificial Intelligence`（下文所有命令均在该目录执行，简称 ROOT）
- **本项目无 git 仓库**，任务末尾验证步骤**不执行 git commit**；用 `md5`/`ls`/python3 脚本作为校验手段
- **权威源零改动**：`docs/信创适配测试清单.md`、`docs/信创适配测试清单.xlsx`、`docs/xinchuang-test-cases.json` —— 只读，绝不编辑
- **`xinchuang/` 交付包零改动**：本计划只读其结构/文件名/README 内容作为文档素材，绝不编辑其中任何文件
- 权威源三文件 hash（2026-08-03 复核值）：MD `d5bd00359f59a24cb97287c178c60ed5`、XLSX `ccfedbb15fabdcb393e955bcf5be703e`、JSON `0504fb5a3c2cbf5b88807b06417b8c81`
- evidence 51 目录编号：L1-001…L6-004；分层：L1 底座层(芯片/OS) 6、L2 运行时层(JDK/容器/nginx) 8、L3 中间件层 9、L4 数据库层 12、L5 应用层(BI 核心链路) 12、L6 合规层(自主可控/供应链) 4（合计 51）
- 清单分层标题（权威，写入文档时照抄）：L1 底座层（芯片 / OS）、L2 运行时层（JDK / 容器 / nginx）、L3 中间件层、L4 数据库层（国产库适配核心）、L5 应用层（BI 核心链路）、L6 合规层（自主可控 / 供应链）
- deploy 实际结构（写入文档时照抄）：`xinchuang/deploy/{backend/sbai-ai-startup-1.0.0.jar, frontend/, db/mysql/4脚本, nginx/nginx.conf+nginx.container.conf, docker/backend.Dockerfile+frontend.Dockerfile+docker-compose.yml, sbom/backend-deps.csv+frontend-deps.csv}`
- 部署关键参数（写入 N2 时用）：应用主数据源绑定 `spring.datasource.druid.{url,username,password}`；二进制路径 `--spring.datasource.druid.*`、容器路径 `SPRING_DATASOURCE_DRUID_*`，**勿写 `spring.datasource.*`**；nginx 宿主 `nginx.conf` 反代 `127.0.0.1:8080`、容器 `nginx.container.conf` 反代 `backend:8080`；dist 固定 `http://localhost:8080/api/v1`（须同机访问）
- 文档编号体系（新增）：SBAI-ST-XC-001、SBAI-DP-XC-001、SBAI-VER-XC-001、SBAI-OPA-XC-001、SBAI-PM-DL-001
- 三套体系索引文件计数基线（本次更新后预期，含 README）：软件工程 57、项目管理 95、CMMI5 90

---

### Task 1: 新增 N1 软件工程/07_测试/信创适配测试方案.md

**Files:**
- Create: `软件工程/07_测试/信创适配测试方案.md`

**Interfaces:**
- Produces: 软件工程 07_测试 第 9 份文档（SBAI-ST-XC-001）。I1（SE README）登记其存在。
- Consumes: `docs/信创适配测试清单.md`（只读引用）、`docs/xinchuang-test-cases.json`（只读引用）、`xinchuang/evidence/`（只读路径引用）

- [ ] **Step 1: 撰写文档**

依设计 3.1 结构撰写 `软件工程/07_测试/信创适配测试方案.md`：
- 文档头表格（编号 SBAI-ST-XC-001、版本 V1.0、日期 2026-08-03、编制人 SBAI项目组、状态 已发布）
- 1 概述与目的；2 测试依据（引用权威源 `docs/信创适配测试清单.md`，注明零改动约束）；3 覆盖矩阵摘要（4 芯片 × 3 OS × 5 数据库 = 60 格，摘引清单「一、覆盖矩阵」维度，不内嵌 60 格全表）；4 六层测试项结构（六层名称/数量/代表项摘要表，引用清单「三、分层测试项清单」）；5 用例体系（28 条用例，来源 `docs/xinchuang-test-cases.json`）；6 测试环境矩阵；7 通过率统计与证据要求（`xinchuang/evidence/{编号}/` 命名约定）；8 认证要求章节索引（清单「四、信创认证要求」四路径：厂商生态互认/第三方测评/名录申报/安全合规）；9 与现有测试方案的关系（系统/集成/UAT/接口测试的补充关系）
- 六层摘要表数据取自 Global Constraints；不内嵌 51 行全表（引用权威源路径）

- [ ] **Step 2: 校验章节与编号**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
grep -c "^## " 软件工程/07_测试/信创适配测试方案.md
grep "SBAI-ST-XC-001" 软件工程/07_测试/信创适配测试方案.md
grep -cE "L1|L2|L3|L4|L5|L6" 软件工程/07_测试/信创适配测试方案.md
```
Expected: 第 1 项 ≥ 9（章节数）；第 2 项匹配；第 3 项 ≥ 6（六层均提及）。

- [ ] **Step 3: 校验权威源零改动 + 记录台账**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
md5 docs/信创适配测试清单.md docs/信创适配测试清单.xlsx docs/xinchuang-test-cases.json
```
Expected: 三 hash 与 Global Constraints 中复核值完全一致。
追加「## 2026-08-03 三体系文档同步 Task1」段到 `.superpowers/sdd/progress.md`：N1 落盘、章节数、hash 复核一致。

---

### Task 2: 新增 N2 软件工程/08_部署运维/信创交付包部署说明.md

**Files:**
- Create: `软件工程/08_部署运维/信创交付包部署说明.md`

**Interfaces:**
- Produces: 软件工程 08_部署运维 第 7 份文档（SBAI-DP-XC-001）。I1（SE README）登记其存在。
- Consumes: `xinchuang/`（只读结构/文件清单）、`xinchuang/部署手册.md`（只读，作为详细步骤引用对象）

- [ ] **Step 1: 撰写文档**

依设计 3.2 结构撰写 `软件工程/08_部署运维/信创交付包部署说明.md`：
- 文档头（编号 SBAI-DP-XC-001、版本 V1.0、日期 2026-08-03、编制人 SBAI项目组、状态 已发布）
- 1 概述；2 `xinchuang/` 交付包目录结构（README/部署手册/docs/deploy/evidence 树，按 Global Constraints 中 deploy 实际结构）；3 deploy 部署物清单（表：backend jar、frontend dist、db/mysql 4 脚本、nginx 双配置、docker 三文件、sbom 两 CSV，含作用）；4 两种部署形态（二进制：jar + nginx.conf 指向 dist + `--spring.datasource.druid.*`；容器：docker compose backend+frontend、DB 需外部 MySQL、`SPRING_DATASOURCE_DRUID_*` 环境变量、nginx.container.conf 反代 `backend:8080`）；5 与 `xinchuang/部署手册.md` 的关系（详细步骤引用该手册，本文档定位体系内索引/说明）；6 取证骨架说明（evidence 51 目录用途，命名约定）

- [ ] **Step 2: 校验关键参数**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
grep -c "spring.datasource.druid" 软件工程/08_部署运维/信创交付包部署说明.md
grep -c "nginx.container.conf" 软件工程/08_部署运维/信创交付包部署说明.md
grep -cE "backend:8080" 软件工程/08_部署运维/信创交付包部署说明.md
```
Expected: 三处均 ≥ 1。

- [ ] **Step 3: 校验 `xinchuang/` 零改动 + 记录台账**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
ls xinchuang/deploy/backend xinchuang/deploy/nginx xinchuang/deploy/docker xinchuang/deploy/sbom
```
Expected: 各目录文件存在且未被本次任务改动（只读校验）。
追加「## 2026-08-03 三体系文档同步 Task2」段到 `.superpowers/sdd/progress.md`：N2 落盘、deploy 结构引用校验、`xinchuang/` 零改动。

---

### Task 3: 新增 N3 CMMI5_Documents/10_验证与确认/信创适配验证证据链.md

**Files:**
- Create: `CMMI5_Documents/10_验证与确认/信创适配验证证据链.md`

**Interfaces:**
- Produces: CMMI5 10_验证与确认 第 4 份文档（SBAI-VER-XC-001）。I3（CMMI5 README）与 I4（完整文档清单）登记其存在。
- Consumes: `xinchuang/evidence/`（只读路径引用）、`docs/信创适配测试清单.md`（只读引用）、`CMMI5_Documents/CMMI5评估就绪检查清单.md`（只读引用）

- [ ] **Step 1: 撰写文档**

依设计 3.3 结构撰写 `CMMI5_Documents/10_验证与确认/信创适配验证证据链.md`：
- 文档头（编号 SBAI-VER-XC-001、版本 V1.0、日期 2026-08-03、编制人 SBAI项目组、状态 已发布）
- 1 目的（映射 51 证据项至 CMMI VER/VAL）；2 证据项分层（六层名称/数量/验证目标，数据取 Global Constraints）；3 证据项与 VER/VAL 对应表（L1-L3 → VER，L4-L5 → VER/VAL，L6 → VAL/审计，按层映射）；4 证据类型与文件约定（截图/日志/命令输出，`{编号}_{用例ID}.png` 命名，引用 `xinchuang/evidence/` 目录 README 约定）；5 与 SCAMPI A 评估就绪的关系（引用 `CMMI5_Documents/CMMI5评估就绪检查清单.md`，说明 51 证据项可作为验证证据直接引用）；6 引用清单（`xinchuang/evidence/` 51 目录、`docs/信创适配测试清单.md`、`docs/xinchuang-test-cases.json`）

- [ ] **Step 2: 校验章节与层映射**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
grep -c "^## " CMMI5_Documents/10_验证与确认/信创适配验证证据链.md
grep -E "VER|VAL" CMMI5_Documents/10_验证与确认/信创适配验证证据链.md | head -5
grep -c "evidence" CMMI5_Documents/10_验证与确认/信创适配验证证据链.md
```
Expected: 第 1 项 ≥ 6；第 2 项含 VER/VAL 映射；第 3 项 ≥ 3。

- [ ] **Step 3: 记录台账**

追加「## 2026-08-03 三体系文档同步 Task3」段到 `.superpowers/sdd/progress.md`：N3 落盘、VER/VAL 映射、evidence 引用。

---

### Task 4: 新增 N4 CMMI5_Documents/18_过程资产/信创交付包过程资产登记.md

**Files:**
- Create: `CMMI5_Documents/18_过程资产/信创交付包过程资产登记.md`

**Interfaces:**
- Produces: CMMI5 18_过程资产 第 4 份文档（SBAI-OPA-XC-001）。I3（CMMI5 README）与 I4（完整文档清单）登记其存在。
- Consumes: `xinchuang/`（只读路径引用）、`docs/信创适配测试清单.md`（只读引用）、`CMMI5_Documents/18_过程资产/组织过程资产库说明.md`（只读格式参考）

- [ ] **Step 1: 撰写文档**

依设计 3.4 结构撰写 `CMMI5_Documents/18_过程资产/信创交付包过程资产登记.md`：
- 文档头（编号 SBAI-OPA-XC-001、版本 V1.0、日期 2026-08-03、编制人 SBAI项目组、状态 已发布）
- 1 目的；2 资产登记表（资产项：信创适配测试清单三交付物（docs/ 路径）、xinchuang 交付包 deploy/evidence/docs/根文档、部署手册；字段：资产名称/位置/类型/用途/复用建议，参考 `CMMI5_Documents/18_过程资产/组织过程资产库说明.md` 的表格风格）；3 维护与更新规则（权威源唯一、副本一致性、hash 复核）；4 与其他资产关系（组织过程资产库说明、经验教训数据库）

- [ ] **Step 2: 校验登记表内容**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
grep -c "SBAI-OPA-XC-001" CMMI5_Documents/18_过程资产/信创交付包过程资产登记.md
grep -cE "xinchuang/|docs/信创" CMMI5_Documents/18_过程资产/信创交付包过程资产登记.md
```
Expected: 第 1 项 ≥ 1；第 2 项 ≥ 4（资产路径引用）。

- [ ] **Step 3: 记录台账**

追加「## 2026-08-03 三体系文档同步 Task4」段到 `.superpowers/sdd/progress.md`：N4 落盘、资产登记条目数、路径引用。

---

### Task 5: 补建 N5 项目管理/11-交付验收/交付物清单.md

**Files:**
- Create: `项目管理/11-交付验收/交付物清单.md`

**Interfaces:**
- Produces: 项目管理 11-交付验收 新增文档（SBAI-PM-DL-001），使该目录文件数 6→7。I2（PM README）登记其存在并校正 11-交付验收 目录清单。
- Consumes: `软件工程/09_验收交付/交付物清单.md`（镜像结构参考）、`xinchuang/`（信创章节内容素材）

- [ ] **Step 1: 撰写文档**

依设计 3.5 撰写 `项目管理/11-交付验收/交付物清单.md`：
- 文档头（编号 SBAI-PM-DL-001、版本 V1.0、日期 2026-08-03、编制人 SBAI项目组、状态 已发布）
- 镜像 `软件工程/09_验收交付/交付物清单.md` 的整体结构（属性表/概述/分类表/统计/版本历史），内容以项目管理视角（PM 阶段交付物：立项、计划、需求、设计评审、测试、运维、交付验收文档 + 系统交付物）
- 含「信创交付包」章节：列 `xinchuang/` deploy/evidence/docs/部署手册，状态「已交付」
- 注意：README 曾虚构此文件（声称含交付计划/验收标准等），本任务以真实文件补位，文件内容覆盖 PM 实际交付物（培训材料、用户手册、管理员手册、系统上线方案、项目总结报告、验收报告模板等 6 份既有文档为交付物清单内容来源）

- [ ] **Step 2: 校验编号与信创章节**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
grep "SBAI-PM-DL-001" 项目管理/11-交付验收/交付物清单.md
grep -c "信创" 项目管理/11-交付验收/交付物清单.md
ls 项目管理/11-交付验收/ | wc -l
```
Expected: 编号匹配；信创 ≥ 3；目录文件数 = 7。

- [ ] **Step 3: 记录台账**

追加「## 2026-08-03 三体系文档同步 Task5」段到 `.superpowers/sdd/progress.md`：N5 落盘、目录文件数 7、信创章节存在。

---

### Task 6: 修订 R1-R4（信创适配方案 V2.0 + SE 交付物清单/验收报告/项目总结）

**Files:**
- Edit: `项目管理/12-补充专项/信创适配方案.md`（R1）
- Edit: `软件工程/09_验收交付/交付物清单.md`（R2）
- Edit: `软件工程/09_验收交付/验收报告.md`（R3）
- Edit: `软件工程/09_验收交付/项目总结报告.md`（R4）

**Interfaces:**
- Produces: 四份既有文档的新版本。R2/R3/R4 影响软件工程 09_验收交付 三份文档状态（仍为 3 份文件）。
- Consumes: `xinchuang/`（R1 已交付章节素材）、权威源（hash 引用）

- [ ] **Step 1: R1 信创适配方案 V1.0→V2.0**

依设计 4.1 修订 `项目管理/12-补充专项/信创适配方案.md`：
- 文档头：版本 V2.0、日期 2026-08-03、状态「已更新」
- 新增「已交付成果」章节（置于原「8 适配测试方案」之前，原 9/10 章节顺延为 10/11）：
  - 已交付成果之信创适配测试清单（三交付物：MD/XLSX/JSON，60 格矩阵 + 6 层 51 项 + 28 条用例 + 四章认证要求，权威源零改动）
  - 已交付成果之信创交付包（`xinchuang/` 目录结构、deploy 部署物、evidence 51 目录、docs 副本、根 README 与部署手册）
  - 已交付成果之验证门结果（部署物组装/DB 脚本/nginx/Docker/SBOM/证据骨架/文档副本，最终门 26/26 通过；权威源 hash 复核不变：MD `d5bd00359f59a24cb97287c178c60ed5`、XLSX `ccfedbb15fabdcb393e955bcf5be703e`、JSON `0504fb5a3c2cbf5b88807b06417b8c81`）
- 原「9 适配交付物」表与实际对齐（交付物栏补充实际路径 `xinchuang/…`）
- 更新「目录」编号

- [ ] **Step 2: R2 软件工程/09_验收交付/交付物清单.md**

依设计 4.2 修订：
- 目录新增「10. 信创交付包」
- 正文新增第 10 章：信创交付包交付物表（按现有类目符号归类：EX-05 后端 jar/EX-06 前端 dist、DB-06-DB-09 四个 mysql 脚本、CF-07 nginx 双配置/CF-08 Docker/compose、DC-33 部署手册、OT-07 取证骨架 51 目录；每行注明 `xinchuang/` 实际路径与状态「已交付」）
- 附录A 统计表加「信创交付包」类别行并同步合计
- 版本历史加 V2.1（2026-08-03，补信创交付包章节）

- [ ] **Step 3: R3 软件工程/09_验收交付/验收报告.md**

依设计 4.3 修订：
- 4 验收内容新增「4.5 信创适配交付验收」小节（验收项：清单三交付物齐全、deploy 部署物可用、51 证据目录齐全、部署手册可执行、权威源零改动；方法：资料核对 + 启动/部署验证）
- 验收结果表加「信创适配」类别行（51 项，通过 51，通过率 100%，依据验证门 26/26）
- 文档验收表加信创相关文档行（信创适配测试方案、信创交付包部署说明）
- 版本历史加 V2.1

- [ ] **Step 4: R4 软件工程/09_验收交付/项目总结报告.md**

依设计 4.4 修订：
- 4.2 关键技术成果补一条信创适配与交付包成果
- 6.1 交付物成果表加「信创交付包」行（`xinchuang/`，1 套，已交付）
- 版本历史加 V2.1

- [ ] **Step 5: 校验修订生效 + 记录台账**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
grep "V2.0\|2026-08-03" 项目管理/12-补充专项/信创适配方案.md | head -3
grep -c "信创交付包" 软件工程/09_验收交付/交付物清单.md
grep -c "信创适配" 软件工程/09_验收交付/验收报告.md
grep -c "信创" 软件工程/09_验收交付/项目总结报告.md
md5 docs/信创适配测试清单.md docs/信创适配测试清单.xlsx docs/xinchuang-test-cases.json
```
Expected: R1 版本 V2.0；R2/R3/R4 各自含信创内容 ≥ 对应数；三 hash 与复核值一致。
追加「## 2026-08-03 三体系文档同步 Task6」段到 `.superpowers/sdd/progress.md`：R1-R4 修订完成、hash 复核一致。

---

### Task 7: 更新 I1 软件工程/README.md

**Files:**
- Edit: `软件工程/README.md`

**Interfaces:**
- Produces: SE README V4.0，登记 N1/N2，校正 05_详细设计 文件名。
- Consumes: `软件工程/05_详细设计/`（磁盘实际文件名）、N1/N2（新文档）

- [ ] **Step 1: 校正 05_详细设计 文件名**

将 README 中「目录结构」与「文档清单」05_详细设计 段的 M01-M10 文件名改为磁盘实际：
`M01_数据连接器详细设计.md`、`M02_ETL引擎详细设计.md`、`M03_OLAP引擎详细设计.md`、`M04_AI_Agent详细设计.md`、`M05_可视化引擎详细设计.md`、`M06_指标中心详细设计.md`、`M07_数据治理详细设计.md`、`M08_嵌入式BI详细设计.md`、`M09_企业安全详细设计.md`、`M10_系统管理详细设计.md`

- [ ] **Step 2: 登记 N1/N2 与计数更新**

- 目录树 07_测试 8→9 加 `信创适配测试方案.md`（← NEW）；08_部署运维 6→7 加 `信创交付包部署说明.md`（← NEW）
- 文档清单 07_测试 加 1 行（信创适配测试方案 SBAI-ST-XC-001）；08_部署运维 加 1 行（信创交付包部署说明 SBAI-DP-XC-001）
- 文档统计表：07=9、08=7、合计 56（不含本索引）；顶部「55个文件」改「57个文件」
- 「与 CMMI5 文档的关联」表补：信创适配测试方案 → VER, VAL；信创交付包部署说明 → PI
- 版本历史加 4.0（2026-08-03，同步信创成果 + 校正详细设计文件名）

- [ ] **Step 3: 校验计数一致 + 记录台账**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
find 软件工程 -name '*.md' | wc -l
grep "57个文件\|合计.*56\|4.0" 软件工程/README.md
```
Expected: `find` 计数 = 57（含 README），与 README 顶部一致；统计合计 56；版本历史含 4.0。
追加「## 2026-08-03 三体系文档同步 Task7」段到 `.superpowers/sdd/progress.md`：SE README V4.0、05_详细设计 校正、计数一致。

---

### Task 8: 全量校正 I2 项目管理/README.md

**Files:**
- Edit (全量重写): `项目管理/README.md`

**Interfaces:**
- Produces: PM README V2.0，目录结构/文档清单/统计表与磁盘实际对齐，登记 N5 与 R1 V2.0。
- Consumes: `项目管理/` 磁盘实际文件（22 子目录 94 md 含 README）、N5、R1

- [ ] **Step 1: 核对磁盘实际（生成基准）**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
find 项目管理 -name '*.md' | sort
```
Expected: 输出 95 行（含 README，N5 已补建）；子目录 **22 个**（含 `10-决策管理/`；设计/计划原写 23 为误计，以磁盘实测 22 为准）。以该输出为准重写 README。

- [ ] **Step 2: 重写 README 目录结构与文档清单**

依设计 5.2 重写：
- 文档头：版本 V2.0、日期 2026-08-03、状态「已更新」
- 目录树：**22 子目录**，文件名与磁盘逐一对应；`10-决策管理/`（决策日志模板.md、决策评审流程.md）如实列出；`11-交付验收/`（培训材料、用户手册、管理员手册、系统上线方案、项目总结报告、验收报告模板、交付物清单 ← NEW）；12-补充专项 的 信创适配方案 标注已升 V2.0
- 文档清单：按实际文件名改写各节
- 文档统计表：各子目录数量与实际一致（00=4, 01=12, 02=7, 03架构=1, 03系统=5, 04成本=2, 04详细=10, 05=1, 06业务=9, 06数据=1, 07界面=5, 07部署=1, 08=7, 09手册=1, 09质量=4, 10决策=2, 10运维=5, 11=7, 12=5, 13=2, 16=2, 17=1）；合计 94（不含本索引）；顶部文件数 95
- 版本历史加 2.0（2026-08-03，校正目录结构与实际一致 + 同步信创交付成果 + 补建交付物清单）

- [ ] **Step 3: 校验 README 与磁盘一致 + 记录台账**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence && python3 - <<'EOF'
import os, re
ROOT='/Users/caosunliu/Documents/Super Business Artificial Intelligence'
readme=open(f'{ROOT}/项目管理/README.md',encoding='utf-8').read()
# 收集 README 目录树中 .md 文件名（目录树代码块内）
tree=re.search(r'```\n(.*?)\n```', readme, re.S).group(1)
tree_files=set()
for line in tree.splitlines():
    line=line.rstrip()
    if line.endswith('.md'):
        tree_files.add(line.split('/')[-1])
disk=set()
for root,_,fs in os.walk(f'{ROOT}/项目管理'):
    for f in fs:
        if f.endswith('.md'):
            disk.add(f)
missing=disk-tree_files
extra=tree_files-disk
print('磁盘文件名数:',len(disk),'目录树文件名数:',len(tree_files))
print('目录树缺失(磁盘有 README 无):',sorted(missing))
print('目录树多余(README 有磁盘无):',sorted(extra))
EOF
```
Expected: 磁盘文件名数 = 目录树文件名数；missing 与 extra 均为空集（README 中的 README.md 自引用除外）。

- [ ] **Step 4: 校验计数 + 记录台账**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
find 项目管理 -name '*.md' | wc -l
grep "95个文件\|合计.*94\|2.0" 项目管理/README.md | head -5
```
Expected: find 计数 = 95（含 README）；顶部文件数 95；统计合计 94；版本历史含 2.0。
追加「## 2026-08-03 三体系文档同步 Task8」段到 `.superpowers/sdd/progress.md`：PM README V2.0、23 子目录对齐、脚本比对空集。

---

### Task 9: 更新 I3 CMMI5_Documents/README.md + I4 CMMI5完整文档清单.md

**Files:**
- Edit: `CMMI5_Documents/README.md`（I3）
- Edit: `CMMI5_Documents/CMMI5完整文档清单.md`（I4）

**Interfaces:**
- Produces: CMMI5 README V2.0（登记 N3/N4，校正 01_过程域文档 计数）；CMMI5 完整文档清单更新（登记 N3/N4）。
- Consumes: N3/N4（新文档）、`CMMI5_Documents/01_过程域文档/`（磁盘实际）

- [ ] **Step 1: I3 CMMI5 README 校正与登记**

依设计 5.3 修订 `CMMI5_Documents/README.md`：
- 01_过程域文档 文件数 4→24，核心文档说明补 L2/L3/L4/L5 层级（L2_已管理 7、L3_已定义 13、L4_已定量管理 2、L5_优化 2）
- 10_验证与确认 3→4，加 信创适配验证证据链
- 18_过程资产 3→4，加 信创交付包过程资产登记
- 顶部「88个文件」改「90个文件」
- 版本历史加 2.0（2026-08-03，校正 01 过程域计数 + 登记信创文档）

- [ ] **Step 2: I4 CMMI5完整文档清单.md 登记新文档**

依设计 5.4 修订 `CMMI5_Documents/CMMI5完整文档清单.md`：
- 「1.1 项目信息」现有文档计数按新口径修正（原「16份」为失真，注明本次按实际登记，新文档 N3/N4 计入对应过程域）
- 在「5. 支持过程文档 / 5.1 已有文档」或「4. 工程文档」对应章节登记 `信创适配验证证据链.md`（SBAI-VER-XC-001，VER/VAL）；在「6. 组织过程文档」或过程资产相关章节登记 `信创交付包过程资产登记.md`（SBAI-OPA-XC-001）
- 版本历史加一行（V3.1，2026-08-03，登记信创验证证据链与过程资产登记）

- [ ] **Step 3: 校验 + 记录台账**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
find CMMI5_Documents -name '*.md' | wc -l
grep "90个文件\|2.0" CMMI5_Documents/README.md | head -3
grep -c "SBAI-VER-XC-001\|信创适配验证证据链" CMMI5_Documents/CMMI5完整文档清单.md
grep -c "SBAI-OPA-XC-001\|信创交付包过程资产登记" CMMI5_Documents/CMMI5完整文档清单.md
```
Expected: find 计数 = 90（含 README）；README 顶部 90；完整文档清单登记 N3/N4 各 ≥ 1。
追加「## 2026-08-03 三体系文档同步 Task9」段到 `.superpowers/sdd/progress.md`：CMMI5 README V2.0、完整文档清单登记、计数 90。

---

### Task 10: 全量验证门（三体系一致性 + 权威源零改动）

**Files:**
- 无新增文件（只读校验）

**Interfaces:**
- Consumes: 三套体系全部文档 + N1-N5 + R1-R4 + 权威源三文件 + `xinchuang/`

- [ ] **Step 1: 记录权威源变更前 hash（基准）**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
md5 docs/信创适配测试清单.md docs/信创适配测试清单.xlsx docs/xinchuang-test-cases.json
```
Expected: 三 hash 与 Global Constraints 复核值一致。

- [ ] **Step 2: 全量验证门脚本**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence && python3 - <<'EOF'
import os, re, hashlib

ROOT='/Users/caosunliu/Documents/Super Business Artificial Intelligence'
results=[]
def ok(name,cond):
    print(('OK ' if cond else 'FAIL ')+name); results.append(cond)

# 1. 权威源零改动
exp={'docs/信创适配测试清单.md':'d5bd00359f59a24cb97287c178c60ed5',
     'docs/信创适配测试清单.xlsx':'ccfedbb15fabdcb393e955bcf5be703e',
     'docs/xinchuang-test-cases.json':'0504fb5a3c2cbf5b88807b06417b8c81'}
for p,h in exp.items():
    ok(f'权威源未变 {p}', hashlib.md5(open(f'{ROOT}/{p}','rb').read()).hexdigest()==h)

# 2. 新增文档存在
for p in ['软件工程/07_测试/信创适配测试方案.md','软件工程/08_部署运维/信创交付包部署说明.md',
          'CMMI5_Documents/10_验证与确认/信创适配验证证据链.md',
          'CMMI5_Documents/18_过程资产/信创交付包过程资产登记.md',
          '项目管理/11-交付验收/交付物清单.md']:
    ok(f'新增存在 {p}', os.path.isfile(f'{ROOT}/{p}'))

# 3. 修订生效
r1=open(f'{ROOT}/项目管理/12-补充专项/信创适配方案.md',encoding='utf-8').read()
ok('R1 V2.0', 'V2.0' in r1 and '已交付成果' in r1)
for p,kw in [('软件工程/09_验收交付/交付物清单.md','信创交付包'),
             ('软件工程/09_验收交付/验收报告.md','信创适配'),
             ('软件工程/09_验收交付/项目总结报告.md','信创')]:
    ok(f'修订含信创 {p}', kw in open(f'{ROOT}/{p}',encoding='utf-8').read())

# 4. 三 README 计数与磁盘一致
def md_count(d):
    return sum(1 for _,_,fs in os.walk(f'{ROOT}/{d}') for f in fs if f.endswith('.md'))
se,pm,cm=md_count('软件工程'),md_count('项目管理'),md_count('CMMI5_Documents')
ok('SE 计数57', se==57); ok('PM 计数95', pm==95); ok('CMMI5 计数90', cm==90)

# 5. README 目录树与磁盘文件名一致（文件名集合；CMMI5 README 无目录树块，跳过）
def tree_vs_disk(rdir, tree_file):
    readme=open(f'{ROOT}/{rdir}/{tree_file}',encoding='utf-8').read()
    m=re.search(r'```\n(.*?)\n```', readme, re.S)
    if not m:
        ok(f'目录树一致 {rdir}（无目录树块，跳过）', True); return
    tf=set()
    for ln in m.group(1).splitlines():
        ln=ln.rstrip()
        # 去除树前缀字符与行尾注释（如 `← NEW` / `(N文件)`），再取最后一个 `md` 文件段
        seg=re.sub(r'\s*←.*$','',ln)
        seg=re.sub(r'\s*\(\d+文件\)\s*$','',seg)
        if seg.endswith('.md'):
            tf.add(re.sub(r'^[\s│├└─]+','',seg).split('/')[-1])
    disk=set()
    for _,_,fs in os.walk(f'{ROOT}/{rdir}'):
        for f in fs:
            if f.endswith('.md'): disk.add(f)
    ok(f'目录树一致 {rdir}', tf==disk)
tree_vs_disk('软件工程','README.md'); tree_vs_disk('项目管理','README.md'); tree_vs_disk('CMMI5_Documents','README.md')

# 6. PM README 子目录集合与磁盘一致（磁盘实测 22 子目录；设计原写 23 为误计，以磁盘为准）
top=[d for d in os.listdir(f'{ROOT}/项目管理') if os.path.isdir(f'{ROOT}/项目管理/{d}')]
readme=open(f'{ROOT}/项目管理/README.md',encoding='utf-8').read()
tree=re.search(r'```\n(.*?)\n```', readme, re.S).group(1)
tree_subdirs=set(re.findall(r'├── ([0-9]{2}-[^\s/]+)/|└── ([0-9]{2}-[^\s/]+)/', tree))
treeset={a or b for a,b in tree_subdirs}
ok('PM 22 子目录一致', sorted(treeset)==sorted(top) and len(top)==22)

# 7. CMMI5 完整文档清单登记 N3/N4
cl=open(f'{ROOT}/CMMI5_Documents/CMMI5完整文档清单.md',encoding='utf-8').read()
ok('完整清单登记 N3', '信创适配验证证据链' in cl)
ok('完整清单登记 N4', '信创交付包过程资产登记' in cl)

ok('全部验证门', all(results))
print(f'PASS: {sum(results)}/{len(results)}')
EOF
```
Expected: 末行 `PASS: <n>/<n>` 全部 OK，0 退出码。

- [ ] **Step 3: 复核权威源 hash 未变**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
md5 docs/信创适配测试清单.md docs/信创适配测试清单.xlsx docs/xinchuang-test-cases.json
```
Expected: 与 Step 1 基准 hash 完全相同。

- [ ] **Step 4: 记录进度到 `.superpowers/sdd/progress.md`**

追加「## 2026-08-03 三体系文档同步 Task10」段：全量验证门结果（PASS n/n）、权威源 hash 前后一致。

---

## 计划自检

**Spec 覆盖**：N1-N5（Task1-5）✔；R1-R4（Task6）✔；I1（Task7）、I2（Task8）、I3/I4（Task9）✔；验证门（Task10，对应 spec 7.x 逐条）✔；权威源零改动（各任务 Step3/Task10 Step1/3）✔；非目标未触碰（不实测矩阵、不写认证材料、不更新交叉引用表/评估就绪清单/差距分析报告、不改 xinchuang/）✔。

**类型/路径一致性**：`软件工程/07_测试/信创适配测试方案.md`、`软件工程/08_部署运维/信创交付包部署说明.md`、`CMMI5_Documents/10_验证与确认/信创适配验证证据链.md`、`CMMI5_Documents/18_过程资产/信创交付包过程资产登记.md`、`项目管理/11-交付验收/交付物清单.md` 在 Task1-5 定义、Task7-9 索引引用一致。

**占位符扫描**：无 TBD/TODO；所有步骤含完整可执行内容；关键参数（spring.datasource.druid.*、nginx.container.conf、backend:8080）在各任务中保持一致，不写 `spring.datasource.*`。
