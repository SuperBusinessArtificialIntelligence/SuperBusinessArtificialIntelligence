---
编号: SBAI-DD-003
版本: V1.0
日期: 2026-07-27
编制人: SBAI项目组
状态: 初稿
---

# M03 OLAP引擎详细设计

## 1. 模块概述

OLAP引擎是SBAI平台的核心分析引擎，负责Cube构建、维度层级管理、多维分析操作（上卷/下钻/切片/切块/旋转）、物化视图、查询优化和缓存策略。支持ClickHouse作为OLAP存储引擎，提供亚秒级查询响应。

---

## 2. 整体架构

```
┌─────────────────────────────────────────────────────────┐
│                     OLAP引擎                             │
├─────────────────────────────────────────────────────────┤
│  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌────────┐ │
│  │ Cube     │  │ 查询     │  │ 物化     │  │ 缓存   │ │
│  │ 构建器   │  │ 优化器   │  │ 视图管理 │  │ 管理器 │ │
│  └────┬─────┘  └────┬─────┘  └────┬─────┘  └───┬────┘ │
│       │              │              │             │      │
│  ┌────▼──────────────▼──────────────▼─────────────▼──┐ │
│  │              OLAP存储层                            │ │
│  │  ClickHouse │ Doris │ StarRocks │ Presto │ Trino  │ │
│  └───────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────┘
```

---

## 3. Cube设计

### 3.1 Cube模型

```java
@Data
public class CubeDefinition {
    private String cubeId;
    private String cubeName;
    private String datasourceId;      // 数据源
    private String factTable;          // 事实表
    private List<Dimension> dimensions; // 维度列表
    private List<Measure> measures;    // 度量列表
    private List<PreAggregation> preAggregations; // 预聚合
}

@Data
public class Dimension {
    private String dimId;
    private String dimName;
    private String dimType;           // NORMAL/TIME/GEO/ROLE
    private String sourceTable;
    private String sourceColumn;
    private List<DimensionLevel> levels; // 层级
    private String hierarchy;         // 层级路径
}

@Data
public class DimensionLevel {
    private String levelName;
    private String columnName;
    private int levelOrder;           // 层级顺序
    private String displayFormat;     // 显示格式
}

@Data
public class Measure {
    private String measureId;
    private String measureName;
    private String measureType;       // SUM/COUNT/AVG/MAX/MIN/DISTINCT_COUNT
    private String sourceColumn;
    private String aggregationFunc;   // 聚合函数
    private String formatPattern;     // 格式化
}
```

### 3.2 时间维度层级示例

```
年 (Year)
 └── 季度 (Quarter)
      └── 月 (Month)
           └── 周 (Week)
                └── 日 (Day)
```

### 3.3 地理维度层级示例

```
国家 (Country)
 └── 省份 (Province)
      └── 城市 (City)
           └── 区县 (District)
```

---

## 4. 多维分析操作

### 4.1 上卷（Roll-up）

```java
public class RollUpOperation {
    // 按维度层级向上汇总
    public CubeResult rollUp(CubeQuery query, String dimension, String fromLevel, String toLevel) {
        // 例如：从"月"上卷到"季"
        String sql = buildRollUpSql(query, dimension, fromLevel, toLevel);
        return executeQuery(sql);
    }
}
```

**示例：**
- 输入：2024年1月销售额 100万、2月 120万、3月 110万
- 上卷到季度：2024年Q1销售额 330万

### 4.2 下钻（Drill-down）

```java
public class DrillDownOperation {
    // 按维度层级向下展开
    public CubeResult drillDown(CubeQuery query, String dimension, String toLevel) {
        String sql = buildDrillDownSql(query, dimension, toLevel);
        return executeQuery(sql);
    }
}
```

### 4.3 切片（Slice）

```java
public class SliceOperation {
    // 固定某一维度的值
    public CubeResult slice(CubeQuery query, String dimension, String value) {
        // 例如：固定时间维度为"2024年"
        query.addFilter(dimension, "=", value);
        return executeQuery(query);
    }
}
```

### 4.4 切块（Dice）

```java
public class DiceOperation {
    // 固定多个维度的值范围
    public CubeResult dice(CubeQuery query, Map<String, Object[]> dimensionRanges) {
        // 例如：时间=2024年，地区=华东+华南
        for (Map.Entry<String, Object[]> entry : dimensionRanges.entrySet()) {
            query.addFilter(entry.getKey(), "IN", entry.getValue());
        }
        return executeQuery(query);
    }
}
```

### 4.5 旋转（Pivot）

```java
public class PivotOperation {
    // 行列旋转
    public CubeResult pivot(CubeQuery query, String rowDimension, String colDimension) {
        String sql = buildPivotSql(query, rowDimension, colDimension);
        return executeQuery(sql);
    }
}
```

---

## 5. 查询优化

### 5.1 查询改写

```java
@Component
public class QueryRewriter {
    
    public String rewrite(String originalSql) {
        String sql = originalSql;
        
        // 1. 聚合下推
        sql = pushDownAggregate(sql);
        
        // 2. 裁剪无用列
        sql = pruneColumns(sql);
        
        // 3. 谓词下推
        sql = pushDownPredicate(sql);
        
        // 4. 子查询合并
        sql = mergeSubqueries(sql);
        
        // 5. JOIN优化
        sql = optimizeJoins(sql);
        
        return sql;
    }
}
```

### 5.2 物化视图

```java
@Component
public class MaterializedViewManager {
    
    // 创建物化视图
    public void createMaterializedView(String viewName, String sql, RefreshPolicy policy);
    
    // 刷新物化视图
    public void refreshMaterializedView(String viewName, RefreshMode mode);
    
    // 查询路由（自动匹配物化视图）
    public String routeQuery(String originalSql) {
        // 检查是否有匹配的物化视图
        MaterializedView mv = findMatchingView(originalSql);
        if (mv != null && mv.isFresh()) {
            return rewriteToUseView(originalSql, mv);
        }
        return originalSql;
    }
    
    // 物化视图管理
    public List<MaterializedView> listViews();
    public void dropMaterializedView(String viewName);
}
```

### 5.3 缓存策略

```java
@Component
public class OlapCacheManager {
    
    // 多级缓存
    // L1: 本地缓存（Caffeine, 1分钟TTL）
    // L2: Redis缓存（5分钟TTL）
    
    private final Cache<String, QueryResult> localCache;
    
    public QueryResult getCachedResult(String queryKey) {
        // L1查找
        QueryResult result = localCache.getIfPresent(queryKey);
        if (result != null) return result;
        
        // L2查找
        result = redisCache.get(queryKey);
        if (result != null) {
            localCache.put(queryKey, result);
            return result;
        }
        
        return null;
    }
    
    public void cacheResult(String queryKey, QueryResult result, int ttlSeconds) {
        localCache.put(queryKey, result);
        redisCache.put(queryKey, result, ttlSeconds);
    }
    
    // 缓存失效
    public void invalidateByDatasource(String datasourceId);
    public void invalidateAll();
}
```

---

## 6. 关键接口定义

```java
@RestController
@RequestMapping("/api/v1/olap")
public class OlapController {
    
    // 创建Cube
    @PostMapping("/cubes")
    public Result<String> createCube(@RequestBody CubeDefinition definition);
    
    // 查询Cube
    @PostMapping("/cubes/{cubeId}/query")
    public Result<CubeResult> queryCube(@PathVariable String cubeId, @RequestBody CubeQuery query);
    
    // 上卷
    @PostMapping("/cubes/{cubeId}/rollup")
    public Result<CubeResult> rollUp(@PathVariable String cubeId, @RequestBody RollUpRequest request);
    
    // 下钻
    @PostMapping("/cubes/{cubeId}/drilldown")
    public Result<CubeResult> drillDown(@PathVariable String cubeId, @RequestBody DrillDownRequest request);
    
    // 物化视图管理
    @PostMapping("/materialized-views")
    public Result<Void> createMaterializedView(@RequestBody MvDefinition definition);
    
    @GetMapping("/materialized-views")
    public Result<List<MvInfo>> listMaterializedViews();
}
```

---

## 7. 性能指标

| 指标 | 目标值 | 说明 |
|------|--------|------|
| 简单查询响应 | < 1秒 | 单表聚合 |
| 复杂查询响应 | < 5秒 | 多表JOIN+聚合 |
| Cube构建时间 | < 10分钟 | 1000万行数据 |
| 物化视图刷新 | < 5分钟 | 增量刷新 |
| 缓存命中率 | > 70% | 热点查询 |
| 并发查询支持 | 100+ QPS | ClickHouse集群 |

---

## 行业对标分析（基于Top 20 BI工具）

> 参考文档：全球Top20+中国Top5_BI工具综合分析报告

### OLAP引擎行业对比

| 对标维度 | 行业标杆（Top 20） | SBAI目标 | 差距分析 | 改进措施 |
|---------|-------------------|---------|---------|---------|
| 查询响应时间 | Power BI VertiPaq亚秒级，Tableau Hyper 1-3s，Qlik内存极速 | <3秒 | 与Tableau持平 | 优化ClickHouse查询+缓存 |
| 引擎类型 | Power BI VertiPaq，Tableau Hyper，Qlik内存，Looker LookML | ClickHouse+Doris+Trino | SBAI多引擎更灵活 | 保持多引擎OLAP架构 |
| 缓存策略 | Power BI缓存，Tableau Extract，Qlik全内存 | 多级缓存 | SBAI需优化缓存命中率 | 增加本地缓存+预计算 |
| 物化视图 | ClickHouse（物化视图），Doris（物化视图） | 物化视图 | 与行业一致 | 保持当前物化视图设计 |
| 并发支持 | Power BI 500+，Tableau 500+，Qlik 500+ | 100+ QPS | SBAI需达到500+ | 优化ClickHouse集群配置 |
| 语义层 | Looker LookML，Qlik，FineBI指标中心 | 指标中心 | SBAI需达到LookML水平 | 优化指标中心语义层 |

### 行业最佳实践借鉴

1. **Power BI VertiPaq内存引擎**：微软通过VertiPaq内存引擎实现亚秒级查询，SBAI可借鉴其列式压缩+内存缓存策略
2. **Tableau Hyper内存引擎**：Tableau通过Hyper内存引擎实现极速查询，SBAI应优化ClickHouse列式存储配置
3. **Qlik全内存关联引擎**：Qlik通过全内存关联引擎实现极速分析，SBAI可优化本地缓存策略以接近内存级性能

### SBAI差异化优势

- **多引擎OLAP架构**：SBAI支持ClickHouse+Doris+Trino多引擎，比单一引擎产品更灵活
- **联邦查询能力**：SBAI通过Trino支持跨数据源联邦查询，优于仅支持单一数据源的竞品
- **信创环境OLAP**：SBAI在国产化环境下的OLAP能力，是Power BI/Tableau无法提供的
