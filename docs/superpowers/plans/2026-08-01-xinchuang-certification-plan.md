# 信创认证要求（并入适配测试清单）实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在现有《信创适配测试清单》三份同源交付物基础上并入「四、信创认证要求」章节——MD 新增 4.1-4.6 子节（4 路径总览 + 67 条 `R-*` 认证任务 + 4 个可填写模板）、JSON 用例库新增 5 条 `XL-S-004~008` 认证专用用例、Excel 新增 `认证任务` / `认证模板` 两个 sheet 并扩展 `统计` 认证路径计数，三源经扩展一致性校验。

**Architecture:** 以已批准的 `docs/superpowers/specs/2026-08-01-xinchuang-certification-design.md` 为唯一依据。先改 MD（Task 1，插入「四、信创认证要求」并把原「四、填录说明」顺延为「五」），再扩 JSON（Task 2，新增认证专用用例），随后扩展 Excel 生成脚本（Task 3，openpyxl 读取 MD 中 `#### 4.x` 认证任务表与 `#### 4.6.x` 模板表 + JSON 生成 5 个 sheet），最后跑扩展后的一致性校验脚本（Task 4）核对矩阵仍 60 格、分层仍 51 项、用例 33 条、认证任务 67 条、编号唯一、认证引用全部可解析、模板完整。

**Tech Stack:** Markdown · JSON · Python 3 + openpyxl 3.1.5（仅生成期使用，不入库）

## Global Constraints

- 工作目录：`/Users/caosunliu/Documents/Super Business Artificial Intelligence`（下文所有命令均在该目录执行，简称 ROOT）
- **本项目无 git 仓库**，所有任务末尾的验证步骤**不执行 git commit**
- 认证章节插入位置固定：现有「三、分层测试项清单」之后、原「四、填录说明」之前；原「四、填录说明」改为「五、填录说明」
- 认证编号规则：`R-<路径字母>-<两位序号>`，共 67 条——`R-E-*`（Ecosystem 厂商生态互认）25 条、`R-T-*`（Third-party 第三方测评）18 条、`R-D-*`（Directory 名录申报）6 条、`R-S-*`（Security 安全合规）18 条
- 认证任务表固定 12 列：`编号 | 认证路径 | 子类 | 任务 | 前置条件 | 步骤 | 预期结果 | 关联适配测试项 | 关联用例ID | 状态 | 负责人 | 证据路径`
- 认证任务状态仅四值：`待启动` / `进行中` / `已完成` / `不适用`（与适配清单「通过/未通过/未测」区分）
- 认证任务 `关联适配测试项` 填现有 `L<层>-<序号>`、`关联用例ID` 填 `XL-*`，可多个、逗号分隔；所有引用必须能在现有清单/用例库解析
- 用例库现有 28 条用例 **ID 与 category 一律不变**，仅新增 `XL-S-004` / `XL-S-005` / `XL-S-006` / `XL-S-007` / `XL-S-008` 共 5 条（均 category=`S`），扩展后共 33 条
- 等保/密评涉及的未实现安全能力（HTTPS、SM2/3/4、安全响应头/CSP）在任务前置条件/预期结果中**如实标注「待建设」**，不假报现状（产品现状已核实：JWT+BCrypt 有，`server.ssl` 无）
- 认证机构以公开通称呈现，并注明「以官方最新公告为准」，不写死具体名录与费用
- Excel 生成脚本位于 `/tmp/gen_xinchuang_xlsx.py`（不入库），扩展后 sheet 顺序固定为 `['覆盖矩阵', '分层清单', '统计', '认证任务', '认证模板']`；`统计` sheet 保留原有 6 层通过率块（9 行），在其下新增认证路径完成度块
- 前端/后端代码**不在本计划范围内**（本计划只做清单/任务/模板等文档型交付物）；「待建设」能力留待后续产品计划

---

### Task 1: 修改 Markdown 清单 `docs/信创适配测试清单.md`

**Files:**
- Modify: `docs/信创适配测试清单.md`

**Interfaces:**
- Consumes: 无（本任务只改现有 MD）
- Produces: 新增「四、信创认证要求」章节（4.1 认证路径总览 + 4.2-4.5 认证任务清单 67 条 + 4.6 四个模板）；原「四、填录说明」改为「五、填录说明」；任务清单中引用的 `L-*` / `XL-*` 必须与 Task 2 扩展后的用例库一致

- [x] **Step 1: 写入新增章节**

用编辑工具（精确替换）把 `docs/信创适配测试清单.md` 末尾的「## 四、填录说明」标题及随后的两行说明文字替换为下方完整内容（即：新章节全文 + 「## 五、填录说明」新标题 + 扩充后的填录说明）。替换目标旧文本（当前文件 150-152 行）：

```
## 四、填录说明

- 「是否通过」三值：`通过` / `未通过` / `未测`；未测时「实际结果」留空
```

替换为：

```markdown
## 四、信创认证要求

> 面向政企采购的认证路径清单。先完成适配测试（见「三」）后凭报告向机构申报取证。认证任务为执行类记录，状态四值（待启动/进行中/已完成/不适用），与适配清单「通过/未通过/未测」互不混用；认证任务通过「关联适配测试项 / 关联用例ID」与适配清单及用例库互引。
> 机构名单、周期与费用为动态信息，一律以官方最新公告为准，下表仅作量级参考。

### 4.1 认证路径总览

| 路径 | 子项 | 目标证书/报告 | 认证机构 | 周期量级 | 费用量级 |
|---|---|---|---|---|---|
| 厂商生态互认 | 鲲鹏 / 统信 UOS / 麒麟 / 芯片厂商（飞腾/海光/兆芯/申威） / 国产库（达梦/金仓/GBase/OceanBase） | 兼容性证书 / 互认证明 | 各厂商生态平台（以官方公告为准） | 2-8 周 | 低（部分免费） |
| 第三方测评 | 赛宝实验室 / 软测中心 CSTC / 信通院·适配中心 / 通用路径 | 适配/产品测评报告（CNAS/CMA） | 赛宝·软测中心 CSTC·信通院等（以官方公告为准） | 4-12 周 | 中-高 |
| 名录申报 | 国家 / 省 / 市信创名录 | 名录入选公示 | 信创主管部门（以官方公告为准） | 8-24 周 | 低 |
| 安全合规 | 等保 2.0（二级/三级） / 商密算法·密评 / 知识产权·国产化率 | 等保备案+测评报告 / 密评报告 / 软著证书 | 公安备案+测评机构 / 密评机构（以官方公告为准） | 等保 4-8 周、密评 6-12 周 | 高 |

> 机构名单与费用为动态信息，一律标注以官方公告为准，不写死具体名录。

### 4.2 厂商生态互认（Ecosystem）

**编号规则：** `R-E-*`。**状态四值：** `待启动` / `进行中` / `已完成` / `不适用`。任务类型：提交申请→技术对接→联调验证→提交材料→获取证书→归档。

#### 4.2.1 鲲鹏生态认证

| 编号 | 认证路径 | 子类 | 任务 | 前置条件 | 步骤 | 预期结果 | 关联适配测试项 | 关联用例ID | 状态 | 负责人 | 证据路径 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| R-E-001 | 厂商生态互认 | 鲲鹏生态 | 资质核验与目标确认 | 营业执照、软著、产品版本清单就绪 | 1. 核对鲲鹏认证（鲲鹏Compatible）受理条件；2. 确认申报产品与版本 | 明确认证主体与产品范围 | | | 待启动 | | |
| R-E-002 | 厂商生态互认 | 鲲鹏生态 | 提交认证申请 | R-E-001 完成 | 1. 注册鲲鹏生态平台账号；2. 提交兼容性认证申请 | 获得受理编号与对接人 | | | 待启动 | | |
| R-E-003 | 厂商生态互认 | 鲲鹏生态 | 技术对接与代码适配 | R-E-002 已受理 | 1. 对接鲲鹏工程师；2. 用毕昇JDK/鲲鹏DevKit完成编译打包 | 产物经鲲鹏工具链构建通过 | L2-001 | XL-C-004 | 待启动 | | |
| R-E-004 | 厂商生态互认 | 鲲鹏生态 | 联调验证 | R-E-003 完成 | 1. 在鲲鹏环境部署后端+前端；2. 执行关键适配测试项并留证 | 关键项通过，证据归档 | L1-001, L2-001, L4-011 | XL-C-004, XL-P-001 | 待启动 | | |
| R-E-005 | 厂商生态互认 | 鲲鹏生态 | 材料提交与证书获取 | R-E-004 通过 | 1. 提交测试报告与适配声明；2. 领取兼容性认证证书 | 获取证书并归档 | | | 待启动 | | |

#### 4.2.2 统信 UOS 认证

| 编号 | 认证路径 | 子类 | 任务 | 前置条件 | 步骤 | 预期结果 | 关联适配测试项 | 关联用例ID | 状态 | 负责人 | 证据路径 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| R-E-006 | 厂商生态互认 | 统信 UOS | 资质核验与目标确认 | 营业执照、软著、版本清单就绪 | 1. 核对 UOS 生态认证受理条件；2. 确认产品与版本 | 明确认证主体与产品范围 | | | 待启动 | | |
| R-E-007 | 厂商生态互认 | 统信 UOS | 提交认证申请 | R-E-006 完成 | 1. 注册统信生态平台；2. 提交适配认证申请 | 获得受理编号与对接人 | | | 待启动 | | |
| R-E-008 | 厂商生态互认 | 统信 UOS | 环境适配与部署验证 | R-E-007 已受理 | 1. 在 UOS（aarch64/x86_64）部署后端+前端；2. 验证启动与页面加载 | 双架构部署运行正常 | L1-001, L2-001, L2-004 | XL-C-004, XL-C-005 | 待启动 | | |
| R-E-009 | 厂商生态互认 | 统信 UOS | 兼容性联调验证 | R-E-008 完成 | 1. 执行 L1/L2/L5 关键测试项；2. 记录结果与证据 | 关键项通过 | L1-001, L1-002, L5-004 | XL-C-001, XL-C-020 | 待启动 | | |
| R-E-010 | 厂商生态互认 | 统信 UOS | 材料提交与证书获取 | R-E-009 通过 | 1. 提交测试报告与适配声明；2. 领取适配认证证书 | 获取证书并归档 | | | 待启动 | | |

#### 4.2.3 麒麟生态认证

| 编号 | 认证路径 | 子类 | 任务 | 前置条件 | 步骤 | 预期结果 | 关联适配测试项 | 关联用例ID | 状态 | 负责人 | 证据路径 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| R-E-011 | 厂商生态互认 | 麒麟生态 | 资质核验与目标确认 | 营业执照、软著、版本清单就绪 | 1. 核对麒麟软件生态认证受理条件；2. 确认产品与版本 | 明确认证主体与产品范围 | | | 待启动 | | |
| R-E-012 | 厂商生态互认 | 麒麟生态 | 提交认证申请 | R-E-011 完成 | 1. 注册麒麟生态平台；2. 提交适配认证申请 | 获得受理编号与对接人 | | | 待启动 | | |
| R-E-013 | 厂商生态互认 | 麒麟生态 | 环境适配与部署验证 | R-E-012 已受理 | 1. 在麒麟（银河V10/中标，aarch64/x86_64）部署后端+前端；2. 验证启动与页面 | 双架构部署运行正常 | L1-001, L2-001, L2-004 | XL-C-004, XL-C-005 | 待启动 | | |
| R-E-014 | 厂商生态互认 | 麒麟生态 | 兼容性联调验证 | R-E-013 完成 | 1. 执行 L1/L2/L5 关键项；2. 记录证据 | 关键项通过 | L1-001, L2-005, L5-004 | XL-C-006, XL-C-020 | 待启动 | | |
| R-E-015 | 厂商生态互认 | 麒麟生态 | 材料提交与证书获取 | R-E-014 通过 | 1. 提交测试报告与适配声明；2. 领取认证证书 | 获取证书并归档 | | | 待启动 | | |

#### 4.2.4 芯片厂商兼容认证（飞腾 / 海光 / 兆芯 / 申威）

| 编号 | 认证路径 | 子类 | 任务 | 前置条件 | 步骤 | 预期结果 | 关联适配测试项 | 关联用例ID | 状态 | 负责人 | 证据路径 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| R-E-016 | 厂商生态互认 | 芯片厂商 | 覆盖矩阵核对与目标确认 | 覆盖矩阵就绪 | 1. 对照 60 格矩阵核对目标芯片（飞腾/海光/兆芯/申威）；2. 确认申请范围 | 明确芯片覆盖范围 | L1-001 | XL-C-001 | 待启动 | | |
| R-E-017 | 厂商生态互认 | 芯片厂商 | 芯片环境部署验证 | 目标芯片主机就绪 | 1. 在各芯片主机部署后端+前端；2. 验证启动 | 各芯片环境运行正常 | L1-001, L1-002, L2-001 | XL-C-001, XL-C-004 | 待启动 | | |
| R-E-018 | 厂商生态互认 | 芯片厂商 | 芯片级联调验证 | R-E-017 完成 | 1. 执行 L1/L2 关键项与典型查询；2. 记录结果 | 关键项通过 | L1-001, L1-006, L4-011 | XL-C-003, XL-P-001 | 待启动 | | |
| R-E-019 | 厂商生态互认 | 芯片厂商 | 材料提交与证书获取 | R-E-018 通过 | 1. 提交测试报告；2. 领取兼容性认证 | 获取兼容证明 | | | 待启动 | | |
| R-E-020 | 厂商生态互认 | 芯片厂商 | 兼容证明归档与维护 | R-E-019 完成 | 1. 归档证书；2. 登记有效期与更新提醒 | 归档完整可检索 | | | 待启动 | | |

#### 4.2.5 国产库兼容互认（达梦 / 金仓 / GBase / OceanBase）

| 编号 | 认证路径 | 子类 | 任务 | 前置条件 | 步骤 | 预期结果 | 关联适配测试项 | 关联用例ID | 状态 | 负责人 | 证据路径 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| R-E-021 | 厂商生态互认 | 国产库互认 | 目标库核对与需求确认 | 覆盖矩阵就绪 | 1. 对照矩阵确认目标库（达梦/金仓/GBase/OceanBase）；2. 确认互认需求 | 明确互认范围 | L4-001, L4-004, L4-006, L4-007 | XL-C-013, XL-C-015, XL-C-016, XL-C-017 | 待启动 | | |
| R-E-022 | 厂商生态互认 | 国产库互认 | 互认流程沟通 | R-E-021 完成 | 1. 与各库厂商/社区联系；2. 确认互认流程与材料 | 明确各库互认路径 | | | 待启动 | | |
| R-E-023 | 厂商生态互认 | 国产库互认 | 兼容性验证 | 各库实例就绪 | 1. 执行 L4 全项测试；2. 记录结果与证据 | L4 项通过 | L4-001, L4-003, L4-004, L4-006, L4-007, L4-010, L4-011 | XL-C-013, XL-C-014, XL-C-015, XL-C-016, XL-C-017, XL-P-001 | 待启动 | | |
| R-E-024 | 厂商生态互认 | 国产库互认 | 互认材料提交 | R-E-023 通过 | 1. 提交测试报告与声明；2. 办理互认证明 | 获取互认证明 | | | 待启动 | | |
| R-E-025 | 厂商生态互认 | 国产库互认 | 互认证明归档 | R-E-024 完成 | 1. 归档各库互认证明；2. 登记有效期 | 归档完整 | | | 待启动 | | |

### 4.3 第三方测评（Third-party）

**编号规则：** `R-T-*`。**状态四值：** 同上。任务类型：报价咨询→环境准备→送测→报告获取→归档。

#### 4.3.1 赛宝实验室

| 编号 | 认证路径 | 子类 | 任务 | 前置条件 | 步骤 | 预期结果 | 关联适配测试项 | 关联用例ID | 状态 | 负责人 | 证据路径 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| R-T-001 | 第三方测评 | 赛宝 | 需求与报价咨询 | 产品与版本确定 | 1. 联系赛宝实验室；2. 明确测试范围（功能/性能/信创）与报价 | 拿到报价与排期 | | | 待启动 | | |
| R-T-002 | 第三方测评 | 赛宝 | 合同签订与样品准备 | R-T-001 报价确认 | 1. 签订合同；2. 准备送测样品（安装包/环境/账号） | 合同与样品就绪 | | | 待启动 | | |
| R-T-003 | 第三方测评 | 赛宝 | 送测与测试执行 | R-T-002 完成 | 1. 送测；2. 配合测评执行测试用例 | 测试记录与问题单 | L5-004, L5-009, L4-011 | XL-C-020, XL-C-022, XL-P-001 | 待启动 | | |
| R-T-004 | 第三方测评 | 赛宝 | 问题整改与复测 | R-T-003 问题单 | 1. 修复测评问题；2. 提交复测 | 问题闭环 | | | 待启动 | | |
| R-T-005 | 第三方测评 | 赛宝 | 报告获取与归档 | R-T-004 复测通过 | 1. 获取测评报告（CNAS/CMA）；2. 归档 | 报告归档 | | | 待启动 | | |

#### 4.3.2 软测中心 CSTC

| 编号 | 认证路径 | 子类 | 任务 | 前置条件 | 步骤 | 预期结果 | 关联适配测试项 | 关联用例ID | 状态 | 负责人 | 证据路径 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| R-T-006 | 第三方测评 | CSTC | 需求与报价咨询 | 产品与版本确定 | 1. 联系软测中心；2. 明确范围与报价 | 拿到报价与排期 | | | 待启动 | | |
| R-T-007 | 第三方测评 | CSTC | 合同与送测 | R-T-006 确认 | 1. 签订合同；2. 送测准备与提交 | 合同与样品就绪 | | | 待启动 | | |
| R-T-008 | 第三方测评 | CSTC | 测试执行与配合 | R-T-007 完成 | 1. 配合执行用例；2. 问题整改复测 | 测试通过 | L5-004, L4-011 | XL-C-020, XL-P-001 | 待启动 | | |
| R-T-009 | 第三方测评 | CSTC | 报告获取与归档 | R-T-008 通过 | 1. 获取报告；2. 归档 | 报告归档 | | | 待启动 | | |

#### 4.3.3 信通院 / 适配中心

| 编号 | 认证路径 | 子类 | 任务 | 前置条件 | 步骤 | 预期结果 | 关联适配测试项 | 关联用例ID | 状态 | 负责人 | 证据路径 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| R-T-010 | 第三方测评 | 信通院/适配中心 | 需求与报价咨询 | 产品与版本确定 | 1. 联系信通院/适配中心；2. 明确信创适配验证范围 | 拿到报价与排期 | | | 待启动 | | |
| R-T-011 | 第三方测评 | 信通院/适配中心 | 合同与送测 | R-T-010 确认 | 1. 签订合同；2. 在适配中心环境送测 | 送测完成 | | | 待启动 | | |
| R-T-012 | 第三方测评 | 信通院/适配中心 | 适配测试执行 | R-T-011 完成 | 1. 在信创环境配合执行用例；2. 整改复测 | 测试通过 | L1-001, L4-003, L5-004 | XL-C-001, XL-C-014, XL-C-020 | 待启动 | | |
| R-T-013 | 第三方测评 | 信通院/适配中心 | 报告获取与归档 | R-T-012 通过 | 1. 获取适配/测评报告；2. 归档 | 报告归档 | | | 待启动 | | |

#### 4.3.4 通用路径（多机构比选）

| 编号 | 认证路径 | 子类 | 任务 | 前置条件 | 步骤 | 预期结果 | 关联适配测试项 | 关联用例ID | 状态 | 负责人 | 证据路径 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| R-T-014 | 第三方测评 | 通用路径 | 机构名录调研与比选 | 无 | 1. 从官方渠道收集测评机构名单；2. 比选资质（CNAS/CMA）与排期 | 形成候选清单 | | | 待启动 | | |
| R-T-015 | 第三方测评 | 通用路径 | 报价与合同签订 | R-T-014 选定 | 1. 获取报价；2. 签订合同 | 合同签订 | | | 待启动 | | |
| R-T-016 | 第三方测评 | 通用路径 | 送测与测试执行 | R-T-015 完成 | 1. 送测；2. 配合执行用例 | 测试记录 | L5-004, L5-009 | XL-C-020, XL-C-022 | 待启动 | | |
| R-T-017 | 第三方测评 | 通用路径 | 整改与复测 | R-T-016 问题单 | 1. 修复问题；2. 复测 | 问题闭环 | | | 待启动 | | |
| R-T-018 | 第三方测评 | 通用路径 | 报告归档与复用 | R-T-017 通过 | 1. 归档报告；2. 作为招投标凭证复用 | 报告可用 | | | 待启动 | | |

### 4.4 名录申报（Directory）

**编号规则：** `R-D-*`。**状态四值：** 同上。任务类型：资质核验→材料申报→评审答辩→公示→领取。

| 编号 | 认证路径 | 子类 | 任务 | 前置条件 | 步骤 | 预期结果 | 关联适配测试项 | 关联用例ID | 状态 | 负责人 | 证据路径 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| R-D-001 | 名录申报 | 国家/省/市 | 政策与申报要求调研 | 无 | 1. 收集目标名录申报通知；2. 整理申报条件与窗口期 | 形成申报要求摘要 | | | 待启动 | | |
| R-D-002 | 名录申报 | 国家/省/市 | 企业资质核验与补齐 | R-D-001 完成 | 1. 核对工商/软著/测评报告等资质；2. 列出缺项并补齐 | 资质齐全 | | | 待启动 | | |
| R-D-003 | 名录申报 | 国家/省/市 | 申报材料编制 | R-D-002 完成 | 1. 按申报书模板编制；2. 内部评审 | 申报书完成 | | | 待启动 | | |
| R-D-004 | 名录申报 | 国家/省/市 | 在线申报提交 | R-D-003 完成 | 1. 平台注册并提交；2. 确认受理 | 申报受理 | | | 待启动 | | |
| R-D-005 | 名录申报 | 国家/省/市 | 评审/答辩/公示跟进 | R-D-004 受理 | 1. 配合评审答疑；2. 跟进公示 | 评审推进 | | | 待启动 | | |
| R-D-006 | 名录申报 | 国家/省/市 | 入选确认与归档 | R-D-005 公示 | 1. 确认入选名单；2. 归档公示文件 | 入选归档 | | | 待启动 | | |

### 4.5 安全合规（Security）

**编号规则：** `R-S-*`。**状态四值：** 同上。任务类型：等保（备案→定级→测评→整改）；密评（算法评估→密评→整改）；知识产权/国产化率（软著→材料）。

#### 4.5.1 等保 2.0（二级 / 三级）

| 编号 | 认证路径 | 子类 | 任务 | 前置条件 | 步骤 | 预期结果 | 关联适配测试项 | 关联用例ID | 状态 | 负责人 | 证据路径 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| R-S-001 | 安全合规 | 等保2.0 | 系统定级与备案 | 系统边界明确 | 1. 确定系统等级（二级/三级）；2. 向公安机关完成定级备案 | 取得备案证明 | | | 待启动 | | |
| R-S-002 | 安全合规 | 等保2.0 | 差距分析 | R-S-001 完成 | 1. 对照等保要求逐项自查（HTTPS/安全头/审计等）；2. 输出差距清单 | 差距清单，未实现项标注「待建设」 | L5-001, L5-008, L2-005 | XL-S-001, XL-S-004, XL-S-007, XL-S-008 | 待启动 | | |
| R-S-003 | 安全合规 | 等保2.0 | 安全整改 | R-S-002 差距清单 | 1. 补齐差距项（HTTPS/安全响应头/审计日志等，能力未实现项登记「待建设」）；2. 复测 | 差距项闭环，待建设项列明 | L5-001, L5-008 | XL-S-006, XL-S-007, XL-S-008 | 待启动 | | |
| R-S-004 | 安全合规 | 等保2.0 | 测评机构测评 | R-S-003 整改完成 | 1. 委托有资质测评机构；2. 现场/远程测评 | 测评记录与问题单 | | | 待启动 | | |
| R-S-005 | 安全合规 | 等保2.0 | 测评整改与复测 | R-S-004 问题单 | 1. 修复测评问题；2. 复测 | 问题闭环 | | | 待启动 | | |
| R-S-006 | 安全合规 | 等保2.0 | 报告与备案归档 | R-S-005 通过 | 1. 获取等级测评报告；2. 与备案证明一并归档 | 报告归档 | | | 待启动 | | |

#### 4.5.2 商密算法 / 密评

| 编号 | 认证路径 | 子类 | 任务 | 前置条件 | 步骤 | 预期结果 | 关联适配测试项 | 关联用例ID | 状态 | 负责人 | 证据路径 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| R-S-007 | 安全合规 | 商密/密评 | 商密算法需求评估 | 业务敏感度明确 | 1. 评估是否需要 SM2/SM3/SM4；2. 记录现状（当前无，待建设） | 评估结论，未实现项标注「待建设」 | L5-001 | XL-S-005 | 待启动 | | |
| R-S-008 | 安全合规 | 商密/密评 | 商密改造立项（待建设） | R-S-007 需要改造 | 1. 评估引入 BouncyCastle/国密算法改造；2. 立项排期 | 改造方案与排期 | | XL-S-005 | 待启动 | | |
| R-S-009 | 安全合规 | 商密/密评 | 密评机构选择与立项 | R-S-008 改造完成或豁免确认 | 1. 选择合规密评机构；2. 委托立项 | 委托确认 | | | 待启动 | | |
| R-S-010 | 安全合规 | 商密/密评 | 密评测试执行 | R-S-009 完成 | 1. 配合密评机构测试；2. 记录问题 | 密评记录 | L5-001 | XL-S-005, XL-S-006 | 待启动 | | |
| R-S-011 | 安全合规 | 商密/密评 | 整改与复测 | R-S-010 问题单 | 1. 修复问题；2. 复测 | 问题闭环 | | | 待启动 | | |
| R-S-012 | 安全合规 | 商密/密评 | 密评报告归档 | R-S-011 通过 | 1. 获取密评报告；2. 归档 | 报告归档 | | | 待启动 | | |

#### 4.5.3 知识产权 / 国产化率

| 编号 | 认证路径 | 子类 | 任务 | 前置条件 | 步骤 | 预期结果 | 关联适配测试项 | 关联用例ID | 状态 | 负责人 | 证据路径 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| R-S-013 | 安全合规 | 知识产权/国产化率 | 软著登记盘点与申请 | 产品版本确定 | 1. 盘点现有软著；2. 新版本登记申请 | 软著受理/证书 | L6-001 | XL-S-002 | 待启动 | | |
| R-S-014 | 安全合规 | 知识产权/国产化率 | 国产化率材料统计 | 依赖清单就绪 | 1. 依据 SBOM 统计国产组件占比；2. 输出统计表 | 国产化率统计表 | L6-001, L6-002 | XL-S-002 | 待启动 | | |
| R-S-015 | 安全合规 | 知识产权/国产化率 | 国产化适配声明编制 | 适配测试完成 | 1. 编制国产化适配声明；2. 对齐 L6-003 测试覆盖 | 声明定稿 | L6-003, L6-004 | XL-S-003 | 待启动 | | |
| R-S-016 | 安全合规 | 知识产权/国产化率 | 材料汇编与核对 | R-S-013~015 就绪 | 1. 汇编软著/声明/统计/测评报告；2. 核对一致性 | 材料包完整 | | | 待启动 | | |
| R-S-017 | 安全合规 | 知识产权/国产化率 | 申报提交 | R-S-016 完成 | 1. 提交知识产权/国产化率申报；2. 确认受理 | 申报受理 | | | 待启动 | | |
| R-S-018 | 安全合规 | 知识产权/国产化率 | 结果归档 | R-S-017 完成 | 1. 归档批复/证书；2. 登记有效期 | 归档完整 | | | 待启动 | | |

### 4.6 可填写模板

以下 4 个模板可直接复制填写；Excel 版见 `认证模板` sheet，与本文件同源。

#### 4.6.1 认证任务跟踪表

| 任务编号 | 认证路径 | 任务 | 状态 | 负责人 | 计划完成 | 实际完成 | 证据路径 | 备注 |
|---|---|---|---|---|---|---|---|---|
| R-E-001 | 厂商生态互认 | 资质核验与目标确认 | 待启动 | | | | | |
| R-T-001 | 第三方测评 | 需求与报价咨询 | 待启动 | | | | | |
| | | | | | | | | |

#### 4.6.2 适配测试报告摘要模板

**产品信息：** 产品名称 / 版本号 / 厂商 / 送测日期 / 测试环境

**覆盖矩阵摘要：** 已测格数 / 总格数（60）/ 通过率

| 层级 | 总项数 | 通过 | 未通过 | 未测 | 通过率 |
|---|---|---|---|---|---|
| L1 底座层 | 6 | | | | |
| L2 运行时层 | 8 | | | | |
| L3 中间件层 | 9 | | | | |
| L4 数据库层 | 12 | | | | |
| L5 应用层 | 12 | | | | |
| L6 合规层 | 4 | | | | |
| 合计 | 51 | | | | |

**结论：** 适配结论与遗留问题

#### 4.6.3 国产化适配声明自评表

| 项 | 自评填写 |
|---|---|
| 产品 | Super Business Artificial Intelligence |
| 版本 | |
| 芯片 | 鲲鹏 / 飞腾 / 海光 / 兆芯 |
| 操作系统 | 统信 UOS / 麒麟 / 中科方德 |
| JVM | 国产 JDK（Java 21） |
| 数据库 | 达梦 / 金仓 / GBase / OceanBase / MySQL |
| 浏览器 | 国产 Chromium 内核浏览器 |
| 国产化率自评 | |
| 声明语句 | 我方声明本产品已按清单完成国产化适配，声明覆盖与测试记录一致 |

#### 4.6.4 材料 CheckList

| 认证路径 | 需提交材料 | 是否具备 | 备注 |
|---|---|---|---|
| 厂商生态互认 | 适配测试报告 | ☐ | |
| 厂商生态互认 | 国产化适配声明 | ☐ | |
| 第三方测评 | 测评报告（CNAS/CMA） | ☐ | |
| 名录申报 | 营业执照 | ☐ | |
| 名录申报 | 软件著作权证书 | ☐ | |
| 安全合规 | 等保备案证明 | ☐ | |
| 安全合规 | 等级测评报告 | ☐ | |
| 安全合规 | 密评报告 | ☐ | |

## 五、填录说明

- 「四、信创认证要求」任务状态四值：`待启动` / `进行中` / `已完成` / `不适用`，与适配清单「通过/未通过/未测」相互独立
- 「是否通过」三值：`通过` / `未通过` / `未测`；未测时「实际结果」留空
```

- [x] **Step 2: 校验章节结构与编号**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence && python3 - <<'EOF'
import re
src = open('docs/信创适配测试清单.md', encoding='utf-8').read()
def between(s, a, b):
    i = s.index(a); j = s.index(b, i); return s[i:j]
heads = re.findall(r'^## (.+)$', src, re.M)
expect = ['一、覆盖矩阵（4 芯片 × 3 OS × 5 数据库 = 60 格）', '二、技术栈映射（预填，供各层引用）', '三、分层测试项清单', '四、信创认证要求', '五、填录说明']
assert all(h in heads for h in expect), heads
assert heads.index('四、信创认证要求') < heads.index('五、填录说明')
assert '### 4.1 认证路径总览' in src and '### 4.6 可填写模板' in src
assert len(re.findall(r'^### 4\.\d ', src, re.M)) == 6, re.findall(r'^### 4\.\d ', src, re.M)
task_md = between(src, '### 4.2 厂商生态互认（Ecosystem）', '### 4.6 可填写模板')
r_ids = re.findall(r'\| (R-[ETDS]-\d{3}) \|', task_md)
assert len(r_ids) == 67 and len(set(r_ids)) == 67, f'认证任务应 67 且唯一，实际 {len(r_ids)}/{len(set(r_ids))}'
for pf, n in [('R-E', 25), ('R-T', 18), ('R-D', 6), ('R-S', 18)]:
    assert sum(1 for x in r_ids if x.startswith(pf)) == n, f'{pf} 应 {n} 条'
layers_md = between(src, '## 三、', '## 四、')
l_rows = re.findall(r'\| (L\d-\d{3}) \|', layers_md)
assert len(l_rows) == 51 and len(set(l_rows)) == 51, f'分层测试项仍应 51，实际 {len(l_rows)}'
cells = sum(1 for b in src.split('### 矩阵')[1:] for line in b.splitlines()
            for v in [c.strip() for c in line.strip().strip('|').split('|')] if v in ('已测', '规划', '不适用'))
assert cells == 60, f'矩阵格数仍应 60，实际 {cells}'
print('OK: 章节 5 | 4.x 子节 6 | 认证任务', len(r_ids), '| 分层 51 | 矩阵 60')
EOF
```
Expected: 末行 `OK: 章节 5 | 4.x 子节 6 | 认证任务 67 | 分层 51 | 矩阵 60`，0 退出码

---

### Task 2: 扩展 JSON 用例库 `docs/xinchuang-test-cases.json`

**Files:**
- Modify: `docs/xinchuang-test-cases.json`

**Interfaces:**
- Consumes: 无（本任务只改 JSON）
- Produces: 33 条用例（原 28 条 ID/category 不变 + 新增 `XL-S-004`~`XL-S-008`），供 Task 1 的 `关联用例ID` 引用与 Task 3 脚本读取

- [x] **Step 1: 追加认证专用用例**

用编辑工具在 `docs/xinchuang-test-cases.json` 中，把最后一个用例对象结尾（当前文件第 36 行）后的 `}\n  ]\n}` 替换为「新增 5 个用例对象 + 原结尾」。即：把

```
    { "id": "XL-S-003", "layer": "L6", "category": "S", "title": "国产化声明与代码溯源", "preconditions": "适配完成、源码就绪", "steps": ["编写适配声明", "标注自研/第三方组件来源"], "expected": "声明与测试覆盖一致，边界清晰" }
  ]
}
```

替换为：

```
    { "id": "XL-S-003", "layer": "L6", "category": "S", "title": "国产化声明与代码溯源", "preconditions": "适配完成、源码就绪", "steps": ["编写适配声明", "标注自研/第三方组件来源"], "expected": "声明与测试覆盖一致，边界清晰" },
    { "id": "XL-S-004", "layer": "L6", "category": "S", "title": "HTTPS 传输加密（TLS）", "preconditions": "后端具备 HTTPS 能力（当前待建设，application.yml 无 server.ssl）", "steps": ["配置 server.ssl 证书", "使用 https:// 访问并验证 TLS 握手"], "expected": "HTTPS 可访问且 TLS 握手成功（待建设，当前不满足）" },
    { "id": "XL-S-005", "layer": "L6", "category": "S", "title": "商密算法支持（SM2/SM3/SM4）", "preconditions": "引入 BouncyCastle/国密实现（当前待建设，无相关依赖）", "steps": ["生成 SM2 密钥对", "SM3 摘要与 SM4 加解密"], "expected": "商密算法可用（待建设，当前不满足）" },
    { "id": "XL-S-006", "layer": "L6", "category": "S", "title": "密码存储强度（BCrypt 加盐哈希）", "preconditions": "后端 AuthService 使用 BCrypt", "steps": ["注册账号观察密码摘要", "验证非明文存储且带盐"], "expected": "密码以 BCrypt 加盐哈希存储（已具备）" },
    { "id": "XL-S-007", "layer": "L6", "category": "S", "title": "安全响应头与 CSP", "preconditions": "后端可配置安全响应头（当前待建设）", "steps": ["检查 X-Frame-Options/CSP 等响应头", "验证安全会话属性"], "expected": "安全响应头与 CSP 生效（待建设，当前不满足）" },
    { "id": "XL-S-008", "layer": "L6", "category": "S", "title": "审计日志与操作留痕（等保要求）", "preconditions": "审计日志能力评估（当前待评估）", "steps": ["执行登录/建模/导出等关键操作", "核对审计日志记录"], "expected": "关键操作留痕可查（待评估）" }
  ]
}
```

- [x] **Step 2: 校验 JSON 合法 + 33 条 + ID 唯一 + 引用可解析**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence && python3 - <<'EOF'
import json, re
cases = json.load(open('docs/xinchuang-test-cases.json'))['cases']
ids = {c['id'] for c in cases}
assert len(ids) == len(cases) == 33, f'用例应 33 条且 ID 唯一，实际 {len(cases)}/{len(ids)}'
for c in cases:
    assert all(k in c for k in ('id', 'layer', 'category', 'title', 'preconditions', 'steps', 'expected')), c['id']
new = {c['id'] for c in cases if c['id'].startswith('XL-S-004') or c['id'] in ('XL-S-004','XL-S-005','XL-S-006','XL-S-007','XL-S-008')}
assert new == {'XL-S-004', 'XL-S-005', 'XL-S-006', 'XL-S-007', 'XL-S-008'}, new
assert all(c['category'] == 'S' for c in cases if c['id'] in new)
src = open('docs/信创适配测试清单.md', encoding='utf-8').read()
cert = src.split('## 四、')[1]
refs = set()
for m in re.finditer(r'\| (XL-\w-\d{3}(?:, ?XL-\w-\d{3})*) \|', cert):
    refs.update(x.strip() for x in m.group(1).split(','))
missing = refs - ids
assert not missing, f'认证引用但用例库缺失: {missing}'
assert {'XL-S-004', 'XL-S-005', 'XL-S-006', 'XL-S-007', 'XL-S-008'} <= ids, '新增用例缺失'
print('OK: 用例', len(cases), '| 新增 5 条引用齐全 | 缺失', missing or '无')
EOF
```
Expected: 末行 `OK: 用例 33 | 新增 5 条引用齐全 | 缺失 无`，0 退出码

---

### Task 3: 扩展 Excel 生成脚本并重生成 `docs/信创适配测试清单.xlsx`

**Files:**
- Create: `/tmp/gen_xinchuang_xlsx.py`（覆盖旧版，不入库）
- Regenerate: `docs/信创适配测试清单.xlsx`

**Interfaces:**
- Consumes: `docs/信创适配测试清单.md`（Task 1，正则解析 `#### 4.x` 认证任务表与 `#### 4.6.x` 模板表）+ `docs/xinchuang-test-cases.json`（Task 2）
- Produces: 五个 Sheet——`覆盖矩阵`（不变）、`分层清单`（51 条目 + H 列状态下拉，不变）、`统计`（6 层通过率 + 合计 + 新增认证路径完成度块）、`认证任务`（67 条 R-* 条目 + J 列状态下拉）、`认证模板`（4 个模板表）

- [x] **Step 1: 写生成脚本 `/tmp/gen_xinchuang_xlsx.py`**

Write 完整内容到 `/tmp/gen_xinchuang_xlsx.py`（覆盖旧文件，含新增 3 段逻辑：认证任务 sheet、认证模板 sheet、统计认证路径完成度块）：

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
CERT_HEAD = ['编号', '认证路径', '子类', '任务', '前置条件', '步骤', '预期结果', '关联适配测试项', '关联用例ID', '状态', '负责人', '证据路径']
CERT_WIDTHS = [10, 11, 15, 26, 24, 42, 32, 26, 20, 10, 10, 18]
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
            if j in (1, 11):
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
cert_hdr = rr + 2
ws3.cell(cert_hdr, 1, '认证路径完成度（认证任务 sheet，J 列状态）').font = Font(bold=True, size=11)
for j, h in enumerate(['认证路径', '任务总数', '待启动', '进行中', '已完成', '不适用'], 1):
    c = ws3.cell(cert_hdr + 1, j, h)
    c.fill, c.font, c.border, c.alignment = HDR_FILL, HDR_FONT, THIN, CENTER
paths = ['厂商生态互认', '第三方测评', '名录申报', '安全合规']
for i, path in enumerate(paths):
    p0 = cert_hdr + 2 + i
    ws3.cell(p0, 1, path)
    ws3.cell(p0, 2).value = f'=COUNTIF(认证任务!B:B,"{path}")'
    for j, st in enumerate(['待启动', '进行中', '已完成', '不适用'], 3):
        ws3.cell(p0, j).value = f'=COUNTIFS(认证任务!B:B,"{path}",认证任务!J:J,"{st}")'
    for j in range(1, 7):
        ws3.cell(p0, j).border = THIN
pt = cert_hdr + 6
ws3.cell(pt, 1, '合计').font = Font(bold=True)
for j, col in zip(range(2, 7), 'BCDEF'):
    ws3.cell(pt, j).value = f'=SUM({col}{cert_hdr+2}:{col}{cert_hdr+5})'
for j in range(1, 7):
    ws3.cell(pt, j).font = Font(bold=True)
    ws3.cell(pt, j).border = THIN
for col, w in zip('ABCDEF', [14, 8, 8, 8, 8, 8]):
    ws3.column_dimensions[col].width = w

# ---------- Sheet4 认证任务 ----------
ws4 = wb.create_sheet('认证任务')
for j, (h, w) in enumerate(zip(CERT_HEAD, CERT_WIDTHS), 1):
    c = ws4.cell(1, j, h)
    c.fill, c.font, c.alignment, c.border = HDR_FILL, HDR_FONT, CENTER, THIN
    ws4.column_dimensions[chr(64 + j)].width = w

cert_sections = re.findall(r'(?:#### )?(4\.[0-9.]+ [^\n]+)\n+(?:[^\n#|]*\n)*?\| 编号[^\n]*\n((?:\|[^\n]*\n)+)', md, re.S)
r = 2
for title, body in cert_sections:
    ws4.cell(r, 1, title).font = Font(bold=True, size=11)
    r += 1
    for line in body.strip().splitlines():
        cells = [x.strip() for x in line.strip().strip('|').split('|')]
        if len(cells) != len(CERT_HEAD) or set(cells) == {'---'}:
            continue
        for j, v in enumerate(cells, 1):
            c = ws4.cell(r, j, v)
            c.alignment = CENTER if j in (1, 10) else LEFT
            c.border = THIN
            if j in (1, 8, 9):
                c.font = Font(name='Consolas', size=10)
        r += 1
    r += 1

dv2 = DataValidation(type='list', formula1='"待启动,进行中,已完成,不适用"', allow_blank=True)
dv2.error, dv2.errorTitle = '请输入：待启动 / 进行中 / 已完成 / 不适用', '取值受限'
dv2.showErrorMessage = True
ws4.add_data_validation(dv2)
dv2.add(f'J2:J{r}')
ws4.freeze_panes = 'A2'

# ---------- Sheet5 认证模板 ----------
ws5 = wb.create_sheet('认证模板')
ws5['A1'] = '认证材料模板（与 MD 4.6 同源）'
ws5['A1'].font = Font(bold=True, size=12)
templates = re.findall(r'#### (4\.6\.\d [^\n]+)\n(.*?)(?=\n#{1,4} |\Z)', md, re.S)
tr = 3
for title, body in templates:
    ws5.cell(tr, 1, title).font = Font(bold=True, size=11)
    tr += 1
    for line in body.strip().splitlines():
        line = line.strip()
        if not line or set([x.strip() for x in line.strip('|').split('|')]) == {'---'}:
            continue
        if line.startswith('|'):
            cells = [x.strip() for x in line.strip('|').split('|')]
            for j, v in enumerate(cells, 1):
                c = ws5.cell(tr, j, v)
                c.border = THIN
                c.alignment = LEFT
            tr += 1
        else:
            ws5.cell(tr, 1, line).font = Font(size=9, color='808080')
            tr += 1
    tr += 1
for col, w in zip('ABCDEFGHIJKL', [16, 22, 22, 22, 18, 18, 18, 18, 18, 10, 10, 18]):
    ws5.column_dimensions[col].width = w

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
assert wb.sheetnames == ['覆盖矩阵', '分层清单', '统计', '认证任务', '认证模板'], wb.sheetnames
ws2 = wb['分层清单']
rows = [r for r in ws2.values if r and r[0] and str(r[0]).startswith('L') and '-' in str(r[0])]
assert len(rows) == 51, f'分层条目 {len(rows)} 应 51'
sq2 = str(ws2.data_validations.dataValidation[0].sqref)
assert 'H' in sq2, f'分层下拉应作用于 H 列，实际 {sq2}'
ws4 = wb['认证任务']
cert = [r for r in ws4.values if r and r[0] and str(r[0]).startswith('R') and '-' in str(r[0])]
assert len(cert) == 67, f'认证任务 {len(cert)} 应 67'
sqs = [str(d.sqref) for d in ws4.data_validations.dataValidation]
assert any('J' in s for s in sqs), f'认证状态下拉应作用于 J 列，实际 {sqs}'
ws3 = wb['统计']
allvals = [str(v) for row in ws3.values for v in row if v]
assert any('认证路径完成度' in v for v in allvals), '统计缺认证路径完成度块'
assert any('厂商生态互认' in v for v in allvals), '统计缺认证路径行'
ws5 = wb['认证模板']
titles = [str(v) for row in ws5.values for v in row if v and str(v).startswith('4.6.')]
assert len(titles) == 4, f'模板应 4 个，实际 {titles}'
noise4 = [r[0].row for r in ws4.iter_rows() if r[0].value and str(r[0].value).strip() == '---']
noise5 = [r[0].row for r in ws5.iter_rows() if r[0].value and str(r[0].value).strip() == '---']
assert not noise4, f'认证任务 sheet 含分隔噪音行: {noise4}'
assert not noise5, f'认证模板 sheet 含分隔噪音行: {noise5}'
leak = [str(c.value) for row in ws5.iter_rows() for c in row if c.value and str(c.value).startswith('## 五')]
assert not leak, f'认证模板 sheet 泄漏章节内容: {leak}'
print('OK: sheets', wb.sheetnames, '| 分层', len(rows), '| 认证任务', len(cert), '| 模板', len(titles))
EOF
```
Expected: `OK: sheets ['覆盖矩阵', '分层清单', '统计', '认证任务', '认证模板'] | 分层 51 | 认证任务 67 | 模板 4`，0 退出码

---

### Task 4: 全量一致性校验（三源 + 认证扩展）

**Files:**
- 无新增文件（只读校验三份交付物）

**Interfaces:**
- Consumes: `docs/信创适配测试清单.md`（Task 1）、`docs/xinchuang-test-cases.json`（Task 2）、`docs/信创适配测试清单.xlsx`（Task 3）

- [x] **Step 1: 扩展三源一致性校验**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence && python3 - <<'EOF'
import json, re
import openpyxl

md = open('docs/信创适配测试清单.md', encoding='utf-8').read()
cases = json.load(open('docs/xinchuang-test-cases.json'))['cases']
case_ids = {c['id'] for c in cases}
wb = openpyxl.load_workbook('docs/信创适配测试清单.xlsx')

def between(src, start, end):
    i = src.index(start)
    j = src.index(end, i)
    return src[i:j]

layers_md = between(md, '## 三、', '## 四、')
cert_md = between(md, '## 四、', '## 五、')
task_md = between(cert_md, '### 4.2 厂商生态互认（Ecosystem）', '### 4.6 可填写模板')

# 1. 矩阵 60 格
cells = 0
for b in md.split('### 矩阵')[1:]:
    for line in b.splitlines():
        vals = [c.strip() for c in line.strip().strip('|').split('|')]
        cells += sum(1 for v in vals if v in ('已测', '规划', '不适用'))
assert cells == 60, f'矩阵格数 {cells} != 60'

# 2. 分层条目 51（仅「三」章）
md_rows = re.findall(r'\| (L\d-\d{3}) \|', layers_md)
assert len(md_rows) == 51 and len(set(md_rows)) == 51, f'分层 {len(md_rows)}'

# 3. 认证任务 67 且唯一（仅 4.2-4.5 任务区）
r_ids = re.findall(r'\| (R-[ETDS]-\d{3}) \|', task_md)
assert len(r_ids) == 67 and len(set(r_ids)) == 67, f'认证任务 {len(r_ids)}/{len(set(r_ids))}'

# 4. 认证任务引用全部可解析（L-* 在分层内、XL-* 在用例库内）
r_refs_L, r_refs_XL = set(), set()
for line in task_md.splitlines():
    cells = [c.strip() for c in line.strip().strip('|').split('|')]
    if len(cells) == 12 and re.match(r'R-[ETDS]-\d{3}$', cells[0]):
        r_refs_L.update(x.strip() for x in cells[7].split(',') if x.strip())
        r_refs_XL.update(x.strip() for x in cells[8].split(',') if x.strip())
assert r_refs_L <= set(md_rows), f'认证引用缺失适配项: {r_refs_L - set(md_rows)}'
assert r_refs_XL <= case_ids, f'认证引用缺失用例: {r_refs_XL - case_ids}'

# 5. 用例库 33 条，全部被引用且引用全部存在
assert len(case_ids) == 33, f'用例 {len(case_ids)} != 33'
all_refs = set()
for m in re.finditer(r'\| (XL-\w-\d{3}(?:, ?XL-\w-\d{3})*) \|', layers_md + cert_md):
    all_refs.update(x.strip() for x in m.group(1).split(','))
missing = all_refs - case_ids
unused = case_ids - all_refs
assert not missing and not unused, f'缺失 {missing} 未引用 {unused}'

# 6. Excel 与 MD 一致
xl = wb['分层清单']
xl_rows = [r[0] for r in xl.values if r and r[0] and str(r[0]).startswith('L') and '-' in str(r[0])]
assert set(xl_rows) == set(md_rows), f'Excel 分层与 MD 不一致: {set(md_rows) ^ set(xl_rows)}'
xl_refs = {r[10] for r in xl.values if r and r[0] and str(r[0]).startswith('L') and '-' in str(r[0])}
assert xl_refs <= case_ids, f'Excel 引用缺失: {xl_refs - case_ids}'
ws4 = wb['认证任务']
cert_rows = [r[0] for r in ws4.values if r and r[0] and str(r[0]).startswith('R') and '-' in str(r[0])]
assert len(cert_rows) == 67 and set(cert_rows) == set(r_ids), 'Excel 认证任务与 MD 不一致'
assert any('J' in str(d.sqref) for d in ws4.data_validations.dataValidation), '认证任务缺 J 列状态下拉'

print('OK: 矩阵 60 | MD 51 项 | 认证任务 67 | 用例 33 | 引用全部可解析且无孤儿 | Excel==MD')
EOF
```
Expected: 末行 `OK: 矩阵 60 | MD 51 项 | 认证任务 67 | 用例 33 | 引用全部可解析且无孤儿 | Excel==MD`，0 退出码

---

### Task 5: 记录进度

**Files:**
- Modify: `.superpowers/sdd/progress.md`

**Interfaces:**
- Consumes: Task 1-4 完成后的交付物
- Produces: 追加认证要求实施记录，说明 4 个交付物变更点与校验结论

- [x] **Step 1: 追加实施记录**

在 `.superpowers/sdd/progress.md` 末尾追加一段「信创认证要求实施」记录，内容要点：
- 交付物变更：MD 新增「四、信创认证要求」（4.1 总览 + 4.2-4.5 认证任务 67 条 + 4.6 四模板），原「四、填录说明」顺延为「五」；JSON 新增 XL-S-004~008 共 33 条；Excel 新增 `认证任务`/`认证模板` sheet + `统计` 认证路径完成度块
- 校验结论：矩阵 60、分层 51、认证任务 67、用例 33，三源一致、引用无孤儿、编号唯一
- 待建设项如实标注：HTTPS / SM2·3·4 / 安全响应头·CSP（代码缺口留待产品计划），XL-S-006 BCrypt 已具备

- [x] **Step 2: 最终冒烟（回归不变量）**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence && python3 - <<'EOF'
import json, re, openpyxl
md = open('docs/信创适配测试清单.md', encoding='utf-8').read()
def between(s, a, b):
    i = s.index(a); j = s.index(b, i); return s[i:j]
assert '## 四、信创认证要求' in md and '## 五、填录说明' in md
task_md = between(md, '### 4.2 厂商生态互认（Ecosystem）', '### 4.6 可填写模板')
assert len(re.findall(r'\| (R-[ETDS]-\d{3}) \|', task_md)) == 67
assert len(json.load(open('docs/xinchuang-test-cases.json'))['cases']) == 33
wb = openpyxl.load_workbook('docs/信创适配测试清单.xlsx')
assert wb.sheetnames == ['覆盖矩阵', '分层清单', '统计', '认证任务', '认证模板']
print('OK: 冒烟通过 — MD 章节/JSON 33 用例/Excel 5 sheets 齐全')
EOF
```
Expected: 末行 `OK: 冒烟通过 — MD 章节/JSON 33 用例/Excel 5 sheets 齐全`，0 退出码
