-- SBAI Super Business Artificial Intelligence Database Schema
-- Database: sbai_master

CREATE DATABASE IF NOT EXISTS sbai_master DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE sbai_master;

-- ============================================================
-- Tenant Management
-- ============================================================
CREATE TABLE IF NOT EXISTS t_tenant (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_code VARCHAR(64) NOT NULL UNIQUE COMMENT '租户编码',
    tenant_name VARCHAR(128) NOT NULL COMMENT '租户名称',
    package_id VARCHAR(64) COMMENT '套餐ID',
    status TINYINT DEFAULT 1 COMMENT '1-正常 2-试用 3-冻结 4-注销',
    max_users INT DEFAULT 100,
    max_datasources INT DEFAULT 50,
    max_storage_gb INT DEFAULT 100,
    expire_date DATETIME,
    theme_config_json JSON,
    contact_name VARCHAR(128),
    contact_phone VARCHAR(32),
    contact_email VARCHAR(256),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_tenant_code (tenant_code),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- Auth Module: User, Role, Permission
-- ============================================================
CREATE TABLE IF NOT EXISTS t_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    username VARCHAR(64) NOT NULL UNIQUE,
    password VARCHAR(256) NOT NULL,
    display_name VARCHAR(128),
    email VARCHAR(256),
    phone VARCHAR(32),
    avatar VARCHAR(512),
    status TINYINT DEFAULT 1 COMMENT '1-正常 0-禁用',
    mfa_enabled TINYINT DEFAULT 0,
    pwd_expire_at DATETIME,
    login_fail_count INT DEFAULT 0,
    last_login_at DATETIME,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_tenant (tenant_id),
    INDEX idx_username (username),
    INDEX idx_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_role (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(256),
    type TINYINT DEFAULT 1 COMMENT '1-系统内置 2-自定义',
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_tenant_code (tenant_id, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_permission (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(128) NOT NULL UNIQUE,
    name VARCHAR(128) NOT NULL,
    resource_type VARCHAR(64) COMMENT '资源类型: dashboard/datasource/report/etc',
    resource_action VARCHAR(64) COMMENT '操作: read/write/delete/admin',
    description VARCHAR(256),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_user_role (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_role (user_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_role_permission (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_role_perm (role_id, permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- DataSource Module
-- ============================================================
CREATE TABLE IF NOT EXISTS t_connector_type (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(128) NOT NULL,
    category VARCHAR(64) COMMENT 'RDBMS/NOSQL/OLAP/FILE/API',
    version VARCHAR(32),
    driver_class VARCHAR(256),
    default_port INT,
    url_template VARCHAR(512) COMMENT 'JDBC URL模板',
    description VARCHAR(512),
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_connector_datasource (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    name VARCHAR(128) NOT NULL,
    type_code VARCHAR(64) NOT NULL,
    conn_config_json TEXT COMMENT '连接配置JSON(加密存储)',
    description VARCHAR(512),
    health_status TINYINT DEFAULT 1 COMMENT '1-正常 0-异常',
    last_heartbeat_at DATETIME,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_tenant (tenant_id),
    INDEX idx_type (type_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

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
(37, 'SNOWFLAKE', 'Snowflake', 'Cloud', '-', 'net.snowflake.client.jdbc.SnowflakeDriver', 443, 'jdbc:snowflake://{account}.snowflakecomputing.com/?db={database}&warehouse={warehouse}&role={role}', 'Snowflake'),
(38, 'BIGQUERY', 'Google BigQuery', 'Cloud', '-', NULL, NULL, NULL, 'Google BigQuery'),
(39, 'ATHENA', 'AWS Athena', 'Cloud', '-', 'com.amazon.athena.jdbc.AthenaDriver', NULL, 'jdbc:awsathena://AwsRegion={region};S3OutputLocation={s3StagingDir}', 'AWS Athena'),
(40, 'HOLOGRES', 'Hologres', 'Cloud', '-', 'org.postgresql.Driver', 80, 'jdbc:postgresql://{host}:{port}/{database}', 'Hologres'),
(41, 'HANADB', 'SAP HANA', 'Cloud', '-', 'com.sap.db.jdbc.Driver', 30015, 'jdbc:sap://{host}:{port}?databaseName={database}', 'SAP HANA'),
(42, 'DB2', 'IBM Db2', 'Cloud', '-', 'com.ibm.db2.jcc.DB2Driver', 50000, 'jdbc:db2://{host}:{port}/{database}', 'IBM Db2'),
(43, 'VERTICA', 'Vertica', 'Cloud', '-', 'com.vertica.jdbc.Driver', 5433, 'jdbc:vertica://{host}:{port}/{database}', 'Vertica'),
(44, 'COCKROACHDB', 'CockroachDB', 'Cloud', '-', 'org.postgresql.Driver', 26257, 'jdbc:postgresql://{host}:{port}/{database}?sslmode=disable', 'CockroachDB');

INSERT IGNORE INTO t_connector_datasource (id, tenant_id, name, type_code, conn_config_json, description, health_status) VALUES
(1, 1, 'MySQL Master', 'MYSQL', '{"host":"localhost","port":"3306","database":"sbai_master","username":"root","password":"password"}', 'Main MySQL datasource', 1);

-- 以每个数据源类型名称命名，初始化全部数据源测试数据（幂等，见 sbai-ai-startup migration_024_datasource_test_seed.sql）
INSERT INTO t_connector_datasource
    (tenant_id, name, type_code, conn_config_json, description, health_status, created_by)
SELECT
    1,
    x.name,
    x.code,
    x.cfg,
    CONCAT(x.name, ' 测试数据源（自动初始化）'),
    1,
    'test-seed'
FROM (
    SELECT
        t.name AS name,
        t.code AS code,
        CASE
            -- 本机真实可连接引擎：让测试数据能展示真实库表数据（其余引擎为演示用假配置）
            WHEN t.code IN ('MYSQL', 'mysql') THEN
                '{"host":"localhost","port":"3306","database":"sbai_master","username":"root","password":"password","jdbcUrl":"jdbc:mysql://localhost:3306/sbai_master?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"}'
            WHEN t.code IN ('POSTGRESQL', 'postgresql') THEN
                '{"host":"localhost","port":"5432","database":"postgres","username":"postgres","password":"password","jdbcUrl":"jdbc:postgresql://localhost:5432/postgres"}'
            WHEN t.category = 'File' THEN
                CONCAT('{"filePath":"', CASE t.code
                    WHEN 'EXCEL'    THEN '/data/test/orders.xlsx'
                    WHEN 'CSV'      THEN '/data/test/orders.csv'
                    WHEN 'JSON'     THEN '/data/test/data.json'
                    WHEN 'PARQUET'  THEN '/data/test/data.parquet'
                    WHEN 'ORC'      THEN '/data/test/data.orc'
                    WHEN 'AVRO'     THEN '/data/test/data.avro'
                    WHEN 'XML'      THEN '/data/test/data.xml'
                    WHEN 'xml'      THEN '/data/test/data.xml'
                    WHEN 'LOG'      THEN '/data/test/app.log'
                    ELSE '/data/test/data.txt'
                END, '"}')
            WHEN t.category = 'API' THEN
                '{"endpointUrl":"https://api.example.com/v1/test","method":"GET","authType":"none","apiKey":""}'
            WHEN t.category = 'ObjectStorage' THEN
                '{"bucket":"test-bucket","endpoint":"https://oss.example.local","region":"us-east-1","accessKey":"test_access_key","secretKey":"test_secret"}'
            WHEN t.category = 'MQ' THEN
                CONCAT('{"bootstrapServers":"localhost:', IFNULL(t.default_port, 9092), '","sasl":"false"}')
            ELSE
                CONCAT('{"host":"localhost","port":"', IFNULL(t.default_port, ''),
                    '","database":"', CASE t.code
                        WHEN 'MYSQL'      THEN 'mysql'
                        WHEN 'mysql'      THEN 'mysql'
                        WHEN 'MARIADB'    THEN 'mysql'
                        WHEN 'POSTGRESQL' THEN 'postgres'
                        WHEN 'postgresql' THEN 'postgres'
                        WHEN 'ORACLE'     THEN 'ORCL'
                        WHEN 'oracle'     THEN 'ORCL'
                        WHEN 'SQLSERVER'  THEN 'master'
                        WHEN 'sqlserver'  THEN 'master'
                        WHEN 'CLICKHOUSE' THEN 'default'
                        WHEN 'clickhouse' THEN 'default'
                        WHEN 'HIVE'       THEN 'default'
                        WHEN 'hive'       THEN 'default'
                        WHEN 'SPARKSQL'   THEN 'default'
                        WHEN 'IMPALA'     THEN 'default'
                        WHEN 'MONGODB'    THEN 'test'
                        WHEN 'mongodb'    THEN 'test'
                        WHEN 'REDIS'      THEN '0'
                        WHEN 'GREENPLUM'  THEN 'postgres'
                        WHEN 'DMDB'       THEN 'SYSDBA'
                        WHEN 'dm'         THEN 'SYSDBA'
                        ELSE CONCAT(LOWER(t.code), '_test')
                    END,
                    '","username":"test_user","password":"test123"}')
        END AS cfg
    FROM t_connector_type t
    WHERE t.deleted = 0
) x
WHERE NOT EXISTS (
    SELECT 1
    FROM (SELECT name, deleted FROM t_connector_datasource) d
    WHERE d.name = x.name AND d.deleted = 0
);
);

-- 小写类型编码（migration_003 引入）缺失 url_template，补齐常用模板（存量库适用）
UPDATE t_connector_type SET url_template='jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true' WHERE code='mysql' AND (url_template IS NULL OR url_template='');
UPDATE t_connector_type SET url_template='jdbc:postgresql://{host}:{port}/{database}' WHERE code='postgresql' AND (url_template IS NULL OR url_template='');

-- 已按旧版种子初始化过的环境：将 MySQL/PostgreSQL 测试行升级为本机真实连接（用户编辑过的行不受影响）
UPDATE t_connector_datasource
SET conn_config_json='{"host":"localhost","port":"3306","database":"sbai_master","username":"root","password":"password","jdbcUrl":"jdbc:mysql://localhost:3306/sbai_master?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"}',
    description='MySQL 测试数据源（本机真实连接 sbai_master）'
WHERE deleted=0 AND name='MySQL' AND created_by='test-seed'
  AND conn_config_json='{"host":"localhost","port":"3306","database":"mysql","username":"test_user","password":"test123"}';

UPDATE t_connector_datasource
SET conn_config_json='{"host":"localhost","port":"5432","database":"postgres","username":"postgres","password":"password","jdbcUrl":"jdbc:postgresql://localhost:5432/postgres"}',
    description='PostgreSQL 测试数据源（本机真实连接 postgres）'
WHERE deleted=0 AND name='PostgreSQL' AND created_by='test-seed'
  AND conn_config_json='{"host":"localhost","port":"5432","database":"postgres","username":"test_user","password":"test123"}';

-- ============================================================
-- OLAP Module
-- ============================================================
CREATE TABLE IF NOT EXISTS t_olap_cube (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    source_table VARCHAR(256),
    dimensions_json JSON,
    measures_json JSON,
    status TINYINT DEFAULT 0 COMMENT '0-草稿 1-已发布',
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT IGNORE INTO t_olap_cube (id, name, description, source_table, dimensions_json, measures_json, status, created_by) VALUES
(1, 'Sales Analysis', 'Sales performance across regions, products, and time periods', 'sales', '["Region","Product","Time"]', '["Revenue","Quantity","Profit"]', 1, '1'),
(2, 'Marketing Analysis', 'Campaign performance and channel effectiveness', 'marketing', '["Channel","Campaign","Time"]', '["Impressions","Clicks","Conversions","Spend"]', 1, '1');

CREATE TABLE IF NOT EXISTS sales (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    Region VARCHAR(64),
    Product VARCHAR(64),
    Time VARCHAR(32),
    Revenue DECIMAL(14,2),
    Quantity INT,
    Profit DECIMAL(14,2)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT IGNORE INTO sales (id, Region, Product, Time, Revenue, Quantity, Profit) VALUES
(1, 'North', 'Widget A', '2024-Q1', 120000.00, 1200, 36000.00),
(2, 'North', 'Widget B', '2024-Q1', 85000.00, 800, 21250.00),
(3, 'South', 'Widget A', '2024-Q1', 95000.00, 950, 28500.00),
(4, 'South', 'Widget B', '2024-Q1', 72000.00, 700, 18000.00),
(5, 'East', 'Widget A', '2024-Q1', 145000.00, 1400, 43500.00),
(6, 'East', 'Widget B', '2024-Q1', 110000.00, 1050, 27500.00),
(7, 'West', 'Widget A', '2024-Q1', 78000.00, 780, 23400.00),
(8, 'West', 'Widget B', '2024-Q1', 62000.00, 600, 15500.00),
(9, 'North', 'Widget A', '2024-Q2', 132000.00, 1300, 39600.00),
(10, 'North', 'Widget B', '2024-Q2', 92000.00, 880, 23000.00),
(11, 'South', 'Widget A', '2024-Q2', 102000.00, 1000, 30600.00),
(12, 'South', 'Widget B', '2024-Q2', 78000.00, 750, 19500.00),
(13, 'East', 'Widget A', '2024-Q2', 158000.00, 1520, 47400.00),
(14, 'East', 'Widget B', '2024-Q2', 118000.00, 1120, 29500.00),
(15, 'West', 'Widget A', '2024-Q2', 85000.00, 820, 25500.00),
(16, 'West', 'Widget B', '2024-Q2', 68000.00, 650, 17000.00);

CREATE TABLE IF NOT EXISTS marketing (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    Channel VARCHAR(64),
    Campaign VARCHAR(64),
    Time VARCHAR(32),
    Impressions BIGINT,
    Clicks BIGINT,
    Conversions BIGINT,
    Spend DECIMAL(12,2)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT IGNORE INTO marketing (id, Channel, Campaign, Time, Impressions, Clicks, Conversions, Spend) VALUES
(1, 'Email', 'Spring Sale', '2024-Q1', 150000, 8500, 420, 12500.00),
(2, 'Social', 'Spring Sale', '2024-Q1', 280000, 12500, 580, 18500.00),
(3, 'Search', 'Spring Sale', '2024-Q1', 320000, 18000, 920, 22000.00),
(4, 'Display', 'Spring Sale', '2024-Q1', 450000, 9500, 310, 15000.00),
(5, 'Email', 'Summer Campaign', '2024-Q2', 165000, 9200, 480, 13200.00),
(6, 'Social', 'Summer Campaign', '2024-Q2', 310000, 13800, 620, 19800.00),
(7, 'Search', 'Summer Campaign', '2024-Q2', 350000, 19500, 1010, 23800.00),
(8, 'Display', 'Summer Campaign', '2024-Q2', 480000, 10200, 340, 15800.00);

-- ============================================================
-- ETL Module
-- ============================================================
CREATE TABLE IF NOT EXISTS t_etl_pipeline (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    dag_definition_json JSON,
    schedule_cron VARCHAR(64),
    run_mode VARCHAR(16) DEFAULT 'batch' COMMENT 'batch/stream',
    status TINYINT DEFAULT 0 COMMENT '0-草稿 1-运行中 2-完成 3-失败',
    last_run_at DATETIME,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_etl_task_run (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pipeline_id BIGINT NOT NULL,
    status TINYINT DEFAULT 0 COMMENT '0-运行中 1-成功 2-失败',
    started_at DATETIME,
    finished_at DATETIME,
    log TEXT,
    error_message TEXT,
    INDEX idx_pipeline (pipeline_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_etl_node (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pipeline_id BIGINT NOT NULL,
    node_id VARCHAR(64) NOT NULL,
    type VARCHAR(64) COMMENT 'source/transform/load/filter/join',
    config_json JSON,
    position_json JSON,
    INDEX idx_pipeline (pipeline_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_etl_edge (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pipeline_id BIGINT NOT NULL,
    edge_id VARCHAR(64) NOT NULL,
    source_node_id VARCHAR(64),
    target_node_id VARCHAR(64),
    INDEX idx_pipeline (pipeline_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- Visual Module (Dashboard & Chart)
-- ============================================================
CREATE TABLE IF NOT EXISTS t_visual_dashboard (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    layout_json JSON COMMENT '拖拽布局配置',
    auto_refresh_seconds INT DEFAULT 0,
    share_status TINYINT DEFAULT 0 COMMENT '0-未发布 1-已发布',
    tags VARCHAR(512),
    thumbnail_url VARCHAR(512),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_visual_chart (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    chart_type VARCHAR(64) NOT NULL COMMENT 'bar/line/pie/scatter/etc',
    data_source_id BIGINT,
    dataset_config_json JSON COMMENT '数据集SQL配置',
    chart_config_json JSON COMMENT '图表样式配置',
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_tenant (tenant_id),
    INDEX idx_datasource (data_source_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_visual_dashboard_chart (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    dashboard_id BIGINT NOT NULL,
    chart_id BIGINT NOT NULL,
    position_json JSON COMMENT '图表在仪表盘中的位置',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_dashboard_chart (dashboard_id, chart_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- Report Module
-- ============================================================
CREATE TABLE IF NOT EXISTS t_report_definition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    report_type VARCHAR(64) COMMENT 'tabular/summary/chart',
    data_source_id BIGINT,
    template_config_json JSON,
    schedule_cron VARCHAR(64),
    export_format VARCHAR(32) DEFAULT 'pdf',
    status TINYINT DEFAULT 0,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- Metric Module
-- ============================================================
CREATE TABLE IF NOT EXISTS t_metric_definition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    code VARCHAR(128) NOT NULL,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    expression TEXT COMMENT '指标计算表达式',
    aggregation_type VARCHAR(32) COMMENT 'SUM/AVG/COUNT/DISTINCT/MIN/MAX',
    data_source_id BIGINT,
    source_table VARCHAR(256),
    dimension_fields TEXT COMMENT '维度字段列表',
    filter_condition TEXT,
    unit VARCHAR(32),
    refresh_interval INT DEFAULT 3600,
    status TINYINT DEFAULT 1,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_tenant_code (tenant_id, code),
    INDEX idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_metric_value (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    metric_id BIGINT NOT NULL,
    value DECIMAL(20,4),
    dimension_values_json JSON,
    period_type VARCHAR(32) COMMENT 'hourly/daily/weekly/monthly/quarterly/yearly',
    period_start DATETIME,
    period_end DATETIME,
    calculated_at DATETIME,
    INDEX idx_metric (metric_id, period_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- AI Agent Module
-- ============================================================
CREATE TABLE IF NOT EXISTS t_ai_agent_session (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    user_id BIGINT NOT NULL,
    title VARCHAR(256),
    agent_type VARCHAR(64) COMMENT 'DATA_ANALYSIS/NL2SQL/CHART_RECOMMEND/INSIGHT/PREDICT',
    context_json JSON COMMENT '会话上下文',
    status TINYINT DEFAULT 1,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_user (user_id),
    INDEX idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_ai_agent_message (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id BIGINT NOT NULL,
    role VARCHAR(32) COMMENT 'user/assistant/system',
    message_type VARCHAR(32) COMMENT 'text/sql/chart/json',
    content TEXT,
    metadata_json JSON,
    tokens_used INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_session (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- Knowledge Base Module
-- ============================================================
CREATE TABLE IF NOT EXISTS t_knowledge_document (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    name VARCHAR(256) NOT NULL,
    type VARCHAR(32) COMMENT 'PDF/Excel/Word/PPT/HTML/TXT/MD',
    size BIGINT DEFAULT 0 COMMENT 'file size in bytes',
    status VARCHAR(16) DEFAULT 'processing' COMMENT 'processing/indexed/failed',
    chunk_count INT DEFAULT 0,
    file_path VARCHAR(1024),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_knowledge_chunk (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    document_id BIGINT NOT NULL,
    chunk_index INT DEFAULT 0,
    content TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_doc (document_id),
    FULLTEXT INDEX ft_content (content)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_knowledge_setting (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    chunk_size INT DEFAULT 512,
    chunk_overlap INT DEFAULT 64,
    embedding_model VARCHAR(64) DEFAULT 'text-embedding-3-small',
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT IGNORE INTO t_knowledge_setting (id, tenant_id, chunk_size, chunk_overlap, embedding_model) VALUES
(1, 1, 512, 64, 'text-embedding-3-small');

-- ============================================================
-- Governance Module
-- ============================================================
CREATE TABLE IF NOT EXISTS t_governance_metadata_table (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    datasource_id BIGINT,
    schema_name VARCHAR(128),
    table_name VARCHAR(256) NOT NULL,
    table_comment VARCHAR(512),
    table_type VARCHAR(32) DEFAULT 'TABLE',
    row_count BIGINT DEFAULT 0,
    size_bytes BIGINT DEFAULT 0,
    sync_status TINYINT DEFAULT 0,
    last_sync_at DATETIME,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_tenant (tenant_id),
    INDEX idx_datasource (datasource_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_governance_metadata_column (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    table_id BIGINT NOT NULL,
    column_name VARCHAR(256) NOT NULL,
    column_type VARCHAR(128),
    column_comment VARCHAR(512),
    nullable TINYINT DEFAULT 1,
    primary_key TINYINT DEFAULT 0,
    default_value VARCHAR(256),
    ordinal_position INT,
    deleted TINYINT DEFAULT 0,
    INDEX idx_table (table_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_governance_lineage (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    source_table_id BIGINT,
    source_column VARCHAR(256),
    target_table_id BIGINT,
    target_column VARCHAR(256),
    transformation_type VARCHAR(64) COMMENT 'direct/transform/aggregate/filter/join',
    etl_task_id BIGINT,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_source (source_table_id),
    INDEX idx_target (target_table_id),
    INDEX idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_governance_quality_rule (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    rule_type VARCHAR(64) COMMENT 'not_null/uniqueness/custom_sql/regex/range',
    target_table_id BIGINT,
    target_column VARCHAR(256),
    rule_config_json JSON,
    severity VARCHAR(16) DEFAULT 'medium' COMMENT 'high/medium/low',
    schedule_cron VARCHAR(64),
    status TINYINT DEFAULT 1,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_governance_quality_result (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rule_id BIGINT NOT NULL,
    run_id VARCHAR(64),
    status VARCHAR(16) COMMENT 'pass/fail/error',
    actual_value VARCHAR(256),
    expected_value VARCHAR(256),
    error_count INT DEFAULT 0,
    total_count INT DEFAULT 0,
    error_sample_json JSON,
    checked_at DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_rule (rule_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- Notification Module
-- ============================================================
CREATE TABLE IF NOT EXISTS t_notification_template (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(128),
    channel VARCHAR(32) COMMENT 'email/sms/webhook/in-app',
    subject_template VARCHAR(512),
    content_template TEXT,
    params_schema_json JSON,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_notification_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    user_id BIGINT,
    type VARCHAR(64) COMMENT 'system/alert/daily/weekly',
    title VARCHAR(256),
    content TEXT,
    channel VARCHAR(32),
    status TINYINT DEFAULT 0 COMMENT '0-待发送 1-已发送 2-发送失败',
    read_flag TINYINT DEFAULT 0,
    sent_at DATETIME,
    read_at DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user (user_id, read_flag),
    INDEX idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- Monitor Module
-- ============================================================
CREATE TABLE IF NOT EXISTS t_monitor_audit_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    user_id BIGINT,
    username VARCHAR(64),
    action VARCHAR(128) COMMENT 'LOGIN/LOGOUT/CREATE/UPDATE/DELETE/QUERY/EXPORT',
    resource_type VARCHAR(64),
    resource_id VARCHAR(128),
    detail_json JSON,
    client_ip VARCHAR(64),
    user_agent VARCHAR(512),
    duration INT DEFAULT 0 COMMENT '执行耗时(ms)',
    status TINYINT DEFAULT 1 COMMENT '1-成功 0-失败',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user (user_id),
    INDEX idx_action (action),
    INDEX idx_created_at (created_at),
    INDEX idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- System Module
-- ============================================================
CREATE TABLE IF NOT EXISTS t_system_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    config_key VARCHAR(128) NOT NULL UNIQUE,
    config_value TEXT NOT NULL,
    config_group VARCHAR(64) COMMENT 'system/auth/email/storage/etc',
    description VARCHAR(256),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_system_backup (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    type VARCHAR(32) COMMENT 'full/incremental',
    status TINYINT DEFAULT 0 COMMENT '0-进行中 1-完成 2-失败',
    file_path VARCHAR(512),
    file_size BIGINT DEFAULT 0,
    started_at DATETIME,
    finished_at DATETIME,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- Initial Data
-- ============================================================
INSERT INTO t_tenant (id, tenant_code, tenant_name) VALUES (1, 'default', '默认租户');

INSERT INTO t_role (id, tenant_id, code, name, type) VALUES
(1, 1, 'ROLE_ADMIN', '系统管理员', 1),
(2, 1, 'ROLE_ANALYST', '数据分析师', 1),
(3, 1, 'ROLE_USER', '普通用户', 1);

INSERT INTO t_permission (id, code, name, resource_type, resource_action) VALUES
(1, 'dashboard:read', '查看仪表盘', 'dashboard', 'read'),
(2, 'dashboard:write', '编辑仪表盘', 'dashboard', 'write'),
(3, 'dashboard:delete', '删除仪表盘', 'dashboard', 'delete'),
(4, 'dashboard:admin', '管理仪表盘', 'dashboard', 'admin'),
(5, 'datasource:read', '查看数据源', 'datasource', 'read'),
(6, 'datasource:write', '编辑数据源', 'datasource', 'write'),
(7, 'datasource:delete', '删除数据源', 'datasource', 'delete'),
(8, 'report:read', '查看报表', 'report', 'read'),
(9, 'report:write', '编辑报表', 'report', 'write'),
(10, 'report:export', '导出报表', 'report', 'export'),
(11, 'user:admin', '用户管理', 'user', 'admin'),
(12, 'system:admin', '系统管理', 'system', 'admin'),
(13, 'ai:query', 'AI查询', 'ai', 'read'),
(14, 'etl:manage', 'ETL管理', 'etl', 'write'),
(15, 'metric:read', '查看指标', 'metric', 'read');

INSERT INTO t_role_permission (role_id, permission_id) VALUES
(1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6), (1, 7),
(1, 8), (1, 9), (1, 10), (1, 11), (1, 12), (1, 13), (1, 14), (1, 15),
(2, 1), (2, 2), (2, 5), (2, 8), (2, 13), (2, 15),
(3, 1), (3, 8), (3, 13);

-- ============================================================
-- Data Entry Module (填报)
-- ============================================================
CREATE TABLE IF NOT EXISTS t_data_entry_form (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    datasource_id BIGINT,
    target_table VARCHAR(256),
    schema_json JSON COMMENT 'JSON schema defining form fields',
    status INT DEFAULT 0,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted INT DEFAULT 0,
    INDEX idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_data_entry_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    form_id BIGINT NOT NULL,
    data_json JSON NOT NULL,
    status INT DEFAULT 1,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_form (form_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- IM Integration Module (钉钉/飞书/企微)
-- ============================================================
CREATE TABLE IF NOT EXISTS t_im_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    platform VARCHAR(32) NOT NULL COMMENT 'dingtalk/feishu/wecom/slack',
    webhook_url VARCHAR(1024) NOT NULL,
    secret VARCHAR(256),
    enabled TINYINT DEFAULT 1,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tenant_platform (tenant_id, platform)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- System Config Seed Data
-- ============================================================
INSERT INTO t_system_config (config_key, config_value, config_group, description) VALUES
('site.name', 'Super Business Artificial Intelligence', 'system', '站点名称'),
('site.logo', '/logo.png', 'system', 'Logo路径'),
('auth.token_expire_hours', '24', 'auth', 'Token过期时间(小时)'),
('auth.max_login_attempts', '5', 'auth', '最大登录尝试次数'),
('email.smtp_host', 'smtp.example.com', 'email', 'SMTP服务器'),
('email.smtp_port', '587', 'email', 'SMTP端口'),
('ai.default_model', 'gpt-4', 'ai', '默认AI模型'),
('storage.type', 'local', 'storage', '存储类型'),
('embed.secret', 'change-this-to-a-random-secret', 'embed', '嵌入BI Token密钥'),
('embed.expire_hours', '24', 'embed', '嵌入Token过期时间');
