---
编号: SBAI-DD-002
版本: V1.0
日期: 2026-07-27
编制人: SBAI项目组
状态: 初稿
---

# M02 ETL引擎详细设计

## 1. 模块概述

ETL引擎是SBAI平台的数据集成核心，负责数据的抽取（Extract）、转换（Transform）、加载（Load）全流程。支持可视化DAG编辑、增量同步（CDC）、断点续传、并行执行和数据质量校验。

---

## 2. 整体架构

```
┌─────────────────────────────────────────────────────────┐
│                      ETL引擎                             │
├─────────────────────────────────────────────────────────┤
│  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌────────┐ │
│  │ DAG调度  │  │ 任务执行 │  │ 节点引擎 │  │ 监控   │ │
│  │ 引擎    │  │ 管理器   │  │          │  │ 中心   │ │
│  └────┬─────┘  └────┬─────┘  └────┬─────┘  └───┬────┘ │
│       │              │              │             │      │
│  ┌────▼──────────────▼──────────────▼─────────────▼──┐ │
│  │              执行引擎层                            │ │
│  │  ┌────────┐ ┌────────┐ ┌────────┐ ┌────────┐    │ │
│  │  │ 抽取   │ │ 转换   │ │ 加载   │ │ 质量   │    │ │
│  │  │ 引擎   │ │ 引擎   │ │ 引擎   │ │ 校验   │    │ │
│  │  └────────┘ └────────┘ └────────┘ └────────┘    │ │
│  └──────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────┘
```

---

## 3. DAG调度引擎

### 3.1 DAG模型

```java
@Data
public class DagGraph {
    private String taskId;
    private List<DagNode> nodes;     // 节点列表
    private List<DagEdge> edges;     // 边列表（依赖关系）
    private Map<String, List<String>> adjacency; // 邻接表
}

@Data
public class DagNode {
    private String nodeId;
    private String nodeName;
    private NodeType nodeType;       // EXTRACT/TRANSFORM/LOAD/QUALITY
    private NodeConfig config;       // 节点配置
    private int x, y;               // 画布坐标
    private NodeStatus status;       // PENDING/RUNNING/SUCCESS/FAILED
}

@Data
public class DagEdge {
    private String sourceNodeId;
    private String targetNodeId;
    private EdgeType edgeType;       // SUCCESS/CONDITION
}
```

### 3.2 拓扑排序算法

```java
public class DagScheduler {
    
    // 拓扑排序（Kahn算法）
    public List<String> topologicalSort(DagGraph graph) {
        Map<String, Integer> inDegree = new HashMap<>();
        Queue<String> queue = new LinkedList<>();
        
        // 计算入度
        for (DagNode node : graph.getNodes()) {
            inDegree.put(node.getNodeId(), 0);
        }
        for (DagEdge edge : graph.getEdges()) {
            inDegree.merge(edge.getTargetNodeId(), 1, Integer::sum);
        }
        
        // 入度为0的节点入队
        for (Map.Entry<String, Integer> entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) {
                queue.add(entry.getKey());
            }
        }
        
        List<String> sorted = new ArrayList<>();
        while (!queue.isEmpty()) {
            String nodeId = queue.poll();
            sorted.add(nodeId);
            
            for (String neighbor : graph.getAdjacency().getOrDefault(nodeId, Collections.emptyList())) {
                inDegree.merge(neighbor, -1, Integer::sum);
                if (inDegree.get(neighbor) == 0) {
                    queue.add(neighbor);
                }
            }
        }
        
        if (sorted.size() != graph.getNodes().size()) {
            throw new DagCycleException("DAG contains cycle");
        }
        
        return sorted;
    }
    
    // 获取可并行执行的层级
    public List<List<String>> getParallelLayers(DagGraph graph) {
        List<List<String>> layers = new ArrayList<>();
        Map<String, Integer> inDegree = calculateInDegree(graph);
        Set<String> completed = new HashSet<>();
        
        while (completed.size() < graph.getNodes().size()) {
            List<String> layer = new ArrayList<>();
            for (DagNode node : graph.getNodes()) {
                if (!completed.contains(node.getNodeId()) && 
                    inDegree.get(node.getNodeId()) == 0) {
                    layer.add(node.getNodeId());
                }
            }
            
            if (layer.isEmpty()) {
                throw new DagCycleException("Cannot proceed - remaining nodes have dependencies");
            }
            
            layers.add(layer);
            completed.addAll(layer);
            
            // 更新入度
            for (String nodeId : layer) {
                for (String neighbor : graph.getAdjacency().getOrDefault(nodeId, Collections.emptyList())) {
                    inDegree.merge(neighbor, -1, Integer::sum);
                }
            }
        }
        
        return layers;
    }
}
```

### 3.3 任务依赖管理

```java
@Service
public class TaskDependencyService {
    
    // 添加任务依赖
    public void addDependency(Long taskId, Long dependencyTaskId, DependencyType type);
    
    // 移除任务依赖
    public void removeDependency(Long taskId, Long dependencyTaskId);
    
    // 检查循环依赖
    public boolean hasCycle(Long taskId, Long dependencyTaskId);
    
    // 获取依赖链路
    public List<Long> getDependencyChain(Long taskId);
    
    // 检查所有依赖是否满足
    public boolean allDependenciesMet(Long taskId);
}
```

---

## 4. 数据抽取引擎

### 4.1 抽取模式

| 模式 | 说明 | 实现 |
|------|------|------|
| 全量抽取 | 读取全部数据 | SELECT * FROM table |
| 增量抽取（时间戳） | 基于时间戳字段增量 | WHERE update_time > last_time |
| 增量抽取（ID） | 基于自增ID增量 | WHERE id > last_id |
| CDC抽取 | 基于变更数据捕获 | Binlog/LogMiner/WAL |
| 分片抽取 | 按分片键并行抽取 | WHERE mod(id, N) = shard |

### 4.2 抽取器接口

```java
public interface DataExtractor {
    // 初始化抽取器
    void init(ExtractConfig config);
    
    // 获取数据总量
    long getTotalCount();
    
    // 分片读取数据
    Iterator<List<Map<String, Object>>> readBatch(int batchSize);
    
    // 获取增量位点
    Object getCurrentOffset();
    
    // 设置起始位点
    void seekToOffset(Object offset);
    
    // 关闭资源
    void close();
}
```

### 4.3 JDBC抽取器实现

```java
@Component
public class JdbcExtractor implements DataExtractor {
    private Connection connection;
    private PreparedStatement preparedStatement;
    private ResultSet resultSet;
    private ExtractConfig config;
    
    @Override
    public Iterator<List<Map<String, Object>>> readBatch(int batchSize) {
        return new Iterator<List<Map<String, Object>>>() {
            @Override
            public boolean hasNext() {
                try {
                    return resultSet.next();
                } catch (SQLException e) {
                    return false;
                }
            }
            
            @Override
            public List<Map<String, Object>> next() {
                List<Map<String, Object>> batch = new ArrayList<>();
                int count = 0;
                while (resultSet.next() && count < batchSize) {
                    batch.add(extractRow(resultSet));
                    count++;
                }
                return batch;
            }
        };
    }
    
    private Map<String, Object> extractRow(ResultSet rs) {
        Map<String, Object> row = new LinkedHashMap<>();
        ResultSetMetaData meta = rs.getMetaData();
        for (int i = 1; i <= meta.getColumnCount(); i++) {
            row.put(meta.getColumnLabel(i), rs.getObject(i));
        }
        return row;
    }
}
```

---

## 5. 数据转换引擎

### 5.1 转换算子清单

| 算子 | 类型 | 说明 |
|------|------|------|
| Filter | 过滤 | 按条件过滤行 |
| Select | 选择 | 选择/重命名字段 |
| Rename | 重命名 | 字段重命名 |
| Cast | 类型转换 | 字段类型转换 |
| Aggregate | 聚合 | SUM/COUNT/AVG/MAX/MIN |
| GroupBy | 分组 | 按字段分组 |
| Sort | 排序 | 按字段排序 |
| Join | 关联 | 两表关联（INNER/LEFT/RIGHT/FULL） |
| Union | 合并 | 多表合并 |
| Distinct | 去重 | 去除重复行 |
| Window | 窗口函数 | ROW_NUMBER/RANK/LAG/LEAD |
| Explode | 展开 | 数组/JSON字段展开 |
| Split | 拆分 | 字符串拆分为多行 |
| Merge | 合并 | 多行合并为一行 |
| Calculate | 计算 | 自定义表达式计算 |
| Replace | 替换 | 字符串替换 |
| Substring | 截取 | 字符串截取 |
| Trim | 去空格 | 去除首尾空格 |
| DefaultValue | 默认值 | 空值填充 |
| JsonParse | JSON解析 | JSON字段解析 |
| RegexExtract | 正则提取 | 正则表达式提取 |
| Pivot | 行转列 | 行转列操作 |
| Unpivot | 列转行 | 列转行操作 |

### 5.2 转换器接口

```java
public interface DataTransform {
    // 转换器名称
    String getName();
    
    // 配置参数
    void configure(Map<String, Object> params);
    
    // 执行转换
    List<Map<String, Object>> transform(List<Map<String, Object>> input);
    
    // 单条转换
    Map<String, Object> transformRow(Map<String, Object> row);
    
    // 校验配置
    ValidationResult validate();
}
```

### 5.3 转换引擎执行流程

```
┌──────────┐    ┌──────────┐    ┌──────────┐    ┌──────────┐
│ 输入数据  │───▶│ 转换链1  │───▶│ 转换链2  │───▶│ 输出数据  │
│          │    │ (过滤)   │    │ (聚合)   │    │          │
└──────────┘    └──────────┘    └──────────┘    └──────────┘
                     │               │
                     ▼               ▼
              ┌──────────┐   ┌──────────┐
              │ 校验     │   │ 校验     │
              └──────────┘   └──────────┘
```

---

## 6. 数据加载引擎

### 6.1 加载模式

| 模式 | 说明 | SQL |
|------|------|-----|
| APPEND | 追加 | INSERT INTO target SELECT ... |
| OVERWRITE | 覆盖 | TRUNCATE TABLE target; INSERT INTO ... |
| UPDATE | 更新 | UPDATE target SET ... WHERE ... |
| UPSERT | 合并 | INSERT ... ON DUPLICATE KEY UPDATE ... |
| REPLACE | 替换 | REPLACE INTO ... |

### 6.2 批量加载器

```java
@Component
public class BatchLoader {
    
    // 批量写入
    public LoadResult batchLoad(Connection conn, String targetTable, 
                                 List<Map<String, Object>> data, LoadConfig config) {
        // 1. 动态建表（如果需要）
        if (config.isAutoCreateTable()) {
            autoCreateTable(conn, targetTable, data.get(0));
        }
        
        // 2. 根据模式执行写入
        switch (config.getLoadMode()) {
            case APPEND:
                return batchInsert(conn, targetTable, data);
            case OVERWRITE:
                truncateTable(conn, targetTable);
                return batchInsert(conn, targetTable, data);
            case UPSERT:
                return batchUpsert(conn, targetTable, data);
            default:
                throw new UnsupportedLoadModeException(config.getLoadMode());
        }
    }
    
    // 批量INSERT
    private LoadResult batchInsert(Connection conn, String table, List<Map<String, Object>> data) {
        String sql = buildInsertSql(table, data.get(0));
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int totalRows = 0;
            conn.setAutoCommit(false);
            
            for (Map<String, Object> row : data) {
                setParameters(ps, row);
                ps.addBatch();
                totalRows++;
                
                if (totalRows % 10000 == 0) {
                    ps.executeBatch();
                    conn.commit();
                }
            }
            
            ps.executeBatch();
            conn.commit();
            
            return LoadResult.success(totalRows);
        } catch (SQLException e) {
            conn.rollback();
            return LoadResult.failed(e.getMessage());
        }
    }
}
```

---

## 7. 增量同步（CDC）设计

### 7.1 CDC架构

```
┌──────────┐    ┌──────────┐    ┌──────────┐    ┌──────────┐
│ 源数据库  │───▶│ CDC采集  │───▶│ Kafka    │───▶│ 目标写入 │
│ (Binlog) │    │ (Debezium)│    │          │    │          │
└──────────┘    └──────────┘    └──────────┘    └──────────┘
```

### 7.2 位点管理

```java
@Component
public class CdcOffsetManager {
    
    // 保存位点
    public void saveOffset(Long taskId, String offsetType, String offsetValue);
    
    // 获取上次位点
    public String getOffset(Long taskId);
    
    // 更新位点（增量）
    public void updateOffset(Long taskId, String newOffset);
    
    // 重置位点
    public void resetOffset(Long taskId);
}
```

### 7.3 断点续传

```java
@Service
public class ResumeService {
    
    // 从断点恢复执行
    public void resume(Long taskId, String executionId) {
        // 1. 获取上次执行状态
        TaskExecution lastExec = getExecution(taskId);
        
        // 2. 获取已完成的节点
        Set<String> completedNodes = lastExec.getCompletedNodes();
        
        // 3. 获取失败节点的位点
        String failedNodeId = lastExec.getFailedNodeId();
        Object checkpoint = getCheckpoint(failedNodeId);
        
        // 4. 从失败节点重新执行
        dagScheduler.resumeFromNode(taskId, failedNodeId, checkpoint);
    }
}
```

---

## 8. 并行执行设计

### 8.1 线程池配置

```java
@Configuration
public class EtlThreadPoolConfig {
    
    @Bean("etlExecutor")
    public ThreadPoolTaskExecutor etlExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(10);
        executor.setMaxPoolSize(50);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("etl-worker-");
        executor.setRejectedExecutionHandler(new CallerRunsPolicy());
        return executor;
    }
}
```

### 8.2 并行执行策略

```java
@Service
public class ParallelExecutor {
    
    public void execute(DagGraph graph) {
        List<List<String>> layers = dagScheduler.getParallelLayers(graph);
        
        for (List<String> layer : layers) {
            // 同一层的节点并行执行
            List<CompletableFuture<Void>> futures = layer.stream()
                .map(nodeId -> CompletableFuture.runAsync(() -> {
                    executeNode(nodeId);
                }, etlExecutor))
                .collect(Collectors.toList());
            
            // 等待当前层全部完成
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
            
            // 检查是否有失败节点
            checkLayerResult(layer);
        }
    }
}
```

---

## 9. 数据质量校验

### 9.1 校验规则

| 规则类型 | 说明 | 配置 |
|----------|------|------|
| NOT_NULL | 非空校验 | 字段列表 |
| UNIQUE | 唯一性校验 | 字段列表 |
| RANGE | 范围校验 | 字段+最小值+最大值 |
| FORMAT | 格式校验 | 字段+正则表达式 |
| ENUM | 枚举校验 | 字段+允许值列表 |
| REFERENTIAL | 引用完整性 | 字段+目标表+目标字段 |
| CUSTOM_SQL | 自定义SQL | SQL语句 |
| FRESHNESS | 数据新鲜度 | 表+时间字段+最大允许延迟 |
| VOLUME | 数据量校验 | 表+最小行数+最大行数 |
| SCHEMA | Schema一致性 | 表结构与预期对比 |

### 9.2 校验执行

```java
@Component
public class QualityChecker {
    
    public QualityResult check(Long datasourceId, List<QualityRule> rules) {
        QualityResult result = new QualityResult();
        
        for (QualityRule rule : rules) {
            RuleCheckResult checkResult = executeRule(datasourceId, rule);
            result.addCheckResult(rule, checkResult);
            
            if (!checkResult.isPassed() && rule.getAction() == CheckAction.ABORT) {
                throw new QualityCheckFailedException(rule, checkResult);
            }
        }
        
        return result;
    }
    
    private RuleCheckResult executeRule(Long datasourceId, QualityRule rule) {
        switch (rule.getRuleType()) {
            case NOT_NULL:
                return checkNotNull(datasourceId, rule);
            case UNIQUE:
                return checkUnique(datasourceId, rule);
            case CUSTOM_SQL:
                return checkCustomSql(datasourceId, rule);
            // ...
            default:
                throw new UnsupportedRuleTypeException(rule.getRuleType());
        }
    }
}
```

---

## 10. 监控与告警

### 10.1 执行监控指标

| 指标 | 说明 | 采集方式 |
|------|------|----------|
| task_execution_count | 任务执行次数 | 计数器 |
| task_success_rate | 任务成功率 | 比率 |
| task_duration_ms | 任务执行耗时 | 直方图 |
| task_input_rows | 输入数据量 | 计数器 |
| task_output_rows | 输出数据量 | 计数器 |
| task_error_count | 任务失败次数 | 计数器 |
| cdc_delay_ms | CDC延迟 | Gauge |
| node_parallel_count | 并行节点数 | Gauge |

### 10.2 告警规则

| 告警 | 条件 | 通知方式 |
|------|------|----------|
| 任务执行失败 | status=FAILED | 钉钉/飞书/邮件 |
| 任务超时 | duration > timeout | 钉钉/飞书 |
| CDC延迟过大 | delay > 300s | 钉钉/飞书 |
| 连续失败3次 | fail_count >= 3 | 钉钉/飞书/邮件 |

---

## 行业对标分析（基于Top 20 BI工具）

> 参考文档：全球Top20+中国Top5_BI工具综合分析报告

### ETL能力行业对比

| 对标维度 | 行业标杆（Top 20） | SBAI目标 | 差距分析 | 改进措施 |
|---------|-------------------|---------|---------|---------|
| ETL工具 | Power Query(M语言)，Tableau Prep，Pentaho | Flink ETL引擎 | SBAI实时ETL更强大 | 优化Flink实时ETL性能 |
| 吞吐量 | Power BI 10-100万行/s，Tableau 10-50万行/s | >10万行/s | 达到行业下限 | 优化Flink并行度+批处理 |
| 增量同步 | Power BI增量刷新，Tableau Incremental | CDC+增量同步 | SBAI支持CDC实时同步 | 保持当前CDC架构 |
| 可视化ETL | Tableau Prep（可视化），FineBI（内置ETL） | 可视化DAG编辑 | SBAI需达到Tableau水平 | 优化DAG编辑器交互体验 |
| 数据质量 | Power BI Dataflows，Qlik数据质量 | 质量校验全覆盖 | SBAI需达到Qlik水平 | 增强质量校验规则引擎 |
| 调度策略 | Airflow（行业标准），Power BI计划刷新 | Airflow调度 | 与行业一致 | 保持当前Airflow调度 |

### 行业最佳实践借鉴

1. **Tableau Prep可视化ETL**：Tableau Prep提供可视化数据准备体验，SBAI应优化DAG编辑器的交互设计
2. **Power Query M语言**：微软Power Query通过M语言实现强大ETL能力，SBAI应建立ETL脚本化能力
3. **Pentaho ETL+BI一体**：Hitachi Vantara的Pentaho将ETL和BI整合，SBAI应优化ETL与OLAP的无缝集成

### SBAI差异化优势

- **Flink实时ETL**：SBAI采用Flink实时ETL引擎，支持CDC+流式处理，优于Power Query/Tableau Prep的批处理模式
- **DAG可视化编辑**：SBAI提供可视化DAG编辑器，与Tableau Prep对齐，优于传统脚本式ETL
- **数据质量校验**：SBAI内置10种质量校验规则，与Qlik数据质量对齐，优于仅支持基础校验的竞品
