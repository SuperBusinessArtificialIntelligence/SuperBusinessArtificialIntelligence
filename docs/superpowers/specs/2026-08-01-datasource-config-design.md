# SBAI 数据源类型配置系统设计文档

日期：2026-08-01
状态：已批准

## 背景

当前 `New.vue` 数据源创建向导的连接配置表单为固定字段（name/host/port/database/username/password/ssl），所有类型共用；数据库仅种子 4 种类型（MySQL/PostgreSQL/ClickHouse/Oracle）；后端 7 个 per-DB JDBC 适配器仅读取固定字段。本次基于 [Superset 数据库连接文档](https://superset.org.cn/docs/configuration/databases/) 完善**每个数据源类别的专属配置**，实现前端动态表单 + 后端适配器全改。

## 目标

1. 前端按所选类型动态渲染配置字段，提供连接串实时预览与配置提示
2. 覆盖 50+ 数据源类型（Superset 支持清单 + 信创类型）
3. 后端通用 JDBC 适配器支持全部 JDBC 类型；原生适配器支持非 JDBC 类型
4. 非关系型分类跳过"选择表"步骤

## A. 前端

### A1. 新增 `src/config/datasource-types.js`

类型配置注册表，结构：

```js
export const DATASOURCE_TYPES = {
  MYSQL: {
    code: 'MYSQL', name: 'MySQL', category: 'RDBMS', defaultPort: 3306,
    uriTemplate: 'mysql://{username}:{password}@{host}:{port}/{database}',
    help: '...',
    fields: [
      { key: 'host', label: 'ds.host', type: 'text', required: true, placeholder: 'ds.phHost' },
      { key: 'port', label: 'ds.port', type: 'number', default: 3306, required: true },
      { key: 'database', label: 'ds.database', type: 'text', required: true },
      { key: 'username', label: 'ds.username', type: 'text' },
      { key: 'password', label: 'ds.password', type: 'password' },
      { key: 'ssl', label: 'ds.enableSsl', type: 'switch' }
    ]
  },
  // ... 50+ types
};
```

字段类型支持：`text / password / number / switch / select(textarea / options) / textarea`

通用字段（name、host、port、database、username、password、ssl）通过一个 `commonFields()` 帮助函数生成，类型特有字段单独声明。

### A2. 改造 `New.vue`

- 连接配置步骤按 `selectedSubtype` 对应的 schema 渲染字段（使用 PrimeVue 组件：InputText / InputNumber / InputSwitch / Select / Textarea / FileUpload）
- 选择类型时自动填充 defaultPort
- 实时连接串预览：将 `uriTemplate` 中 `{key}` 替换为表单值，密码字段打码为 `******`，仅作展示
- 类型 `help` 文本展示在表单下方
- `buildFormData()` 遍历 schema fields 生成 `connConfigJson`
- 编辑模式：按 schema 从已有 `connConfigJson` 回填；`selectedSubtype` 恢复
- 分类 `Cache / Search / File / API / 'Message Queue' / MQ` 跳过"选择表"步骤（step 3→4 直接进确认）

### A3. i18n

在 zh / en / ja / ko / zh-TW 的 `ds.*` 段新增字段标签 key（如 `authSource`、`bootstrapServers`、`saslMechanism`、`scheme`、`filePath`、`endpointUrl`、`projectId`、`account`、`warehouse` 等）。

## B. 后端数据模型

### B1. 迁移

```sql
ALTER TABLE t_connector_type ADD COLUMN url_template VARCHAR(512) COMMENT 'JDBC URL模板' AFTER default_port;
```

### B2. 种子数据（50+ 类型）

按分类覆盖：RDBMS（MySQL/PostgreSQL/Oracle/SQL Server/达梦/人大金仓/TiDB/OceanBase/PolarDB）、OLAP（ClickHouse/Doris/StarRocks/Hive/Presto/Trino/Impala/SparkSQL/Kylin/Databend）、NoSQL（MongoDB/HBase/Cassandra）、Cache（Redis）、Search（Elasticsearch/Solr）、File（Excel/CSV/JSON/Parquet）、API（REST/GraphQL）、MQ（Kafka/RabbitMQ/RocketMQ）、Cloud（BigQuery/Snowflake/Redshift/Athena/Impala）。

JDBC 类型携带 `driver_class + default_port + url_template`；非 JDBC 类型 `url_template` 为空。

## C. 后端适配器架构重构

### C1. 接口重构

`DataSourceAdapter` 改为以 `DataSourceConfig` 为参数（适配器自管连接）：

```java
public interface DataSourceAdapter {
    boolean testConnection(DataSourceConfig config);
    List<String> getSchemas(DataSourceConfig config);
    List<String> getTables(DataSourceConfig config, String schema);
    List<ColumnInfo> getColumns(DataSourceConfig config, String schema, String table);
    List<Map<String, Object>> executeQuery(DataSourceConfig config, String query);
    default List<String> supportedTypeCodes() { return List.of(); }
    default boolean supportsJdbc() { return true; }
}
```

`DataSourceService` 全部改为直接调用 adapter 方法，不再在服务层管理 Connection。

### C2. `GenericJdbcAdapter`

- 从类型表读取 `url_template + driver_class`，将 `{host}/{port}/{database}` 等占位符替换为 config 值构建 JDBC URL
- Hikari 连接池构建 + test / schemas / tables / columns / query 全流程
- 注册给所有"有 url_template 且无专用适配器"的类型
- 删除现有 per-DB 适配器（Mysql/Postgresql/Oracle/SqlServer/ClickHouse/Hive）

### C3. 原生适配器（非 JDBC，`supportsJdbc()=false`）

| 适配器 | 类型 | 测试 | 元数据 |
|--------|------|------|--------|
| MongoDbAdapter | mongodb | MongoClient ping | 库→集合→示例字段 |
| RedisAdapter | redis | PING | DB 索引→key 类型→空 |
| ElasticsearchAdapter | elasticsearch | `GET /` | 索引→索引→mapping 字段 |
| SolrAdapter | solr | core 列表 | core→collection→字段 |
| KafkaAdapter | kafka | broker metadata | topics→topics |
| RabbitMqAdapter | rabbitmq | 连接+queues | vhost→queues |
| RocketMqAdapter | rocketmq | 连接 | topic 列表 |
| FileAdapter | excel/csv/json/parquet | 文件存在可读 | sheet/文件→表→表头列 |
| ApiAdapter | rest/graphql | HTTP 探活 | endpoint 列表→字段 |
| BigQueryAdapter | bigquery | 服务账号鉴权 | dataset→table→schema |
| SnowflakeAdapter | snowflake | JDBC 连接 | schema→table→column |
| CassandraAdapter | cassandra | 连接 | keyspace→table→column |

非 JDBC 类型 `executeQuery` 返回"该类型暂不支持 SQL 查询"或按原生能力（ES/Mongo）实现。

### C4. `ConnectionPoolManager`

构造时从 `DataSourceTypeDao` 加载全部类型，映射：专用适配器（`supportedTypeCodes()`）优先，其余有 `url_template` 的归 `GenericJdbcAdapter`；`getAdapter` 按 code 查找，找不到抛异常。

## D. 依赖（pom.xml 新增）

- MongoDB: `org.mongodb:mongodb-driver-sync`
- Redis: `redis.clients:jedis`
- ES: `co.elastic.clients:elasticsearch-java`（或 rest-client + Jackson）
- Kafka: `org.apache.kafka:kafka-clients`
- RabbitMQ: `com.rabbitmq:amqp-client`
- RocketMQ: `org.apache.rocketmq:rocketmq-client`
- Excel: `org.apache.poi:poi-ooxml`
- Parquet: `org.apache.parquet:parquet-hadoop`（含 shaded hadoop）
- BigQuery: `com.google.cloud:google-cloud-bigquery`

注：Athena / Databend / HBase 为 JDBC 类型，走 `GenericJdbcAdapter`；Athena 驱动（`com.amazon.athena.jdbc.AthenaDriver`）不在 Maven Central，依赖缺失时连接测试会提示安装驱动，配置仍可保存。

## E. 测试

- 前端 `npm run build` 通过
- 后端 `mvn compile` 通过
- 手工验证：各分类字段渲染、默认端口、连接串预览、编辑回填、非关系型跳步

## 不在范围

- 数据源密码加密存储（沿用现有明文 JSON，另立专项）
- 各原生类型的完整 SQL 查询方言（ES/Mongo 基础查询除外）
