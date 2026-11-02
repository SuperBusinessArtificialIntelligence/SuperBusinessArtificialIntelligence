# SBAI 竞品对标功能增强设计

> 基于十大BI工具竞品分析，补充5大功能模块
> 更新时间：2026年8月

---

## 一、概述

### 1.1 设计目标

基于竞品分析（Apache Superset、DataEase、永洪BI、观远数据BI、QuickBI、Power BI、Tableau、Qlik Sense、FineBI、SmartBI），SBAI 需补充以下5大功能模块以达到行业领先水平：

| 模块 | 优先级 | 竞品对标 | 预计工期 |
|------|--------|---------|---------|
| 数据质量评分 | P0 | FineBI指标中心、观远智能ETL | 1周 |
| 数据血缘可视化 | P0 | FineBI数据血缘、SmartBI血缘图 | 1周 |
| GIS地图增强 | P1 | Tableau地图、Power BI Azure Maps | 1周 |
| 实时数据能力 | P1 | 永洪实时大屏、Tableau实时数据 | 2周 |
| Excel融合增强 | P2 | SmartBI Excel融合、Power BI原生Excel | 1周 |

### 1.2 设计原则

- **渐进增强**：在现有代码基础上扩展，不重写
- **松耦合**：每个模块独立，可单独部署
- **复用优先**：复用现有实体、DAO、Service模式
- **前端驱动**：GIS和Excel融合以前端为主，减少后端改动

---

## 二、模块1：数据质量评分

### 2.1 现状

- 已有：QualityRule/QualityResult实体、QualityService（4种规则执行）、QualityController（6端点）、Quality.vue前端
- 缺失：质量评分聚合、定时调度、数据画像、告警通知

### 2.2 增强设计

#### 2.2.1 质量评分引擎

新增 `QualityScoreService`，按表/列/数据源聚合质量得分：

```
质量得分 = Σ(规则得分 × 权重) / Σ权重
规则得分 = passRate × 100
严重度权重：CRITICAL=1.0, HIGH=0.8, MEDIUM=0.5, LOW=0.2
```

#### 2.2.2 质量评分卡

新增API端点：
- `GET /api/v1/governance/quality/scorecard` — 质量评分卡（按数据源/表/列）
- `GET /api/v1/governance/quality/trend` — 质量趋势（按天/周/月）
- `GET /api/v1/governance/quality/alerts` — 质量告警列表

#### 2.2.3 数据库变更

```sql
CREATE TABLE t_governance_quality_score (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    source_type VARCHAR(50) NOT NULL,  -- datasource/table/column
    source_id BIGINT NOT NULL,
    score DECIMAL(5,2) DEFAULT 0,
    rule_count INT DEFAULT 0,
    pass_count INT DEFAULT 0,
    checked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

#### 2.2.4 前端增强

- Quality.vue 增加评分卡展示（环形图 + 趋势折线图）
- 增加告警通知面板

---

## 三、模块2：数据血缘可视化

### 3.1 现状

- 已有：LineageEdge/LineageDao/LineageService/LineageController（3端点）、data-map lineage tab
- 缺失：自动发现、列级可视化、影响分析、SQL解析

### 3.2 增强设计

#### 3.2.1 血缘自动发现

新增 `LineageDiscoveryService`，在ETL任务执行时自动记录血缘：

```java
public class LineageDiscoveryService {
    // 从SQL解析表级血缘
    public List<LineageEdge> discoverFromSql(String sql, Long etlTaskId);
    // 从ETL配置提取血缘
    public List<LineageEdge> discoverFromEtlConfig(EtlPipeline pipeline);
}
```

#### 3.2.2 列级血缘

扩展 LineageEdge 支持列级追踪（已有 source_column/target_column 字段）。

#### 3.2.3 影响分析

新增API端点：
- `GET /api/v1/governance/lineage/{tableId}/impact` — 影响分析（下游所有表/列）
- `GET /api/v1/governance/lineage/{tableId}/upstream` — 上游追溯
- `GET /api/v1/governance/lineage/lineage-graph` — 完整血缘图（D3.js可视化）

#### 3.2.4 前端增强

- 使用 D3.js 或 vis.js 绘制交互式血缘图
- 支持节点拖拽、缩放、点击展开
- 支持列级血缘展示
- 支持搜索和过滤

---

## 四、模块3：GIS地图增强

### 4.1 现状

- 已有：ECharts GeoMap/GeoHeat + china.json
- 缺失：Leaflet集成、地理编码、空间查询、世界地图

### 4.2 增强设计

#### 4.2.1 Leaflet集成

前端新增 GIS 地图组件，基于 Leaflet：

```vue
<template>
  <div class="gis-map" ref="mapContainer"></div>
</template>
```

支持图层：底图、热力图、散点图、聚类图、行政区域图。

#### 4.2.2 地理编码

新增后端服务 `GeocodingService`：
- 地址 → 经纬度（调用高德/百度API）
- 经纬度 → 地址（反向地理编码）

新增API端点：
- `POST /api/v1/viz/geocoding` — 地理编码
- `POST /api/v1/viz/reverse-geocoding` — 反向地理编码

#### 4.2.3 空间查询

新增API端点：
- `POST /api/v1/viz/spatial-query` — 空间查询（矩形/圆形范围内数据）

#### 4.2.4 地图数据

- 保留 china.json（省级）
- 新增 world.json（世界级）
- 新增 district.json（区县级）

---

## 五、模块4：实时数据能力

### 5.1 现状

- 已有：ETL batch模式、LLM SSE流式
- 缺失：WebSocket、Kafka、实时大屏、CDC

### 5.2 增强设计

#### 5.2.1 WebSocket推送

新增 Spring WebSocket 配置：

```java
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    // STOMP over WebSocket
}
```

新增 `RealtimeService`：
- 订阅 Kafka topic，转发到 WebSocket
- 支持客户端订阅特定数据源的实时更新

#### 5.2.2 Kafka集成

新增 `KafkaConsumerService`：
- 消费 Kafka topic 数据
- 写入 Redis 缓存（最新N条）
- 推送到 WebSocket 客户端

#### 5.2.3 实时大屏

前端新增 `RealtimeDashboard.vue`：
- 自动刷新（WebSocket推送 or 轮询）
- 实时指标卡片
- 实时图表（ECharts动态更新）

#### 5.2.4 数据库变更

```sql
CREATE TABLE t_realtime_subscription (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    user_id BIGINT NOT NULL,
    datasource_id BIGINT NOT NULL,
    topic VARCHAR(200) NOT NULL,
    status VARCHAR(20) DEFAULT 'active',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

---

## 六、模块5：Excel融合增强

### 6.1 现状

- 已有：ExcelImport实体、导入+预览、t_excel_import_data表
- 缺失：在线编辑、导出、融合分析、多sheet

### 6.2 增强设计

#### 6.2.1 在线Excel编辑器

前端集成 Luckysheet（开源在线表格）：
- 支持公式、格式、图表
- 支持多人协作
- 支持保存为数据库

#### 6.2.2 Excel导出

新增 `ExcelExportService`：
- 查询结果 → Excel文件
- 支持模板导出
- 支持多sheet导出

新增API端点：
- `POST /api/v1/excel/export` — 导出Excel
- `GET /api/v1/excel/template/{templateId}` — 下载模板

#### 6.2.3 融合分析

新增 `ExcelFusionService`：
- Excel数据 + 数据库数据 JOIN 查询
- Excel数据作为维度表关联
- 融合结果可视化

#### 6.2.4 多Sheet支持

扩展 ExcelImportService 支持多sheet读取。

---

## 七、实施计划

### Phase 1（第1周）：数据质量评分 + 数据血缘可视化

| 任务 | 后端 | 前端 | 测试 |
|------|------|------|------|
| 质量评分引擎 | QualityScoreService | Quality评分卡 | 单元测试 |
| 质量趋势+告警 | QualityController扩展 | Quality.vue增强 | API测试 |
| 血缘自动发现 | LineageDiscoveryService | — | 单元测试 |
| 影响分析 | LineageController扩展 | 血缘图D3.js | API测试 |

### Phase 2（第2周）：GIS地图增强 + Excel融合增强

| 任务 | 后端 | 前端 | 测试 |
|------|------|------|------|
| Leaflet集成 | — | GIS地图组件 | — |
| 地理编码 | GeocodingService | 地理编码UI | 单元测试 |
| Excel导出 | ExcelExportService | 导出按钮 | 单元测试 |
| 在线编辑器 | — | Luckysheet集成 | — |

### Phase 3（第3-4周）：实时数据能力

| 任务 | 后端 | 前端 | 测试 |
|------|------|------|------|
| WebSocket配置 | WebSocketConfig | — | 集成测试 |
| Kafka消费 | KafkaConsumerService | — | 集成测试 |
| 实时大屏 | RealtimeService | RealtimeDashboard.vue | E2E测试 |
| CDC支持 | CDCService | — | 单元测试 |

---

## 八、验收标准

| 指标 | 目标 |
|------|------|
| 数据质量评分 | 质量得分准确率100%，评分卡加载<1s |
| 数据血缘 | 血缘图渲染<2s，支持100+节点 |
| GIS地图 | 地图加载<2s，地理编码准确率>95% |
| 实时数据 | WebSocket延迟<500ms，支持1000+并发 |
| Excel融合 | 导出10万行<5s，Luckysheet加载<3s |
