---
编号: SBAI-CICD-001
版本: V1.0
日期: 2026-07-27
编制人: SBAI项目组
状态: 初稿
---

# CI/CD流水线设计

## 1. 文档概述

本文档定义SBAI平台CI/CD流水线的设计方案，基于GitLab CI/Jenkins，覆盖代码提交到生产部署全流程。

> **现状提示（2026-09-29 实测）**：本方案为**设计稿，尚未落地**。
> 工程内未发现任何流水线配置：`.gitlab-ci.yml`、`Jenkinsfile`、`.github/workflows`、
> `azure-pipelines.yml`、`.drone.yml` 均不存在；且工程未纳入版本控制系统，无法触发 CI。
> 相关阻塞见 `CMMI5_Documents/实现现状核查报告.md` 第 6 节。

---

## 2. 分支策略（GitFlow）

| 分支 | 用途 | 生命周期 |
|------|------|---------|
| main | 生产代码 | 永久 |
| develop | 开发集成 | 永久 |
| feature/* | 功能开发 | 临时(Sprint内) |
| release/* | 发布准备 | 临时(发布周期) |
| hotfix/* | 紧急修复 | 临时(修复后合并) |

### 2.1 分支规则
- feature分支从develop拉取，合并回develop需MR+Review
- release分支从develop拉取，测试通过后合并到main和develop
- hotfix分支从main拉取，修复后同时合并到main和develop
- main分支受保护，仅通过MR合并

---

## 3. 流水线阶段

### 3.1 完整流水线

```
代码提交 → 代码检查 → 单元测试 → 构建 → 集成测试 → 安全扫描 → 部署DEV → 部署TEST → 部署STAGING → 部署PROD
```

### 3.2 各阶段详细

#### Stage 1: 代码检查
```
- ESLint(前端)
- Checkstyle + SpotBugs(Java后端)
- Pylint + Black(Python AI服务)
- SonarQube代码质量扫描
- 门禁: 0 blocker/critical, 覆盖率>80%
```

#### Stage 2: 单元测试
```
- Java: JUnit 5 + JaCoCo覆盖率
- Python: pytest + coverage.js
- 前端: Vitest
- 门禁: 全部通过, 覆盖率>80%
```

#### Stage 3: 构建
```
- 前端: npm run build → Docker镜像
- 后端: Maven package → Docker镜像
- AI服务: pip package → Docker镜像
- 镜像推送: Harbor私有仓库
- 镜像标签: {服务名}:{git-commit-hash}
```

#### Stage 4: 集成测试
```
- docker-compose启动完整环境
- API自动化测试(Newman/RestAssured)
- E2E测试(Playwright)
- 门禁: 全部通过
```

#### Stage 5: 安全扫描
```
- Trivy: 容器镜像漏洞扫描
- OWASP Dep Check: 依赖漏洞
- SonarQube安全规则
- 门禁: 无高危漏洞
```

#### Stage 6-9: 部署
```
DEV → 自动部署(每次合并develop)
TEST → 手动触发
STAGING → 手动触发(发布前)
PROD → 手动触发 + 审批(至少2人)
```

---

## 4. 部署策略

### 4.1 DEV/TEST环境
- 全量替换部署
- 自动化回滚

### 4.2 STAGING/PROD环境
- 金丝雀发布(5%→20%→50%→100%)
- 每阶段观察15min
- 指标异常自动回滚

### 4.3 回滚策略
- 保留最近3个版本镜像
- 回滚时间小于5min
- 数据库变更需兼容回滚

---

## 5. 环境配置

| 环境 | 用途 | 集群规模 | 数据 |
|------|------|---------|------|
| DEV | 开发调试 | 单节点 | 模拟数据 |
| TEST | 功能测试 | 3节点 | 测试数据 |
| STAGING | 预发布 | 与生产一致 | 脱敏生产数据 |
| PROD | 生产 | K8s集群(6节点) | 真实数据 |

---

## 6. 制品管理

| 制品类型 | 存储 | 保留策略 |
|---------|------|---------|
| Docker镜像 | Harbor | 保留最近30个 |
| Helm Chart | ChartMuseum | 保留最近10个 |
| SQL迁移脚本 | Git | 永久保留 |
| 配置文件 | GitOps(ArgoCD) | 永久保留 |

---

## 7. 监控与告警

| 监控项 | 工具 | 告警条件 |
|--------|------|---------|
| 构建失败 | GitLab/Jenkins | 立即通知 |
| 部署失败 | ArgoCD | 立即通知 |
| 部署后错误率上升 | Prometheus | 大于1% |
| 部署后P95延迟上升 | Prometheus | 大于基线50% |
| 容器重启 | K8s Event | 大于3次 |

---

## 行业对标分析（基于Top 20 BI工具）

> 参考文档：全球Top20+中国Top5_BI工具综合分析报告

### CI/CD行业对比

| 对标维度 | 行业标杆（Top 20） | SBAI目标 | 差距分析 | 改进措施 |
|---------|-------------------|---------|---------|---------|
| CI/CD成熟度 | Power BI Fabric（微软DevOps）、Looker（Git版本控制）、Superset（GitHub CI） | GitLab CI/Jenkins+ArgoCD | SBAI覆盖完整流水线，需对标GitOps最佳实践 | 引入Git版本控制所有配置（借鉴Looker） |
| 代码质量门禁 | SonarQube（各主流产品均采用） | SonarQube+0 blocker/critical | 与行业一致 | 保持当前门禁标准 |
| 安全扫描 | OWASP/Trivy（行业标准） | Trivy+OWASP Dep Check+SonarQube | 三重扫描覆盖全面 | 确保无高危漏洞门禁有效 |
| 部署策略 | 金丝雀发布（各云原生产品标配） | 金丝雀5%→20%→50%→100% | 与行业最佳实践一致 | 保持当前分阶段部署策略 |
| 自动回滚 | 各主流BI产品均支持 | 指标异常自动回滚 | 需增强自动化回滚能力 | 完善Prometheus指标与ArgoCD联动 |

### 行业最佳实践借鉴

1. **Looker Git版本控制**：Looker将LookML语义层代码化，通过Git进行版本控制，SBAI应将所有配置（数据源/ETL/仪表板）纳入GitOps管理
2. **Power BI Fabric统一平台**：微软通过Fabric实现数据+AI+BI统一CI/CD，SBAI应建立端到端的数据平台流水线
3. **Superset开源CI/CD**：Apache Superset通过GitHub Actions实现自动化测试+部署，SBAI可借鉴其开源社区的CI/CD实践

### SBAI差异化优势

- **GitOps+ArgoCD完整方案**：SBAI采用GitOps+ArgoCD实现声明式部署，优于多数BI产品的传统部署模式
- **多环境自动化**：SBAI覆盖DEV→TEST→STAGING→PROD四环境自动化，与Power BI Fabric对齐
- **信创环境CI/CD**：SBAI支持在信创环境下运行CI/CD流水线，这是Top 20中独有的能力
