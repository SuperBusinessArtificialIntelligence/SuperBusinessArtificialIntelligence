-- Migration 003: Expand data source types to 150+
-- Adds ~100 new connector types to match Power BI 150+ connectors

INSERT INTO t_connector_type (code, name, category, version, driver_class, default_port, url_template, description) VALUES

-- ═══════════════════════════════════════════════════════════
-- Additional RDBMS (6 new)
-- ═══════════════════════════════════════════════════════════
('OPENGAUSS', 'openGauss', 'RDBMS', '5.0', 'org.postgresql.Driver', 5432, 'jdbc:postgresql://{host}:{port}/{database}', '华为 openGauss 数据库'),
('GREATSQL', 'GreatSQL', 'RDBMS', '8.0', 'com.mysql.cj.jdbc.Driver', 3306, 'jdbc:mysql://{host}:{port}/{database}', 'GreatSQL 分支数据库'),
('DUCKDB', 'DuckDB', 'RDBMS', '0.10', 'org.duckdb.DuckDBDriver', NULL, 'jdbc:duckdb:{filePath}', '嵌入式分析数据库'),
('SINGLESTORE', 'SingleStore', 'RDBMS', '8.0', 'com.mysql.cj.jdbc.Driver', 3306, 'jdbc:mysql://{host}:{port}/{database}', '原 MemSQL 分布式数据库'),
('SYBASE', 'Sybase ASE', 'RDBMS', '16.0', 'com.sybase.jdbc4.jdbc.SybDriver', 5000, 'jdbc:sybase:Tds:{host}:{port}/{database}', 'Sybase 数据库'),
('INFORMIX', 'Informix', 'RDBMS', '14.10', 'com.informix.jdbc.IfxDriver', 9088, 'jdbc:informix-sqli://{host}:{port}/{database}', 'IBM Informix 数据库'),

-- ═══════════════════════════════════════════════════════════
-- Additional OLAP (8 new)
-- ═══════════════════════════════════════════════════════════
('DRUID', 'Apache Druid', 'OLAP', '0.25', NULL, 8082, 'jdbc:protobuf://{host}:{port}/{database}', '实时 OLAP 数据库'),
('PINOT', 'Apache Pinot', 'OLAP', '1.0', NULL, 8098, NULL, '实时分析引擎'),
('MOTHERDUCK', 'MotherDuck', 'OLAP', '0.10', 'org.duckdb.DuckDBDriver', NULL, 'jdbc:duckdb:md:{token}@{database}', '云 DuckDB'),
('MATERIALIZE', 'Materialize', 'OLAP', '0.90', 'org.postgresql.Driver', 6875, 'jdbc:postgresql://{host}:{port}/{database}', '流式 SQL 引擎'),
('GREENPLUM', 'Greenplum', 'OLAP', '7.0', 'org.postgresql.Driver', 5432, 'jdbc:postgresql://{host}:{port}/{database}', 'MPP 分析型数据库'),
('TERADATA', 'Teradata', 'OLAP', '17.2', 'com.teradata.jdbc.TeraDriver', 1025, 'jdbc:teradata://{host}/{DATABASE}', '企业级 MPP'),
('DATABRICKS', 'Databricks', 'OLAP', '2024', 'com.databricks.jdbc.Driver', 443, 'jdbc:databricks://{host}:{port}/{database};HttpPath={httpPath}', 'Databricks SQL Warehouse'),
('DREMIO', 'Dremio', 'OLAP', '24.0', 'com.dremio.jdbc.Driver', 31010, 'jdbc:dremio:direct://{host}:{port}/{database}', '数据湖引擎'),

-- ═══════════════════════════════════════════════════════════
-- Additional NoSQL (8 new)
-- ═══════════════════════════════════════════════════════════
('DYNAMODB', 'DynamoDB', 'NoSQL', NULL, NULL, NULL, NULL, 'AWS DynamoDB'),
('COUCHBASE', 'Couchbase', 'NoSQL', '7.2', 'com.couchbase.jdbc.Driver', 8091, 'jdbc:couchbase://{host}:{port}/{bucket}', '多模型文档数据库'),
('ARANGODB', 'ArangoDB', 'NoSQL', '3.11', NULL, 8529, NULL, '多模型数据库'),
('INFLUXDB', 'InfluxDB', 'NoSQL', '2.7', NULL, 8086, NULL, '时序数据库'),
('TIMESCALEDB', 'TimescaleDB', 'NoSQL', '2.14', 'org.postgresql.Driver', 5432, 'jdbc:postgresql://{host}:{port}/{database}', '时序数据库（基于 PostgreSQL）'),
('SCYLLADB', 'ScyllaDB', 'NoSQL', '5.4', 'com.datastax.driver.core.Cluster', 9042, NULL, 'Cassandra 兼容高性能'),
('VALKEY', 'Valkey', 'NoSQL', '7.2', NULL, 6379, NULL, 'Redis 开源分支'),
('MEMCACHED', 'Memcached', 'NoSQL', '1.6', NULL, 11211, NULL, '分布式缓存'),

-- ═══════════════════════════════════════════════════════════
-- Additional Cache (1 new)
-- ═══════════════════════════════════════════════════════════
('KEYDB', 'KeyDB', 'Cache', '6.3', NULL, 6379, NULL, '多线程 Redis 分支'),

-- ═══════════════════════════════════════════════════════════
-- Additional Search (2 new)
-- ═══════════════════════════════════════════════════════════
('MEILISEARCH', 'Meilisearch', 'Search', '1.6', NULL, 7700, NULL, '即时搜索引擎'),
('TYPESENSE', 'Typesense', 'Search', '0.25', NULL, 8108, NULL, '开源搜索引擎'),

-- ═══════════════════════════════════════════════════════════
-- Additional File (5 new)
-- ═══════════════════════════════════════════════════════════
('ORC', 'ORC 文件', 'File', NULL, NULL, NULL, NULL, 'Apache ORC 列式存储'),
('AVRO', 'Avro 文件', 'File', NULL, NULL, NULL, NULL, 'Apache Avro 序列化'),
('XML', 'XML 文件', 'File', NULL, NULL, NULL, NULL, 'XML 数据文件'),
('LOG', '日志文件', 'File', NULL, NULL, NULL, NULL, '日志文件（支持正则解析）'),
('FIXED_WIDTH', '定宽文件', 'File', NULL, NULL, NULL, NULL, '固定宽度格式文件'),

-- ═══════════════════════════════════════════════════════════
-- Additional API (2 new)
-- ═══════════════════════════════════════════════════════════
('ODATA', 'OData API', 'API', NULL, NULL, NULL, NULL, 'OData 协议接口'),
('SOAP', 'SOAP API', 'API', NULL, NULL, NULL, NULL, 'SOAP Web 服务'),

-- ═══════════════════════════════════════════════════════════
-- Additional MQ (3 new)
-- ═══════════════════════════════════════════════════════════
('PULSAR', 'Apache Pulsar', 'MQ', '3.2', NULL, 6650, NULL, '云原生消息队列'),
('KINESIS', 'Amazon Kinesis', 'MQ', NULL, NULL, NULL, NULL, 'AWS 流数据'),
('EVENTHUBS', 'Azure Event Hubs', 'MQ', NULL, NULL, NULL, NULL, 'Azure 事件中心'),

-- ═══════════════════════════════════════════════════════════
-- Object Storage (7 new)
-- ═══════════════════════════════════════════════════════════
('S3', 'Amazon S3', 'ObjectStorage', NULL, NULL, NULL, NULL, 'AWS S3 对象存储'),
('AZURE_BLOB', 'Azure Blob Storage', 'ObjectStorage', NULL, NULL, NULL, NULL, 'Azure Blob 存储'),
('GCS', 'Google Cloud Storage', 'ObjectStorage', NULL, NULL, NULL, NULL, 'GCS 对象存储'),
('ALIYUN_OSS', '阿里云 OSS', 'ObjectStorage', NULL, NULL, NULL, NULL, '阿里云对象存储'),
('MINIO', 'MinIO', 'ObjectStorage', NULL, NULL, 9000, NULL, 'S3 兼容对象存储'),
('HDFS', 'HDFS', 'ObjectStorage', '3.3', 'org.apache.hadoop.fs.FileSystem', 9000, NULL, 'Hadoop 分布式文件系统'),
('DELTA_LAKE', 'Delta Lake', 'ObjectStorage', NULL, NULL, NULL, NULL, '开源数据湖格式'),

-- ═══════════════════════════════════════════════════════════
-- Cloud Databases (15 new)
-- ═══════════════════════════════════════════════════════════
('AZURE_SQL', 'Azure SQL Database', 'Cloud', NULL, 'com.microsoft.sqlserver.jdbc.SQLServerDriver', 1433, 'jdbc:sqlserver://{host}:{port};databaseName={database};encrypt={encrypt}', 'Microsoft Azure SQL'),
('AZURE_SYNAPSE', 'Azure Synapse Analytics', 'Cloud', NULL, 'com.microsoft.sqlserver.jdbc.SQLServerDriver', 1433, 'jdbc:sqlserver://{host}:{port};databaseName={database}', 'Azure SQL 数据仓库'),
('AZURE_COSMOSDB', 'Azure Cosmos DB', 'Cloud', NULL, NULL, 10255, NULL, 'Azure 多模型数据库'),
('AZURE_DATALAKE', 'Azure Data Lake Storage', 'Cloud', NULL, NULL, NULL, NULL, 'Azure 数据湖存储'),
('AURORA', 'Amazon Aurora', 'Cloud', NULL, 'com.mysql.cj.jdbc.Driver', 3306, 'jdbc:mysql://{host}:{port}/{database}', 'AWS MySQL/PG 兼容'),
('DOCDB', 'Amazon DocumentDB', 'Cloud', NULL, 'org.mongodb.driver.MongoClient', 27017, NULL, 'AWS MongoDB 兼容'),
('NEPTUNE', 'Amazon Neptune', 'Cloud', NULL, NULL, 8182, NULL, 'AWS 图数据库'),
('TIMESTREAM', 'Amazon Timestream', 'Cloud', NULL, NULL, NULL, NULL, 'AWS 时序数据库'),
('CLOUD_SQL', 'Google Cloud SQL', 'Cloud', NULL, 'com.mysql.cj.jdbc.Driver', 3306, 'jdbc:mysql://{host}:{port}/{database}', 'GCP 托管数据库'),
('SPANNER', 'Google Cloud Spanner', 'Cloud', NULL, 'com.google.cloud.spanner.jdbc.JdbcDriver', NULL, 'jdbc:cloudspanner://projects/{projectId}/instances/{instance}/databases/{database}', 'GCP 全球分布式数据库'),
('ALLOYDB', 'Google AlloyDB', 'Cloud', NULL, 'org.postgresql.Driver', 5432, 'jdbc:postgresql://{host}:{port}/{database}', 'GCP PostgreSQL 兼容'),
('FIRESTORE', 'Google Firestore', 'Cloud', NULL, NULL, NULL, NULL, 'NoSQL 文档数据库'),
('ALIYUN_RDS', '阿里云 RDS', 'Cloud', NULL, 'com.mysql.cj.jdbc.Driver', 3306, 'jdbc:mysql://{host}:{port}/{database}', '阿里云托管数据库'),
('TENCENT_CDB', '腾讯云 CDB', 'Cloud', NULL, 'com.mysql.cj.jdbc.Driver', 3306, 'jdbc:mysql://{host}:{port}/{database}', '腾讯云数据库'),
('HUAWEI_RDS', '华为云 RDS', 'Cloud', NULL, 'com.mysql.cj.jdbc.Driver', 3306, 'jdbc:mysql://{host}:{port}/{database}', '华为云数据库'),

-- ═══════════════════════════════════════════════════════════
-- SaaS Applications (25 new)
-- ═══════════════════════════════════════════════════════════
('SALESFORCE', 'Salesforce', 'SaaS', NULL, NULL, NULL, NULL, 'CRM 客户关系管理'),
('HUBSPOT', 'HubSpot', 'SaaS', NULL, NULL, NULL, NULL, '营销自动化平台'),
('ZENDESK', 'Zendesk', 'SaaS', NULL, NULL, NULL, NULL, '客服工单系统'),
('JIRA', 'Jira', 'SaaS', NULL, NULL, NULL, NULL, '项目管理'),
('STRIPE', 'Stripe', 'SaaS', NULL, NULL, NULL, NULL, '支付平台'),
('SHOPIFY', 'Shopify', 'SaaS', NULL, NULL, NULL, NULL, '电商平台'),
('WORDPRESS', 'WordPress', 'SaaS', NULL, NULL, NULL, NULL, 'CMS 内容管理'),
('AIRTABLE', 'Airtable', 'SaaS', NULL, NULL, NULL, NULL, '在线数据库'),
('NOTION', 'Notion', 'SaaS', NULL, NULL, NULL, NULL, '协作知识库'),
('TWILIO', 'Twilio', 'SaaS', NULL, NULL, NULL, NULL, '通信 API'),
('SENDGRID', 'SendGrid', 'SaaS', NULL, NULL, NULL, NULL, '邮件服务'),
('MARKETO', 'Marketo', 'SaaS', NULL, NULL, NULL, NULL, '营销自动化'),
('SERVICENOW', 'ServiceNow', 'SaaS', NULL, NULL, NULL, NULL, 'IT 服务管理'),
('WORKDAY', 'Workday', 'SaaS', NULL, NULL, NULL, NULL, 'HR/财务管理系统'),
('DYNAMICS365', 'Microsoft Dynamics 365', 'SaaS', NULL, NULL, NULL, NULL, 'CRM/ERP'),
('SHAREPOINT', 'SharePoint Lists', 'SaaS', NULL, NULL, NULL, NULL, '微软协作平台'),
('SAP_BW', 'SAP BW/4HANA', 'SaaS', NULL, NULL, 3300, 'saprfc://{host}:{port}', 'SAP 数据仓库'),
('SAP_ECC', 'SAP ECC', 'SaaS', NULL, NULL, 3300, 'saprfc://{host}:{port}', 'SAP ERP 核心组件'),
('ORACLE_EBS', 'Oracle E-Business Suite', 'SaaS', NULL, 'oracle.jdbc.OracleDriver', 1521, 'jdbc:oracle:thin:@{host}:{port}:{database}', 'Oracle ERP'),
('PEOPLESOFT', 'PeopleSoft', 'SaaS', NULL, 'oracle.jdbc.OracleDriver', 1521, 'jdbc:oracle:thin:@{host}:{port}:{database}', 'Oracle HR/财务'),
('SIEBEL', 'Siebel CRM', 'SaaS', NULL, 'oracle.jdbc.OracleDriver', 1521, 'jdbc:oracle:thin:@{host}:{port}:{database}', 'Oracle CRM'),
('IBM_COGNOS', 'IBM Cognos', 'SaaS', NULL, NULL, 9300, NULL, 'BI 报表平台'),
('INFORMATICA', 'Informatica', 'SaaS', NULL, NULL, 8443, NULL, 'ETL 数据集成'),
('TIBCO', 'Tibco', 'SaaS', NULL, NULL, 8443, NULL, '数据集成平台'),
('BAIDU_BCH', '百度云数据库', 'SaaS', NULL, 'com.mysql.cj.jdbc.Driver', 3306, 'jdbc:mysql://{host}:{port}/{database}', '百度智能云数据库'),

-- ═══════════════════════════════════════════════════════════
-- Analytics (8 new)
-- ═══════════════════════════════════════════════════════════
('GOOGLE_ANALYTICS', 'Google Analytics', 'Analytics', NULL, NULL, NULL, NULL, 'GA4 数据分析'),
('GOOGLE_ADS', 'Google Ads', 'Analytics', NULL, NULL, NULL, NULL, '谷歌广告'),
('FACEBOOK_ADS', 'Facebook Ads', 'Analytics', NULL, NULL, NULL, NULL, 'Meta 广告'),
('LINKEDIN_ADS', 'LinkedIn Ads', 'Analytics', NULL, NULL, NULL, NULL, 'LinkedIn 广告'),
('KLAVIYO', 'Klaviyo', 'Analytics', NULL, NULL, NULL, NULL, '邮件营销分析'),
('MIXPANEL', 'Mixpanel', 'Analytics', NULL, NULL, NULL, NULL, '用户行为分析'),
('AMPLITUDE', 'Amplitude', 'Analytics', NULL, NULL, NULL, NULL, '产品分析'),
('SEGMENT', 'Segment', 'Analytics', NULL, NULL, NULL, NULL, '客户数据平台'),

-- ═══════════════════════════════════════════════════════════
-- DevOps (6 new)
-- ═══════════════════════════════════════════════════════════
('GITHUB', 'GitHub', 'DevOps', NULL, NULL, NULL, NULL, '代码托管'),
('GITLAB', 'GitLab', 'DevOps', NULL, NULL, NULL, NULL, '代码托管'),
('BITBUCKET', 'Bitbucket', 'DevOps', NULL, NULL, NULL, NULL, '代码托管'),
('AZURE_DEVOPS', 'Azure DevOps', 'DevOps', NULL, NULL, NULL, NULL, '微软 DevOps'),
('JENKINS', 'Jenkins', 'DevOps', NULL, NULL, 8080, NULL, 'CI/CD 平台'),
('SONARQUBE', 'SonarQube', 'DevOps', NULL, NULL, 9000, NULL, '代码质量平台'),

-- ═══════════════════════════════════════════════════════════
-- IoT (4 new)
-- ═══════════════════════════════════════════════════════════
('AZURE_IOT', 'Azure IoT Hub', 'IoT', NULL, NULL, NULL, NULL, 'Azure 物联网'),
('AWS_IOT', 'AWS IoT Core', 'IoT', NULL, NULL, NULL, NULL, 'AWS 物联网'),
('MQTT', 'MQTT Broker', 'IoT', NULL, NULL, 1883, NULL, 'MQTT 消息协议'),
('OPC_UA', 'OPC UA', 'IoT', NULL, NULL, 4840, NULL, '工业协议'),

-- ═══════════════════════════════════════════════════════════
-- Specialized (6 new)
-- ═══════════════════════════════════════════════════════════
('POSTGIS', 'PostGIS', 'Specialized', NULL, 'org.postgresql.Driver', 5432, 'jdbc:postgresql://{host}:{port}/{database}', '地理空间数据库'),
('ELASTICSEARCH_SQL', 'Elasticsearch SQL', 'Specialized', NULL, NULL, 9200, NULL, 'ES SQL 查询'),
('IOTDB', 'Apache IoTDB', 'Specialized', NULL, 'org.apache.iotdb.jdbc.IoTDBDriver', 6667, 'jdbc:iotdb://{host}:{port}/', '时序数据库（物联网）'),
('PROMETHEUS', 'Prometheus', 'Specialized', NULL, NULL, 9090, NULL, '监控指标数据库'),
('GRAFANA', 'Grafana', 'Specialized', NULL, NULL, 3000, NULL, '可视化监控'),
('OPENTSDB', 'OpenTSDB', 'Specialized', NULL, NULL, 4242, NULL, '时序数据库'),

-- ═══════════════════════════════════════════════════════════
-- AI/ML Platforms (4 new)
-- ═══════════════════════════════════════════════════════════
('HUGGINGFACE', 'HuggingFace', 'AI/ML', NULL, NULL, NULL, NULL, '模型推理 API'),
('OPENAI', 'OpenAI', 'AI/ML', NULL, NULL, NULL, NULL, 'GPT API'),
('ANTHROPIC', 'Anthropic', 'AI/ML', NULL, NULL, NULL, NULL, 'Claude API'),
('TONGYI', '通义千问', 'AI/ML', NULL, NULL, NULL, NULL, '阿里云 AI'),

-- ═══════════════════════════════════════════════════════════
-- Government / 国产化 (5 new)
-- ═══════════════════════════════════════════════════════════
('GUANGUAN', '光GUAN数据库', 'Government', NULL, 'com.mysql.cj.jdbc.Driver', 3306, 'jdbc:mysql://{host}:{port}/{database}', '国产数据库'),
('SHENSHI', '神舟通用', 'Government', NULL, 'oracle.jdbc.OracleDriver', 1521, 'jdbc:oracle:thin:@{host}:{port}:{database}', '国产数据库'),
('GBASE', '南大通用 GBASE', 'Government', NULL, 'com.gbase.jdbc.Driver', 5258, 'jdbc:gbase://{host}:{port}/{database}', '国产数据库'),
('HIGHGO', '瀚高数据库', 'Government', NULL, 'org.postgresql.Driver', 5432, 'jdbc:postgresql://{host}:{port}/{database}', '国产数据库'),
('EZSQL', '易鲸捷', 'Government', NULL, 'com.microsoft.sqlserver.jdbc.SQLServerDriver', 1433, 'jdbc:sqlserver://{host}:{port};databaseName={database}', '国产数据库');