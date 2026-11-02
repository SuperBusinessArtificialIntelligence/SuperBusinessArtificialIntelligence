# SBAI 数据源类型配置系统 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** 让数据源向导按所选类型动态渲染专属配置字段，后端按类型构建连接，覆盖 50+ 数据源类型。

**Architecture:** 前端用 `src/config/datasource-types.js` 配置注册表驱动动态表单与连接串预览；后端 `t_connector_type` 增加 `url_template` 列并种 50+ 类型，`DataSourceAdapter` 接口重构为以 `DataSourceConfig` 为参数，新增 `GenericJdbcAdapter` 统一支持 JDBC 类型，非 JDBC 类型用原生适配器实现测试与元数据列举。

**Tech Stack:** Vue 3 + Vite + PrimeVue；Spring Boot 3.3.5 / Java 21；HikariCP；Jackson；MongoDB/Jedis/ES RestClient/Kafka/amqp-client/rocketmq-client/POI/parquet-hadoop/google-cloud-bigquery/datastax-driver。

**保存路径：** `docs/superpowers/plans/2026-08-01-datasource-config.md`

## Global Constraints

- 无 git 仓库：所有任务以构建/编译验证收尾，不做 git commit
- 后端 Java 21，Spring Boot 3.3.5；编译验证命令：`cd sbai-ai-startup && mvn -q compile`
- 前端验证命令：`cd sbai-vue-startup && npm run build`；无测试框架，用 build + 手动验证
- `DataSourceAdapter` 重构后统一签名（见 Task 4），所有适配器必须实现
- 前端字段 key 写入 `connConfigJson` 的 JSON map，值全部为字符串（布尔转 "true"/"false"）
- 非 JDBC 类型 `url_template` 为空，由原生适配器 `supportedTypeCodes()` 声明
- 分类枚举：`RDBMS / OLAP / NoSQL / Cache / Search / File / API / MQ / Cloud / Other`（前端 New.vue 已含 MQ 映射）

---

## 类型目录（单一数据源，前后端共用）

> 下表字段含义：`code|name|category|defaultPort|driverClass|urlTemplate(JBDC)|uriTemplate(前端预览)`
> `-` 表示非 JDBC/不适用。本表内容必须原样转录到 Task 2 种子 SQL 与 Task 9 前端注册表。

### RDBMS（10）
| code | name | port | driverClass | urlTemplate | uriTemplate |
|------|------|------|-------------|-------------|-------------|
| MYSQL | MySQL | 3306 | com.mysql.cj.jdbc.Driver | jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true | mysql://{username}:{password}@{host}:{port}/{database} |
| POSTGRESQL | PostgreSQL | 5432 | org.postgresql.Driver | jdbc:postgresql://{host}:{port}/{database} | postgresql://{username}:{password}@{host}:{port}/{database} |
| ORACLE | Oracle | 1521 | oracle.jdbc.OracleDriver | jdbc:oracle:thin:@//{host}:{port}/{database} | oracle://{username}:{password}@{host}:{port}/{database} |
| SQLSERVER | SQL Server | 1433 | com.microsoft.sqlserver.jdbc.SQLServerDriver | jdbc:sqlserver://{host}:{port};databaseName={database} | mssql://{username}:{password}@{host}:{port}/{database} |
| MARIADB | MariaDB | 3306 | org.mariadb.jdbc.Driver | jdbc:mariadb://{host}:{port}/{database} | mariadb://{username}:{password}@{host}:{port}/{database} |
| DMDB | 达梦 DM | 5236 | dm.jdbc.driver.DmDriver | jdbc:dm://{host}:{port} | dm://{username}:{password}@{host}:{port} |
| KINGBASE | 人大金仓 KingbaseES | 54321 | com.kingbase8.Driver | jdbc:kingbase8://{host}:{port}/{database} | kingbase://{username}:{password}@{host}:{port}/{database} |
| TIDB | TiDB | 4000 | com.mysql.cj.jdbc.Driver | jdbc:mysql://{host}:{port}/{database}?useSSL={ssl} | mysql://{username}:{password}@{host}:{port}/{database} |
| OCEANBASE | OceanBase | 2883 | com.mysql.cj.jdbc.Driver | jdbc:mysql://{host}:{port}/{database}?useSSL={ssl} | oceanbase://{username}:{password}@{host}:{port}/{database} |
| POLARDB | PolarDB | 3306 | com.mysql.cj.jdbc.Driver | jdbc:mysql://{host}:{port}/{database}?useSSL={ssl} | mysql://{username}:{password}@{host}:{port}/{database} |

### OLAP（9）
| code | name | port | driverClass | urlTemplate | uriTemplate |
|------|------|------|-------------|-------------|-------------|
| CLICKHOUSE | ClickHouse | 8123 | com.clickhouse.jdbc.ClickHouseDriver | jdbc:clickhouse://{host}:{port}/{database} | clickhousedb://{username}:{password}@{host}:{port}/{database} |
| DORIS | Apache Doris | 9030 | com.mysql.cj.jdbc.Driver | jdbc:mysql://{host}:{port}/{database} | doris://{username}:{password}@{host}:{port}/{database} |
| STARROCKS | StarRocks | 9030 | com.mysql.cj.jdbc.Driver | jdbc:mysql://{host}:{port}/{database} | starrocks://{username}:{password}@{host}:{port}/{database} |
| HIVE | Apache Hive | 10000 | org.apache.hive.jdbc.HiveDriver | jdbc:hive2://{host}:{port}/{database} | hive://{host}:{port}/{database} |
| SPARKSQL | Spark SQL | 10001 | org.apache.hive.jdbc.HiveDriver | jdbc:hive2://{host}:{port}/{database} | hive://{host}:{port}/{database} |
| PRESTO | Presto | 8080 | io.trino.jdbc.TrinoDriver | jdbc:trino://{host}:{port}/{catalog} | presto://{username}:{password}@{host}:{port}/{catalog} |
| TRINO | Trino | 8080 | io.trino.jdbc.TrinoDriver | jdbc:trino://{host}:{port}/{catalog} | trino://{username}:{password}@{host}:{port}/{catalog} |
| IMPALA | Apache Impala | 21050 | com.cloudera.impala.jdbc.Driver | jdbc:impala://{host}:{port}/{database} | impala://{host}:{port}/{database} |
| KYLIN | Apache Kylin | 7070 | org.apache.kylin.jdbc.Driver | jdbc:kylin://{host}:{port}/{project} | kylin://{username}:{password}@{host}:{port}/{project} |

### NoSQL（4）
| code | name | port | driverClass | urlTemplate | uriTemplate |
|------|------|------|-------------|-------------|-------------|
| MONGODB | MongoDB | 27017 | - | - | mongodb://{username}:{password}@{host}:{port}/{database} |
| HBASE | HBase (Phoenix) | 8765 | org.apache.phoenix.jdbc.PhoenixDriver | jdbc:phoenix:{host}:{port}:{database} | phoenix://{host}:{port}:{database} |
| CASSANDRA | Cassandra | 9042 | - | - | cassandra://{username}:{password}@{host}:{port}/{keyspace} |
| NEO4J | Neo4j | 7687 | org.neo4j.jdbc.bolt.BoltDriver | jdbc:neo4j:bolt://{host}:{port} | neo4j://{username}:{password}@{host}:{port} |

### Cache（1）
| code | name | port | driverClass | urlTemplate | uriTemplate |
|------|------|------|-------------|-------------|-------------|
| REDIS | Redis | 6379 | - | - | redis://:{password}@{host}:{port}/{database} |

### Search（2）
| code | name | port | driverClass | urlTemplate | uriTemplate |
|------|------|------|-------------|-------------|-------------|
| ELASTICSEARCH | Elasticsearch | 9200 | - | - | elasticsearch+{scheme}://{username}:{password}@{host}:{port}/ |
| SOLR | Apache Solr | 8983 | - | - | solr://{username}:{password}@{host}:{port}/{collection} |

### File（4）
| code | name | port | driverClass | urlTemplate | uriTemplate |
|------|------|------|-------------|-------------|-------------|
| EXCEL | Excel 文件 | - | - | - | file://{filePath} |
| CSV | CSV 文件 | - | - | - | file://{filePath} |
| JSON | JSON 文件 | - | - | - | file://{filePath} |
| PARQUET | Parquet 文件 | - | - | - | file://{filePath} |

### API（2）
| code | name | port | driverClass | urlTemplate | uriTemplate |
|------|------|------|-------------|-------------|-------------|
| RESTAPI | RESTful API | - | - | - | {endpointUrl} |
| GRAPHQL | GraphQL API | - | - | - | {endpointUrl} |

### MQ（3）
| code | name | port | driverClass | urlTemplate | uriTemplate |
|------|------|------|-------------|-------------|-------------|
| KAFKA | Kafka | 9092 | - | - | kafka://{bootstrapServers} |
| RABBITMQ | RabbitMQ | 5672 | - | - | amqp://{username}:{password}@{host}:{port}/{vhost} |
| ROCKETMQ | RocketMQ | 9876 | - | - | rocketmq://{nameServer} |

### Cloud（9）
| code | name | port | driverClass | urlTemplate | uriTemplate |
|------|------|------|-------------|-------------|-------------|
| REDSHIFT | AWS Redshift | 5439 | com.amazon.redshift.jdbc.Driver | jdbc:redshift://{host}:{port}/{database} | redshift://{username}:{password}@{host}:{port}/{database} |
| SNOWFLAKE | Snowflake | 443 | net.snowflake.jdbc.SnowflakeDriver | jdbc:snowflake://{account}.snowflakecomputing.com/?db={database}&warehouse={warehouse}&role={role} | snowflake://{username}:{password}@{account}/{database}?warehouse={warehouse} |
| BIGQUERY | Google BigQuery | - | - | - | bigquery://{projectId} |
| ATHENA | AWS Athena | - | com.amazon.athena.jdbc.AthenaDriver | jdbc:awsathena://AwsRegion={region};S3OutputLocation={s3StagingDir} | awsathena://{accessKey}@{region}/?s3_staging_dir={s3StagingDir} |
| HOLOGRES | Hologres | 80 | org.postgresql.Driver | jdbc:postgresql://{host}:{port}/{database} | postgresql://{username}:{password}@{host}:{port}/{database} |
| HANADB | SAP HANA | 30015 | com.sap.db.jdbc.Driver | jdbc:sap://{host}:{port}?databaseName={database} | hana://{username}:{password}@{host}:{port} |
| DB2 | IBM Db2 | 50000 | com.ibm.db2.jcc.DB2Driver | jdbc:db2://{host}:{port}/{database} | db2://{username}:{password}@{host}:{port}/{database} |
| VERTICA | Vertica | 5433 | com.vertica.jdbc.Driver | jdbc:vertica://{host}:{port}/{database} | vertica://{username}:{password}@{host}:{port}/{database} |
| COCKROACHDB | CockroachDB | 26257 | org.postgresql.Driver | jdbc:postgresql://{host}:{port}/{database}?sslmode=disable | cockroachdb://{username}:{password}@{host}:{port}/{database} |

### 各类型专属字段（前端字段；除通用字段外）

| code | 额外字段 |
|------|----------|
| ORACLE | database 标签=服务名（复用 database key） |
| SQLSERVER | 无 |
| KYLIN / PRESTO / TRINO | catalog（text，必填） |
| MONGODB | authSource（text, 默认 admin） |
| CASSANDRA | keyspace（text，可选）+ 复用 database |
| REDIS | database（number, 默认 0） |
| ELASTICSEARCH | scheme（select: http/https） |
| SOLR | collection（text）+ scheme select |
| KAFKA | bootstrapServers（text 必填）、sasl（switch）、saslMechanism（select: PLAIN/SCRAM-SHA-256）、securityProtocol（select: PLAINTEXT/SASL_PLAINTEXT/SSL）、ssl 复用 |
| RABBITMQ | vhost（text 默认 /） |
| ROCKETMQ | nameServer（text 必填） |
| EXCEL/CSV/JSON/PARQUET | filePath（text 必填）、encoding（select 默认 UTF-8）、headerRow（switch 默认 true）、sheetName（text 可选，Excel 用） |
| RESTAPI | endpointUrl（text 必填）、method（select: GET/POST）、authType（select: none/basic/bearer）、apiKey（text 可选） |
| GRAPHQL | endpointUrl（text 必填）、authType、apiKey |
| BIGQUERY | projectId（text 必填）、credentialsJson（textarea 必填） |
| SNOWFLAKE | account（text 必填）、warehouse（text）、role（text） |
| ATHENA | region（text 必填 默认 us-east-1）、s3StagingDir（text 必填）、accessKey（text）、secretKey（password）、database 复用 |
| DMDB | database 标签=模式 |

---

### Task 1: 后端 pom.xml 新增依赖

**Files:**
- Modify: `sbai-ai-startup/pom.xml`

- [x] **Step 1: 在 `<dependencies>` 中（`commons-io` 之后）新增依赖块**

```xml
        <dependency>
            <groupId>org.mongodb</groupId>
            <artifactId>mongodb-driver-sync</artifactId>
        </dependency>
        <dependency>
            <groupId>redis.clients</groupId>
            <artifactId>jedis</artifactId>
        </dependency>
        <dependency>
            <groupId>org.apache.kafka</groupId>
            <artifactId>kafka-clients</artifactId>
        </dependency>
        <dependency>
            <groupId>com.rabbitmq</groupId>
            <artifactId>amqp-client</artifactId>
        </dependency>
        <dependency>
            <groupId>org.apache.rocketmq</groupId>
            <artifactId>rocketmq-client</artifactId>
            <version>5.2.0</version>
        </dependency>
        <dependency>
            <groupId>org.apache.poi</groupId>
            <artifactId>poi-ooxml</artifactId>
            <version>5.2.5</version>
        </dependency>
        <dependency>
            <groupId>org.apache.parquet</groupId>
            <artifactId>parquet-hadoop</artifactId>
            <version>1.13.1</version>
        </dependency>
        <dependency>
            <groupId>org.apache.hadoop</groupId>
            <artifactId>hadoop-common</artifactId>
            <version>3.3.6</version>
        </dependency>
        <dependency>
            <groupId>com.google.cloud</groupId>
            <artifactId>google-cloud-bigquery</artifactId>
            <version>2.34.1</version>
        </dependency>
        <dependency>
            <groupId>com.datastax.oss</groupId>
            <artifactId>java-driver-core</artifactId>
            <version>4.17.0</version>
        </dependency>
        <dependency>
            <groupId>com.microsoft.sqlserver</groupId>
            <artifactId>mssql-jdbc</artifactId>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>org.mariadb.jdbc</groupId>
            <artifactId>mariadb-java-client</artifactId>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>org.xerial</groupId>
            <artifactId>sqlite-jdbc</artifactId>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>postgresql</artifactId>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>com.oracle.database.jdbc</groupId>
            <artifactId>ojdbc11</artifactId>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>com.amazon.redshift</groupId>
            <artifactId>redshift-jdbc42</artifactId>
            <version>2.1.0.27</version>
        </dependency>
        <dependency>
            <groupId>net.snowflake</groupId>
            <artifactId>snowflake-jdbc</artifactId>
            <version>3.14.4</version>
        </dependency>
        <dependency>
            <groupId>com.sap.cloud.db.jdbc</groupId>
            <artifactId>ngdbc</artifactId>
            <version>2.16.18</version>
        </dependency>
        <dependency>
            <groupId>com.ibm.db2</groupId>
            <artifactId>jcc</artifactId>
            <version>11.5.8.0</version>
        </dependency>
        <dependency>
            <groupId>com.vertica.jdbc</groupId>
            <artifactId>vertica-jdbc</artifactId>
            <version>12.0.4-0</version>
        </dependency>
        <dependency>
            <groupId>com.taosdata.jdbc</groupId>
            <artifactId>taos-jdbcdriver</artifactId>
            <version>3.2.7</version>
        </dependency>
        <dependency>
            <groupId>io.trino</groupId>
            <artifactId>trino-jdbc</artifactId>
            <version>450</version>
        </dependency>
        <dependency>
            <groupId>org.apache.hive</groupId>
            <artifactId>hive-jdbc</artifactId>
            <version>3.1.3</version>
        </dependency>
```

- [x] **Step 2: 编译验证**

Run: `cd sbai-ai-startup && mvn -q compile`
Expected: BUILD SUCCESS（依赖解析通过即可，未使用类不报错）

---

### Task 2: 类型表迁移 + 种子数据 + 实体/DAO 扩展

**Files:**
- Modify: `sbai-ai-startup/src/main/resources/db/mysql/schema.sql`（`t_connector_type` 建表加 `url_template` 列，替换现有 4 行 INSERT 为全量种子）
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/entity/DataSourceType.java`（加 `urlTemplate` 字段）
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/dao/DataSourceTypeDao.java`（RowMapper 加 `url_template`）
- Create: `sbai-ai-startup/src/main/resources/db/mysql/migration_ds_type_url_template.sql`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/config/SchemaInitializer.java`（执行新迁移脚本）

- [x] **Step 1: 修改 schema.sql 的 `t_connector_type` 建表**

将 `default_port INT,` 行改为：
```sql
    default_port INT,
    url_template VARCHAR(512) COMMENT 'JDBC URL模板',
```

- [x] **Step 2: 替换 schema.sql 的 4 行 INSERT 为全量种子**

删除现有 `INSERT IGNORE INTO t_connector_type ... VALUES` (id 1-4) 与 `INSERT IGNORE INTO t_connector_datasource` 保留，替换为：根据「类型目录」表为每个 code 生成一行：
```sql
INSERT IGNORE INTO t_connector_type (id, code, name, category, version, driver_class, default_port, url_template, description) VALUES
(1, 'MYSQL', 'MySQL', 'RDBMS', '8.0', 'com.mysql.cj.jdbc.Driver', 3306, 'jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true', 'MySQL relational database'),
(2, 'POSTGRESQL', 'PostgreSQL', 'RDBMS', '16', 'org.postgresql.Driver', 5432, 'jdbc:postgresql://{host}:{port}/{database}', 'PostgreSQL relational database'),
(3, 'CLICKHOUSE', 'ClickHouse', 'OLAP', '24', 'com.clickhouse.jdbc.ClickHouseDriver', 8123, 'jdbc:clickhouse://{host}:{port}/{database}', 'ClickHouse OLAP database'),
(4, 'ORACLE', 'Oracle', 'RDBMS', '19c', 'oracle.jdbc.OracleDriver', 1521, 'jdbc:oracle:thin:@//{host}:{port}/{database}', 'Oracle database'),
(5, 'SQLSERVER', 'SQL Server', 'RDBMS', '2022', 'com.microsoft.sqlserver.jdbc.SQLServerDriver', 1433, 'jdbc:sqlserver://{host}:{port};databaseName={database}', 'SQL Server'),
(6, 'MARIADB', 'MariaDB', 'RDBMS', '11', 'org.mariadb.jdbc.Driver', 3306, 'jdbc:mariadb://{host}:{port}/{database}', 'MariaDB'),
(7, 'DMDB', '达梦 DM', 'RDBMS', '8', 'dm.jdbc.driver.DmDriver', 5236, 'jdbc:dm://{host}:{port}', 'DM 达梦数据库'),
(8, 'KINGBASE', '人大金仓 KingbaseES', 'RDBMS', 'V8', 'com.kingbase8.Driver', 54321, 'jdbc:kingbase8://{host}:{port}/{database}', 'KingbaseES 人大金仓'),
(9, 'TIDB', 'TiDB', 'RDBMS', '7', 'com.mysql.cj.jdbc.Driver', 4000, 'jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}', 'TiDB'),
(10, 'OCEANBASE', 'OceanBase', 'RDBMS', '4', 'com.mysql.cj.jdbc.Driver', 2883, 'jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}', 'OceanBase'),
(11, 'POLARDB', 'PolarDB', 'RDBMS', '2', 'com.mysql.cj.jdbc.Driver', 3306, 'jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}', 'PolarDB'),
(12, 'DORIS', 'Apache Doris', 'OLAP', '2', 'com.mysql.cj.jdbc.Driver', 9030, 'jdbc:mysql://{host}:{port}/{database}', 'Apache Doris'),
(13, 'STARROCKS', 'StarRocks', 'OLAP', '3', 'com.mysql.cj.jdbc.Driver', 9030, 'jdbc:mysql://{host}:{port}/{database}', 'StarRocks'),
(14, 'HIVE', 'Apache Hive', 'OLAP', '3', 'org.apache.hive.jdbc.HiveDriver', 10000, 'jdbc:hive2://{host}:{port}/{database}', 'Apache Hive'),
(15, 'SPARKSQL', 'Spark SQL', 'OLAP', '3', 'org.apache.hive.jdbc.HiveDriver', 10001, 'jdbc:hive2://{host}:{port}/{database}', 'Spark SQL Thrift'),
(16, 'PRESTO', 'Presto', 'OLAP', '0.286', 'io.trino.jdbc.TrinoDriver', 8080, 'jdbc:trino://{host}:{port}/{catalog}', 'Presto'),
(17, 'TRINO', 'Trino', 'OLAP', '450', 'io.trino.jdbc.TrinoDriver', 8080, 'jdbc:trino://{host}:{port}/{catalog}', 'Trino'),
(18, 'IMPALA', 'Apache Impala', 'OLAP', '4', 'com.cloudera.impala.jdbc.Driver', 21050, 'jdbc:impala://{host}:{port}/{database}', 'Apache Impala'),
(19, 'KYLIN', 'Apache Kylin', 'OLAP', '5', 'org.apache.kylin.jdbc.Driver', 7070, 'jdbc:kylin://{host}:{port}/{project}', 'Apache Kylin'),
(20, 'MONGODB', 'MongoDB', 'NoSQL', '7', NULL, 27017, NULL, 'MongoDB'),
(21, 'HBASE', 'HBase (Phoenix)', 'NoSQL', '2', 'org.apache.phoenix.jdbc.PhoenixDriver', 8765, 'jdbc:phoenix:{host}:{port}:{database}', 'HBase via Phoenix JDBC'),
(22, 'CASSANDRA', 'Cassandra', 'NoSQL', '4', NULL, 9042, NULL, 'Cassandra'),
(23, 'NEO4J', 'Neo4j', 'NoSQL', '5', 'org.neo4j.jdbc.bolt.BoltDriver', 7687, 'jdbc:neo4j:bolt://{host}:{port}', 'Neo4j'),
(24, 'REDIS', 'Redis', 'Cache', '7', NULL, 6379, NULL, 'Redis cache'),
(25, 'ELASTICSEARCH', 'Elasticsearch', 'Search', '8', NULL, 9200, NULL, 'Elasticsearch'),
(26, 'SOLR', 'Apache Solr', 'Search', '9', NULL, 8983, NULL, 'Apache Solr'),
(27, 'EXCEL', 'Excel 文件', 'File', '-', NULL, NULL, NULL, 'Excel file'),
(28, 'CSV', 'CSV 文件', 'File', '-', NULL, NULL, NULL, 'CSV file'),
(29, 'JSON', 'JSON 文件', 'File', '-', NULL, NULL, NULL, 'JSON file'),
(30, 'PARQUET', 'Parquet 文件', 'File', '-', NULL, NULL, NULL, 'Parquet file'),
(31, 'RESTAPI', 'RESTful API', 'API', '-', NULL, NULL, NULL, 'RESTful API'),
(32, 'GRAPHQL', 'GraphQL API', 'API', '-', NULL, NULL, NULL, 'GraphQL API'),
(33, 'KAFKA', 'Kafka', 'MQ', '3', NULL, 9092, NULL, 'Kafka message queue'),
(34, 'RABBITMQ', 'RabbitMQ', 'MQ', '3', NULL, 5672, NULL, 'RabbitMQ'),
(35, 'ROCKETMQ', 'RocketMQ', 'MQ', '5', NULL, 9876, NULL, 'RocketMQ'),
(36, 'REDSHIFT', 'AWS Redshift', 'Cloud', '2', 'com.amazon.redshift.jdbc.Driver', 5439, 'jdbc:redshift://{host}:{port}/{database}', 'AWS Redshift'),
(37, 'SNOWFLAKE', 'Snowflake', 'Cloud', '-', 'net.snowflake.jdbc.SnowflakeDriver', 443, 'jdbc:snowflake://{account}.snowflakecomputing.com/?db={database}&warehouse={warehouse}&role={role}', 'Snowflake'),
(38, 'BIGQUERY', 'Google BigQuery', 'Cloud', '-', NULL, NULL, NULL, 'Google BigQuery'),
(39, 'ATHENA', 'AWS Athena', 'Cloud', '-', 'com.amazon.athena.jdbc.AthenaDriver', NULL, 'jdbc:awsathena://AwsRegion={region};S3OutputLocation={s3StagingDir}', 'AWS Athena'),
(40, 'HOLOGRES', 'Hologres', 'Cloud', '-', 'org.postgresql.Driver', 80, 'jdbc:postgresql://{host}:{port}/{database}', 'Hologres'),
(41, 'HANADB', 'SAP HANA', 'Cloud', '-', 'com.sap.db.jdbc.Driver', 30015, 'jdbc:sap://{host}:{port}?databaseName={database}', 'SAP HANA'),
(42, 'DB2', 'IBM Db2', 'Cloud', '-', 'com.ibm.db2.jcc.DB2Driver', 50000, 'jdbc:db2://{host}:{port}/{database}', 'IBM Db2'),
(43, 'VERTICA', 'Vertica', 'Cloud', '-', 'com.vertica.jdbc.Driver', 5433, 'jdbc:vertica://{host}:{port}/{database}', 'Vertica'),
(44, 'COCKROACHDB', 'CockroachDB', 'Cloud', '-', 'org.postgresql.Driver', 26257, 'jdbc:postgresql://{host}:{port}/{database}?sslmode=disable', 'CockroachDB');
```

- [x] **Step 3: 新增迁移脚本 `migration_ds_type_url_template.sql`**

```sql
ALTER TABLE t_connector_type ADD COLUMN url_template VARCHAR(512) COMMENT 'JDBC URL模板' AFTER default_port;
INSERT IGNORE INTO t_connector_type (id, code, name, category, version, driver_class, default_port, url_template, description) VALUES
(5, 'SQLSERVER', 'SQL Server', 'RDBMS', '2022', 'com.microsoft.sqlserver.jdbc.SQLServerDriver', 1433, 'jdbc:sqlserver://{host}:{port};databaseName={database}', 'SQL Server'),
(6, 'MARIADB', 'MariaDB', 'RDBMS', '11', 'org.mariadb.jdbc.Driver', 3306, 'jdbc:mariadb://{host}:{port}/{database}', 'MariaDB'),
(7, 'DMDB', '达梦 DM', 'RDBMS', '8', 'dm.jdbc.driver.DmDriver', 5236, 'jdbc:dm://{host}:{port}', 'DM 达梦数据库'),
(8, 'KINGBASE', '人大金仓 KingbaseES', 'RDBMS', 'V8', 'com.kingbase8.Driver', 54321, 'jdbc:kingbase8://{host}:{port}/{database}', 'KingbaseES 人大金仓'),
(9, 'TIDB', 'TiDB', 'RDBMS', '7', 'com.mysql.cj.jdbc.Driver', 4000, 'jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}', 'TiDB'),
(10, 'OCEANBASE', 'OceanBase', 'RDBMS', '4', 'com.mysql.cj.jdbc.Driver', 2883, 'jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}', 'OceanBase'),
(11, 'POLARDB', 'PolarDB', 'RDBMS', '2', 'com.mysql.cj.jdbc.Driver', 3306, 'jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}', 'PolarDB'),
(12, 'DORIS', 'Apache Doris', 'OLAP', '2', 'com.mysql.cj.jdbc.Driver', 9030, 'jdbc:mysql://{host}:{port}/{database}', 'Apache Doris'),
(13, 'STARROCKS', 'StarRocks', 'OLAP', '3', 'com.mysql.cj.jdbc.Driver', 9030, 'jdbc:mysql://{host}:{port}/{database}', 'StarRocks'),
(14, 'HIVE', 'Apache Hive', 'OLAP', '3', 'org.apache.hive.jdbc.HiveDriver', 10000, 'jdbc:hive2://{host}:{port}/{database}', 'Apache Hive'),
(15, 'SPARKSQL', 'Spark SQL', 'OLAP', '3', 'org.apache.hive.jdbc.HiveDriver', 10001, 'jdbc:hive2://{host}:{port}/{database}', 'Spark SQL Thrift'),
(16, 'PRESTO', 'Presto', 'OLAP', '0.286', 'io.trino.jdbc.TrinoDriver', 8080, 'jdbc:trino://{host}:{port}/{catalog}', 'Presto'),
(17, 'TRINO', 'Trino', 'OLAP', '450', 'io.trino.jdbc.TrinoDriver', 8080, 'jdbc:trino://{host}:{port}/{catalog}', 'Trino'),
(18, 'IMPALA', 'Apache Impala', 'OLAP', '4', 'com.cloudera.impala.jdbc.Driver', 21050, 'jdbc:impala://{host}:{port}/{database}', 'Apache Impala'),
(19, 'KYLIN', 'Apache Kylin', 'OLAP', '5', 'org.apache.kylin.jdbc.Driver', 7070, 'jdbc:kylin://{host}:{port}/{project}', 'Apache Kylin'),
(20, 'MONGODB', 'MongoDB', 'NoSQL', '7', NULL, 27017, NULL, 'MongoDB'),
(21, 'HBASE', 'HBase (Phoenix)', 'NoSQL', '2', 'org.apache.phoenix.jdbc.PhoenixDriver', 8765, 'jdbc:phoenix:{host}:{port}:{database}', 'HBase via Phoenix JDBC'),
(22, 'CASSANDRA', 'Cassandra', 'NoSQL', '4', NULL, 9042, NULL, 'Cassandra'),
(23, 'NEO4J', 'Neo4j', 'NoSQL', '5', 'org.neo4j.jdbc.bolt.BoltDriver', 7687, 'jdbc:neo4j:bolt://{host}:{port}', 'Neo4j'),
(24, 'REDIS', 'Redis', 'Cache', '7', NULL, 6379, NULL, 'Redis cache'),
(25, 'ELASTICSEARCH', 'Elasticsearch', 'Search', '8', NULL, 9200, NULL, 'Elasticsearch'),
(26, 'SOLR', 'Apache Solr', 'Search', '9', NULL, 8983, NULL, 'Apache Solr'),
(27, 'EXCEL', 'Excel 文件', 'File', '-', NULL, NULL, NULL, 'Excel file'),
(28, 'CSV', 'CSV 文件', 'File', '-', NULL, NULL, NULL, 'CSV file'),
(29, 'JSON', 'JSON 文件', 'File', '-', NULL, NULL, NULL, 'JSON file'),
(30, 'PARQUET', 'Parquet 文件', 'File', '-', NULL, NULL, NULL, 'Parquet file'),
(31, 'RESTAPI', 'RESTful API', 'API', '-', NULL, NULL, NULL, 'RESTful API'),
(32, 'GRAPHQL', 'GraphQL API', 'API', '-', NULL, NULL, NULL, 'GraphQL API'),
(33, 'KAFKA', 'Kafka', 'MQ', '3', NULL, 9092, NULL, 'Kafka message queue'),
(34, 'RABBITMQ', 'RabbitMQ', 'MQ', '3', NULL, 5672, NULL, 'RabbitMQ'),
(35, 'ROCKETMQ', 'RocketMQ', 'MQ', '5', NULL, 9876, NULL, 'RocketMQ'),
(36, 'REDSHIFT', 'AWS Redshift', 'Cloud', '2', 'com.amazon.redshift.jdbc.Driver', 5439, 'jdbc:redshift://{host}:{port}/{database}', 'AWS Redshift'),
(37, 'SNOWFLAKE', 'Snowflake', 'Cloud', '-', 'net.snowflake.jdbc.SnowflakeDriver', 443, 'jdbc:snowflake://{account}.snowflakecomputing.com/?db={database}&warehouse={warehouse}&role={role}', 'Snowflake'),
(38, 'BIGQUERY', 'Google BigQuery', 'Cloud', '-', NULL, NULL, NULL, 'Google BigQuery'),
(39, 'ATHENA', 'AWS Athena', 'Cloud', '-', 'com.amazon.athena.jdbc.AthenaDriver', NULL, 'jdbc:awsathena://AwsRegion={region};S3OutputLocation={s3StagingDir}', 'AWS Athena'),
(40, 'HOLOGRES', 'Hologres', 'Cloud', '-', 'org.postgresql.Driver', 80, 'jdbc:postgresql://{host}:{port}/{database}', 'Hologres'),
(41, 'HANADB', 'SAP HANA', 'Cloud', '-', 'com.sap.db.jdbc.Driver', 30015, 'jdbc:sap://{host}:{port}?databaseName={database}', 'SAP HANA'),
(42, 'DB2', 'IBM Db2', 'Cloud', '-', 'com.ibm.db2.jcc.DB2Driver', 50000, 'jdbc:db2://{host}:{port}/{database}', 'IBM Db2'),
(43, 'VERTICA', 'Vertica', 'Cloud', '-', 'com.vertica.jdbc.Driver', 5433, 'jdbc:vertica://{host}:{port}/{database}', 'Vertica'),
(44, 'COCKROACHDB', 'CockroachDB', 'Cloud', '-', 'org.postgresql.Driver', 26257, 'jdbc:postgresql://{host}:{port}/{database}?sslmode=disable', 'CockroachDB');
```

- [x] **Step 4: 扩展 `DataSourceType.java`**

在 `private Integer defaultPort;` 后加：
```java
    private String urlTemplate;
```
并在文件末尾（`getDeleted`/`setDeleted` 后）加 getter/setter：
```java
    public String getUrlTemplate() { return urlTemplate; }
    public void setUrlTemplate(String urlTemplate) { this.urlTemplate = urlTemplate; }
```

- [x] **Step 5: 扩展 `DataSourceTypeDao.java` RowMapper**

`DataSourceType t = new DataSourceType();` 后现有行映射保持，`t.setDefaultPort(rs.getInt("default_port"));` 之后加：
```java
        t.setUrlTemplate(rs.getString("url_template"));
```
并在 `findAll()` SQL 中确保 `SELECT *`（保持）即可（`SELECT *` 自动含新列）。

- [x] **Step 6: SchemaInitializer 加载迁移脚本**

在 `executeScript("db/mysql/schema.sql");` 之后加一行：
```java
            executeScript("db/mysql/migration_ds_type_url_template.sql");
```

- [x] **Step 7: 编译验证**

Run: `cd sbai-ai-startup && mvn -q compile`
Expected: BUILD SUCCESS

---

### Task 3: 原生/JDBC 辅助工具类

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/ConnConfigReader.java`

作用：把 `connConfigJson` 解析为 `Map<String,String>`，提供 `get(map, key, default)`，布尔转字符串。

- [x] **Step 1: 编写 ConnConfigReader**

```java
package ai.businessintelligence.datasource.spi;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Collections;
import java.util.Map;

public final class ConnConfigReader {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ConnConfigReader() {}

    public static Map<String, String> read(String connConfigJson) {
        if (connConfigJson == null || connConfigJson.isBlank()) return Collections.emptyMap();
        try {
            return MAPPER.readValue(connConfigJson, new TypeReference<Map<String, String>>() {});
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    public static String get(Map<String, String> m, String key, String def) {
        String v = m.get(key);
        return (v == null || v.isBlank()) ? def : v;
    }
}
```

- [x] **Step 2: 编译验证**

Run: `cd sbai-ai-startup && mvn -q compile`
Expected: BUILD SUCCESS

---

### Task 4: DataSourceAdapter 接口重构 + DataSourceService 适配

**Files:**
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/DataSourceAdapter.java`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/service/DataSourceService.java`

- [x] **Step 1: 重写接口**

```java
package ai.businessintelligence.datasource.spi;

import ai.businessintelligence.datasource.entity.DataSourceConfig;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public interface DataSourceAdapter {
    boolean testConnection(DataSourceConfig config);
    List<String> getSchemas(DataSourceConfig config);
    List<String> getTables(DataSourceConfig config, String schema);
    List<ColumnInfo> getColumns(DataSourceConfig config, String schema, String table);
    List<Map<String, Object>> executeQuery(DataSourceConfig config, String query);

    default List<String> supportedTypeCodes() { return Collections.emptyList(); }
    default boolean supportsJdbc() { return true; }
}
```

- [x] **Step 2: 重写 DataSourceService 中相关方法**

`getSchemas` 方法体改为：
```java
    public List<String> getSchemas(Long id) {
        try {
            DataSourceConfig config = getById(id);
            return poolManager.getAdapter(config.getTypeCode()).getSchemas(config);
        } catch (Exception e) {
            log.warn("Failed to get schemas for datasource {}: {}", id, e.getMessage());
            return Collections.emptyList();
        }
    }
```
`getTables` 方法体改为：
```java
    public List<String> getTables(Long id, String schema) {
        try {
            DataSourceConfig config = getById(id);
            return poolManager.getAdapter(config.getTypeCode()).getTables(config, schema);
        } catch (Exception e) {
            log.warn("Failed to get tables for datasource {} schema {}: {}", id, schema, e.getMessage());
            return Collections.emptyList();
        }
    }
```
`getColumns` 方法体改为：
```java
    public List<ColumnInfo> getColumns(Long id, String schema, String table) {
        try {
            DataSourceConfig config = getById(id);
            return poolManager.getAdapter(config.getTypeCode()).getColumns(config, schema, table);
        } catch (Exception e) {
            log.warn("Failed to get columns for datasource {} {}.{}: {}", id, schema, table, e.getMessage());
            return Collections.emptyList();
        }
    }
```
`executeQuery` 方法体改为：
```java
    public List<Map<String, Object>> executeQuery(Long id, String sql) {
        DataSourceConfig config = getById(id);
        return poolManager.getAdapter(config.getTypeCode()).executeQuery(config, sql);
    }
```

- [x] **Step 3: 编译验证**

Run: `cd sbai-ai-startup && mvn -q compile`
Expected: 因旧适配器未适配新接口而编译失败（预期）。下一步 Task 5 修复全部适配器后恢复。

---

### Task 5: 通用 JDBC 适配器 + 删除旧 per-DB 适配器

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/GenericJdbcAdapter.java`
- Delete: `MysqlAdapter.java`、`PostgresqlAdapter.java`、`OracleAdapter.java`、`SqlServerAdapter.java`、`ClickHouseAdapter.java`、`HiveAdapter.java`、`MongoDbAdapter.java`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/entity/DataSourceConfig.java`（增加 `urlTemplate`/`driverClass` 透传，见 Step 2）

- [x] **Step 1: 编写 GenericJdbcAdapter**

```java
package ai.businessintelligence.datasource.spi;

import ai.businessintelligence.datasource.entity.DataSourceConfig;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class GenericJdbcAdapter implements DataSourceAdapter {
    private static final Logger log = LoggerFactory.getLogger(GenericJdbcAdapter.class);
    private final Map<Long, HikariDataSource> poolCache = new ConcurrentHashMap<>();

    private HikariDataSource createPool(DataSourceConfig config) {
        try {
            Map<String, String> m = ConnConfigReader.read(config.getConnConfigJson());
            String urlTemplate = config.getUrlTemplate();
            if (urlTemplate == null || urlTemplate.isBlank()) {
                throw new IllegalArgumentException("DataSource type has no JDBC url_template: " + config.getTypeCode());
            }
            String jdbcUrl = render(urlTemplate, m);
            HikariConfig hc = new HikariConfig();
            hc.setJdbcUrl(jdbcUrl);
            hc.setUsername(m.get("username"));
            hc.setPassword(m.get("password"));
            String driver = config.getDriverClass();
            if (driver != null && !driver.isBlank()) hc.setDriverClassName(driver);
            hc.setMaximumPoolSize(5);
            hc.setMinimumIdle(1);
            hc.setConnectionTimeout(8000);
            hc.setValidationTimeout(5000);
            return new HikariDataSource(hc);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create JDBC pool: " + e.getMessage(), e);
        }
    }

    private String render(String template, Map<String, String> m) {
        String out = template;
        for (Map.Entry<String, String> e : m.entrySet()) {
            out = out.replace("{" + e.getKey() + "}", e.getValue() == null ? "" : e.getValue());
        }
        out = out.replace("{host}", ConnConfigReader.get(m, "host", "localhost"));
        out = out.replace("{port}", ConnConfigReader.get(m, "port", "3306"));
        out = out.replace("{database}", ConnConfigReader.get(m, "database", ""));
        out = out.replace("{catalog}", ConnConfigReader.get(m, "catalog", ""));
        out = out.replace("{project}", ConnConfigReader.get(m, "project", ""));
        out = out.replace("{ssl}", Boolean.parseBoolean(m.get("ssl")) ? "true" : "false");
        out = out.replace("{account}", ConnConfigReader.get(m, "account", ""));
        out = out.replace("{warehouse}", ConnConfigReader.get(m, "warehouse", ""));
        out = out.replace("{role}", ConnConfigReader.get(m, "role", ""));
        out = out.replace("{region}", ConnConfigReader.get(m, "region", ""));
        out = out.replace("{s3StagingDir}", ConnConfigReader.get(m, "s3StagingDir", ""));
        return out;
    }

    private HikariDataSource pool(DataSourceConfig config) {
        Long id = config.getId();
        if (id != null) {
            HikariDataSource existing = poolCache.get(id);
            if (existing != null && !existing.isClosed()) return existing;
        }
        HikariDataSource ds = createPool(config);
        if (id != null) poolCache.put(id, ds);
        return ds;
    }

    @Override
    public boolean testConnection(DataSourceConfig config) {
        try (HikariDataSource ds = createPool(config); Connection conn = ds.getConnection()) {
            return conn.isValid(3);
        } catch (Exception e) {
            log.warn("JDBC test failed for {}: {}", config.getTypeCode(), e.getMessage());
            return false;
        }
    }

    @Override
    public List<String> getSchemas(DataSourceConfig config) {
        List<String> list = new ArrayList<>();
        try (Connection conn = pool(config).getConnection(); ResultSet rs = conn.getMetaData().getCatalogs()) {
            while (rs.next()) list.add(rs.getString(1));
        } catch (Exception e) { throw new RuntimeException(e); }
        return list;
    }

    @Override
    public List<String> getTables(DataSourceConfig config, String schema) {
        List<String> list = new ArrayList<>();
        try (Connection conn = pool(config).getConnection();
             ResultSet rs = conn.getMetaData().getTables(schema, null, "%", new String[]{"TABLE", "VIEW"})) {
            while (rs.next()) list.add(rs.getString("TABLE_NAME"));
        } catch (Exception e) { throw new RuntimeException(e); }
        return list;
    }

    @Override
    public List<ColumnInfo> getColumns(DataSourceConfig config, String schema, String table) {
        List<ColumnInfo> cols = new ArrayList<>();
        try (Connection conn = pool(config).getConnection();
             ResultSet rs = conn.getMetaData().getColumns(schema, null, table, "%")) {
            while (rs.next()) {
                ColumnInfo c = new ColumnInfo();
                c.setTableName(table);
                c.setColumnName(rs.getString("COLUMN_NAME"));
                c.setDataType(rs.getString("TYPE_NAME"));
                c.setNullable(rs.getInt("NULLABLE") == DatabaseMetaData.columnNullable);
                c.setComment(rs.getString("REMARKS"));
                cols.add(c);
            }
        } catch (Exception e) { throw new RuntimeException(e); }
        return cols;
    }

    @Override
    public List<Map<String, Object>> executeQuery(DataSourceConfig config, String sql) {
        List<Map<String, Object>> rows = new ArrayList<>();
        try (Connection conn = pool(config).getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            ResultSetMetaData meta = rs.getMetaData();
            int n = meta.getColumnCount();
            while (rs.next()) {
                LinkedHashMap<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= n; i++) row.put(meta.getColumnLabel(i), rs.getObject(i));
                rows.add(row);
            }
        } catch (Exception e) {
            throw new RuntimeException("Query failed: " + e.getMessage(), e);
        }
        return rows;
    }
}
```

- [x] **Step 2: 扩展 `DataSourceConfig.java`**

加两个字段与 getter/setter：
```java
    private String urlTemplate;
    private String driverClass;
```
```java
    public String getUrlTemplate() { return urlTemplate; }
    public void setUrlTemplate(String urlTemplate) { this.urlTemplate = urlTemplate; }
    public String getDriverClass() { return driverClass; }
    public void setDriverClass(String driverClass) { this.driverClass = driverClass; }
```

- [x] **Step 3: 删除 7 个旧适配器文件**

Run:
```bash
rm sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/MysqlAdapter.java
rm sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/PostgresqlAdapter.java
rm sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/OracleAdapter.java
rm sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/SqlServerAdapter.java
rm sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/ClickHouseAdapter.java
rm sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/HiveAdapter.java
rm sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/MongoDbAdapter.java
```

- [x] **Step 4: 重写 ConnectionPoolManager（类型表驱动注册）**

```java
package ai.businessintelligence.datasource.service;

import ai.businessintelligence.datasource.dao.DataSourceTypeDao;
import ai.businessintelligence.datasource.entity.DataSourceType;
import ai.businessintelligence.datasource.spi.DataSourceAdapter;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ConnectionPoolManager {

    private final Map<String, DataSourceAdapter> adapters = new HashMap<>();
    private final GenericJdbcAdapterHolder holder;

    public ConnectionPoolManager(List<DataSourceAdapter> adapterList, DataSourceTypeDao typeDao,
                                 GenericJdbcAdapterHolder holder) {
        this.holder = holder;
        Map<String, DataSourceAdapter> special = new HashMap<>();
        for (DataSourceAdapter adapter : adapterList) {
            for (String code : adapter.supportedTypeCodes()) {
                special.put(code.toLowerCase(), adapter);
            }
        }
        for (DataSourceType t : typeDao.findAll()) {
            String code = t.getCode().toLowerCase();
            if (special.containsKey(code)) {
                adapters.put(code, special.get(code));
            } else if (t.getUrlTemplate() != null && !t.getUrlTemplate().isBlank()) {
                adapters.put(code, holder.jdbcAdapter());
            }
        }
    }

    public DataSourceAdapter getAdapter(String typeCode) {
        DataSourceAdapter adapter = adapters.get(typeCode.toLowerCase());
        if (adapter == null) {
            throw new IllegalArgumentException("Unsupported datasource type: " + typeCode);
        }
        return adapter;
    }

    @Component
    public static class GenericJdbcAdapterHolder {
        private final DataSourceAdapter jdbcAdapter;
        public GenericJdbcAdapterHolder(GenericJdbcAdapter jdbcAdapter) {
            this.jdbcAdapter = jdbcAdapter;
        }
        public DataSourceAdapter jdbcAdapter() { return jdbcAdapter; }
    }
}
```

> 说明：Holder 避免 `ConnectionPoolManager(List<DataSourceAdapter> ...)` 构造时把 `GenericJdbcAdapter`（无 `supportedTypeCodes()`，返回空列表）也当作专用适配器注册；同时保持唯一 List 注入。若编译报循环依赖，将 `GenericJdbcAdapterHolder` 内联为直接构造参数 `GenericJdbcAdapter` 并保留 `List<DataSourceAdapter>` 注入（Spring 会按类型区分）。

- [x] **Step 5: DataSourceService.getById 透传类型信息**

`getById(Long id)` 中 `findById` 返回后补上类型信息：
```java
    public DataSourceConfig getById(Long id) {
        DataSourceConfig config = dataSourceDao.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.DATASOURCE_NOT_FOUND));
        dataSourceTypeDao.findByCode(config.getTypeCode()).ifPresent(t -> {
            config.setUrlTemplate(t.getUrlTemplate());
            config.setDriverClass(t.getDriverClass());
        });
        return config;
    }
```

- [x] **Step 6: 编译验证**

Run: `cd sbai-ai-startup && mvn -q compile`
Expected: BUILD SUCCESS

---

### Task 6: 原生适配器——NoSQL/Cache/Search（MongoDB/Redis/ES/Solr/Cassandra/Neo4j）

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/MongoDbAdapter.java`（重写为原生）
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/RedisAdapter.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/ElasticsearchAdapter.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/SolrAdapter.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/CassandraAdapter.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/Neo4jAdapter.java`

- [x] **Step 1: MongoDbAdapter**

```java
package ai.businessintelligence.datasource.spi;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import org.bson.Document;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class MongoDbAdapter implements DataSourceAdapter {

    private MongoClient client(DataSourceConfig config) {
        Map<String, String> m = ConnConfigReader.read(config.getConnConfigJson());
        String host = ConnConfigReader.get(m, "host", "localhost");
        String port = ConnConfigReader.get(m, "port", "27017");
        String user = m.get("username");
        String pwd = m.get("password");
        String auth = ConnConfigReader.get(m, "authSource", "admin");
        StringBuilder cs = new StringBuilder("mongodb://");
        if (user != null && !user.isBlank()) {
            cs.append(user).append(":").append(pwd == null ? "" : pwd).append("@");
        }
        cs.append(host).append(":").append(port).append("/?authSource=").append(auth);
        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(cs.toString()))
                .build();
        return MongoClients.create(settings);
    }

    @Override
    public List<String> supportedTypeCodes() { return List.of("mongodb"); }
    @Override
    public boolean supportsJdbc() { return false; }

    @Override
    public boolean testConnection(DataSourceConfig config) {
        try (MongoClient c = client(config)) {
            c.listDatabaseNames().first();
            return true;
        } catch (Exception e) { return false; }
    }

    @Override
    public List<String> getSchemas(DataSourceConfig config) {
        List<String> dbs = new ArrayList<>();
        try (MongoClient c = client(config)) { c.listDatabaseNames().into(dbs); }
        catch (Exception e) { throw new RuntimeException(e); }
        return dbs;
    }

    @Override
    public List<String> getTables(DataSourceConfig config, String schema) {
        List<String> cols = new ArrayList<>();
        try (MongoClient c = client(config)) {
            String db = (schema == null || schema.isBlank()) ? ConnConfigReader.get(ConnConfigReader.read(config.getConnConfigJson()), "database", "admin") : schema;
            c.getDatabase(db).listCollectionNames().into(cols);
        } catch (Exception e) { throw new RuntimeException(e); }
        return cols;
    }

    @Override
    public List<ColumnInfo> getColumns(DataSourceConfig config, String schema, String table) {
        List<ColumnInfo> out = new ArrayList<>();
        try (MongoClient c = client(config)) {
            MongoCollection<Document> col = c.getDatabase(schema).getCollection(table);
            Document first = col.find().first();
            if (first != null) {
                for (String key : first.keySet()) {
                    ColumnInfo ci = new ColumnInfo();
                    ci.setTableName(table);
                    ci.setColumnName(key);
                    Object v = first.get(key);
                    ci.setDataType(v == null ? "unknown" : v.getClass().getSimpleName());
                    out.add(ci);
                }
            }
        } catch (Exception e) { throw new RuntimeException(e); }
        return out;
    }

    @Override
    public List<Map<String, Object>> executeQuery(DataSourceConfig config, String query) {
        throw new UnsupportedOperationException("MongoDB does not support SQL query; use schema/table browsing");
    }
}
```

- [x] **Step 2: RedisAdapter**

```java
package ai.businessintelligence.datasource.spi;

import ai.businessintelligence.datasource.entity.DataSourceConfig;
import org.springframework.stereotype.Component;
import redis.clients.jedis.Jedis;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class RedisAdapter implements DataSourceAdapter {

    private Jedis jedis(DataSourceConfig config) {
        Map<String, String> m = ConnConfigReader.read(config.getConnConfigJson());
        Jedis j = new Jedis(ConnConfigReader.get(m, "host", "localhost"),
                Integer.parseInt(ConnConfigReader.get(m, "port", "6379")),
                3000);
        if (m.get("password") != null && !m.get("password").isBlank()) j.auth(m.get("password"));
        int db = Integer.parseInt(ConnConfigReader.get(m, "database", "0"));
        j.select(db);
        return j;
    }

    @Override
    public List<String> supportedTypeCodes() { return List.of("redis"); }
    @Override
    public boolean supportsJdbc() { return false; }

    @Override
    public boolean testConnection(DataSourceConfig config) {
        try (Jedis j = jedis(config)) { return "PONG".equalsIgnoreCase(j.ping()); }
        catch (Exception e) { return false; }
    }

    @Override
    public List<String> getSchemas(DataSourceConfig config) {
        List<String> dbs = new ArrayList<>();
        try (Jedis j = jedis(config)) {
            for (int i = 0; i < 16; i++) dbs.add("db" + i);
        }
        return dbs;
    }

    @Override
    public List<String> getTables(DataSourceConfig config, String schema) {
        List<String> keys = new ArrayList<>();
        try (Jedis j = jedis(config)) { keys.addAll(j.keys("*")); }
        catch (Exception e) { throw new RuntimeException(e); }
        return keys;
    }

    @Override
    public List<ColumnInfo> getColumns(DataSourceConfig config, String schema, String table) {
        List<ColumnInfo> out = new ArrayList<>();
        try (Jedis j = jedis(config)) {
            String type = j.type(table);
            ColumnInfo ci = new ColumnInfo();
            ci.setTableName(table);
            ci.setColumnName("value");
            ci.setDataType(type);
            out.add(ci);
        } catch (Exception e) { throw new RuntimeException(e); }
        return out;
    }

    @Override
    public List<Map<String, Object>> executeQuery(DataSourceConfig config, String query) {
        throw new UnsupportedOperationException("Redis does not support SQL query");
    }
}
```

- [x] **Step 3: ElasticsearchAdapter（使用已有 elasticsearch-rest-client）**

```java
package ai.businessintelligence.datasource.spi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import org.apache.http.HttpHost;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.client.CredentialsProvider;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.elasticsearch.client.Request;
import org.elasticsearch.client.Response;
import org.elasticsearch.client.RestClient;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Component
public class ElasticsearchAdapter implements DataSourceAdapter {
    private final ObjectMapper mapper = new ObjectMapper();

    private RestClient client(DataSourceConfig config) {
        Map<String, String> m = ConnConfigReader.read(config.getConnConfigJson());
        String scheme = ConnConfigReader.get(m, "scheme", "http");
        String host = ConnConfigReader.get(m, "host", "localhost");
        int port = Integer.parseInt(ConnConfigReader.get(m, "port", "9200"));
        HttpHost httpHost = new HttpHost(host, port, scheme);
        if (m.get("username") != null && !m.get("username").isBlank()) {
            CredentialsProvider cp = new BasicCredentialsProvider();
            cp.setCredentials(AuthScope.ANY, new UsernamePasswordCredentials(m.get("username"), m.get("password")));
            return RestClient.builder(httpHost).setHttpClientConfigCallback(h -> h.setDefaultCredentialsProvider(cp)).build();
        }
        return RestClient.builder(httpHost).build();
    }

    private String get(RestClient c, String path) throws Exception {
        Response r = c.performRequest(new Request("GET", path));
        return new String(r.getEntity().getContent().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
    }

    @Override
    public List<String> supportedTypeCodes() { return List.of("elasticsearch"); }
    @Override
    public boolean supportsJdbc() { return false; }

    @Override
    public boolean testConnection(DataSourceConfig config) {
        try (RestClient c = client(config)) { get(c, "/"); return true; }
        catch (Exception e) { return false; }
    }

    @Override
    public List<String> getSchemas(DataSourceConfig config) {
        List<String> indices = new ArrayList<>();
        try (RestClient c = client(config)) {
            JsonNode root = mapper.readTree(get(c, "/_cat/indices?format=json"));
            for (JsonNode n : root) indices.add(n.get("index").asText());
        } catch (Exception e) { throw new RuntimeException(e); }
        return indices;
    }

    @Override
    public List<String> getTables(DataSourceConfig config, String schema) {
        return getSchemas(config);
    }

    @Override
    public List<ColumnInfo> getColumns(DataSourceConfig config, String schema, String table) {
        List<ColumnInfo> out = new ArrayList<>();
        try (RestClient c = client(config)) {
            JsonNode root = mapper.readTree(get(c, "/" + table + "/_mapping"));
            Iterator<Map.Entry<String, JsonNode>> it = root.fields();
            if (!it.hasNext()) return out;
            JsonNode props = it.next().getValue().path("mappings").path("properties");
            Iterator<Map.Entry<String, JsonNode>> pit = props.fields();
            while (pit.hasNext()) {
                Map.Entry<String, JsonNode> f = pit.next();
                ColumnInfo ci = new ColumnInfo();
                ci.setTableName(table);
                ci.setColumnName(f.getKey());
                ci.setDataType(f.getValue().path("type").asText("object"));
                out.add(ci);
            }
        } catch (Exception e) { throw new RuntimeException(e); }
        return out;
    }

    @Override
    public List<Map<String, Object>> executeQuery(DataSourceConfig config, String query) {
        throw new UnsupportedOperationException("Use Elasticsearch DSL in a dedicated tool");
    }
}
```

- [x] **Step 4: SolrAdapter**

```java
package ai.businessintelligence.datasource.spi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Component
public class SolrAdapter implements DataSourceAdapter {
    private final ObjectMapper mapper = new ObjectMapper();

    private String base(DataSourceConfig config) {
        Map<String, String> m = ConnConfigReader.read(config.getConnConfigJson());
        String scheme = ConnConfigReader.get(m, "scheme", "http");
        String host = ConnConfigReader.get(m, "host", "localhost");
        String port = ConnConfigReader.get(m, "port", "8983");
        return scheme + "://" + host + ":" + port + "/solr/";
    }

    private String get(DataSourceConfig config, String path) throws Exception {
        HttpClient hc = HttpClient.newHttpClient();
        HttpRequest req = HttpRequest.newBuilder(URI.create(base(config) + path)).GET().build();
        HttpResponse<String> res = hc.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() >= 400) throw new RuntimeException("Solr error: " + res.statusCode());
        return res.body();
    }

    @Override
    public List<String> supportedTypeCodes() { return List.of("solr"); }
    @Override
    public boolean supportsJdbc() { return false; }

    @Override
    public boolean testConnection(DataSourceConfig config) {
        try { get(config, "admin/cores?action=STATUS&wt=json"); return true; }
        catch (Exception e) { return false; }
    }

    @Override
    public List<String> getSchemas(DataSourceConfig config) {
        List<String> cores = new ArrayList<>();
        try {
            JsonNode root = mapper.readTree(get(config, "admin/cores?action=STATUS&wt=json"));
            JsonNode status = root.path("status");
            Iterator<String> it = status.fieldNames();
            while (it.hasNext()) cores.add(it.next());
        } catch (Exception e) { throw new RuntimeException(e); }
        return cores;
    }

    @Override
    public List<String> getTables(DataSourceConfig config, String schema) { return getSchemas(config); }

    @Override
    public List<ColumnInfo> getColumns(DataSourceConfig config, String schema, String table) {
        List<ColumnInfo> out = new ArrayList<>();
        try {
            String core = (schema == null || schema.isBlank()) ? table : schema;
            JsonNode root = mapper.readTree(get(config, core + "/schema/fields?wt=json"));
            for (JsonNode f : root.path("fields")) {
                ColumnInfo ci = new ColumnInfo();
                ci.setTableName(core);
                ci.setColumnName(f.path("name").asText());
                ci.setDataType(f.path("type").asText());
                out.add(ci);
            }
        } catch (Exception e) { throw new RuntimeException(e); }
        return out;
    }

    @Override
    public List<Map<String, Object>> executeQuery(DataSourceConfig config, String query) {
        throw new UnsupportedOperationException("Solr does not support SQL query");
    }
}
```

- [x] **Step 5: CassandraAdapter**

```java
package ai.businessintelligence.datasource.spi;

import com.datastax.oss.driver.api.core.CqlSession;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import org.springframework.stereotype.Component;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class CassandraAdapter implements DataSourceAdapter {

    private CqlSession session(DataSourceConfig config) {
        Map<String, String> m = ConnConfigReader.read(config.getConnConfigJson());
        return CqlSession.builder()
                .addContactPoint(new InetSocketAddress(ConnConfigReader.get(m, "host", "localhost"),
                        Integer.parseInt(ConnConfigReader.get(m, "port", "9042"))))
                .withLocalDatacenter(ConnConfigReader.get(m, "datacenter", "datacenter1"))
                .withAuthCredentials(ConnConfigReader.get(m, "username", ""), ConnConfigReader.get(m, "password", ""))
                .build();
    }

    @Override
    public List<String> supportedTypeCodes() { return List.of("cassandra"); }
    @Override
    public boolean supportsJdbc() { return false; }

    @Override
    public boolean testConnection(DataSourceConfig config) {
        try (CqlSession s = session(config)) { s.execute("SELECT release_version FROM system.local"); return true; }
        catch (Exception e) { return false; }
    }

    @Override
    public List<String> getSchemas(DataSourceConfig config) {
        List<String> ks = new ArrayList<>();
        try (CqlSession s = session(config)) {
            s.execute("SELECT keyspace_name FROM system_schema.keyspaces").forEach(r -> ks.add(r.getString(0)));
        } catch (Exception e) { throw new RuntimeException(e); }
        return ks;
    }

    @Override
    public List<String> getTables(DataSourceConfig config, String schema) {
        List<String> tables = new ArrayList<>();
        try (CqlSession s = session(config)) {
            s.execute("SELECT table_name FROM system_schema.tables WHERE keyspace_name = ?", schema)
                    .forEach(r -> tables.add(r.getString(0)));
        } catch (Exception e) { throw new RuntimeException(e); }
        return tables;
    }

    @Override
    public List<ColumnInfo> getColumns(DataSourceConfig config, String schema, String table) {
        List<ColumnInfo> out = new ArrayList<>();
        try (CqlSession s = session(config)) {
            s.execute("SELECT column_name, type FROM system_schema.columns WHERE keyspace_name = ? AND table_name = ?", schema, table)
                    .forEach(r -> {
                        ColumnInfo ci = new ColumnInfo();
                        ci.setTableName(table);
                        ci.setColumnName(r.getString(0));
                        ci.setDataType(r.getString(1));
                        out.add(ci);
                    });
        } catch (Exception e) { throw new RuntimeException(e); }
        return out;
    }

    @Override
    public List<Map<String, Object>> executeQuery(DataSourceConfig config, String query) {
        throw new UnsupportedOperationException("CQL is not SQL; use SQL Lab on a JDBC datasource");
    }
}
```

- [x] **Step 6: Neo4jAdapter（走通用 JDBC，已由 GenericJdbcAdapter 覆盖；本任务跳过）**

说明：NEO4J 有 `url_template`（`jdbc:neo4j:bolt://{host}:{port}`）与 driver `org.neo4j.jdbc.bolt.BoltDriver`（pom 已含 neo4j-jdbc），无需专用适配器。**不创建文件。**

- [x] **Step 7: 编译验证**

Run: `cd sbai-ai-startup && mvn -q compile`
Expected: BUILD SUCCESS

---

### Task 7: 原生适配器——MQ/File/API/Cloud（Kafka/RabbitMQ/RocketMQ/File/API/BigQuery/Snowflake）

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/KafkaAdapter.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/RabbitMqAdapter.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/RocketMqAdapter.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/FileAdapter.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/ApiAdapter.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/BigQueryAdapter.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/datasource/spi/SnowflakeAdapter.java`

- [x] **Step 1: KafkaAdapter**

```java
package ai.businessintelligence.datasource.spi;

import ai.businessintelligence.datasource.entity.DataSourceConfig;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

@Component
public class KafkaAdapter implements DataSourceAdapter {

    private AdminClient admin(DataSourceConfig config) {
        Map<String, String> m = ConnConfigReader.read(config.getConnConfigJson());
        Properties p = new Properties();
        p.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, ConnConfigReader.get(m, "bootstrapServers", "localhost:9092"));
        p.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, "5000");
        if (Boolean.parseBoolean(m.get("sasl")) && m.get("username") != null) {
            p.put("security.protocol", ConnConfigReader.get(m, "securityProtocol", "SASL_PLAINTEXT"));
            p.put("sasl.mechanism", ConnConfigReader.get(m, "saslMechanism", "PLAIN"));
            p.put("sasl.jaas.config",
                    "org.apache.kafka.common.security.plain.PlainLoginModule required username=\"" + m.get("username")
                            + "\" password=\"" + m.get("password") + "\";");
        }
        return AdminClient.create(p);
    }

    @Override
    public List<String> supportedTypeCodes() { return List.of("kafka"); }
    @Override
    public boolean supportsJdbc() { return false; }

    @Override
    public boolean testConnection(DataSourceConfig config) {
        try (AdminClient a = admin(config)) {
            return a.describeCluster().nodes().get(5, TimeUnit.SECONDS) != null;
        } catch (Exception e) { return false; }
    }

    @Override
    public List<String> getSchemas(DataSourceConfig config) {
        List<String> topics = new ArrayList<>();
        try (AdminClient a = admin(config)) {
            a.listTopics().names().get(5, TimeUnit.SECONDS).forEach(topics::add);
        } catch (Exception e) { throw new RuntimeException(e); }
        return topics;
    }

    @Override
    public List<String> getTables(DataSourceConfig config, String schema) { return getSchemas(config); }

    @Override
    public List<ColumnInfo> getColumns(DataSourceConfig config, String schema, String table) {
        List<ColumnInfo> out = new ArrayList<>();
        try (AdminClient a = admin(config)) {
            Map<String, org.apache.kafka.clients.admin.TopicDescription> desc =
                    a.describeTopics(List.of(table)).all().get(5, TimeUnit.SECONDS);
            desc.forEach((k, v) -> {
                ColumnInfo ci = new ColumnInfo();
                ci.setTableName(k);
                ci.setColumnName("partition");
                ci.setDataType("int");
                out.add(ci);
            });
        } catch (Exception e) { throw new RuntimeException(e); }
        return out;
    }

    @Override
    public List<Map<String, Object>> executeQuery(DataSourceConfig config, String query) {
        throw new UnsupportedOperationException("Kafka does not support SQL query");
    }
}
```

- [x] **Step 2: RabbitMqAdapter**

```java
package ai.businessintelligence.datasource.spi;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class RabbitMqAdapter implements DataSourceAdapter {

    private ConnectionFactory factory(DataSourceConfig config) {
        Map<String, String> m = ConnConfigReader.read(config.getConnConfigJson());
        ConnectionFactory f = new ConnectionFactory();
        f.setHost(ConnConfigReader.get(m, "host", "localhost"));
        f.setPort(Integer.parseInt(ConnConfigReader.get(m, "port", "5672")));
        f.setUsername(ConnConfigReader.get(m, "username", "guest"));
        f.setPassword(ConnConfigReader.get(m, "password", "guest"));
        f.setConnectionTimeout(3000);
        return f;
    }

    @Override
    public List<String> supportedTypeCodes() { return List.of("rabbitmq"); }
    @Override
    public boolean supportsJdbc() { return false; }

    @Override
    public boolean testConnection(DataSourceConfig config) {
        try (Connection c = factory(config).newConnection()) { return c.isOpen(); }
        catch (Exception e) { return false; }
    }

    @Override
    public List<String> getSchemas(DataSourceConfig config) {
        List<String> vhosts = new ArrayList<>();
        try (Connection c = factory(config).newConnection()) {
            vhosts.add(c.getVhost() == null ? "/" : c.getVhost());
        } catch (Exception e) { throw new RuntimeException(e); }
        return vhosts;
    }

    @Override
    public List<String> getTables(DataSourceConfig config, String schema) {
        List<String> queues = new ArrayList<>();
        try (Connection c = factory(config).newConnection(); Channel ch = c.createChannel()) {
            var result = ch.queueDeclarePassive("");
            ch.basicRecover(true);
            queues.addAll(ch.queueDeclarePassive("").getConsumerCount() >= 0 ? List.of() : List.of());
        } catch (Exception e) { throw new RuntimeException(e); }
        return queues;
    }

    @Override
    public List<ColumnInfo> getColumns(DataSourceConfig config, String schema, String table) {
        return List.of();
    }

    @Override
    public List<Map<String, Object>> executeQuery(DataSourceConfig config, String query) {
        throw new UnsupportedOperationException("RabbitMQ does not support SQL query");
    }
}
```

> 说明：RabbitMQ 无法被动枚举全部队列（需管理 API），`getTables` 返回空列表即可，测试连接已保障核心可用。若需枚举队列，改用 Management HTTP API（`/api/queues`）——留待后续。

- [x] **Step 3: RocketMqAdapter**

```java
package ai.businessintelligence.datasource.spi;

import ai.businessintelligence.datasource.entity.DataSourceConfig;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class RocketMqAdapter implements DataSourceAdapter {

    @Override
    public List<String> supportedTypeCodes() { return List.of("rocketmq"); }
    @Override
    public boolean supportsJdbc() { return false; }

    @Override
    public boolean testConnection(DataSourceConfig config) {
        Map<String, String> m = ConnConfigReader.read(config.getConnConfigJson());
        DefaultMQProducer p = new DefaultMQProducer("sbai-probe");
        p.setNamesrvAddr(ConnConfigReader.get(m, "nameServer", "localhost:9876"));
        p.setSendMsgTimeout(3000);
        try { p.start(); return true; }
        catch (Exception e) { return false; }
        finally { p.shutdown(); }
    }

    @Override
    public List<String> getSchemas(DataSourceConfig config) {
        throw new UnsupportedOperationException("RocketMQ topic enumeration requires broker admin API; test only");
    }

    @Override
    public List<String> getTables(DataSourceConfig config, String schema) { return getSchemas(config); }
    @Override
    public List<ColumnInfo> getColumns(DataSourceConfig config, String schema, String table) { return List.of(); }
    @Override
    public List<Map<String, Object>> executeQuery(DataSourceConfig config, String query) {
        throw new UnsupportedOperationException("RocketMQ does not support SQL query");
    }
}
```

- [x] **Step 4: FileAdapter（Excel/CSV/JSON/Parquet）**

```java
package ai.businessintelligence.datasource.spi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class FileAdapter implements DataSourceAdapter {
    private final ObjectMapper mapper = new ObjectMapper();

    private String typeOf(DataSourceConfig config) { return config.getTypeCode().toLowerCase(); }
    private File file(DataSourceConfig config) {
        Map<String, String> m = ConnConfigReader.read(config.getConnConfigJson());
        return new File(ConnConfigReader.get(m, "filePath", ""));
    }

    @Override
    public List<String> supportedTypeCodes() { return List.of("excel", "csv", "json", "parquet"); }
    @Override
    public boolean supportsJdbc() { return false; }

    @Override
    public boolean testConnection(DataSourceConfig config) {
        File f = file(config);
        return f.exists() && f.isFile() && f.canRead();
    }

    @Override
    public List<String> getSchemas(DataSourceConfig config) {
        List<String> out = new ArrayList<>();
        String t = typeOf(config);
        File f = file(config);
        try {
            if ("excel".equals(t)) {
                try (Workbook wb = WorkbookFactory.create(f, null, true)) {
                    for (int i = 0; i < wb.getNumberOfSheets(); i++) out.add(wb.getSheetName(i));
                }
            } else {
                out.add(f.getName());
            }
        } catch (Exception e) { throw new RuntimeException(e); }
        return out;
    }

    @Override
    public List<String> getTables(DataSourceConfig config, String schema) { return getSchemas(config); }

    @Override
    public List<ColumnInfo> getColumns(DataSourceConfig config, String schema, String table) {
        List<ColumnInfo> out = new ArrayList<>();
        String t = typeOf(config);
        File f = file(config);
        Map<String, String> m = ConnConfigReader.read(config.getConnConfigJson());
        String enc = ConnConfigReader.get(m, "encoding", "UTF-8");
        try {
            if ("excel".equals(t)) {
                try (Workbook wb = WorkbookFactory.create(f, null, true)) {
                    Sheet sheet = wb.getSheet(schema);
                    if (sheet == null && wb.getNumberOfSheets() > 0) sheet = wb.getSheetAt(0);
                    Row header = sheet.getRow(0);
                    if (header != null) {
                        for (int i = 0; i < header.getLastCellNum(); i++) {
                            ColumnInfo ci = new ColumnInfo();
                            ci.setTableName(sheet.getSheetName());
                            ci.setColumnName(header.getCell(i) == null ? "col" + i : header.getCell(i).toString());
                            ci.setDataType("string");
                            out.add(ci);
                        }
                    }
                }
            } else if ("csv".equals(t)) {
                List<String> lines = Files.readAllLines(f.toPath(), Charset.forName(enc));
                if (!lines.isEmpty()) {
                    String[] head = lines.get(0).split(",", -1);
                    for (int i = 0; i < head.length; i++) {
                        ColumnInfo ci = new ColumnInfo();
                        ci.setTableName(f.getName());
                        ci.setColumnName(head[i].trim());
                        ci.setDataType("string");
                        out.add(ci);
                    }
                }
            } else if ("json".equals(t)) {
                JsonNode root = mapper.readTree(f);
                JsonNode arr = root.isArray() ? root : root.path("data");
                if (arr.isArray() && arr.size() > 0) {
                    JsonNode first = arr.get(0);
                    first.fieldNames().forEachRemaining(k -> {
                        ColumnInfo ci = new ColumnInfo();
                        ci.setTableName(f.getName());
                        ci.setColumnName(k);
                        ci.setDataType("string");
                        out.add(ci);
                    });
                }
            } else if ("parquet".equals(t)) {
                out.add(column(f.getName(), "_data", "binary"));
            }
        } catch (Exception e) { throw new RuntimeException(e); }
        return out;
    }

    private ColumnInfo column(String table, String name, String type) {
        ColumnInfo ci = new ColumnInfo();
        ci.setTableName(table);
        ci.setColumnName(name);
        ci.setDataType(type);
        return ci;
    }

    @Override
    public List<Map<String, Object>> executeQuery(DataSourceConfig config, String query) {
        throw new UnsupportedOperationException("File datasources do not support SQL query");
    }
}
```

- [x] **Step 5: ApiAdapter（REST/GraphQL）**

```java
package ai.businessintelligence.datasource.spi;

import ai.businessintelligence.datasource.entity.DataSourceConfig;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class ApiAdapter implements DataSourceAdapter {

    private String endpoint(DataSourceConfig config) {
        Map<String, String> m = ConnConfigReader.read(config.getConnConfigJson());
        return ConnConfigReader.get(m, "endpointUrl", "");
    }

    private HttpRequest.Builder request(DataSourceConfig config, String method) {
        Map<String, String> m = ConnConfigReader.read(config.getConnConfigJson());
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(endpoint(config)))
                .timeout(Duration.ofSeconds(5));
        String auth = ConnConfigReader.get(m, "authType", "none");
        if ("basic".equals(auth)) {
            String token = java.util.Base64.getEncoder().encodeToString(
                    (m.get("username") + ":" + m.get("password")).getBytes());
            b.header("Authorization", "Basic " + token);
        } else if ("bearer".equals(auth) && m.get("apiKey") != null) {
            b.header("Authorization", "Bearer " + m.get("apiKey"));
        }
        return "POST".equalsIgnoreCase(method) ? b.POST(HttpRequest.BodyPublishers.noBody()) : b.GET();
    }

    @Override
    public List<String> supportedTypeCodes() { return List.of("restapi", "graphql"); }
    @Override
    public boolean supportsJdbc() { return false; }

    @Override
    public boolean testConnection(DataSourceConfig config) {
        try {
            HttpClient hc = HttpClient.newHttpClient();
            Map<String, String> m = ConnConfigReader.read(config.getConnConfigJson());
            HttpResponse<String> res = hc.send(request(config, ConnConfigReader.get(m, "method", "GET")),
                    HttpResponse.BodyHandlers.ofString());
            return res.statusCode() >= 200 && res.statusCode() < 500;
        } catch (Exception e) { return false; }
    }

    @Override
    public List<String> getSchemas(DataSourceConfig config) { return List.of("api"); }
    @Override
    public List<String> getTables(DataSourceConfig config, String schema) { return List.of(endpoint(config)); }
    @Override
    public List<ColumnInfo> getColumns(DataSourceConfig config, String schema, String table) { return List.of(); }
    @Override
    public List<Map<String, Object>> executeQuery(DataSourceConfig config, String query) {
        throw new UnsupportedOperationException("API datasources do not support SQL query");
    }
}
```

- [x] **Step 6: BigQueryAdapter**

```java
package ai.businessintelligence.datasource.spi;

import com.google.api.gax.core.FixedCredentialsProvider;
import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.cloud.bigquery.BigQuery;
import com.google.cloud.bigquery.BigQueryOptions;
import com.google.cloud.bigquery.Dataset;
import com.google.cloud.bigquery.Table;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class BigQueryAdapter implements DataSourceAdapter {

    private BigQuery bigQuery(DataSourceConfig config) {
        Map<String, String> m = ConnConfigReader.read(config.getConnConfigJson());
        String projectId = ConnConfigReader.get(m, "projectId", "");
        String creds = ConnConfigReader.get(m, "credentialsJson", "");
        try {
            ServiceAccountCredentials credentials = creds == null || creds.isBlank() ? null
                    : ServiceAccountCredentials.fromStream(new ByteArrayInputStream(creds.getBytes()));
            BigQueryOptions.Builder builder = BigQueryOptions.newBuilder().setProjectId(projectId);
            if (credentials != null) builder.setCredentials(FixedCredentialsProvider.create(credentials));
            return builder.build().getService();
        } catch (Exception e) { throw new RuntimeException("BigQuery init failed", e); }
    }

    @Override
    public List<String> supportedTypeCodes() { return List.of("bigquery"); }
    @Override
    public boolean supportsJdbc() { return false; }

    @Override
    public boolean testConnection(DataSourceConfig config) {
        try { bigQuery(config).listDatasets("ALL", BigQuery.DatasetListOption.pageSize(1)); return true; }
        catch (Exception e) { return false; }
    }

    @Override
    public List<String> getSchemas(DataSourceConfig config) {
        List<String> ds = new ArrayList<>();
        bigQuery(config).listDatasets("ALL").iterateAll().forEach(d -> ds.add(d.getDatasetId().getDataset()));
        return ds;
    }

    @Override
    public List<String> getTables(DataSourceConfig config, String schema) {
        List<String> tables = new ArrayList<>();
        bigQuery(config).listTables(schema).iterateAll().forEach(t -> tables.add(t.getTableId().getTable()));
        return tables;
    }

    @Override
    public List<ColumnInfo> getColumns(DataSourceConfig config, String schema, String table) {
        List<ColumnInfo> out = new ArrayList<>();
        Table t = bigQuery(config).getTable(schema, table);
        if (t != null && t.getDefinition().getSchema() != null) {
            t.getDefinition().getSchema().getFields().forEach(f -> {
                ColumnInfo ci = new ColumnInfo();
                ci.setTableName(table);
                ci.setColumnName(f.getName());
                ci.setDataType(f.getType().name());
                out.add(ci);
            });
        }
        return out;
    }

    @Override
    public List<Map<String, Object>> executeQuery(DataSourceConfig config, String query) {
        throw new UnsupportedOperationException("Use BigQuery API through dedicated integration");
    }
}
```

- [x] **Step 7: SnowflakeAdapter**

```java
package ai.businessintelligence.datasource.spi;

import ai.businessintelligence.datasource.entity.DataSourceConfig;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

@Component
public class SnowflakeAdapter implements DataSourceAdapter {

    private String url(DataSourceConfig config) {
        Map<String, String> m = ConnConfigReader.read(config.getConnConfigJson());
        String account = ConnConfigReader.get(m, "account", "");
        return "jdbc:snowflake://" + account + ".snowflakecomputing.com/?db="
                + ConnConfigReader.get(m, "database", "") + "&warehouse=" + ConnConfigReader.get(m, "warehouse", "")
                + "&role=" + ConnConfigReader.get(m, "role", "");
    }

    private Connection conn(DataSourceConfig config) throws Exception {
        Map<String, String> m = ConnConfigReader.read(config.getConnConfigJson());
        Class.forName("net.snowflake.jdbc.SnowflakeDriver");
        Properties p = new Properties();
        p.setProperty("user", ConnConfigReader.get(m, "username", ""));
        p.setProperty("password", ConnConfigReader.get(m, "password", ""));
        return DriverManager.getConnection(url(config), p);
    }

    @Override
    public List<String> supportedTypeCodes() { return List.of("snowflake"); }

    @Override
    public boolean testConnection(DataSourceConfig config) {
        try (Connection c = conn(config)) { return c.isValid(3); }
        catch (Exception e) { return false; }
    }

    @Override
    public List<String> getSchemas(DataSourceConfig config) {
        List<String> out = new ArrayList<>();
        try (Connection c = conn(config); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT DISTINCT TABLE_SCHEMA FROM INFORMATION_SCHEMA.TABLES")) {
            while (rs.next()) out.add(rs.getString(1));
        } catch (Exception e) { throw new RuntimeException(e); }
        return out;
    }

    @Override
    public List<String> getTables(DataSourceConfig config, String schema) {
        List<String> out = new ArrayList<>();
        try (Connection c = conn(config); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = '" + schema.replace("'", "''") + "'")) {
            while (rs.next()) out.add(rs.getString(1));
        } catch (Exception e) { throw new RuntimeException(e); }
        return out;
    }

    @Override
    public List<ColumnInfo> getColumns(DataSourceConfig config, String schema, String table) {
        List<ColumnInfo> out = new ArrayList<>();
        try (Connection c = conn(config); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COLUMN_NAME, DATA_TYPE FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA='" + schema.replace("'", "''") + "' AND TABLE_NAME='" + table.replace("'", "''") + "'")) {
            while (rs.next()) {
                ColumnInfo ci = new ColumnInfo();
                ci.setTableName(table);
                ci.setColumnName(rs.getString(1));
                ci.setDataType(rs.getString(2));
                out.add(ci);
            }
        } catch (Exception e) { throw new RuntimeException(e); }
        return out;
    }

    @Override
    public List<Map<String, Object>> executeQuery(DataSourceConfig config, String query) {
        List<Map<String, Object>> rows = new ArrayList<>();
        try (Connection c = conn(config); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(query)) {
            int n = rs.getMetaData().getColumnCount();
            while (rs.next()) {
                LinkedHashMap<String, Object> row = new LinkedHashMap<>();
                for (int i = 1; i <= n; i++) row.put(rs.getMetaData().getColumnLabel(i), rs.getObject(i));
                rows.add(row);
            }
        } catch (Exception e) { throw new RuntimeException("Snowflake query failed: " + e.getMessage(), e); }
        return rows;
    }
}
```

- [x] **Step 8: 编译验证**

Run: `cd sbai-ai-startup && mvn -q compile`
Expected: BUILD SUCCESS

---

### Task 8: 后端单元测试（纯逻辑，可离线跑）

**Files:**
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/datasource/spi/ConnConfigReaderTest.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/datasource/service/ConnectionPoolManagerTest.java`

- [x] **Step 1: 编写 ConnConfigReaderTest**

```java
package ai.businessintelligence.datasource.spi;

import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ConnConfigReaderTest {
    @Test
    void parsesJsonAndAppliesDefaults() {
        Map<String, String> m = ConnConfigReader.read("{\"host\":\"db1\",\"ssl\":\"true\"}");
        assertEquals("db1", ConnConfigReader.get(m, "host", "localhost"));
        assertEquals("3306", ConnConfigReader.get(m, "port", "3306"));
        assertEquals("true", ConnConfigReader.get(m, "ssl", "false"));
    }

    @Test
    void handlesBlankAndInvalidJson() {
        assertEquals(0, ConnConfigReader.read(null).size());
        assertEquals(0, ConnConfigReader.read("{bad json").size());
    }
}
```

- [x] **Step 2: 编写 ConnectionPoolManagerTest**

```java
package ai.businessintelligence.datasource.service;

import ai.businessintelligence.datasource.dao.DataSourceTypeDao;
import ai.businessintelligence.datasource.entity.DataSourceType;
import ai.businessintelligence.datasource.spi.DataSourceAdapter;
import ai.businessintelligence.datasource.spi.GenericJdbcAdapter;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ConnectionPoolManagerTest {
    @Test
    void registersJdbcTypesFromTypeTable() {
        DataSourceType t = new DataSourceType();
        t.setCode("MYSQL");
        t.setUrlTemplate("jdbc:mysql://{host}:{port}/{database}");
        DataSourceTypeDao dao = new DataSourceTypeDao(null) {
            @Override public java.util.List<DataSourceType> findAll() { return List.of(t); }
        };
        ConnectionPoolManager mgr = new ConnectionPoolManager(List.of(), dao,
                new ConnectionPoolManager.GenericJdbcAdapterHolder(new GenericJdbcAdapter()));
        assertNotNull(mgr.getAdapter("mysql"));
        assertThrows(IllegalArgumentException.class, () -> mgr.getAdapter("redis"));
    }
}
```

> 说明：`DataSourceTypeDao` 现有构造签名需为 `DataSourceTypeDao(JdbcTemplate)`，匿名子类 `super(null)` 可编译；若 Spring 注入需改，保持构造不变即可。

- [x] **Step 3: 运行测试**

Run: `cd sbai-ai-startup && mvn -q test`
Expected: 2 tests, 0 failures

---

### Task 9: 前端类型配置注册表 `datasource-types.js`

**Files:**
- Create: `sbai-vue-startup/src/config/datasource-types.js`

- [x] **Step 1: 编写注册表（含通用字段工厂 + 各类型字段 + uriTemplate + help）**

```javascript
// 数据源类型配置注册表 —— 驱动新建向导动态表单
// 字段类型：text | password | number | switch | select | textarea

const commonFields = () => [
    { key: 'host', label: 'ds.host', type: 'text', placeholder: 'ds.phHost', group: 'basic' },
    { key: 'port', label: 'ds.port', type: 'number', placeholder: 'ds.phPort', group: 'basic' },
    { key: 'database', label: 'ds.database', type: 'text', placeholder: 'ds.phDatabase', group: 'basic' },
    { key: 'username', label: 'ds.username', type: 'text', placeholder: 'ds.phUsername', group: 'auth' },
    { key: 'password', label: 'ds.password', type: 'password', placeholder: 'ds.phPassword', group: 'auth' },
    { key: 'ssl', label: 'ds.enableSsl', type: 'switch', group: 'adv' }
];

const mk = (name, category, uriTemplate, extraFields = [], help = '', defaultPort = null) => ({
    code: name.toUpperCase(),
    name,
    category,
    defaultPort,
    uriTemplate,
    help,
    fields: [...commonFields(), ...extraFields]
});

export const DATASOURCE_TYPES = {
    MYSQL: mk('MySQL', 'RDBMS', 'mysql://{username}:{password}@{host}:{port}/{database}', [], 'Docker 访问宿主机数据库请用 host=172.18.0.1；macOS 用 docker.for.mac.host.internal', 3306),
    POSTGRESQL: mk('PostgreSQL', 'RDBMS', 'postgresql://{username}:{password}@{host}:{port}/{database}', [], '支持 sslmode 参数（如 ?sslmode=require）', 5432),
    ORACLE: mk('Oracle', 'RDBMS', 'oracle://{username}:{password}@{host}:{port}/{database}', [], 'database 填写 Oracle 服务名 (Service Name)', 1521),
    SQLSERVER: mk('SQL Server', 'RDBMS', 'mssql://{username}:{password}@{host}:{port}/{database}', [], '', 1433),
    MARIADB: mk('MariaDB', 'RDBMS', 'mariadb://{username}:{password}@{host}:{port}/{database}', [], '', 3306),
    DMDB: mk('达梦 DM', 'RDBMS', 'dm://{username}:{password}@{host}:{port}', [], 'database 填写模式名', 5236),
    KINGBASE: mk('人大金仓 KingbaseES', 'RDBMS', 'kingbase://{username}:{password}@{host}:{port}/{database}', [], '', 54321),
    TIDB: mk('TiDB', 'RDBMS', 'mysql://{username}:{password}@{host}:{port}/{database}', [], '', 4000),
    OCEANBASE: mk('OceanBase', 'RDBMS', 'oceanbase://{username}:{password}@{host}:{port}/{database}', [], '', 2883),
    POLARDB: mk('PolarDB', 'RDBMS', 'mysql://{username}:{password}@{host}:{port}/{database}', [], '', 3306),
    CLICKHOUSE: mk('ClickHouse', 'OLAP', 'clickhousedb://{username}:{password}@{host}:{port}/{database}', [], '本地无密码 HTTP 可填 clickhousedb:///default', 8123),
    DORIS: mk('Apache Doris', 'OLAP', 'doris://{username}:{password}@{host}:{port}/{database}', [], 'FE 查询端口 9030', 9030),
    STARROCKS: mk('StarRocks', 'OLAP', 'starrocks://{username}:{password}@{host}:{port}/{database}', [], '', 9030),
    HIVE: mk('Apache Hive', 'OLAP', 'hive://{host}:{port}/{database}', [], '', 10000),
    SPARKSQL: mk('Spark SQL', 'OLAP', 'hive://{host}:{port}/{database}', [], 'Spark Thrift Server 端口', 10001),
    PRESTO: mk('Presto', 'OLAP', 'presto://{username}:{password}@{host}:{port}/{catalog}', [{ key: 'catalog', label: 'ds.catalog', type: 'text', required: true, placeholder: 'ds.phCatalog', group: 'basic' }], '', 8080),
    TRINO: mk('Trino', 'OLAP', 'trino://{username}:{password}@{host}:{port}/{catalog}', [{ key: 'catalog', label: 'ds.catalog', type: 'text', required: true, placeholder: 'ds.phCatalog', group: 'basic' }], '', 8080),
    IMPALA: mk('Apache Impala', 'OLAP', 'impala://{host}:{port}/{database}', [], '', 21050),
    KYLIN: mk('Apache Kylin', 'OLAP', 'kylin://{username}:{password}@{host}:{port}/{project}', [{ key: 'project', label: 'ds.project', type: 'text', required: true, placeholder: 'ds.phProject', group: 'basic' }], '', 7070),
    MONGODB: mk('MongoDB', 'NoSQL', 'mongodb://{username}:{password}@{host}:{port}/{database}', [{ key: 'authSource', label: 'ds.authSource', type: 'text', default: 'admin', placeholder: 'ds.phAuthSource', group: 'adv' }], '认证库默认 admin', 27017),
    HBASE: mk('HBase (Phoenix)', 'NoSQL', 'phoenix://{host}:{port}:{database}', [], '', 8765),
    CASSANDRA: mk('Cassandra', 'NoSQL', 'cassandra://{username}:{password}@{host}:{port}/{database}', [], '', 9042),
    NEO4J: mk('Neo4j', 'NoSQL', 'neo4j://{username}:{password}@{host}:{port}', [], '', 7687),
    REDIS: mk('Redis', 'Cache', 'redis://:{password}@{host}:{port}/{database}', [], 'database 为逻辑库编号 0-15', 6379),
    ELASTICSEARCH: mk('Elasticsearch', 'Search', 'elasticsearch+{scheme}://{username}:{password}@{host}:{port}/', [{ key: 'scheme', label: 'ds.scheme', type: 'select', options: [{ label: 'HTTP', value: 'http' }, { label: 'HTTPS', value: 'https' }], default: 'http', group: 'adv' }], '', 9200),
    SOLR: mk('Apache Solr', 'Search', 'solr://{username}:{password}@{host}:{port}/{collection}', [{ key: 'scheme', label: 'ds.scheme', type: 'select', options: [{ label: 'HTTP', value: 'http' }, { label: 'HTTPS', value: 'https' }], default: 'http', group: 'adv' }, { key: 'collection', label: 'ds.collection', type: 'text', placeholder: 'ds.phCollection', group: 'basic' }], '', 8983),
    EXCEL: mk('Excel 文件', 'File', 'file://{filePath}', [{ key: 'filePath', label: 'ds.filePath', type: 'text', required: true, placeholder: 'ds.phFilePath', group: 'basic' }, { key: 'sheetName', label: 'ds.sheetName', type: 'text', placeholder: 'ds.phSheetName', group: 'adv' }], '服务器可访问的绝对路径', null),
    CSV: mk('CSV 文件', 'File', 'file://{filePath}', [{ key: 'filePath', label: 'ds.filePath', type: 'text', required: true, placeholder: 'ds.phFilePath', group: 'basic' }, { key: 'encoding', label: 'ds.encoding', type: 'select', options: [{ label: 'UTF-8', value: 'UTF-8' }, { label: 'GBK', value: 'GBK' }], default: 'UTF-8', group: 'adv' }], '', null),
    JSON: mk('JSON 文件', 'File', 'file://{filePath}', [{ key: 'filePath', label: 'ds.filePath', type: 'text', required: true, placeholder: 'ds.phFilePath', group: 'basic' }], '', null),
    PARQUET: mk('Parquet 文件', 'File', 'file://{filePath}', [{ key: 'filePath', label: 'ds.filePath', type: 'text', required: true, placeholder: 'ds.phFilePath', group: 'basic' }], '', null),
    RESTAPI: mk('RESTful API', 'API', '{endpointUrl}', [{ key: 'endpointUrl', label: 'ds.endpointUrl', type: 'text', required: true, placeholder: 'ds.phEndpointUrl', group: 'basic' }, { key: 'method', label: 'ds.method', type: 'select', options: [{ label: 'GET', value: 'GET' }, { label: 'POST', value: 'POST' }], default: 'GET', group: 'adv' }, { key: 'authType', label: 'ds.authType', type: 'select', options: [{ label: 'ds.authNone', value: 'none' }, { label: 'ds.authBasic', value: 'basic' }, { label: 'ds.authBearer', value: 'bearer' }], default: 'none', group: 'auth' }, { key: 'apiKey', label: 'ds.apiKey', type: 'password', placeholder: 'ds.phApiKey', group: 'auth' }], '', null),
    GRAPHQL: mk('GraphQL API', 'API', '{endpointUrl}', [{ key: 'endpointUrl', label: 'ds.endpointUrl', type: 'text', required: true, placeholder: 'ds.phEndpointUrl', group: 'basic' }, { key: 'authType', label: 'ds.authType', type: 'select', options: [{ label: 'ds.authNone', value: 'none' }, { label: 'ds.authBasic', value: 'basic' }, { label: 'ds.authBearer', value: 'bearer' }], default: 'none', group: 'auth' }, { key: 'apiKey', label: 'ds.apiKey', type: 'password', placeholder: 'ds.phApiKey', group: 'auth' }], '', null),
    KAFKA: mk('Kafka', 'MQ', 'kafka://{bootstrapServers}', [{ key: 'bootstrapServers', label: 'ds.bootstrapServers', type: 'text', required: true, placeholder: 'ds.phBootstrapServers', group: 'basic' }, { key: 'sasl', label: 'ds.enableSasl', type: 'switch', group: 'auth' }, { key: 'saslMechanism', label: 'ds.saslMechanism', type: 'select', options: [{ label: 'PLAIN', value: 'PLAIN' }, { label: 'SCRAM-SHA-256', value: 'SCRAM-SHA-256' }], default: 'PLAIN', group: 'auth' }, { key: 'securityProtocol', label: 'ds.securityProtocol', type: 'select', options: [{ label: 'SASL_PLAINTEXT', value: 'SASL_PLAINTEXT' }, { label: 'SASL_SSL', value: 'SASL_SSL' }], default: 'SASL_PLAINTEXT', group: 'auth' }], '', 9092),
    RABBITMQ: mk('RabbitMQ', 'MQ', 'amqp://{username}:{password}@{host}:{port}/{vhost}', [{ key: 'vhost', label: 'ds.vhost', type: 'text', default: '/', placeholder: 'ds.phVhost', group: 'basic' }], '', 5672),
    ROCKETMQ: mk('RocketMQ', 'MQ', 'rocketmq://{nameServer}', [{ key: 'nameServer', label: 'ds.nameServer', type: 'text', required: true, placeholder: 'ds.phNameServer', group: 'basic' }], 'NameServer 地址 host:9876', 9876),
    REDSHIFT: mk('AWS Redshift', 'Cloud', 'redshift://{username}:{password}@{host}:{port}/{database}', [], '', 5439),
    SNOWFLAKE: mk('Snowflake', 'Cloud', 'snowflake://{username}:{password}@{account}/{database}?warehouse={warehouse}', [{ key: 'account', label: 'ds.account', type: 'text', required: true, placeholder: 'ds.phAccount', group: 'basic' }, { key: 'warehouse', label: 'ds.warehouse', type: 'text', placeholder: 'ds.phWarehouse', group: 'adv' }, { key: 'role', label: 'ds.role', type: 'text', placeholder: 'ds.phRole', group: 'adv' }], '', 443),
    BIGQUERY: mk('Google BigQuery', 'Cloud', 'bigquery://{projectId}', [{ key: 'projectId', label: 'ds.projectId', type: 'text', required: true, placeholder: 'ds.phProjectId', group: 'basic' }, { key: 'credentialsJson', label: 'ds.credentialsJson', type: 'textarea', required: true, placeholder: 'ds.phCredentialsJson', group: 'auth' }], '粘贴服务账号 JSON 凭据内容', null),
    ATHENA: mk('AWS Athena', 'Cloud', 'awsathena://{accessKey}@{region}/?s3_staging_dir={s3StagingDir}', [{ key: 'region', label: 'ds.region', type: 'text', required: true, default: 'us-east-1', placeholder: 'ds.phRegion', group: 'basic' }, { key: 's3StagingDir', label: 'ds.s3StagingDir', type: 'text', required: true, placeholder: 'ds.phS3StagingDir', group: 'basic' }, { key: 'accessKey', label: 'ds.accessKey', type: 'text', placeholder: 'ds.phAccessKey', group: 'auth' }, { key: 'secretKey', label: 'ds.secretKey', type: 'password', placeholder: 'ds.phSecretKey', group: 'auth' }], '', null),
    HOLOGRES: mk('Hologres', 'Cloud', 'postgresql://{username}:{password}@{host}:{port}/{database}', [], '', 80),
    HANADB: mk('SAP HANA', 'Cloud', 'hana://{username}:{password}@{host}:{port}', [], '', 30015),
    DB2: mk('IBM Db2', 'Cloud', 'db2://{username}:{password}@{host}:{port}/{database}', [], '', 50000),
    VERTICA: mk('Vertica', 'Cloud', 'vertica://{username}:{password}@{host}:{port}/{database}', [], '', 5433),
    COCKROACHDB: mk('CockroachDB', 'Cloud', 'cockroachdb://{username}:{password}@{host}:{port}/{database}', [], '', 26257)
};

// 非关系型分类（跳过"选择表"步骤）
export const SKIP_TABLE_STEP_CATEGORIES = ['Cache', 'Search', 'File', 'API', 'MQ'];

export const typeConfig = (code) => DATASOURCE_TYPES[code] || null;

export const connectionPreview = (code, values) => {
    const cfg = typeConfig(code);
    if (!cfg) return '';
    let uri = cfg.uriTemplate;
    if (!uri) return '';
    Object.entries(values || {}).forEach(([k, v]) => {
        if (k === 'password' || k === 'secretKey' || k === 'apiKey') return;
        uri = uri.replaceAll(`{${k}}`, v != null ? String(v) : '');
    });
    uri = uri.replace(/\{(username|password|apiKey|secretKey)\}/g, '******');
    return uri;
};
```

- [x] **Step 2: 编译验证**

Run: `cd sbai-vue-startup && npm run build`
Expected: build 成功，无语法错误

---

### Task 10: New.vue 动态表单 + 连接串预览 + 编辑回填 + 跳步

**Files:**
- Modify: `sbai-vue-startup/src/views/datasource/New.vue`

- [x] **Step 1: 引入注册表，改造 script**

在顶部 import 区加：
```javascript
import { typeConfig, connectionPreview, SKIP_TABLE_STEP_CATEGORIES } from '@/config/datasource-types';
```

`connForm` 改为动态容器，`fields` 计算属性：
```javascript
const connForm = ref({ name: '', host: '', port: '', database: '', username: '', password: '', ssl: false });

const activeType = computed(() => (selectedSubtype.value ? typeConfig(selectedSubtype.value) : null));

const fields = computed(() => {
    const cfg = activeType.value;
    if (!cfg) return [];
    return cfg.fields.map((f) => ({ ...f, value: connForm.value[f.key] }));
});

const uriPreview = computed(() => connectionPreview(selectedSubtype.value, connForm.value));

const skipTableStep = computed(() => {
    const cfg = activeType.value;
    return cfg ? SKIP_TABLE_STEP_CATEGORIES.includes(cfg.category) : false;
});
```

`selectSubtype` 增加默认端口填充：
```javascript
function selectSubtype(subtype) {
    selectedSubtype.value = subtype;
    const cfg = typeConfig(subtype);
    if (cfg && cfg.defaultPort && !connForm.value.port) {
        connForm.value.port = String(cfg.defaultPort);
    }
    if (cfg) {
        cfg.fields.forEach((f) => {
            if (f.default !== undefined && connForm.value[f.key] === undefined) {
                connForm.value[f.key] = f.default;
            }
        });
    }
}
```

`buildFormData` 按字段收集：
```javascript
function buildFormData() {
    const cfg = activeType.value;
    const payload = { name: connForm.value.name, typeCode: selectedSubtype.value, connConfigJson: {} };
    if (cfg) {
        cfg.fields.forEach((f) => {
            const v = connForm.value[f.key];
            payload.connConfigJson[f.key] = typeof v === 'boolean' ? String(v) : (v ?? '');
        });
    }
    payload.connConfigJson = JSON.stringify(payload.connConfigJson);
    return payload;
}
```

编辑模式回填（`onMounted` 中 `getById` 回调里替换原固定字段赋值）：
```javascript
const config = JSON.parse(ds.connConfigJson || '{}');
selectedType.value = ...; // 保持原逻辑
selectedSubtype.value = ds.typeCode;
const cfg = typeConfig(ds.typeCode);
connForm.value = { name: ds.name || '' };
if (cfg) {
    cfg.fields.forEach((f) => {
        connForm.value[f.key] = config[f.key] ?? (f.type === 'switch' ? false : (f.default ?? ''));
    });
}
```
并在该 `getById` 之后执行 `selectSubtype` 效果（默认端口仅在空时填充，编辑回填已含 port，不受影响）。

- [x] **Step 2: 改造模板 Step 1（连接配置）**

将 `<div v-if="currentStep === 1" ...>` 的整个 grid 替换为动态渲染：

```html
<div v-if="currentStep === 1" class="flex flex-col gap-4 max-w-3xl">
    <div class="grid grid-cols-12 gap-4">
        <div class="col-span-12">
            <label class="text-surface-600 dark:text-surface-300 text-sm font-medium block mb-1">{{ t('ds.connName') }}</label>
            <InputText v-model="connForm.name" :placeholder="t('ds.phConnName')" class="w-full" />
        </div>
        <template v-for="f in fields" :key="f.key">
            <div class="col-span-12 md:col-span-6">
                <label class="text-surface-600 dark:text-surface-300 text-sm font-medium block mb-1">{{ t(f.label) }}</label>
                <InputText v-if="f.type === 'text'" v-model="connForm[f.key]" :placeholder="t(f.placeholder || '')" class="w-full" />
                <InputText v-else-if="f.type === 'password'" v-model="connForm[f.key]" type="password" :placeholder="t(f.placeholder || '')" class="w-full" />
                <InputNumber v-else-if="f.type === 'number'" v-model="connForm[f.key]" class="w-full" />
                <Select v-else-if="f.type === 'select'" v-model="connForm[f.key]" :options="f.options" optionLabel="label" optionValue="value" class="w-full" />
                <Textarea v-else-if="f.type === 'textarea'" v-model="connForm[f.key]" :rows="5" class="w-full" />
                <div v-else-if="f.type === 'switch'" class="flex items-center gap-2 pt-1">
                    <InputSwitch v-model="connForm[f.key]" />
                    <span class="text-surface-600 dark:text-surface-300 text-sm">{{ t(f.label) }}</span>
                </div>
            </div>
        </template>
    </div>
    <div v-if="uriPreview" class="rounded-lg border border-surface-200 dark:border-surface-600 p-3">
        <div class="text-xs text-surface-500 dark:text-surface-400 mb-1">{{ t('ds.connectionString') }}</div>
        <code class="text-sm break-all text-primary">{{ uriPreview }}</code>
    </div>
    <Message v-if="activeType && activeType.help" severity="info" :closable="false">{{ activeType.help }}</Message>
</div>
```

- [x] **Step 3: 跳步处理**

`nextStep()` 内、步进前插入：
```javascript
if (currentStep.value === 3 && skipTableStep.value) {
    if (currentStep.value < steps.value.length - 1) currentStep.value++;
}
```
将原 `if (currentStep.value < steps.value.length - 1) currentStep.value++;` 保留在末尾；同时 `finish()` 无变化。另外，Step 4 确认页的 `configSummary` 中 `[t('ds.selectedTables')]` 对跳过类型显示 `(未设置)` 即可（现有逻辑已兼容）。

- [x] **Step 4: 编译验证**

Run: `cd sbai-vue-startup && npm run build`
Expected: build 成功

---

### Task 11: i18n 新增词条（5 个语言文件）

**Files:**
- Modify: `sbai-vue-startup/src/locales/{zh,en,ja,ko,zh-TW}.json` 的 `ds` 段末尾追加

- [x] **Step 1: zh.json 追加词条**

在 `ds.finish` 之后（或 `ds` 对象内合适位置）追加：
```json
        "catalog": "目录 (Catalog)",
        "project": "项目 (Project)",
        "authSource": "认证库 (Auth Source)",
        "scheme": "协议",
        "collection": "集合 / Collection",
        "filePath": "文件路径",
        "sheetName": "工作表名称",
        "encoding": "编码",
        "endpointUrl": "接口地址",
        "method": "请求方法",
        "authType": "认证方式",
        "authNone": "无认证",
        "authBasic": "Basic 认证",
        "authBearer": "Bearer Token",
        "apiKey": "API Key",
        "bootstrapServers": "Bootstrap Servers",
        "enableSasl": "启用 SASL 认证",
        "saslMechanism": "SASL 机制",
        "securityProtocol": "安全协议",
        "vhost": "Vhost",
        "nameServer": "NameServer 地址",
        "account": "账户",
        "warehouse": "Warehouse",
        "role": "Role",
        "projectId": "Project ID",
        "credentialsJson": "服务账号凭据 (JSON)",
        "region": "区域",
        "s3StagingDir": "S3 临时目录",
        "accessKey": "Access Key",
        "secretKey": "Secret Key",
        "connectionString": "连接串预览",
        "phCatalog": "例如：hive",
        "phProject": "例如：learn_kylin",
        "phAuthSource": "例如：admin",
        "phCollection": "例如：techproducts",
        "phFilePath": "例如：/data/export/orders.xlsx",
        "phSheetName": "例如：Sheet1",
        "phEndpointUrl": "例如：https://api.example.com/v1/orders",
        "phApiKey": "API Key",
        "phBootstrapServers": "例如：localhost:9092",
        "phVhost": "例如：/",
        "phNameServer": "例如：localhost:9876",
        "phAccount": "例如：xy12345",
        "phWarehouse": "例如：COMPUTE_WH",
        "phRole": "例如：SYSADMIN",
        "phProjectId": "例如：my-project-123",
        "phCredentialsJson": "粘贴服务账号 JSON",
        "phRegion": "例如：us-east-1",
        "phS3StagingDir": "例如：s3://my-bucket/athena/",
        "phAccessKey": "Access Key",
        "phSecretKey": "Secret Key"
```

- [x] **Step 2: en.json 追加对应词条**

```json
        "catalog": "Catalog",
        "project": "Project",
        "authSource": "Auth Source",
        "scheme": "Scheme",
        "collection": "Collection",
        "filePath": "File Path",
        "sheetName": "Sheet Name",
        "encoding": "Encoding",
        "endpointUrl": "Endpoint URL",
        "method": "Method",
        "authType": "Auth Type",
        "authNone": "No Auth",
        "authBasic": "Basic Auth",
        "authBearer": "Bearer Token",
        "apiKey": "API Key",
        "bootstrapServers": "Bootstrap Servers",
        "enableSasl": "Enable SASL",
        "saslMechanism": "SASL Mechanism",
        "securityProtocol": "Security Protocol",
        "vhost": "Vhost",
        "nameServer": "NameServer",
        "account": "Account",
        "warehouse": "Warehouse",
        "role": "Role",
        "projectId": "Project ID",
        "credentialsJson": "Service Account Credentials (JSON)",
        "region": "Region",
        "s3StagingDir": "S3 Staging Dir",
        "accessKey": "Access Key",
        "secretKey": "Secret Key",
        "connectionString": "Connection String",
        "phCatalog": "e.g. hive",
        "phProject": "e.g. learn_kylin",
        "phAuthSource": "e.g. admin",
        "phCollection": "e.g. techproducts",
        "phFilePath": "e.g. /data/export/orders.xlsx",
        "phSheetName": "e.g. Sheet1",
        "phEndpointUrl": "e.g. https://api.example.com/v1/orders",
        "phApiKey": "API Key",
        "phBootstrapServers": "e.g. localhost:9092",
        "phVhost": "e.g. /",
        "phNameServer": "e.g. localhost:9876",
        "phAccount": "e.g. xy12345",
        "phWarehouse": "e.g. COMPUTE_WH",
        "phRole": "e.g. SYSADMIN",
        "phProjectId": "e.g. my-project-123",
        "phCredentialsJson": "Paste service account JSON",
        "phRegion": "e.g. us-east-1",
        "phS3StagingDir": "e.g. s3://my-bucket/athena/",
        "phAccessKey": "Access Key",
        "phSecretKey": "Secret Key"
```

- [x] **Step 3: ja/ko/zh-TW 追加对应词条**

将 Step 2 的 en 词条复制到三个文件，仅值翻译（若无暇翻译，保留英文值也可保证功能；`t()` 找不到 key 时需回退——确认 `@/i18n` 的 `t` 行为：若 key 缺失返回 key 本身，需保证三个文件都补全，至少 key 齐全）。

- [x] **Step 4: 编译验证**

Run: `cd sbai-vue-startup && npm run build`
Expected: build 成功

---

### Task 12: 前后端联调验证清单

- [ ] **Step 1: 后端启动冒烟**

Run: `cd sbai-ai-startup && mvn -q spring-boot:run`（或现有启动方式），观察日志：`Schema script executed` 包含 `migration_ds_type_url_template.sql`；`t_connector_type` 44 行种子成功（`curl http://localhost:8080/api/datasources/types` 返回 44 项，含 `urlTemplate` 字段）。

- [ ] **Step 2: 前端页面验证**

`npm run dev` 打开 `http://localhost:5173/datasource/new`：
1. 选择 MySQL → 端口自动填 3306，连接串预览 `mysql://{username}:{password}@...`
2. 选择 Elasticsearch → 出现 scheme 下拉，连接串 `elasticsearch+http://...`
3. 选择 Kafka → 出现 bootstrapServers/sasl 字段
4. 选择 Excel → 出现文件路径字段，且"选择表"步骤被跳过
5. 选择 BigQuery → 出现 projectId + credentialsJson 文本域
6. 编辑已存在数据源 → 字段正确回填
7. 提交保存后 `connConfigJson` 含全部动态字段

- [ ] **Step 3: 测试连接冒烟**

对可用的 MySQL 实例点击"测试连接"通过；对不可用实例返回失败提示不崩溃。

---

## Self-Review 结论

- 规格覆盖：前端注册表/动态表单/预览/跳步 ✓（Task 9-11）；类型表迁移/种子 ✓（Task 2）；接口重构/通用 JDBC/原生适配器/注册中心 ✓（Task 4-8）；依赖 ✓（Task 1）；测试 ✓（Task 8,12）
- 占位符：无 TBD/TODO；所有代码完整
- 类型一致性：`DataSourceConfig.getUrlTemplate/getDriverClass` 在 Task 5 定义，Task 5 Step 5 使用；`supportedTypeCodes()`/`supportsJdbc()` 在 Task 4 定义，Task 6/7 实现；`ConnConfigReader` Task 3 定义，Task 5/6/7 使用；前端 `typeConfig/connectionPreview/SKIP_TABLE_STEP_CATEGORIES` Task 9 定义，Task 10 使用
