-- ============================================================
-- Migration 002: Comprehensive Data Source Types
-- Applies to existing databases that already have the old seed data.
-- Run after schema.sql if the DB was previously initialized.
-- ============================================================

-- Remove old limited types (safe: no FK dependency on t_connector_type.code in practice)
DELETE FROM t_connector_type WHERE code IN ('mysql','postgresql','oracle','sqlserver','clickhouse','hive','mongodb','elasticsearch');


-- Insert comprehensive types (44 types across 9 categories)
INSERT IGNORE INTO t_connector_type (code, name, category, driver_class, default_port, description) VALUES
-- RDBMS
('mysql',     'MySQL',       'RDBMS', 'com.mysql.cj.jdbc.Driver',                    3306,  'MySQL 关系型数据库'),
('postgresql','PostgreSQL',  'RDBMS', 'org.postgresql.Driver',                       5432,  'PostgreSQL 关系型数据库'),
('oracle',    'Oracle',      'RDBMS', 'oracle.jdbc.OracleDriver',                    1521,  'Oracle 关系型数据库'),
('sqlserver', 'SQL Server',  'RDBMS', 'com.microsoft.sqlserver.jdbc.SQLServerDriver', 1433, 'Microsoft SQL Server 关系型数据库'),
('mariadb',   'MariaDB',     'RDBMS', 'org.mariadb.jdbc.Driver',                     3306,  'MariaDB 关系型数据库'),
('db2',       'IBM Db2',     'RDBMS', 'com.ibm.db2.jcc.DB2Driver',                   50000, 'IBM Db2 关系型数据库'),
('saphana',   'SAP HANA',    'RDBMS', 'com.sap.db.jdbc.Driver',                      30015, 'SAP HANA 内存计算数据库'),
('tidb',      'TiDB',        'RDBMS', 'com.mysql.cj.jdbc.Driver',                    4000,  'TiDB 分布式关系型数据库'),
('sqlite',    'SQLite',      'RDBMS', 'org.sqlite.JDBC',                             0,      'SQLite 嵌入式数据库'),
('dm',        '达梦 DM8',    'RDBMS', 'dm.jdbc.driver.DmDriver',                     5236,  '达梦数据库 DM8'),
('kingbase',  'KingbaseES',  'RDBMS', 'com.kingbase8.Driver',                        54321, '人大金仓 KingbaseES'),
('gbase',     'GBase 8a',    'RDBMS', 'com.gbase.jdbc.Driver',                       5258,  '南大通用 GBase 8a'),
('oceanbase', 'OceanBase',   'RDBMS', 'com.oceanbase.jdbc.Driver',                   2883,  'OceanBase 分布式数据库'),
('polardb',   'PolarDB',     'RDBMS', 'com.mysql.cj.jdbc.Driver',                    3306,  '阿里云 PolarDB 云原生数据库'),
-- OLAP / Analytic
('clickhouse','ClickHouse',  'OLAP',  'com.clickhouse.jdbc.ClickHouseDriver',         8123,  'ClickHouse 列式分析数据库'),
('hive',      'Apache Hive', 'OLAP',  'org.apache.hive.jdbc.HiveDriver',             10000, 'Apache Hive 数据仓库'),
('doris',     'Apache Doris','OLAP',  'com.mysql.cj.jdbc.Driver',                    9030,  'Apache Doris 极速分析数据库'),
('starrocks', 'StarRocks',   'OLAP',  'com.mysql.cj.jdbc.Driver',                    9030,  'StarRocks 极速分析数据库'),
('druid',     'Apache Druid','OLAP',  'org.apache.calcite.avatica.remote.Driver',    8888,  'Apache Druid 实时分析数据库'),
('presto',    'Presto/Trino','OLAP',  'com.facebook.presto.jdbc.PrestoDriver',        8080,  'Presto / Trino 分布式查询引擎'),
('sparksql',  'Spark SQL',   'OLAP',  'org.apache.hive.jdbc.HiveDriver',             10001, 'Apache Spark SQL'),
('impala',    'Apache Impala','OLAP', 'org.apache.hive.jdbc.HiveDriver',             21050, 'Apache Impala 实时查询引擎'),
('snowflake', 'Snowflake',   'OLAP',  'net.snowflake.client.jdbc.SnowflakeDriver',   443,   'Snowflake 云数据平台'),
('bigquery',  'Google BigQuery','OLAP','com.simba.googlebigquery.jdbc.Driver',       443,   'Google BigQuery'),
('redshift',  'Amazon Redshift','OLAP','com.amazon.redshift.jdbc.Driver',            5439,  'Amazon Redshift 云数据仓库'),
('databricks','Databricks',  'OLAP',  'com.databricks.client.jdbc.Driver',           443,   'Databricks 数据智能平台'),
('maxcompute','MaxCompute',  'OLAP',  'com.aliyun.odps.jdbc.OdpsDriver',             443,   '阿里云 MaxCompute'),
('greenplum', 'Greenplum',   'OLAP',  'org.postgresql.Driver',                       5432,  'Greenplum 大规模并行处理数据库'),
('vertica',   'Vertica',     'OLAP',  'com.vertica.jdbc.Driver',                     5433,  'Vertica 列式分析数据库'),
('teradata',  'Teradata',    'OLAP',  'com.teradata.jdbc.TeraDriver',                1025,  'Teradata 企业数据仓库'),
-- NoSQL
('mongodb',   'MongoDB',     'NoSQL', '',                                             27017, 'MongoDB 文档数据库'),
('redis',     'Redis',       'Cache', '',                                             6379,  'Redis 缓存数据库'),
('cassandra', 'Cassandra',   'NoSQL', 'com.dtsplanet.cassandra.jdbc.Driver',          9042,  'Apache Cassandra 宽表数据库'),
('hbase',     'HBase',       'NoSQL', '',                                             2181,  'Apache HBase 列族数据库'),
('dynamodb',  'DynamoDB',    'NoSQL', '',                                             443,   'Amazon DynamoDB'),
('neo4j',     'Neo4j',       'NoSQL', '',                                             7687,  'Neo4j 图数据库'),
-- Search
('elasticsearch','Elasticsearch','Search','',                                         9200,  'Elasticsearch 搜索引擎'),
('solr',      'Solr',        'Search','',                                             8983,  'Apache Solr 搜索引擎'),
-- File
('excel',     'Excel',       'File',  '',                                             0,     'Microsoft Excel 文件'),
('csv',       'CSV',         'File',  '',                                             0,     'CSV 文本文件'),
('json',      'JSON',        'File',  '',                                             0,     'JSON 数据文件'),
('parquet',   'Parquet',     'File',  '',                                             0,     'Apache Parquet 列式文件'),
('xml',       'XML',         'File',  '',                                             0,     'XML 数据文件'),
-- API
('rest_api',  'REST API',    'API',   '',                                             0,     'RESTful API 数据源'),
('graphql',   'GraphQL',     'API',   '',                                             0,     'GraphQL API 数据源'),
-- Cloud
('s3',        'Amazon S3',   'Cloud', '',                                             443,   'Amazon S3 对象存储'),
('oss',       '阿里云 OSS',  'Cloud', '',                                             443,   '阿里云对象存储 OSS'),
('azure_blob','Azure Blob',  'Cloud', '',                                             443,   'Azure Blob Storage'),
('gcs',       'GCS',         'Cloud', '',                                             443,   'Google Cloud Storage'),
('minio',     'MinIO',       'Cloud', '',                                             9000,  'MinIO 对象存储'),
-- MQ
('kafka',     'Kafka',       'MQ',    '',                                             9092,  'Apache Kafka 消息队列'),
('pulsar',    'Pulsar',      'MQ',    '',                                             6650,  'Apache Pulsar 消息队列');