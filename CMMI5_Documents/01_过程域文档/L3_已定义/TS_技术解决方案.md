# TS 技术解决方案（Technical Solution）

| 属性 | 内容 |
|------|------|
| **文档编号** | SBAI-TS-001 |
| **版本** | 3.0 |
| **日期** | 2026-07-27 |
| **作者** | Super Business Artificial Intelligence Team |
| **状态** | Approved |
| **CMMI等级** | Level 3（已定义） |
| **参考标准** | CMMI-DEV v3.0 |

---

## 1 目的

本文档定义了 SBAI 项目技术解决方案过程域的标准化实践。旨在建立系统化的技术方案设计、选型决策和实现流程，确保SBAI商业智能分析平台的架构能够满足需求开发阶段定义的所有功能和非功能需求，并为产品集成和验证提供技术基础。

---

## 2 范围

本过程域覆盖以下活动：

- 技术方案的设计与评估
- 技术选型决策（Trade Study）
- 系统架构设计
- 数据采集与分析技术方案
- 输出格式与展示技术方案
- 技术风险评估与缓解
- 设计文档的编写与评审

---

## 3 术语与缩写

| 术语 | 说明 |
|------|------|
| API | Application Programming Interface，应用程序接口 |
| ETL | Extract-Transform-Load，数据抽取转换加载 |
| NLQ | Natural Language Query，自然语言查询 |
| REST | Representational State Transfer，表述性状态转移 |
| YAML | YAML Ain't Markup Language，数据序列化格式 |
| CSV | Comma-Separated Values，逗号分隔值文件 |
| MD | Markdown，轻量标记语言 |

---

## 4 具体实践

### 4.1 选择技术解决方案（SP 2.1）

#### 4.1.1 技术选型决策流程

```
需求分析 → 候选方案识别 → 评估准则确定 → 方案评估 → 决策 → 文档化
```

#### 4.1.2 对比分析系统技术架构方案评估

| 评估维度 | 权重 | 方案A：纯Markdown+CSV | 方案B：Web应用 | 方案C：混合方案 |
|---------|------|---------------------|---------------|----------------|
| 开发成本 | 25% | 9 | 4 | 7 |
| 维护成本 | 20% | 9 | 5 | 7 |
| 可扩展性 | 20% | 6 | 9 | 8 |
| 用户友好性 | 15% | 5 | 9 | 7 |
| 协作能力 | 10% | 6 | 8 | 8 |
| 版本控制 | 10% | 9 | 6 | 8 |
| **加权总分** | **100%** | **7.55** | **6.45** | **7.55** |

**决策：** 采用方案 C（混合方案），以 Markdown/CSV 作为核心数据格式，辅以轻量级 Web 展示层。

理由：
1. Markdown 天然适合版本控制和 Git 协作
2. CSV 格式保证数据可移植性和程序化处理
3. Web 展示层提升非技术用户的查阅体验
4. 混合方案在成本和功能间取得最佳平衡

### 4.2 开发技术解决方案（SP 2.2）

#### 4.2.1 系统整体架构

```
┌─────────────────────────────────────────────────────┐
│                    展示层 (Presentation)              │
│  ┌──────────┐  ┌──────────┐  ┌──────────────────┐   │
│  │ Markdown │  │ CSV 数据  │  │ Web 可视化报告   │   │
│  │ 报告文档  │  │ 分析文件  │  │ (静态 HTML)     │   │
│  └──────────┘  └──────────┘  └──────────────────┘   │
├─────────────────────────────────────────────────────┤
│                    分析层 (Analysis)                  │
│  ┌──────────┐  ┌──────────┐  ┌──────────────────┐   │
│  │ 维度分析  │  │ 评分计算  │  │ 对比矩阵生成    │   │
│  │ 引擎     │  │ 引擎     │  │ 引擎            │   │
│  └──────────┘  └──────────┘  └──────────────────┘   │
├─────────────────────────────────────────────────────┤
│                    数据层 (Data)                     │
│  ┌──────────┐  ┌──────────┐  ┌──────────────────┐   │
│  │ 数据采集  │  │ 数据清洗  │  │ 数据标准化       │   │
│  │ 模块     │  │ 模块     │  │ 模块            │   │
│  └──────────┘  └──────────┘  └──────────────────┘   │
├─────────────────────────────────────────────────────┤
│                    存储层 (Storage)                  │
│  ┌──────────────────┐  ┌──────────────────────┐     │
│  │ 结构化数据存储    │  │ 文档资产存储          │     │
│  │ (JSON/YAML/CSV)  │  │ (Markdown/PDF)       │     │
│  └──────────────────┘  └──────────────────────┘     │
└─────────────────────────────────────────────────────┘
```

#### 4.2.2 数据采集架构设计

**采集策略矩阵：**

| 数据源类型 | 采集方式 | 频率 | 存储格式 | 负责模块 |
|-----------|---------|------|---------|---------|
| 官方文档 | Web 爬虫 + 人工审核 | 月度 | JSON | collector_official |
| GitHub 数据 | GitHub API | 周度 | JSON | collector_github |
| 行业报告 | 人工收集 | 季度 | PDF → Markdown | collector_reports |
| 用户评价 | 平台 API | 月度 | JSON | collector_reviews |
| 定价信息 | 人工采集 + 验证 | 月度 | YAML | collector_pricing |
| 实测数据 | 自动化测试脚本 | 按需 | CSV | collector_benchmark |

**数据采集流程：**

```
1. 任务调度 → 触发采集任务
2. 数据获取 → 从目标源抓取原始数据
3. 数据解析 → 结构化提取关键字段
4. 数据清洗 → 去重、补缺、格式化
5. 数据校验 → 字段完整性和一致性检查
6. 数据存储 → 写入结构化数据文件
7. 采集日志 → 记录执行结果和异常
```

#### 4.2.3 分析方法论设计

**评分计算引擎规格：**

输入：
- 产品数据文件（JSON 格式，每产品一个文件）
- 评分权重配置文件（YAML 格式）
- 评分标准定义文件（Markdown 格式）

处理流程：

```python
# 伪代码：评分计算核心逻辑
def calculate_score(product_data, weight_config):
    dimension_scores = {}
    
    for dimension in weight_config.dimensions:
        sub_scores = []
        for sub_dim in dimension.sub_dimensions:
            raw_value = product_data.get(sub_dim.field)
            normalized = normalize(raw_value, sub_dim.scale)
            weighted = normalized * sub_dim.weight
            sub_scores.append(weighted)
        
        dimension_scores[dimension.name] = sum(sub_scores) * dimension.weight
    
    total_score = sum(dimension_scores.values())
    return total_score, dimension_scores
```

输出：
- 总加权评分（0-10 分）
- 各维度分项评分
- 评分明细和计算过程记录

#### 4.2.4 输出格式设计

**Markdown 报告结构规范：**

```
# [产品名称] BI 工具对比分析报告
## 1. 产品概览
   - 基本信息表
   - 一句话总结
## 2. 评分总览
   - 雷达图数据（可用于生成可视化）
   - 总分及排名
## 3. 维度详细分析
   ### 3.1 部署方式
   ### 3.2 数据连接
   ### 3.3 可视化能力
   ### 3.4 AI/智能分析
   ### 3.5 企业特性
   ### 3.6 定价与成本
   ### 3.7 集成与生态
## 4. 优劣势分析
   - 核心优势（Top 3）
   - 主要不足（Top 3）
   - 适用场景
## 5. 数据来源与说明
## 6. 更新日志
```

**CSV 数据文件规范：**

```csv
product_name,dimension,sub_dimension,score,weight,source,update_date,notes
Power BI,部署方式,支持平台,8,0.25,官方文档,2026-07-27,支持Windows/Web/Mobile
```

### 4.3 设计集成（SP 2.3）

#### 4.3.1 模块间接口定义

| 接口编号 | 源模块 | 目标模块 | 数据格式 | 协议 |
|---------|--------|---------|---------|------|
| IF-001 | collector_official | storage_raw | JSON | 文件系统 |
| IF-002 | collector_github | storage_raw | JSON | 文件系统 |
| IF-003 | storage_raw | processor_clean | JSON | 文件系统 |
| IF-004 | processor_clean | storage_clean | JSON | 文件系统 |
| IF-005 | storage_clean | analyzer_score | JSON | 文件系统 |
| IF-006 | analyzer_score | storage_result | JSON/CSV | 文件系统 |
| IF-007 | storage_result | reporter_md | Markdown | 文件系统 |
| IF-008 | storage_result | reporter_csv | CSV | 文件系统 |
| IF-009 | storage_result | reporter_web | HTML | 文件系统 |

#### 4.3.2 数据流转规范

```
原始数据 (Raw) → 清洗数据 (Clean) → 标准数据 (Standard) → 分析结果 (Result) → 报告产出 (Output)
```

每个阶段的数据文件命名规则：

```
{产品简称}_{数据类型}_{版本}_{日期}.{扩展名}
例：powerbi_features_v1_20260727.json
例：tableau_scorecard_v2_20260801.csv
```

### 4.4 实现技术解决方案（SP 2.4）

#### 4.4.1 技术栈选择

| 层次 | 技术选择 | 选型理由 |
|------|---------|---------|
| 数据采集 | Python (requests, BeautifulSoup, Playwright) | 生态丰富，爬虫库成熟 |
| 数据处理 | Python (pandas, numpy) | 数据分析行业标准 |
| 数据存储 | Git 仓库 + JSON/YAML/CSV 文件 | 版本控制，透明可审计 |
| 报告生成 | Markdown + Jinja2 模板 | 灵活可定制，易于版本管理 |
| 可视化 | Chart.js + ECharts（静态 HTML） | 轻量级，无需服务端 |
| Web 展示 | 静态站点生成器 (Hugo/MkDocs) | 简单部署，零运维 |
| 版本控制 | Git + GitHub | 协作开发，变更追踪 |
| 质量保证 | Python (pytest, mypy, ruff) | 自动化测试和代码质量 |

#### 4.4.2 关键技术决策记录

**决策 1：数据存储方案**

| 方案 | 优势 | 劣势 | 风险 |
|------|------|------|------|
| 关系型数据库 | 查询灵活，支持复杂关联 | 需要额外运维，版本控制困难 | 中 |
| Git + 文件 | 版本控制天然支持，透明 | 大数据量性能差 | 低 |
| NoSQL | 灵活 schema | 团队学习成本高 | 中高 |

**决策：** 采用 Git + 文件方案，理由是项目数据量可控（10 产品 × 7 维度），版本控制和可审计性是核心需求。

**决策 2：报告生成方式**

| 方案 | 优势 | 劣势 | 风险 |
|------|------|------|------|
| 手动编写 | 灵活 | 效率低，易出错，不一致 | 高 |
| 模板自动生成 | 一致性好，效率高 | 初始开发成本 | 中 |
| 专业排版工具 | 输出精美 | 学习曲线陡 | 中 |

**决策：** 采用模板自动生成方案，通过 Jinja2 模板引擎从结构化数据生成 Markdown 报告。

#### 4.4.3 开发环境规格

| 组件 | 最低配置 | 推荐配置 |
|------|---------|---------|
| 操作系统 | macOS 12+ / Ubuntu 20.04+ | macOS 14+ / Ubuntu 22.04+ |
| Python | 3.10+ | 3.12+ |
| Node.js | 18+ (Web 展示层) | 20 LTS |
| Git | 2.30+ | 最新稳定版 |
| 内存 | 8 GB | 16 GB |
| 磁盘空间 | 20 GB 可用 | 50 GB SSD |

### 4.5 技术风险评估（SP 2.5）

| 风险编号 | 风险描述 | 影响 | 概率 | 风险等级 | 缓解措施 |
|---------|---------|------|------|---------|---------|
| TR-001 | 官方文档结构变更导致爬虫失效 | 数据采集中断 | 中 | 中 | 模块化爬虫设计，快速修复 |
| TR-002 | 产品版本更新导致数据过期 | 报告准确性下降 | 高 | 高 | 建立版本追踪机制，定期更新 |
| TR-003 | 评分标准主观性引发争议 | 报告可信度下降 | 中 | 中 | 增加客观数据比例，多源验证 |
| TR-004 | 数据采集被目标站点封禁 | 数据获取受阻 | 低 | 中 | 合理控制采集频率，遵守 robots.txt |
| TR-005 | 团队技术栈不熟悉 | 开发效率降低 | 低 | 低 | 提供培训，选择团队熟悉的技术 |

---

## 6 SBAI平台数据源数据采集技术方案

### 6.1 SBAI平台核心数据源采集策略

#### 6.1.1 开源工具采集方案（Apache Superset、DataEase）

| 采集维度 | 采集方法 | 技术实现 | 数据源 | 采集频率 |
|---------|---------|---------|--------|---------|
| GitHub 社区数据 | GitHub API v4 (GraphQL) | Python + requests | github.com/api | 周度 |
| 官方文档功能清单 | Web 爬虫 + 人工审核 | Playwright + BeautifulSoup | 官方文档站 | 月度 |
| Docker 镜像信息 | Docker Hub API | Python + dockerhub-api | hub.docker.com | 月度 |
| 社区 Issue 分析 | GitHub Issues API | Python + GraphQL | github.com/issues | 双周 |
| 插件生态统计 | PyPI + npm 扫描 | Python 脚本 | pypi.org | 季度 |

**Apache Superset 特有采集项：**

```yaml
superset_data_collection:
  github_metrics:
    endpoint: "https://api.github.com/repos/apache/superset"
    fields: [stars, forks, open_issues, contributors, releases]
    frequency: weekly
  feature_matrix:
    source: "https://superset.apache.org/docs/using-superset/exploring-data"
    method: web_scrape
    frequency: monthly
  sql_lab_capabilities:
    source: manual_testing
    test_scenarios:
      - "复杂 SQL 查询执行"
      - "查询结果可视化"
      - "查询历史管理"
    frequency: quarterly
```

**DataEase 特有采集项：**

```yaml
dataease_data_collection:
  template_library:
    source: "https://dataease.io/templates/"
    method: web_scrape + manual_count
    fields: [template_name, category, industry, preview_url]
    frequency: monthly
  community_edition_features:
    source: "https://dataease.io/docs/"
    method: document_analysis
    frequency: monthly
  jvm_performance:
    source: manual_testing
    test_scenarios:
      - "JVM 内存占用监控"
      - "并发用户支持数"
      - "大数据量渲染性能"
    frequency: quarterly
```

#### 6.1.2 国产商业工具采集方案

| 工具 | 采集方法 | 关键数据点 | 特殊注意事项 |
|------|---------|-----------|-------------|
| 永洪BI | 官方文档 + 厂商访谈 + POC 测试 | MPP 引擎性能、AI Copilot、信创兼容 | 需签署 NDA 获取详细技术参数 |
| 观远数据BI | 官方文档 + 厂商演示 + 案例研究 | AI+BI 融合度、场景化分析、企业案例 | 关注 AI 功能的实际可用性 |
| FineBI | 官方文档 + 行业报告 + 用户访谈 | 指标中心、市占率数据、本地化服务 | 需区分 FineBI 与 FineReport |
| SmartBI | 官方文档 + 金融行业案例 + 安全评测 | Agent BI、Excel 融合、金融级安全 | 金融合规认证需独立验证 |

#### 6.1.3 国际商业工具采集方案

| 工具 | 采集方法 | 关键数据点 | 特殊注意事项 |
|------|---------|-----------|-------------|
| Power BI | Microsoft 官方文档 + Partner Network + 实测 | Copilot、M365 集成、全球定价 | 关注中国区可用性和数据驻留 |
| Tableau | Salesforce 官方文档 + Tableau Public + 实测 | VizQL、交互体验、Tableau Cloud | 区分 Desktop/Cloud/Server 版本差异 |
| Qlik Sense | Qlik 官方文档 + Qlik Community + 实测 | 关联引擎、混合部署、Qlik AI | 关注关联引擎的技术原理验证 |

#### 6.1.4 云服务工具采集方案

| 工具 | 采集方法 | 关键数据点 | 特殊注意事项 |
|------|---------|-----------|-------------|
| QuickBI | 阿里云官方文档 + 云控制台实测 | AI Agent、MaxCompute 集成、SaaS 安全 | 需评估阿里云全栈生态集成深度 |

### 6.2 数据采集自动化架构

#### 6.2.1 采集引擎设计

```
┌─────────────────────────────────────────────────────────┐
│                    采集调度器 (Scheduler)                  │
│  ┌──────────┐  ┌──────────┐  ┌──────────────────────┐   │
│  │ 定时任务  │  │ 事件触发  │  │ 手动触发             │   │
│  └────┬─────┘  └────┬─────┘  └──────────┬───────────┘   │
│       │              │                    │               │
│       ▼              ▼                    ▼               │
│  ┌──────────────────────────────────────────────────┐   │
│  │              采集任务分发器 (Dispatcher)            │   │
│  └──────────────────┬───────────────────────────────┘   │
│                     │                                    │
│  ┌──────────────────┼───────────────────────────────┐   │
│  │                  │                                │   │
│  ▼                  ▼                                ▼   │
│ ┌────────┐  ┌────────────┐  ┌────────────────────────┐ │
│ │ GitHub │  │ Web 爬虫    │  │ API 采集器              │ │
│ │ 采集器  │  │ (Playwright)│  │ (官方 API)              │ │
│ └────┬───┘  └─────┬──────┘  └──────────┬─────────────┘ │
│      │            │                     │               │
│      ▼            ▼                     ▼               │
│  ┌──────────────────────────────────────────────────┐   │
│  │           数据质量检查器 (Quality Gate)             │   │
│  │  - 完整性检查  - 格式检查  - 一致性检查            │   │
│  └──────────────────┬───────────────────────────────┘   │
│                     │                                    │
│                     ▼                                    │
│  ┌──────────────────────────────────────────────────┐   │
│  │            数据存储层 (Raw Data Store)              │   │
│  │  /data/raw/{product}/{source}/{date}.json        │   │
│  └──────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────┘
```

#### 6.2.2 各工具采集器配置

| 采集器 | 目标工具 | 采集内容 | 技术栈 | 超时设置 | 重试策略 |
|--------|---------|---------|--------|---------|---------|
| collector_github_opensource | Superset、DataEase | GitHub 指标 | Python + GraphQL | 30s | 3 次指数退避 |
| collector_web_chinese | 永洪、观远、FineBI、SmartBI | 官方文档 | Playwright | 60s | 2 次线性退避 |
| collector_web_international | Power BI、Tableau、Qlik | 官方文档 | Playwright | 60s | 2 次线性退避 |
| collector_api_alicloud | QuickBI | 阿里云文档 | Python + requests | 30s | 3 次指数退避 |
| collector_pricing_all | 全部 10 款 | 定价信息 | 人工 + 半自动 | N/A | 人工重试 |

### 6.3 评分计算引擎技术规格

#### 6.3.1 SBAI平台核心数据源评分计算流程

```python
# 伪代码：10 工具综合评分计算
def calculate_comprehensive_scores(products: list[dict], weights: dict) -> dict:
    """
    对 10 款 BI 工具进行综合评分计算
    
    输入：
        products: 10 款产品的标准化数据列表
        weights: 7 大维度权重配置
    输出：
        各产品综合评分和维度评分明细
    """
    results = {}
    
    for product in products:
        dimension_scores = {}
        
        # D1 部署与架构评分
        d1_score = evaluate_deployment(product)
        dimension_scores['D1'] = d1_score * weights['D1']
        
        # D2 数据连接与处理评分
        d2_score = evaluate_data_connection(product)
        dimension_scores['D2'] = d2_score * weights['D2']
        
        # D3 可视化与分析评分
        d3_score = evaluate_visualization(product)
        dimension_scores['D3'] = d3_score * weights['D3']
        
        # D4 AI 与智能化评分
        d4_score = evaluate_ai_capability(product)
        dimension_scores['D4'] = d4_score * weights['D4']
        
        # D5 企业级特性评分
        d5_score = evaluate_enterprise_features(product)
        dimension_scores['D5'] = d5_score * weights['D5']
        
        # D6 定价与成本评分
        d6_score = evaluate_pricing(product)
        dimension_scores['D6'] = d6_score * weights['D6']
        
        # D7 生态与集成评分
        d7_score = evaluate_ecosystem(product)
        dimension_scores['D7'] = d7_score * weights['D7']
        
        total_score = sum(dimension_scores.values())
        
        results[product['name']] = {
            'total_score': round(total_score, 2),
            'dimension_scores': dimension_scores,
            'ranking': None  # 待排序填充
        }
    
    # 按总分排序确定排名
    sorted_products = sorted(results.items(), key=lambda x: x[1]['total_score'], reverse=True)
    for rank, (name, data) in enumerate(sorted_products, 1):
        results[name]['ranking'] = rank
    
    return results
```

#### 6.3.2 各维度评分权重配置

| 维度 | 权重 | 评分项数 | 评分方法 | 校准基准 |
|------|------|---------|---------|---------|
| D1 部署与架构 | 8.9% | 5 | 环境验证 + 文档审查 | DataEase（Docker 部署标杆） |
| D2 数据连接与处理 | 17.1% | 5 | 实测 + 文档审查 | Power BI（数据连接标杆） |
| D3 可视化与分析 | 25.4% | 5 | 实测 + 用户评估 | Tableau（可视化标杆） |
| D4 AI 与智能化 | 7.2% | 5 | 功能演示 + 实测 | Power BI Copilot（AI 标杆） |
| D5 企业级特性 | 17.1% | 5 | 文档审查 + 安全测试 | Tableau（企业级标杆） |
| D6 定价与成本 | 7.2% | 5 | 官方定价 + TCO 计算 | Power BI（性价比标杆） |
| D7 生态与集成 | 17.1% | 5 | 社区数据 + 实测 | Power BI（生态标杆） |

### 6.4 各数据源技术架构分析

#### 6.4.1 技术栈对比

| 工具 | 后端技术 | 前端技术 | 数据引擎 | 部署方式 |
|------|---------|---------|---------|---------|
| Apache Superset | Python (Flask) | React | SQLAlchemy + 数据库直连 | Docker/K8s/虚拟机 |
| DataEase | Java (Spring Boot) | Vue.js | JDBC + 数据库直连 | Docker/虚拟机 |
| 永洪BI | Java | Vue.js | MPP 引擎 | Docker/虚拟机/K8s |
| 观远数据BI | Java/Python | React/Vue | 分布式计算引擎 | 云端/私有化 |
| QuickBI | Java | React | MaxCompute/ODPS | SaaS（阿里云） |
| Power BI | .NET | React | VertiPaq/DAX 引擎 | SaaS/本地网关 |
| Tableau | C++/Java | React | VizQL/Hyper 引擎 | SaaS/本地/公有云 |
| Qlik Sense | C++/Java | JavaScript | 关联引擎 (AQL) | SaaS/本地/混合 |
| FineBI | Java | Vue.js | 自研引擎 | Docker/虚拟机 |
| SmartBI | Java | JavaScript/Vue | 自研引擎 | Docker/虚拟机 |

#### 6.4.2 架构特点分析

| 工具 | 架构亮点 | 架构局限 | 适用场景 |
|------|---------|---------|---------|
| Superset | 轻量级，可嵌入任何数据栈 | 无原生 MPP，大数据性能受限 | 技术团队，已有数据栈 |
| DataEase | 零代码架构，开箱即用 | 企业级特性有限 | 中小企业快速部署 |
| 永洪BI | MPP 引擎高性能 | 生态相对封闭 | 大数据量分析场景 |
| 观远数据BI | AI 原生架构 | 学习曲线较陡 | AI 驱动分析场景 |
| QuickBI | 云原生，弹性伸缩 | 强依赖阿里云生态 | 阿里云用户 |
| Power BI | 微软生态深度集成 | 大数据量性能需 Premium | 微软生态企业 |
| Tableau | VizQL 独特可视化引擎 | 定价较高 | 专业数据分析 |
| Qlik Sense | 关联引擎独特数据发现 | 生态规模较小 | 数据探索场景 |
| FineBI | 指标中心架构 | 国际化支持有限 | 国内大中型企业 |
| SmartBI | Agent BI 创新架构 | 市场份额较小 | 金融/央国企 |

---

## 7 设计文档模板

### 5.1 技术设计文档结构

```markdown
# [模块名称] 技术设计文档
1. 概述
   1.1 目的
   1.2 范围
   1.3 术语
2. 设计概述
   2.1 架构图
   2.2 数据流图
   2.3 接口列表
3. 详细设计
   3.1 模块描述
   3.2 类图/函数签名
   3.3 数据结构
   3.4 算法说明
4. 错误处理
5. 性能考量
6. 安全考量
7. 测试策略
8. 附录
```

### 5.2 技术决策记录模板

```markdown
# 技术决策记录
- 决策编号：TD-XXX
- 日期：YYYY-MM-DD
- 决策者：[姓名/角色]
- 状态：[提议/已批准/已拒绝/已替代]
- 背景：[问题描述]
- 方案选项：
  - 方案 A：[描述]
  - 方案 B：[描述]
- 评估结果：[比较表]
- 最终决策：[选择的方案]
- 理由：[决策依据]
- 影响：[对其他模块的影响]
- 后续行动：[需要执行的事项]
```

---

## 6 裁剪指南

| 项目特征 | 裁剪规则 |
|---------|---------|
| 对比产品 ≤ 3 个 | 简化采集架构，可省略自动化采集 |
| 无 Web 展示需求 | 省略 Web 展示层，仅保留 Markdown + CSV |
| 团队 Python 经验不足 | 考虑替代技术栈（如 Node.js） |
| 预算极有限 | 省略 Web 可视化，聚焦核心对比文档 |

---

## 7 参考文献

1. CMMI-DEV v2.0, Technical Solution, CMMI Institute, 2018
2. IEEE 1471-2000, Recommended Practice for Architectural Description
3. SBAI-RD-001 需求开发过程域文档
4. SBAI-TS-002 技术决策记录簿（单独文档）
5. SBAI-ARCH-001 系统架构详细设计（单独文档）

---

| 版本 | 日期 | 作者 | 变更说明 |
|------|------|------|---------|
| 1.0 | 2026-07-27 | Super Business Artificial Intelligence Team | 初始版本发布 |
| 2.0 | 2026-07-27 | Super Business Artificial Intelligence Team | 新增 10 款 BI 工具数据采集技术方案、采集自动化架构、评分计算引擎规格、技术架构分析 |
| 3.0 | 2026-07-27 | Super Business Artificial Intelligence Team | 从v2.0重构为v3.0，面向SBAI商业智能分析平台重新定位，整合NL2SQL、AI Agent、ETL引擎、OLAP引擎、指标中心、数据血缘等SBAI平台核心能力 |
