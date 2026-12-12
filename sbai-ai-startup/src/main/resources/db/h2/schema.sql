-- SBAI Super Business Artificial Intelligence Database Schema
-- Database: sbai_master

CREATE DATABASE IF NOT EXISTS sbai_master DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE sbai_master;


-- ============================================================
-- Tenant Management
-- ============================================================
CREATE TABLE IF NOT EXISTS t_tenant (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_code VARCHAR(64) NOT NULL UNIQUE COMMENT '缂備礁顦遍崰鎰板春濞戞氨纾介柡宥庡亞閸?,
    tenant_name VARCHAR(128) NOT NULL COMMENT '缂備礁顦遍崰鎰板春濞戙垹瑙︾€广儱娉?,
    package_id VARCHAR(64) COMMENT '婵犻潧鍊归〃濠囁囩粈妗?,
    status TINYINT DEFAULT 1 COMMENT '1-濠殿喗绻愮徊浠嬫偉?2-闁荤姴娲﹀ú婊堝极?3-闂佸憡鍔樺畷鐢靛垝?4-濠电偛顦崝鎴﹀绩?,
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
    tenant_id BIGINT COMMENT '闁圭鍋撻悘鐐靛仧椤倝骞嬮崙銈囩NULL 閻熸瑥妫旂拹鐔割渶濡鍚囩紒澶屽枑閸?1闁?,
    status TINYINT DEFAULT 1 COMMENT '1-濠殿喗绻愮徊浠嬫偉?0-缂備礁鍊烽懗鍫曞极?,
    mfa_enabled TINYINT DEFAULT 0,
    pwd_expire_at DATETIME,
    login_fail_count INT DEFAULT 0,
    locked_until DATETIME COMMENT '闂備礁銇樼粈渚€鎮炬ィ鍐ㄧ妞ゅ繐鎷嬮崜楣冩煛閸愩劎鍩ｆ俊顐㈡健閺佸秹宕奸妷蟺鈺呮煟閺嵮勵棤闁绘鍓熼弫?,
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
    type TINYINT DEFAULT 1 COMMENT '1-缂備緡鍨靛畷鐢靛垝濞差亜绀冮柛娑卞灣閺?2-闂佺厧顨庢禍婊堟偩閻愵剛鈻?,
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
    resource_type VARCHAR(64) COMMENT '闁荤姍鍐仾缂侇煈鍠氶悮鍓ф嫚閼碱兘鍋? dashboard/datasource/report/etc',
    resource_action VARCHAR(64) COMMENT '闂佺懓鐏濈粔宕囩礊? read/write/delete/admin',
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
    url_template VARCHAR(512) COMMENT 'JDBC URL濠碘槅鍨崜婵嗩熆?,
    description VARCHAR(512),
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS t_connector_datasource (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    type_code VARCHAR(64) NOT NULL,
    conn_config_json TEXT COMMENT '闁哄鏅濋崑鐐垫暜閹绢喗鐓€鐎广儱娲ㄩ弸渚窼ON(闂佸憡姊绘慨鎾儊閹寸姭鍋撳☉娅亪宕?',
    description VARCHAR(512),
    health_status TINYINT DEFAULT 1 COMMENT '1-濠殿喗绻愮徊浠嬫偉?0-閻庢鍠栭崐鎼佹偉?,
    last_heartbeat_at DATETIME,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    tenant_id BIGINT COMMENT '闁圭鍋撻悘鐐靛仧椤倝骞嬮崙銈囩NULL 閻熸瑥妫旂拹鐔割渶濡鍚囩紒澶屽枑閸?1闁?,
    INDEX idx_type (type_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


INSERT IGNORE INTO t_connector_type (id, code, name, category, version, driver_class, default_port, url_template, description) VALUES
(1, 'MYSQL', 'MySQL', 'RDBMS', '8.0', 'com.mysql.cj.jdbc.Driver', 3306, 'jdbc:mysql://{host}:{port}/{database}?useSSL={ssl}&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true', 'MySQL relational database'),
(2, 'POSTGRESQL', 'PostgreSQL', 'RDBMS', '16', 'org.postgresql.Driver', 5432, 'jdbc:postgresql://{host}:{port}/{database}', 'PostgreSQL relational database'),
(3, 'CLICKHOUSE', 'ClickHouse', 'OLAP', '24', 'com.clickhouse.jdbc.ClickHouseDriver', 8123, 'jdbc:clickhouse://{host}:{port}/{database}', 'ClickHouse OLAP database'),
(4, 'ORACLE', 'Oracle', 'RDBMS', '19c', 'oracle.jdbc.OracleDriver', 1521, 'jdbc:oracle:thin:@//{host}:{port}/{database}', 'Oracle database'),
(5, 'SQLSERVER', 'SQL Server', 'RDBMS', '2022', 'com.microsoft.sqlserver.jdbc.SQLServerDriver', 1433, 'jdbc:sqlserver://{host}:{port};databaseName={database}', 'SQL Server'),
(6, 'MARIADB', 'MariaDB', 'RDBMS', '11', 'org.mariadb.jdbc.Driver', 3306, 'jdbc:mariadb://{host}:{port}/{database}', 'MariaDB'),
(7, 'DMDB', '闁哄鐗忛崑鎾诲焻?DM', 'RDBMS', '8', 'dm.jdbc.driver.DmDriver', 5236, 'jdbc:dm://{host}:{port}', 'DM 闁哄鐗忛崑鎾诲焻閻㈢鏋侀柣妤€鐗嗙粊锕傚箹?),
(8, 'KINGBASE', '婵炲瓨绮岄幖顐﹀Φ閸ヮ剚鐓傞柟瀛樼矌濞?KingbaseES', 'RDBMS', 'V8', 'com.kingbase8.Driver', 54321, 'jdbc:kingbase8://{host}:{port}/{database}', 'KingbaseES 婵炲瓨绮岄幖顐﹀Φ閸ヮ剚鐓傞柟瀛樼矌濞?),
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
(27, 'EXCEL', 'Excel 闂佸搫鍊稿ú锝呪枎?, 'File', '-', NULL, NULL, NULL, 'Excel file'),
(28, 'CSV', 'CSV 闂佸搫鍊稿ú锝呪枎?, 'File', '-', NULL, NULL, NULL, 'CSV file'),
(29, 'JSON', 'JSON 闂佸搫鍊稿ú锝呪枎?, 'File', '-', NULL, NULL, NULL, 'JSON file'),
(30, 'PARQUET', 'Parquet 闂佸搫鍊稿ú锝呪枎?, 'File', '-', NULL, NULL, NULL, 'Parquet file'),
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


-- ============================================================
-- DataSource Access Control闂佹寧绋戦悧濠囧汲閻旂厧绠叉い鏃傛櫕閻栬京绱掗悪娆忔－閸熷繘姊婚崒銈呮灍閻㈩垰鐖煎畷姘辨媼閸︻厾顦柣搴ㄦ涧缂嶅﹦绱?Superset database-level access闂?-- 闂佽桨鑳舵晶妤€鐣垫担绯曟敠闁归偊鍓涢幗鐘绘煕閿斿搫濮€妞ゎ偄顦靛畷姘枎閹邦収妲梺鎸庣☉婵傛梻鍒掓惔锝嗗枂闁告洦鍋勯悘鐔兼煕濞戞瑥鐏婇柤鍨灩閹叉挳骞掗弴鐑嗘/闂佹椿娼块崝宥夊春濞戙垺鏅柛顐ｇ箓閹搞倗绱掗悪鍛？闁诡喖锕畷銊ノ熺化鏇炰壕濞达絿顭堥悘锛勨偓鐐瑰€濈紓姘跺焵椤掆偓閹锋垹妲愬璺虹煑妞ゆ牗绋撻崣鈧柣鐘叉祩濠胶妲愰柆宥呯睄闁绘ü璀﹀鎰版煕閹烘挾鎳囩紒顕呭灣閹峰濡堕崨顖滐紱闂佽　鍋?-- ============================================================
CREATE TABLE IF NOT EXISTS t_datasource_acl (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    datasource_id BIGINT NOT NULL,
    role_code VARCHAR(64) COMMENT '闁荤喐鐟︾敮鐔哥珶婵犲嫮纾介柡宥庡亞閸ㄦ娊鏌ㄥ☉娆戔棩缂?user_id 闂佺厧鍢查崯鍧楁儍椤栨稓鈻旈柍褜鍓氶妵?,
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
    data_source_id BIGINT COMMENT '缂傚倷鐒﹂崹鐢告偩妤ｅ啫鏋侀柣妤€鐗嗙粊锔界節瑜庨崝褏妲愬┑瀣煑妞ゆ牗澹曢弫?,
    dimensions_json JSON,
    measures_json JSON,
    status TINYINT DEFAULT 0 COMMENT '0-闂佽壈妫勯ˇ閬嶁€?1-閻庣懓鎲¤ぐ鍐亹閸屾粍鏆?,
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
    status TINYINT DEFAULT 0 COMMENT '0-闂佽壈妫勯ˇ閬嶁€?1-闁哄鏅滈崝姗€銆侀幋鐐碘枖?2-闁诲海鎳撻張顒勫垂?3-婵犮垺鍎肩划鍓ф喆?,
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
    status TINYINT DEFAULT 0 COMMENT '0-闁哄鏅滈崝姗€銆侀幋鐐碘枖?1-闂佺懓鐡ㄩ崝鏇熸叏?2-婵犮垺鍎肩划鍓ф喆?,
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
    layout_json JSON COMMENT '闂佸綊鏀遍悧妤冣偓姘虫硶閺侇噣宕橀妸褎鎷遍梻浣规緲缁夊爼鎮?,
    auto_refresh_seconds INT DEFAULT 0,
    share_status TINYINT DEFAULT 0,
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
    dataset_config_json JSON COMMENT '闂佽桨鑳舵晶妤€鐣垫笟鈧鍧楀传閻曠嫸闂備焦婢樼粔鍫曟偪?,
    chart_config_json JSON COMMENT '闂佹悶鍎插畷姗€濡撮崘顔煎唨鐎瑰嫭澹嗙涵鈧梻浣规緲缁夊爼鎮?,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    tenant_id BIGINT COMMENT '闁圭鍋撻悘鐐靛仧椤倝骞嬮崙銈囩NULL 閻熸瑥妫旂拹鐔割渶濡鍚囩紒澶屽枑閸?1闁?,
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
    position_json JSON COMMENT '闂佹悶鍎插畷姗€濡撮崘顔兼嵍闁靛鍊曞畷鏇㈡偠濞戞牕濡挎繛鎻掔箲缁嬪顢橀悩宕囨殸婵炶揪绲界粔鍫曟偪?,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_dashboard_chart (dashboard_id, chart_id)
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
    tenant_id BIGINT COMMENT '闁圭鍋撻悘鐐靛仧椤倝骞嬮崙銈囩NULL 閻熸瑥妫旂拹鐔割渶濡鍚囩紒澶屽枑閸?1闁?,
    status TINYINT DEFAULT 0,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- Metric Module
-- ============================================================
CREATE TABLE IF NOT EXISTS t_metric_definition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(128) NOT NULL,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    expression TEXT COMMENT '闂佸湱顭堝ú锕傛偉閿濆洦濯奸柨娑樺閺嗩剟鎮跺☉鏍у闁规椿浜滈?,
    aggregation_type VARCHAR(32) COMMENT 'SUM/AVG/COUNT/DISTINCT/MIN/MAX',
    data_source_id BIGINT,
    source_table VARCHAR(256),
    dimension_fields TEXT COMMENT '缂傚倷鐒﹀娆戔偓鐟扮－閳ь剚绋掗〃鍡涱敊瀹€鍕婵°倕瀚ㄩ埀?,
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
-- AI Agent Module
-- ============================================================
CREATE TABLE IF NOT EXISTS t_ai_agent_session (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(256),
    agent_type VARCHAR(64) COMMENT 'DATA_ANALYSIS/NL2SQL/CHART_RECOMMEND/INSIGHT/PREDICT',
    context_json JSON COMMENT '婵炴潙鍚嬫穱娲儊閼恒儳鈻斿┑鐘辫兌閻熸捇鏌?,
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
    status TINYINT DEFAULT 0 COMMENT '0-閻庡灚婢橀幊搴ゃ亹閸岀偞鐒?1-閻庣懓鎲¤ぐ鍐亹閸岀偞鐒?2-闂佸憡鐟﹂崹鍧楀焵椤戣法顦﹂柕鍥ㄥ灩閹?,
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
    duration INT DEFAULT 0 COMMENT '闂佸湱鐟抽崱鈺傛杸闂佽偐澧楅〃鍡楊渻?ms)',
    status TINYINT DEFAULT 1 COMMENT '1-闂佺懓鐡ㄩ崝鏇熸叏?0-婵犮垺鍎肩划鍓ф喆?,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user (user_id),
    INDEX idx_action (action),
    INDEX idx_created_at (created_at)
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
    status TINYINT DEFAULT 0 COMMENT '0-闁哄鏅滅粙鏍€侀幋鐐碘枖?1-闁诲海鎳撻張顒勫垂?2-婵犮垺鍎肩划鍓ф喆?,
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
INSERT INTO t_tenant (id, tenant_code, tenant_name) VALUES (1, 'default', '婵帗绋掗…鍫ヮ敇閼姐倗鐭撻柣鏃傤焾閻?);


INSERT INTO t_role (id, code, name, type) VALUES (1,  'ROLE_ADMIN',  '缂備緡鍨靛畷鐢靛垝閾忓湱涓嶉柨娑樺閸婄偤鏌?,  1), (2,  'ROLE_ANALYST',  '闂佽桨鑳舵晶妤€鐣垫笟鈧畷姘跺幢濡皷鍋撻悾灞炬殰?,  1), (3,  'ROLE_USER',  '闂佸搫鎷嬮崳锝夊焵椤掍焦鐨戦柡浣靛€濋獮?,  1);


INSERT INTO t_permission (id, code, name, resource_type, resource_action) VALUES
(1, 'dashboard:read', '闂佸搫琚崕鍐诧耿閸涱喚顩锋い蹇撴储閳ь剙鍟撮幆?, 'dashboard', 'read'),
(2, 'dashboard:write', '缂傚倸鍊归悧鐐垫椤愶絿顩锋い蹇撴储閳ь剙鍟撮幆?, 'dashboard', 'write'),
(3, 'dashboard:delete', '闂佸憡甯炴繛鈧繛鍛缁傛帡顢旈崶銉㈠亾閸愵喗鍎?, 'dashboard', 'delete'),
(4, 'dashboard:admin', '缂備胶濯寸槐鏇㈠箖婵犲啰顩锋い蹇撴储閳ь剙鍟撮幆?, 'dashboard', 'admin'),
(5, 'datasource:read', '闂佸搫琚崕鍐诧耿閸涙潙鏋侀柣妤€鐗嗙粊锔界節?, 'datasource', 'read'),
(6, 'datasource:write', '缂傚倸鍊归悧鐐垫椤愶箑鏋侀柣妤€鐗嗙粊锔界節?, 'datasource', 'write'),
(7, 'datasource:delete', '闂佸憡甯炴繛鈧繛鍛叄瀵偊鎮ч崼婵堛偊濠?, 'datasource', 'delete'),
(8, 'report:read', '闂佸搫琚崕鍐诧耿閸涙潙绠柕澶堝妸閳?, 'report', 'read'),
(9, 'report:write', '缂傚倸鍊归悧鐐垫椤愶箑绠柕澶堝妸閳?, 'report', 'write'),
(10, 'report:export', '闁诲海鏁搁崢褔宕甸銏犵闁靛鍔婇埀?, 'report', 'export'),
(11, 'user:admin', '闂佹椿娼块崝宥夊春濞戞氨涓嶉柨娑樺閸?, 'user', 'admin'),
(12, 'system:admin', '缂備緡鍨靛畷鐢靛垝閾忓湱涓嶉柨娑樺閸?, 'system', 'admin'),
(13, 'ai:query', 'AI闂佸搫琚崕鎾敋?, 'ai', 'read'),
(14, 'etl:manage', 'ETL缂備胶濯寸槐鏇㈠箖?, 'etl', 'write'),
(15, 'metric:read', '闂佸搫琚崕鍐诧耿閸涙潙绠伴柛銉ｅ妿閸?, 'metric', 'read');


INSERT INTO t_role_permission (role_id, permission_id) VALUES
(1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6), (1, 7),
(1, 8), (1, 9), (1, 10), (1, 11), (1, 12), (1, 13), (1, 14), (1, 15),
(2, 1), (2, 2), (2, 5), (2, 8), (2, 13), (2, 15),
(3, 1), (3, 8), (3, 13);


-- ============================================================
-- Data Entry Module (婵犻潧顦介崑鍛叏?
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
-- IM Integration Module (闂備浇妫勯ˇ鐢稿箯?婵＄偛顑囬崑姗€宕?婵炴挳妫跨粈浣圭?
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
('site.name', 'Super Business Artificial Intelligence', 'system', '缂備焦姊归悷褔宕戦敐澶婅Е鐎广儱娉?),
('site.logo', '/logo.png', 'system', 'Logo闁荤姳璀﹂崹鎵?),
('auth.token_expire_hours', '24', 'auth', 'Token闁哄鏅涘ú锕€锕㈤敓鐘茬睄闁割偅娲橀敍?闁诲繐绻愮换鎴濐渻?'),
('auth.max_login_attempts', '5', 'auth', '闂佸搫鐗冮崑鎾愁熆閸棗鎳忛銏㈡喐閻楀牊绀€闁汇劌澧介幏鐘诲即閻曚礁浠归梺?),
('email.smtp_host', 'smtp.example.com', 'email', 'SMTP闂佸搫鐗嗙粔瀛樻叏閻旂厧闂?),
('email.smtp_port', '587', 'email', 'SMTP缂備焦妫忛崹鎷屻亹?),
('ai.default_model', 'gpt-4', 'ai', '婵帗绋掗…鍫ヮ敇缁嚘濠碘槅鍨埀顒€纾埀?),
('storage.type', 'local', 'storage', '闁诲孩绋掗敋闁稿绉堕悮鍓ф嫚閼碱兘鍋?),
('embed.secret', 'change-this-to-a-random-secret', 'embed', '閻庤鎸搁懟顖炲矗閸滅攢 Token闁诲酣娼уΛ婵嬪箰?),
('embed.expire_hours', '24', 'embed', '閻庤鎸搁懟顖炲矗閸濐摰ken闁哄鏅涘ú锕€锕㈤敓鐘茬睄闁割偅娲橀敍?);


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
