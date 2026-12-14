-- SBAI Super Business Artificial Intelligence Database Schema
-- Database: sbai_master

CREATE DATABASE IF NOT EXISTS sbai_master DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE sbai_master;


-- ============================================================
-- Tenant Management
-- ============================================================
CREATE TABLE IF NOT EXISTS t_tenant (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_code VARCHAR(64) NOT NULL UNIQUE COMMENT '缁夌喐鍩涚紓鏍垳',
    tenant_name VARCHAR(128) NOT NULL COMMENT '缁夌喐鍩涢崥宥囆?,
    package_id VARCHAR(64) COMMENT '婵傛顦礗D',
    status TINYINT DEFAULT 1 COMMENT '1-濮濓絽鐖?2-鐠囨洜鏁?3-閸愯崵绮?4-濞夈劑鏀?,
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
    username VARCHAR(64) NOT NULL UNIQUE,
    password VARCHAR(256) NOT NULL,
    display_name VARCHAR(128),
    email VARCHAR(256),
    phone VARCHAR(32),
    avatar VARCHAR(512),
    tenant_id BIGINT COMMENT '閹碘偓鐏炵偟顫ら幋鍑ょ礄NULL 鐟欏棔璐熸妯款吇缁夌喐鍩?1閿?,
    status TINYINT DEFAULT 1 COMMENT '1-濮濓絽鐖?0-缁備胶鏁?,
    mfa_enabled TINYINT DEFAULT 0,
    pwd_expire_at DATETIME,
    login_fail_count INT DEFAULT 0,
    locked_until DATETIME COMMENT '闁夸礁鐣鹃幋顏咁剾閺冨爼妫块敍鍫ユЩ閻栧棛鐗敍?,
    last_login_at DATETIME,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_username (username),
    INDEX idx_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_role (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(256),
    type TINYINT DEFAULT 1 COMMENT '1-缁崵绮洪崘鍛枂 2-閼奉亜鐣炬稊?,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_permission (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(128) NOT NULL UNIQUE,
    name VARCHAR(128) NOT NULL,
    resource_type VARCHAR(64) COMMENT '鐠у嫭绨猾璇茬€? dashboard/datasource/report/etc',
    resource_action VARCHAR(64) COMMENT '閹垮秳缍? read/write/delete/admin',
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
    url_template VARCHAR(512) COMMENT 'JDBC URL濡剝婢?,
    description VARCHAR(512),
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_connector_datasource (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    type_code VARCHAR(64) NOT NULL,
    conn_config_json TEXT COMMENT '鏉╃偞甯撮柊宥囩枂JSON(閸旂姴鐦戠€涙ê鍋?',
    description VARCHAR(512),
    health_status TINYINT DEFAULT 1 COMMENT '1-濮濓絽鐖?0-瀵倸鐖?,
    last_heartbeat_at DATETIME,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    tenant_id BIGINT COMMENT '閹碘偓鐏炵偟顫ら幋鍑ょ礄NULL 鐟欏棔璐熸妯款吇缁夌喐鍩?1閿?,
    INDEX idx_type (type_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


INSERT IGNORE INTO t_connector_type (id, code, name, category, version, driver_class, default_port, url_template, description) VALUES
(1, 'MYSQL', 'MySQL', 'RDBMS', '8.0', 'com.mysql.cj.jdbc.Driver', 3306, 'jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true', 'MySQL relational database'),
(2, 'POSTGRESQL', 'PostgreSQL', 'RDBMS', '16', 'org.postgresql.Driver', 5432, 'jdbc:postgresql://{host}:{port}/{database}', 'PostgreSQL relational database'),
(3, 'CLICKHOUSE', 'ClickHouse', 'OLAP', '24', 'com.clickhouse.jdbc.ClickHouseDriver', 8123, 'jdbc:clickhouse://{host}:{port}/{database}', 'ClickHouse OLAP database'),
(4, 'ORACLE', 'Oracle', 'RDBMS', '19c', 'oracle.jdbc.OracleDriver', 1521, 'jdbc:oracle:thin:@//{host}:{port}/{database}', 'Oracle database'),
(5, 'SQLSERVER', 'SQL Server', 'RDBMS', '2022', 'com.microsoft.sqlserver.jdbc.SQLServerDriver', 1433, 'jdbc:sqlserver://{host}:{port};databaseName={database}', 'SQL Server'),
(6, 'MARIADB', 'MariaDB', 'RDBMS', '11', 'org.mariadb.jdbc.Driver', 3306, 'jdbc:mariadb://{host}:{port}/{database}', 'MariaDB'),
(7, 'DMDB', '鏉堢偓鈪?DM', 'RDBMS', '8', 'dm.jdbc.driver.DmDriver', 5236, 'jdbc:dm://{host}:{port}', 'DM 鏉堢偓鈪甸弫鐗堝祦鎼?),
(8, 'KINGBASE', '娴滃搫銇囬柌鎴滅波 KingbaseES', 'RDBMS', 'V8', 'com.kingbase8.Driver', 54321, 'jdbc:kingbase8://{host}:{port}/{database}', 'KingbaseES 娴滃搫銇囬柌鎴滅波'),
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
(27, 'EXCEL', 'Excel 閺傚洣娆?, 'File', '-', NULL, NULL, NULL, 'Excel file'),
(28, 'CSV', 'CSV 閺傚洣娆?, 'File', '-', NULL, NULL, NULL, 'CSV file'),
(29, 'JSON', 'JSON 閺傚洣娆?, 'File', '-', NULL, NULL, NULL, 'JSON file'),
(30, 'PARQUET', 'Parquet 閺傚洣娆?, 'File', '-', NULL, NULL, NULL, 'Parquet file'),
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


INSERT IGNORE INTO t_connector_datasource (id, name, type_code, conn_config_json, description, health_status) VALUES (1,  'MySQL Master',  'MYSQL',  '{"host":"localhost","port":"3306","database":"sbai_master","username":"root","password":"password"}',  'Main MySQL datasource',  1);


-- 以每个数据源类型名称命名，初始化全部数据源测试数据（幂等，见 migration_024_datasource_test_seed.sql）
INSERT INTO t_connector_datasource
    (name, type_code, conn_config_json, description, health_status, created_by)
SELECT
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
-- DataSource Access Control閿涘牊鏆熼幑顔界爱缁狙嗩問闂傤喗甯堕崚璁圭礉鐎靛綊缍?Superset database-level access閿?-- 閺佺増宓佸┃鎰摠閸︺劏顫夐崚娆愭閿涘奔绮庣憴鍕灟閸涙垝鑵戠憴鎺曞/閻劍鍩涢敍鍫濆挤缁狅紕鎮婇崨妯糕偓浣稿灡瀵ら缚鈧拑绱氶崣顖涚叀鐠囶澁绱遍弮鐘侯潐閸掓瑩绮拋銈呯磻閺€?-- ============================================================
CREATE TABLE IF NOT EXISTS t_datasource_acl (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    datasource_id BIGINT NOT NULL,
    role_code VARCHAR(64) COMMENT '鐟欐帟澹婄紓鏍垳閿涙稐绗?user_id 閼峰啿鐨稉鈧い?,
    user_id BIGINT,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_acl_datasource (datasource_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- OLAP Module
-- ============================================================
CREATE TABLE IF NOT EXISTS t_olap_cube (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    source_table VARCHAR(256),
    data_source_id BIGINT COMMENT '缂佹垵鐣鹃弫鐗堝祦濠ф劧绱濋崣顖溾敄',
    dimensions_json JSON,
    measures_json JSON,
    status TINYINT DEFAULT 0 COMMENT '0-閼藉顭?1-瀹告彃褰傜敮?,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


INSERT IGNORE INTO t_olap_cube (id, name, description, source_table, data_source_id, dimensions_json, measures_json, status, created_by) VALUES
(1, 'Sales Analysis', 'Sales performance across regions, products, and time periods', 'sales', 1, '["Region","Product","Time"]', '["Revenue","Quantity","Profit"]', 1, '1'),
(2, 'Marketing Analysis', 'Campaign performance and channel effectiveness', 'marketing', 1, '["Channel","Campaign","Time"]', '["Impressions","Clicks","Conversions","Spend"]', 1, '1');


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
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    dag_definition_json JSON,
    schedule_cron VARCHAR(64),
    run_mode VARCHAR(16) DEFAULT 'batch' COMMENT 'batch/stream',
    status TINYINT DEFAULT 0 COMMENT '0-閼藉顭?1-鏉╂劘顢戞稉?2-鐎瑰本鍨?3-婢惰精瑙?,
    last_run_at DATETIME,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_etl_task_run (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pipeline_id BIGINT NOT NULL,
    status TINYINT DEFAULT 0 COMMENT '0-鏉╂劘顢戞稉?1-閹存劕濮?2-婢惰精瑙?,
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
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    layout_json JSON COMMENT '閹锋牗瀚跨敮鍐ㄧ湰闁板秶鐤?,
    auto_refresh_seconds INT DEFAULT 0,
    share_status TINYINT DEFAULT 0 COMMENT '0-閺堫亜褰傜敮?1-瀹告彃褰傜敮?,
    tenant_id BIGINT COMMENT '閹碘偓鐏炵偟顫ら幋鍑ょ礄NULL 鐟欏棔璐熸妯款吇缁夌喐鍩?1閿?,
    tags VARCHAR(512),
    thumbnail_url VARCHAR(512),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_visual_chart (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    chart_type VARCHAR(64) NOT NULL COMMENT 'bar/line/pie/scatter/etc',
    data_source_id BIGINT,
    dataset_config_json JSON COMMENT '閺佺増宓侀梿鍝燪L闁板秶鐤?,
    chart_config_json JSON COMMENT '閸ユ崘銆冮弽宄扮础闁板秶鐤?,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    tenant_id BIGINT COMMENT '閹碘偓鐏炵偟顫ら幋鍑ょ礄NULL 鐟欏棔璐熸妯款吇缁夌喐鍩?1閿?,
    INDEX idx_datasource (data_source_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_sql_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    username VARCHAR(64),
    datasource_id BIGINT,
    sql_text TEXT NOT NULL,
    status VARCHAR(16) COMMENT 'SUCCESS/ERROR',
    duration_ms INT DEFAULT 0,
    row_count INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_sql_history_user (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_saved_query (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(128) NOT NULL,
    datasource_id BIGINT,
    sql_text TEXT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_saved_query (user_id, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_visual_dataset (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    datasource_id BIGINT NOT NULL,
    sql_text TEXT NOT NULL,
    columns_json JSON,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    tenant_id BIGINT COMMENT '鎵€灞炵鎴凤紙NULL 瑙嗕负榛樿绉熸埛 1锛?,
    INDEX idx_dataset_datasource (datasource_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_visual_dashboard_chart (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    dashboard_id BIGINT NOT NULL,
    chart_id BIGINT NOT NULL,
    position_json JSON COMMENT '閸ユ崘銆冮崷銊ゅ崕鐞涖劎娲忔稉顓犳畱娴ｅ秶鐤?,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_dashboard_chart (dashboard_id, chart_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 閻婢樼挧鍕爱缁?ACL閿涘牆顕?Superset dashboard RBAC閿?-- ============================================================
CREATE TABLE IF NOT EXISTS t_visual_dashboard_acl (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    dashboard_id BIGINT NOT NULL,
    role_code VARCHAR(64) COMMENT '鐟欐帟澹婄紓鏍垳閿涙稐绗?user_id 閼峰啿鐨稉鈧い?,
    user_id BIGINT,
    effect VARCHAR(16) NOT NULL DEFAULT 'VIEW' COMMENT 'VIEW/EDIT',
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_acl_dashboard (dashboard_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- Report Module
-- ============================================================
CREATE TABLE IF NOT EXISTS t_report_definition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    report_type VARCHAR(64) COMMENT 'tabular/summary/chart',
    data_source_id BIGINT,
    template_config_json JSON,
    schedule_cron VARCHAR(64),
    schedule_enabled TINYINT DEFAULT 0,
    last_run_at DATETIME,
    created_by_user_id BIGINT,
    export_format VARCHAR(32) DEFAULT 'pdf',
    tenant_id BIGINT COMMENT '閹碘偓鐏炵偟顫ら幋鍑ょ礄NULL 鐟欏棔璐熸妯款吇缁夌喐鍩?1閿?,
    status TINYINT DEFAULT 0,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS t_metric_definition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(128) NOT NULL,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    expression TEXT COMMENT '閹稿洦鐖ｇ拋锛勭暬鐞涖劏鎻?,
    aggregation_type VARCHAR(32) COMMENT 'SUM/AVG/COUNT/DISTINCT/MIN/MAX',
    data_source_id BIGINT,
    source_table VARCHAR(256),
    dimension_fields TEXT COMMENT '缂佹潙瀹崇€涙顔岄崚妤勩€?,
    filter_condition TEXT,
    unit VARCHAR(32),
    refresh_interval INT DEFAULT 3600,
    status TINYINT DEFAULT 1,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY uk_code (code)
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
-- 閹稿洦鐖ｉ梼鍫濃偓鐓庢啞鐠€锔肩礄鐎靛綊缍?Superset metric alerts閿?-- ============================================================
CREATE TABLE IF NOT EXISTS t_metric_alert_rule (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    data_source_id BIGINT NOT NULL,
    metric_sql MEDIUMTEXT NOT NULL COMMENT '閸欘亣顕伴幐鍥ㄧ垼 SQL閿涘矁绻戦崶鐐插礋鐞涘苯宕熼崚妤佹殶閸?,
    operator VARCHAR(8) NOT NULL DEFAULT '>' COMMENT '濮ｆ棁绶濇潻鎰暬缁?= != > < >= <=',
    threshold DOUBLE COMMENT '闂冨牆鈧?,
    schedule_cron VARCHAR(64),
    enabled TINYINT DEFAULT 1,
    quiet_minutes INT DEFAULT 60 COMMENT '鐟欙箑褰傞崥搴ｆ畱闂堟瑩绮崚鍡涙寭閺?,
    recipients VARCHAR(256) COMMENT '鐠併垽妲勬禍鐚寸窗闁褰块崚鍡涙閻劍鍩?ID',
    channel VARCHAR(16) DEFAULT 'IN_APP' COMMENT 'IN_APP/EMAIL/IM',
    last_run_at DATETIME,
    last_triggered_at DATETIME,
    last_value DOUBLE,
    last_status VARCHAR(16) COMMENT 'OK/ALERT/ERROR',
    description VARCHAR(256),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_alert_ds (data_source_id)
);

CREATE TABLE IF NOT EXISTS 
    metric_value DOUBLE,
    threshold DOUBLE,
    operator VARCHAR(8),
    status VARCHAR(16) COMMENT 'ALERT/ERROR',
    message VARCHAR(1024),
    notified INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_alert_log_rule (rule_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- AI Agent Module
-- ============================================================
CREATE TABLE IF NOT EXISTS t_ai_agent_session (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(256),
    agent_type VARCHAR(64) COMMENT 'DATA_ANALYSIS/NL2SQL/CHART_RECOMMEND/INSIGHT/PREDICT',
    context_json JSON COMMENT '娴兼俺鐦芥稉濠佺瑓閺?,
    status TINYINT DEFAULT 1,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_user (user_id)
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
    deleted TINYINT DEFAULT 0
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
    chunk_size INT DEFAULT 512,
    chunk_overlap INT DEFAULT 64,
    embedding_model VARCHAR(64) DEFAULT 'text-embedding-3-small',
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


INSERT IGNORE INTO t_knowledge_setting (id, chunk_size, chunk_overlap, embedding_model) VALUES (1,  512,  64,  'text-embedding-3-small');


-- ============================================================
-- Governance Module
-- ============================================================
CREATE TABLE IF NOT EXISTS t_governance_metadata_table (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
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
    INDEX idx_target (target_table_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_governance_quality_rule (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    rule_type VARCHAR(64) COMMENT 'not_null/uniqueness/custom_sql/regex/range',
    target_table_id BIGINT,
    target_column VARCHAR(256),
    target_table VARCHAR(256),
    min_value VARCHAR(256),
    max_value VARCHAR(256),
    custom_sql TEXT,
    rule_config_json JSON,
    severity VARCHAR(16) DEFAULT 'medium' COMMENT 'high/medium/low',
    schedule_cron VARCHAR(64),
    last_run_at DATETIME,
    notify_on_fail TINYINT DEFAULT 0,
    status TINYINT DEFAULT 1,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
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
    pass_rate DOUBLE DEFAULT 0,
    error_sample_json JSON,
    checked_at DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_rule (rule_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_governance_quality_score (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    source_type VARCHAR(32) COMMENT 'table/column/datasource',
    source_id BIGINT NOT NULL DEFAULT 0,
    score DOUBLE DEFAULT 0,
    rule_count INT DEFAULT 0,
    pass_count INT DEFAULT 0,
    checked_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_source (source_type, source_id),
    INDEX idx_checked_at (checked_at)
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
    user_id BIGINT,
    type VARCHAR(64) COMMENT 'system/alert/daily/weekly',
    title VARCHAR(256),
    content TEXT,
    channel VARCHAR(32),
    status TINYINT DEFAULT 0 COMMENT '0-瀵板懎褰傞柅?1-瀹告彃褰傞柅?2-閸欐垿鈧礁銇戠拹?,
    read_flag TINYINT DEFAULT 0,
    sent_at DATETIME,
    read_at DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user (user_id, read_flag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- Monitor Module
-- ============================================================
CREATE TABLE IF NOT EXISTS t_monitor_audit_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    username VARCHAR(64),
    action VARCHAR(128) COMMENT 'LOGIN/LOGOUT/CREATE/UPDATE/DELETE/QUERY/EXPORT',
    resource_type VARCHAR(64),
    resource_id VARCHAR(128),
    detail_json JSON,
    client_ip VARCHAR(64),
    user_agent VARCHAR(512),
    duration INT DEFAULT 0 COMMENT '閹笛嗩攽閼版妞?ms)',
    status TINYINT DEFAULT 1 COMMENT '1-閹存劕濮?0-婢惰精瑙?,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user (user_id),
    INDEX idx_action (action),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- Governance: Column-level permissions
-- ============================================================
CREATE TABLE IF NOT EXISTS t_column_permission (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_code VARCHAR(64) COMMENT '鐟欐帟澹婄紓鏍垳閿涘瞼鈹栫悰銊с仛娑撳秹妾虹憴鎺曞閿涘牅绮涢崣?user_id 缁撅附娼敍?,
    user_id BIGINT COMMENT '閸欘垶鈧绱伴惄瀛樺复缂佹垵鐣鹃悽銊﹀煕閿涘奔绱崗鍫滅艾鐟欐帟澹?,
    data_source_id BIGINT NOT NULL,
    table_name VARCHAR(128) COMMENT '閸欘垶鈧绱扮悰銊ユ倳閹绘劗銇氶敍?enforcement 閹稿绶崙鍝勫灙閸栧綊鍘?,
    column_name VARCHAR(128) NOT NULL COMMENT '閸掓鎮曢幋?*',
    effect VARCHAR(16) NOT NULL DEFAULT 'DENY' COMMENT 'DENY/MASK',
    mask_type VARCHAR(16) DEFAULT 'FULL' COMMENT 'FULL/PARTIAL/NULL',
    enabled TINYINT DEFAULT 1,
    description VARCHAR(256),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_ds (data_source_id),
    INDEX idx_role (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- Row-level security (RLS, 鐎靛綊缍?Superset row_level_security_filters)
-- ============================================================
CREATE TABLE IF NOT EXISTS t_row_level_rule (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128),
    data_source_id BIGINT NOT NULL,
    table_name VARCHAR(128) NOT NULL COMMENT '韫囧懎锝為敍姘愁攽缁狙勬蒋娴犺埖鏁為崗銉ф畱濠ф劘銆?,
    role_code VARCHAR(64) COMMENT '鐟欐帟澹婄紓鏍垳閿涙稐绗?user_id 閸氬本妞傛稉铏光敄鐞涖劎銇氶崺铏诡攨鏉╁洦鎶ら崳顭掔礄閸忋劌鎲抽悽鐔告櫏閿?,
    user_id BIGINT COMMENT '閸欘垶鈧绱伴惄瀛樺复閹稿鏁ら幋椋庡閺?,
    filter_expression MEDIUMTEXT NOT NULL COMMENT '瀹告煡鈧俺绻?SqlTokens 閻ц棄鎮曢崡鏇熺墡妤犲瞼娈?WHERE 閺夆€叉閿涘瓑ND 鏉╃偞甯?,
    enabled TINYINT DEFAULT 1,
    description VARCHAR(256),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_rls_ds (data_source_id),
    INDEX idx_rls_table (table_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- Dashboard view stats
-- ============================================================
CREATE TABLE IF NOT EXISTS t_dashboard_view_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    dashboard_id BIGINT NOT NULL,
    user_id BIGINT,
    client_ip VARCHAR(64),
    viewed_at DATETIME,
    INDEX idx_dash (dashboard_id),
    INDEX idx_viewed (viewed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

ALTER TABLE t_visual_dashboard
    ADD COLUMN IF NOT EXISTS view_count BIGINT DEFAULT 0;
ALTER TABLE t_visual_dashboard
    ADD COLUMN IF NOT EXISTS last_viewed_at DATETIME;


-- ============================================================
-- Report subscriptions
-- ============================================================
CREATE TABLE IF NOT EXISTS t_report_subscription (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    channel VARCHAR(32) DEFAULT 'IN_APP' COMMENT 'IN_APP/EMAIL/IM',
    enabled TINYINT DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_report_user (report_id, user_id),
    INDEX idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- OLAP Saved Analyses
-- ============================================================
CREATE TABLE IF NOT EXISTS t_olap_analysis (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    cube_id BIGINT,
    query_config_json JSON COMMENT 'dimensions/measures/filters/drill/sort',
    description VARCHAR(512),
    shared TINYINT DEFAULT 0,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_cube (cube_id)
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
    status TINYINT DEFAULT 0 COMMENT '0-鏉╂稖顢戞稉?1-鐎瑰本鍨?2-婢惰精瑙?,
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
INSERT INTO t_tenant (id, tenant_code, tenant_name) VALUES (1, 'default', '姒涙顓荤粔鐔稿煕');


INSERT INTO t_role (id, code, name, type) VALUES (1,  'ROLE_ADMIN',  '缁崵绮虹粻锛勬倞閸?,  1), (2,  'ROLE_ANALYST',  '閺佺増宓侀崚鍡樼€界敮?,  1), (3,  'ROLE_USER',  '閺咁噣鈧氨鏁ら幋?,  1);


INSERT INTO t_permission (id, code, name, resource_type, resource_action) VALUES
(1, 'dashboard:read', '閺屻儳婀呮禒顏囥€冮惄?, 'dashboard', 'read'),
(2, 'dashboard:write', '缂傛牞绶禒顏囥€冮惄?, 'dashboard', 'write'),
(3, 'dashboard:delete', '閸掔娀娅庢禒顏囥€冮惄?, 'dashboard', 'delete'),
(4, 'dashboard:admin', '缁狅紕鎮婃禒顏囥€冮惄?, 'dashboard', 'admin'),
(5, 'datasource:read', '閺屻儳婀呴弫鐗堝祦濠?, 'datasource', 'read'),
(6, 'datasource:write', '缂傛牞绶弫鐗堝祦濠?, 'datasource', 'write'),
(7, 'datasource:delete', '閸掔娀娅庨弫鐗堝祦濠?, 'datasource', 'delete'),
(8, 'report:read', '閺屻儳婀呴幎銉ㄣ€?, 'report', 'read'),
(9, 'report:write', '缂傛牞绶幎銉ㄣ€?, 'report', 'write'),
(10, 'report:export', '鐎电厧鍤幎銉ㄣ€?, 'report', 'export'),
(11, 'user:admin', '閻劍鍩涚粻锛勬倞', 'user', 'admin'),
(12, 'system:admin', '缁崵绮虹粻锛勬倞', 'system', 'admin'),
(13, 'ai:query', 'AI閺屻儴顕?, 'ai', 'read'),
(14, 'etl:manage', 'ETL缁狅紕鎮?, 'etl', 'write'),
(15, 'metric:read', '閺屻儳婀呴幐鍥ㄧ垼', 'metric', 'read');


INSERT INTO t_role_permission (role_id, permission_id) VALUES
(1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6), (1, 7),
(1, 8), (1, 9), (1, 10), (1, 11), (1, 12), (1, 13), (1, 14), (1, 15),
(2, 1), (2, 2), (2, 5), (2, 8), (2, 13), (2, 15),
(3, 1), (3, 8), (3, 13);


-- ============================================================
-- Data Entry Module (婵夘偅濮?
-- ============================================================
CREATE TABLE IF NOT EXISTS t_data_entry_form (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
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
    deleted INT DEFAULT 0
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
-- IM Integration Module (闁藉鎷?妞嬬偘鍔?娴间礁浜?
-- ============================================================
CREATE TABLE IF NOT EXISTS t_im_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    platform VARCHAR(32) NOT NULL COMMENT 'dingtalk/feishu/wecom/slack',
    webhook_url VARCHAR(1024) NOT NULL,
    secret VARCHAR(256),
    enabled TINYINT DEFAULT 1,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_platform (platform)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- System Config Seed Data
-- ============================================================
INSERT INTO t_system_config (config_key, config_value, config_group, description) VALUES
('site.name', 'Super Business Artificial Intelligence', 'system', '缁旀瑧鍋ｉ崥宥囆?),
('site.logo', '/logo.png', 'system', 'Logo鐠侯垰绶?),
('auth.token_expire_hours', '24', 'auth', 'Token鏉╁洦婀￠弮鍫曟？(鐏忓繑妞?'),
('auth.max_login_attempts', '5', 'auth', '閺堚偓婢堆呮瑜版洖鐨剧拠鏇燁偧閺?),
('email.smtp_host', 'smtp.example.com', 'email', 'SMTP閺堝秴濮熼崳?),
('email.smtp_port', '587', 'email', 'SMTP缁旑垰褰?),
('ai.default_model', 'gpt-4', 'ai', '姒涙顓籄I濡€崇€?),
('storage.type', 'local', 'storage', '鐎涙ê鍋嶇猾璇茬€?),
('embed.secret', 'change-this-to-a-random-secret', 'embed', '瀹撳苯鍙咮I Token鐎靛棝鎸?),
('embed.expire_hours', '24', 'embed', '瀹撳苯鍙員oken鏉╁洦婀￠弮鍫曟？'),
('saml.entityId', 'https://sbai.local/saml/metadata', 'sso', 'SAML SP EntityID'),
('saml.ssoUrl', 'https://sbai.local/auth/saml/acs', 'sso', 'SAML ACS 閸︽澘娼?),
('saml.certificate', '', 'sso', 'IdP X.509 鐠囦椒鍔?),
('saml.nameIdFormat', 'urn:oasis:names:tc:SAML:1.1:nameid-format:emailAddress', 'sso', 'NameID 閺嶇厧绱?),
('oauth.authorizationUrl', '', 'sso', 'OAuth2 閹哄牊娼堢粩顖滃仯'),
('oauth.tokenUrl', '', 'sso', 'OAuth2 Token 缁旑垳鍋?),
('oauth.userinfoUrl', '', 'sso', 'OAuth2/OIDC userinfo 缁旑垳鍋?),
('oauth.clientId', '', 'sso', 'OAuth2 Client ID'),
('oauth.clientSecret', '', 'sso', 'OAuth2 Client Secret'),
('oauth.scope', 'openid profile email', 'sso', 'OAuth2 Scope'),
('oauth.redirectUri', '', 'sso', 'OAuth2 閸ョ偠鐨熼崷鏉挎絻'),
('ldap.url', '', 'sso', 'LDAP URL閿涘苯顩?ldap://ldap.local:389'),
('ldap.baseDn', '', 'sso', 'LDAP Base DN'),
('ldap.userDnPattern', 'uid={0},ou=people', 'sso', '閻劍鍩?DN 濡剝婢?),
('ldap.enabled', 'false', 'sso', '閺勵垰鎯侀崥顖滄暏 LDAP 閻ц缍?);


-- 调度租约（多节点防重复执行）：节点抢占 expire_at 过期/为空的行即获得本轮调度权
CREATE TABLE IF NOT EXISTS t_schedule_lease (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    lease_name VARCHAR(64) NOT NULL COMMENT '租约名：scheduler-tick / cache-warm',
    holder VARCHAR(128) COMMENT '持有节点标识 hostname-pid',
    expire_at DATETIME COMMENT '租约到期时间；为空=已释放，可被抢占',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_schedule_lease_name (lease_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- 注释层（对齐 Superset Annotations 基础能力）
-- chart_id 为空 = 看板级注释（作用于全部图表）；time_value 匹配 x 轴类目/时间值，end_value 有值时为区间注释
CREATE TABLE IF NOT EXISTS t_annotation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    dashboard_id BIGINT NOT NULL,
    chart_id BIGINT,
    time_value VARCHAR(128) NOT NULL COMMENT 'x 轴匹配值',
    end_value VARCHAR(128) COMMENT '区间注释右端点（可选）',
    label VARCHAR(255),
    color VARCHAR(16),
    created_by VARCHAR(64),
    tenant_id BIGINT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_annotation_dashboard (dashboard_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
