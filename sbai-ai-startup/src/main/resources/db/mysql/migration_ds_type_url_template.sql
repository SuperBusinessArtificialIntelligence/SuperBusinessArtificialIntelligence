-- SBAI DataSource Type Migration: add url_template + upsert full type catalog
-- Runs after schema.sql on existing DBs. The ALTER may fail on fresh DB (column already exists) and is skipped by SchemaInitializer.

ALTER TABLE t_connector_type ADD COLUMN url_template VARCHAR(512) COMMENT 'JDBC URL模板' AFTER default_port;


INSERT INTO t_connector_type (code, name, category, version, driver_class, default_port, url_template, description) VALUES
('MYSQL', 'MySQL', 'RDBMS', '8.0', 'com.mysql.cj.jdbc.Driver', 3306, 'jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true', 'MySQL relational database'),
('POSTGRESQL', 'PostgreSQL', 'RDBMS', '16', 'org.postgresql.Driver', 5432, 'jdbc:postgresql://{host}:{port}/{database}', 'PostgreSQL relational database'),
('CLICKHOUSE', 'ClickHouse', 'OLAP', '24', 'com.clickhouse.jdbc.ClickHouseDriver', 8123, 'jdbc:clickhouse://{host}:{port}/{database}', 'ClickHouse OLAP database'),
('ORACLE', 'Oracle', 'RDBMS', '19c', 'oracle.jdbc.OracleDriver', 1521, 'jdbc:oracle:thin:@//{host}:{port}/{database}', 'Oracle database'),
('SQLSERVER', 'SQL Server', 'RDBMS', '2022', 'com.microsoft.sqlserver.jdbc.SQLServerDriver', 1433, 'jdbc:sqlserver://{host}:{port};databaseName={database}', 'SQL Server'),
('MARIADB', 'MariaDB', 'RDBMS', '11', 'org.mariadb.jdbc.Driver', 3306, 'jdbc:mariadb://{host}:{port}/{database}', 'MariaDB'),
('DMDB', '达梦 DM', 'RDBMS', '8', 'dm.jdbc.driver.DmDriver', 5236, 'jdbc:dm://{host}:{port}', 'DM 达梦数据库'),
('KINGBASE', '人大金仓 KingbaseES', 'RDBMS', 'V8', 'com.kingbase8.Driver', 54321, 'jdbc:kingbase8://{host}:{port}/{database}', 'KingbaseES 人大金仓'),
('TIDB', 'TiDB', 'RDBMS', '7', 'com.mysql.cj.jdbc.Driver', 4000, 'jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}', 'TiDB'),
('OCEANBASE', 'OceanBase', 'RDBMS', '4', 'com.mysql.cj.jdbc.Driver', 2883, 'jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}', 'OceanBase'),
('POLARDB', 'PolarDB', 'RDBMS', '2', 'com.mysql.cj.jdbc.Driver', 3306, 'jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}', 'PolarDB'),
('DORIS', 'Apache Doris', 'OLAP', '2', 'com.mysql.cj.jdbc.Driver', 9030, 'jdbc:mysql://{host}:{port}/{database}', 'Apache Doris'),
('STARROCKS', 'StarRocks', 'OLAP', '3', 'com.mysql.cj.jdbc.Driver', 9030, 'jdbc:mysql://{host}:{port}/{database}', 'StarRocks'),
('HIVE', 'Apache Hive', 'OLAP', '3', 'org.apache.hive.jdbc.HiveDriver', 10000, 'jdbc:hive2://{host}:{port}/{database}', 'Apache Hive'),
('SPARKSQL', 'Spark SQL', 'OLAP', '3', 'org.apache.hive.jdbc.HiveDriver', 10001, 'jdbc:hive2://{host}:{port}/{database}', 'Spark SQL Thrift'),
('PRESTO', 'Presto', 'OLAP', '0.286', 'io.trino.jdbc.TrinoDriver', 8080, 'jdbc:trino://{host}:{port}/{catalog}', 'Presto'),
('TRINO', 'Trino', 'OLAP', '450', 'io.trino.jdbc.TrinoDriver', 8080, 'jdbc:trino://{host}:{port}/{catalog}', 'Trino'),
('IMPALA', 'Apache Impala', 'OLAP', '4', 'com.cloudera.impala.jdbc.Driver', 21050, 'jdbc:impala://{host}:{port}/{database}', 'Apache Impala'),
('KYLIN', 'Apache Kylin', 'OLAP', '5', 'org.apache.kylin.jdbc.Driver', 7070, 'jdbc:kylin://{host}:{port}/{project}', 'Apache Kylin'),
('MONGODB', 'MongoDB', 'NoSQL', '7', NULL, 27017, NULL, 'MongoDB'),
('HBASE', 'HBase (Phoenix)', 'NoSQL', '2', 'org.apache.phoenix.jdbc.PhoenixDriver', 8765, 'jdbc:phoenix:{host}:{port}:{database}', 'HBase via Phoenix JDBC'),
('CASSANDRA', 'Cassandra', 'NoSQL', '4', NULL, 9042, NULL, 'Cassandra'),
('NEO4J', 'Neo4j', 'NoSQL', '5', 'org.neo4j.jdbc.bolt.BoltDriver', 7687, 'jdbc:neo4j:bolt://{host}:{port}', 'Neo4j'),
('REDIS', 'Redis', 'Cache', '7', NULL, 6379, NULL, 'Redis cache'),
('ELASTICSEARCH', 'Elasticsearch', 'Search', '8', NULL, 9200, NULL, 'Elasticsearch'),
('SOLR', 'Apache Solr', 'Search', '9', NULL, 8983, NULL, 'Apache Solr'),
('EXCEL', 'Excel 文件', 'File', '-', NULL, NULL, NULL, 'Excel file'),
('CSV', 'CSV 文件', 'File', '-', NULL, NULL, NULL, 'CSV file'),
('JSON', 'JSON 文件', 'File', '-', NULL, NULL, NULL, 'JSON file'),
('PARQUET', 'Parquet 文件', 'File', '-', NULL, NULL, NULL, 'Parquet file'),
('RESTAPI', 'RESTful API', 'API', '-', NULL, NULL, NULL, 'RESTful API'),
('GRAPHQL', 'GraphQL API', 'API', '-', NULL, NULL, NULL, 'GraphQL API'),
('KAFKA', 'Kafka', 'MQ', '3', NULL, 9092, NULL, 'Kafka message queue'),
('RABBITMQ', 'RabbitMQ', 'MQ', '3', NULL, 5672, NULL, 'RabbitMQ'),
('ROCKETMQ', 'RocketMQ', 'MQ', '5', NULL, 9876, NULL, 'RocketMQ'),
('REDSHIFT', 'AWS Redshift', 'Cloud', '2', 'com.amazon.redshift.jdbc.Driver', 5439, 'jdbc:redshift://{host}:{port}/{database}', 'AWS Redshift'),
('SNOWFLAKE', 'Snowflake', 'Cloud', '-', 'net.snowflake.client.jdbc.SnowflakeDriver', 443, 'jdbc:snowflake://{account}.snowflakecomputing.com/?db={database}&warehouse={warehouse}&role={role}', 'Snowflake'),
('BIGQUERY', 'Google BigQuery', 'Cloud', '-', NULL, NULL, NULL, 'Google BigQuery'),
('ATHENA', 'AWS Athena', 'Cloud', '-', 'com.amazon.athena.jdbc.AthenaDriver', NULL, 'jdbc:awsathena://AwsRegion={region};S3OutputLocation={s3StagingDir}', 'AWS Athena'),
('HOLOGRES', 'Hologres', 'Cloud', '-', 'org.postgresql.Driver', 80, 'jdbc:postgresql://{host}:{port}/{database}', 'Hologres'),
('HANADB', 'SAP HANA', 'Cloud', '-', 'com.sap.db.jdbc.Driver', 30015, 'jdbc:sap://{host}:{port}?databaseName={database}', 'SAP HANA'),
('DB2', 'IBM Db2', 'Cloud', '-', 'com.ibm.db2.jcc.DB2Driver', 50000, 'jdbc:db2://{host}:{port}/{database}', 'IBM Db2'),
('VERTICA', 'Vertica', 'Cloud', '-', 'com.vertica.jdbc.Driver', 5433, 'jdbc:vertica://{host}:{port}/{database}', 'Vertica'),
('COCKROACHDB', 'CockroachDB', 'Cloud', '-', 'org.postgresql.Driver', 26257, 'jdbc:postgresql://{host}:{port}/{database}?sslmode=disable', 'CockroachDB')
ON DUPLICATE KEY UPDATE
  name = VALUES(name), category = VALUES(category), version = VALUES(version),
  driver_class = VALUES(driver_class), default_port = VALUES(default_port),
  url_template = VALUES(url_template), description = VALUES(description);


-- Remove legacy type rows not in the 44-type catalog (e.g. sqlite/gbase/druid/s3/pulsar).
DELETE FROM t_connector_type
WHERE deleted = 0
  AND UPPER(code) NOT IN (
    'MYSQL','POSTGRESQL','CLICKHOUSE','ORACLE','SQLSERVER','MARIADB','DMDB','KINGBASE','TIDB','OCEANBASE','POLARDB',
    'DORIS','STARROCKS','HIVE','SPARKSQL','PRESTO','TRINO','IMPALA','KYLIN',
    'MONGODB','HBASE','CASSANDRA','NEO4J',
    'REDIS','ELASTICSEARCH','SOLR',
    'EXCEL','CSV','JSON','PARQUET',
    'RESTAPI','GRAPHQL',
    'KAFKA','RABBITMQ','ROCKETMQ',
    'REDSHIFT','SNOWFLAKE','BIGQUERY','ATHENA','HOLOGRES','HANADB','DB2','VERTICA','COCKROACHDB'
  );