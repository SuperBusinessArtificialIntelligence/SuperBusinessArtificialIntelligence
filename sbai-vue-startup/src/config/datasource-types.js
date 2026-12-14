// 数据源类型配置注册表 —— 驱动新建向导动态表单
// 字段类型：text | password | number | switch | select | textarea
// 150+ 数据源类型，对标 Power BI 150+ 连接器

const commonFields = () => [
    { key: 'host', label: 'ds.host', type: 'text', placeholder: 'ds.phHost', group: 'basic' },
    { key: 'port', label: 'ds.port', type: 'number', placeholder: 'ds.phPort', group: 'basic' },
    { key: 'database', label: 'ds.database', type: 'text', placeholder: 'ds.phDatabase', group: 'basic' },
    { key: 'username', label: 'ds.username', type: 'text', placeholder: 'ds.phUsername', group: 'auth' },
    { key: 'password', label: 'ds.password', type: 'password', placeholder: 'ds.phPassword', group: 'auth' },
    { key: 'ssl', label: 'ds.enableSsl', type: 'switch', group: 'adv' }
];

const oauthFields = () => [
    { key: 'clientId', label: 'ds.clientId', type: 'text', required: true, placeholder: 'ds.phClientId', group: 'auth' },
    { key: 'clientSecret', label: 'ds.clientSecret', type: 'password', required: true, placeholder: 'ds.phClientSecret', group: 'auth' },
    { key: 'refreshToken', label: 'ds.refreshToken', type: 'password', placeholder: 'ds.phRefreshToken', group: 'auth' }
];

const tokenFields = () => [{ key: 'apiToken', label: 'ds.apiToken', type: 'password', required: true, placeholder: 'ds.phApiToken', group: 'auth' }];

const akFields = () => [
    { key: 'accessKey', label: 'ds.accessKey', type: 'text', placeholder: 'ds.phAccessKey', group: 'auth' },
    { key: 'secretKey', label: 'ds.secretKey', type: 'password', placeholder: 'ds.phSecretKey', group: 'auth' }
];

const mk = (name, category, uriTemplate, extraFields = [], help = '', defaultPort = null) => ({
    code: name.toUpperCase().replace(/[^A-Z0-9]/g, '_'),
    name,
    category,
    defaultPort,
    uriTemplate,
    help,
    fields: [...commonFields(), ...extraFields]
});

const mkNoAuth = (name, category, uriTemplate, extraFields = [], help = '', defaultPort = null) => ({
    code: name.toUpperCase().replace(/[^A-Z0-9]/g, '_'),
    name,
    category,
    defaultPort,
    uriTemplate,
    help,
    fields: [
        { key: 'host', label: 'ds.host', type: 'text', placeholder: 'ds.phHost', group: 'basic' },
        { key: 'port', label: 'ds.port', type: 'number', placeholder: 'ds.phPort', group: 'basic' },
        { key: 'database', label: 'ds.database', type: 'text', placeholder: 'ds.phDatabase', group: 'basic' },
        ...extraFields
    ]
});

export const DATASOURCE_TYPES = {
    // ═══════════════════════════════════════════════════════════
    // RDBMS — 关系型数据库 (20)
    // ═══════════════════════════════════════════════════════════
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
    DB2: mk('IBM Db2', 'RDBMS', 'db2://{username}:{password}@{host}:{port}/{database}', [], '', 50000),
    HANADB: mk('SAP HANA', 'RDBMS', 'hana://{username}:{password}@{host}:{port}', [], '', 30015),
    VERTICA: mk('Vertica', 'RDBMS', 'vertica://{username}:{password}@{host}:{port}/{database}', [], '', 5433),
    COCKROACHDB: mk('CockroachDB', 'RDBMS', 'cockroachdb://{username}:{password}@{host}:{port}/{database}', [], '', 26257),
    OPENGAUSS: mk('openGauss', 'RDBMS', 'postgresql://{username}:{password}@{host}:{port}/{database}', [], '华为 openGauss 数据库', 5432),
    GREATSQL: mk('GreatSQL', 'RDBMS', 'mysql://{username}:{password}@{host}:{port}/{database}', [], 'GreatSQL 分支数据库', 3306),
    DUCKDB: mk('DuckDB', 'RDBMS', 'duckdb://{filePath}', [{ key: 'filePath', label: 'ds.filePath', type: 'text', required: true, placeholder: 'ds.phFilePath', group: 'basic' }], '嵌入式分析数据库', null),
    SINGLESTORE: mk('SingleStore', 'RDBMS', 'mysql://{username}:{password}@{host}:{port}/{database}', [], '原 MemSQL', 3306),
    SYBASE: mk('Sybase ASE', 'RDBMS', 'sybase://{username}:{password}@{host}:{port}/{database}', [], '', 5000),
    INFORMIX: mk('Informix', 'RDBMS', 'informix://{username}:{password}@{host}:{port}/{database}', [], '', 9088),

    // ═══════════════════════════════════════════════════════════
    // OLAP — 在线分析处理 (17)
    // ═══════════════════════════════════════════════════════════
    CLICKHOUSE: mk('ClickHouse', 'OLAP', 'clickhousedb://{username}:{password}@{host}:{port}/{database}', [], '本地无密码 HTTP 可填 clickhousedb:///default', 8123),
    DORIS: mk('Apache Doris', 'OLAP', 'doris://{username}:{password}@{host}:{port}/{database}', [], 'FE 查询端口 9030', 9030),
    STARROCKS: mk('StarRocks', 'OLAP', 'starrocks://{username}:{password}@{host}:{port}/{database}', [], '', 9030),
    HIVE: mk('Apache Hive', 'OLAP', 'hive://{host}:{port}/{database}', [], '', 10000),
    SPARKSQL: mk('Spark SQL', 'OLAP', 'hive://{host}:{port}/{database}', [], 'Spark Thrift Server 端口', 10001),
    PRESTO: mk('Presto', 'OLAP', 'presto://{username}:{password}@{host}:{port}/{catalog}', [{ key: 'catalog', label: 'ds.catalog', type: 'text', required: true, placeholder: 'ds.phCatalog', group: 'basic' }], '', 8080),
    TRINO: mk('Trino', 'OLAP', 'trino://{username}:{password}@{host}:{port}/{catalog}', [{ key: 'catalog', label: 'ds.catalog', type: 'text', required: true, placeholder: 'ds.phCatalog', group: 'basic' }], '', 8080),
    IMPALA: mk('Apache Impala', 'OLAP', 'impala://{host}:{port}/{database}', [], '', 21050),
    KYLIN: mk('Apache Kylin', 'OLAP', 'kylin://{username}:{password}@{host}:{port}/{project}', [{ key: 'project', label: 'ds.project', type: 'text', required: true, placeholder: 'ds.phProject', group: 'basic' }], '', 7070),
    DRUID: mk('Apache Druid', 'OLAP', 'druid://{username}:{password}@{host}:{port}/{database}', [], '实时 OLAP 数据库', 8082),
    PINOT: mk('Apache Pinot', 'OLAP', 'pinot://{host}:{port}/{database}', [], '实时分析引擎', 8098),
    MOTHERDUCK: mk('MotherDuck', 'OLAP', 'motherduck://{token}@{database}', [{ key: 'token', label: 'ds.token', type: 'password', required: true, placeholder: 'ds.phToken', group: 'auth' }], '云 DuckDB', null),
    MATERIALIZE: mk('Materialize', 'OLAP', 'postgresql://{username}:{password}@{host}:{port}/{database}', [], '流式 SQL', 6875),
    GREENPLUM: mk('Greenplum', 'OLAP', 'postgresql://{username}:{password}@{host}:{port}/{database}', [], 'MPP 分析型数据库', 5432),
    TERADATA: mk('Teradata', 'OLAP', 'teradata://{username}:{password}@{host}:{port}/{database}', [], '企业级 MPP', 1025),
    DATABRICKS: mk('Databricks', 'OLAP', 'databricks://{token}@{host}:{port}/{database}', [{ key: 'token', label: 'ds.token', type: 'password', required: true, placeholder: 'ds.phToken', group: 'auth' }], 'Databricks SQL Warehouse', 443),
    DREMIO: mk('Dremio', 'OLAP', 'dremio://{username}:{password}@{host}:{port}/{database}', [], '数据湖引擎', 31010),

    // ═══════════════════════════════════════════════════════════
    // NoSQL — 非关系型数据库 (12)
    // ═══════════════════════════════════════════════════════════
    MONGODB: mk('MongoDB', 'NoSQL', 'mongodb://{username}:{password}@{host}:{port}/{database}', [{ key: 'authSource', label: 'ds.authSource', type: 'text', default: 'admin', placeholder: 'ds.phAuthSource', group: 'adv' }], '认证库默认 admin', 27017),
    HBASE: mk('HBase (Phoenix)', 'NoSQL', 'phoenix://{host}:{port}:{database}', [], '', 8765),
    CASSANDRA: mk('Cassandra', 'NoSQL', 'cassandra://{username}:{password}@{host}:{port}/{database}', [], '', 9042),
    NEO4J: mk('Neo4j', 'NoSQL', 'neo4j://{username}:{password}@{host}:{port}', [], '', 7687),
    DYNAMODB: mk('DynamoDB', 'NoSQL', 'dynamodb://{region}', [...akFields(), { key: 'region', label: 'ds.region', type: 'text', required: true, default: 'us-east-1', placeholder: 'ds.phRegion', group: 'basic' }], 'AWS DynamoDB', null),
    COUCHBASE: mk('Couchbase', 'NoSQL', 'couchbase://{username}:{password}@{host}:{port}/{bucket}', [{ key: 'bucket', label: 'ds.bucket', type: 'text', required: true, placeholder: 'ds.phBucket', group: 'basic' }], '', 8091),
    ARANGODB: mk('ArangoDB', 'NoSQL', 'arangodb://{username}:{password}@{host}:{port}/{database}', [], '多模型数据库', 8529),
    INFLUXDB: mk(
        'InfluxDB',
        'NoSQL',
        'influxdb://{host}:{port}/{database}',
        [
            {
                key: 'version',
                label: 'ds.version',
                type: 'select',
                options: [
                    { label: 'v1.x', value: '1' },
                    { label: 'v2.x', value: '2' }
                ],
                default: '2',
                group: 'adv'
            }
        ],
        '时序数据库',
        8086
    ),
    TIMESCALEDB: mk('TimescaleDB', 'NoSQL', 'postgresql://{username}:{password}@{host}:{port}/{database}', [], '时序数据库（基于 PostgreSQL）', 5432),
    SCYLLADB: mk('ScyllaDB', 'NoSQL', 'cassandra://{username}:{password}@{host}:{port}/{database}', [], 'Cassandra 兼容高性能', 9042),
    VALKEY: mk('Valkey', 'NoSQL', 'redis://:{password}@{host}:{port}/{database}', [], 'Redis 开源分支', 6379),
    MEMCACHED: mk('Memcached', 'NoSQL', 'memcached://{host}:{port}', [], '分布式缓存', 11211),

    // ═══════════════════════════════════════════════════════════
    // Cache — 缓存 (2)
    // ═══════════════════════════════════════════════════════════
    REDIS: mk('Redis', 'Cache', 'redis://:{password}@{host}:{port}/{database}', [], 'database 为逻辑库编号 0-15', 6379),
    KEYDB: mk('KeyDB', 'Cache', 'redis://:{password}@{host}:{port}/{database}', [], '多线程 Redis', 6379),

    // ═══════════════════════════════════════════════════════════
    // Search — 搜索引擎 (4)
    // ═══════════════════════════════════════════════════════════
    ELASTICSEARCH: mk(
        'Elasticsearch',
        'Search',
        'elasticsearch+{scheme}://{username}:{password}@{host}:{port}/',
        [
            {
                key: 'scheme',
                label: 'ds.scheme',
                type: 'select',
                options: [
                    { label: 'HTTP', value: 'http' },
                    { label: 'HTTPS', value: 'https' }
                ],
                default: 'http',
                group: 'adv'
            }
        ],
        '',
        9200
    ),
    SOLR: mk(
        'Apache Solr',
        'Search',
        'solr://{username}:{password}@{host}:{port}/{collection}',
        [
            {
                key: 'scheme',
                label: 'ds.scheme',
                type: 'select',
                options: [
                    { label: 'HTTP', value: 'http' },
                    { label: 'HTTPS', value: 'https' }
                ],
                default: 'http',
                group: 'adv'
            },
            { key: 'collection', label: 'ds.collection', type: 'text', placeholder: 'ds.phCollection', group: 'basic' }
        ],
        '',
        8983
    ),
    MEILISEARCH: mk('Meilisearch', 'Search', 'meilisearch://{host}:{port}', [{ key: 'apiKey', label: 'ds.apiKey', type: 'password', placeholder: 'ds.phApiKey', group: 'auth' }], '即时搜索引擎', 7700),
    TYPESENSE: mk('Typesense', 'Search', 'typesense://{host}:{port}', [{ key: 'apiKey', label: 'ds.apiKey', type: 'password', required: true, placeholder: 'ds.phApiKey', group: 'auth' }], '', 8108),

    // ═══════════════════════════════════════════════════════════
    // File — 文件格式 (9)
    // ═══════════════════════════════════════════════════════════
    EXCEL: mkNoAuth(
        'Excel 文件',
        'File',
        'file://{filePath}',
        [
            { key: 'filePath', label: 'ds.filePath', type: 'text', required: true, placeholder: 'ds.phFilePath', group: 'basic' },
            { key: 'sheetName', label: 'ds.sheetName', type: 'text', placeholder: 'ds.phSheetName', group: 'adv' }
        ],
        '服务器可访问的绝对路径',
        null
    ),
    CSV: mkNoAuth(
        'CSV 文件',
        'File',
        'file://{filePath}',
        [
            { key: 'filePath', label: 'ds.filePath', type: 'text', required: true, placeholder: 'ds.phFilePath', group: 'basic' },
            {
                key: 'encoding',
                label: 'ds.encoding',
                type: 'select',
                options: [
                    { label: 'UTF-8', value: 'UTF-8' },
                    { label: 'GBK', value: 'GBK' },
                    { label: 'ISO-8859-1', value: 'ISO-8859-1' }
                ],
                default: 'UTF-8',
                group: 'adv'
            },
            { key: 'delimiter', label: 'ds.delimiter', type: 'text', default: ',', placeholder: 'ds.phDelimiter', group: 'adv' }
        ],
        '',
        null
    ),
    JSON: mkNoAuth('JSON 文件', 'File', 'file://{filePath}', [{ key: 'filePath', label: 'ds.filePath', type: 'text', required: true, placeholder: 'ds.phFilePath', group: 'basic' }], '', null),
    PARQUET: mkNoAuth('Parquet 文件', 'File', 'file://{filePath}', [{ key: 'filePath', label: 'ds.filePath', type: 'text', required: true, placeholder: 'ds.phFilePath', group: 'basic' }], '', null),
    ORC: mkNoAuth('ORC 文件', 'File', 'file://{filePath}', [{ key: 'filePath', label: 'ds.filePath', type: 'text', required: true, placeholder: 'ds.phFilePath', group: 'basic' }], 'Apache ORC 列式存储', null),
    AVRO: mkNoAuth('Avro 文件', 'File', 'file://{filePath}', [{ key: 'filePath', label: 'ds.filePath', type: 'text', required: true, placeholder: 'ds.phFilePath', group: 'basic' }], 'Apache Avro 序列化', null),
    XML: mkNoAuth(
        'XML 文件',
        'File',
        'file://{filePath}',
        [
            { key: 'filePath', label: 'ds.filePath', type: 'text', required: true, placeholder: 'ds.phFilePath', group: 'basic' },
            { key: 'rootElement', label: 'ds.rootElement', type: 'text', placeholder: 'ds.phRootElement', group: 'adv' }
        ],
        '',
        null
    ),
    LOG: mkNoAuth(
        '日志文件',
        'File',
        'file://{filePath}',
        [
            { key: 'filePath', label: 'ds.filePath', type: 'text', required: true, placeholder: 'ds.phFilePath', group: 'basic' },
            { key: 'logPattern', label: 'ds.logPattern', type: 'text', placeholder: 'ds.phLogPattern', group: 'adv' }
        ],
        '支持正则解析日志',
        null
    ),
    FIXED_WIDTH: mkNoAuth(
        '定宽文件',
        'File',
        'file://{filePath}',
        [
            { key: 'filePath', label: 'ds.filePath', type: 'text', required: true, placeholder: 'ds.phFilePath', group: 'basic' },
            {
                key: 'encoding',
                label: 'ds.encoding',
                type: 'select',
                options: [
                    { label: 'UTF-8', value: 'UTF-8' },
                    { label: 'GBK', value: 'GBK' }
                ],
                default: 'UTF-8',
                group: 'adv'
            }
        ],
        '',
        null
    ),

    // ═══════════════════════════════════════════════════════════
    // API — 接口 (4)
    // ═══════════════════════════════════════════════════════════
    RESTAPI: mkNoAuth(
        'RESTful API',
        'API',
        '{endpointUrl}',
        [
            { key: 'endpointUrl', label: 'ds.endpointUrl', type: 'text', required: true, placeholder: 'ds.phEndpointUrl', group: 'basic' },
            {
                key: 'method',
                label: 'ds.method',
                type: 'select',
                options: [
                    { label: 'GET', value: 'GET' },
                    { label: 'POST', value: 'POST' }
                ],
                default: 'GET',
                group: 'adv'
            },
            {
                key: 'authType',
                label: 'ds.authType',
                type: 'select',
                options: [
                    { label: 'ds.authNone', value: 'none' },
                    { label: 'ds.authBasic', value: 'basic' },
                    { label: 'ds.authBearer', value: 'bearer' }
                ],
                default: 'none',
                group: 'auth'
            },
            { key: 'apiKey', label: 'ds.apiKey', type: 'password', placeholder: 'ds.phApiKey', group: 'auth' }
        ],
        '',
        null
    ),
    GRAPHQL: mkNoAuth(
        'GraphQL API',
        'API',
        '{endpointUrl}',
        [
            { key: 'endpointUrl', label: 'ds.endpointUrl', type: 'text', required: true, placeholder: 'ds.phEndpointUrl', group: 'basic' },
            {
                key: 'authType',
                label: 'ds.authType',
                type: 'select',
                options: [
                    { label: 'ds.authNone', value: 'none' },
                    { label: 'ds.authBasic', value: 'basic' },
                    { label: 'ds.authBearer', value: 'bearer' }
                ],
                default: 'none',
                group: 'auth'
            },
            { key: 'apiKey', label: 'ds.apiKey', type: 'password', placeholder: 'ds.phApiKey', group: 'auth' }
        ],
        '',
        null
    ),
    ODATA: mkNoAuth('OData API', 'API', '{endpointUrl}', [{ key: 'endpointUrl', label: 'ds.endpointUrl', type: 'text', required: true, placeholder: 'ds.phEndpointUrl', group: 'basic' }, ...tokenFields()], 'SAP/微软 OData 服务', null),
    SOAP: mkNoAuth(
        'SOAP API',
        'API',
        '{endpointUrl}',
        [
            { key: 'endpointUrl', label: 'ds.endpointUrl', type: 'text', required: true, placeholder: 'ds.phEndpointUrl', group: 'basic' },
            { key: 'wsdl', label: 'ds.wsdlUrl', type: 'text', placeholder: 'ds.phWsdlUrl', group: 'basic' }
        ],
        'WSDL 服务',
        null
    ),

    // ═══════════════════════════════════════════════════════════
    // MQ — 消息队列 (6)
    // ═══════════════════════════════════════════════════════════
    KAFKA: mkNoAuth(
        'Kafka',
        'MQ',
        'kafka://{bootstrapServers}',
        [
            { key: 'bootstrapServers', label: 'ds.bootstrapServers', type: 'text', required: true, placeholder: 'ds.phBootstrapServers', group: 'basic' },
            { key: 'sasl', label: 'ds.enableSasl', type: 'switch', group: 'auth' },
            {
                key: 'saslMechanism',
                label: 'ds.saslMechanism',
                type: 'select',
                options: [
                    { label: 'PLAIN', value: 'PLAIN' },
                    { label: 'SCRAM-SHA-256', value: 'SCRAM-SHA-256' }
                ],
                default: 'PLAIN',
                group: 'auth'
            },
            {
                key: 'securityProtocol',
                label: 'ds.securityProtocol',
                type: 'select',
                options: [
                    { label: 'SASL_PLAINTEXT', value: 'SASL_PLAINTEXT' },
                    { label: 'SASL_SSL', value: 'SASL_SSL' }
                ],
                default: 'SASL_PLAINTEXT',
                group: 'auth'
            }
        ],
        '',
        9092
    ),
    RABBITMQ: mk('RabbitMQ', 'MQ', 'amqp://{username}:{password}@{host}:{port}/{vhost}', [{ key: 'vhost', label: 'ds.vhost', type: 'text', default: '/', placeholder: 'ds.phVhost', group: 'basic' }], '', 5672),
    ROCKETMQ: mkNoAuth('RocketMQ', 'MQ', 'rocketmq://{nameServer}', [{ key: 'nameServer', label: 'ds.nameServer', type: 'text', required: true, placeholder: 'ds.phNameServer', group: 'basic' }], 'NameServer 地址 host:9876', 9876),
    PULSAR: mkNoAuth('Apache Pulsar', 'MQ', 'pulsar://{host}:{port}', [{ key: 'tenant', label: 'ds.tenant', type: 'text', default: 'public', placeholder: 'ds.phTenant', group: 'basic' }], '云原生消息队列', 6650),
    KINESIS: mk('Amazon Kinesis', 'MQ', 'kinesis://{region}', [...akFields(), { key: 'region', label: 'ds.region', type: 'text', required: true, default: 'us-east-1', placeholder: 'ds.phRegion', group: 'basic' }], 'AWS 流数据', null),
    EVENTHUBS: mk(
        'Azure Event Hubs',
        'MQ',
        'eventhubs://{namespace}',
        [
            { key: 'namespace', label: 'ds.namespace', type: 'text', required: true, placeholder: 'ds.phNamespace', group: 'basic' },
            { key: 'sharedAccessKey', label: 'ds.sharedAccessKey', type: 'password', placeholder: 'ds.phSharedAccessKey', group: 'auth' }
        ],
        'Azure 事件中心',
        null
    ),

    // ═══════════════════════════════════════════════════════════
    // Object Storage — 对象存储 / 数据湖 (7)
    // ═══════════════════════════════════════════════════════════
    S3: mkNoAuth(
        'Amazon S3',
        'ObjectStorage',
        's3://{bucket}',
        [
            ...akFields(),
            { key: 'region', label: 'ds.region', type: 'text', required: true, default: 'us-east-1', placeholder: 'ds.phRegion', group: 'basic' },
            { key: 'bucket', label: 'ds.bucket', type: 'text', required: true, placeholder: 'ds.phBucket', group: 'basic' }
        ],
        'AWS S3 对象存储',
        null
    ),
    AZURE_BLOB: mkNoAuth(
        'Azure Blob Storage',
        'ObjectStorage',
        'abfs://{account}',
        [
            { key: 'account', label: 'ds.account', type: 'text', required: true, placeholder: 'ds.phAccount', group: 'basic' },
            { key: 'accountKey', label: 'ds.accountKey', type: 'password', placeholder: 'ds.phAccountKey', group: 'auth' },
            { key: 'container', label: 'ds.container', type: 'text', required: true, placeholder: 'ds.phContainer', group: 'basic' }
        ],
        'Azure Blob 存储',
        null
    ),
    GCS: mkNoAuth(
        'Google Cloud Storage',
        'ObjectStorage',
        'gs://{bucket}',
        [
            { key: 'bucket', label: 'ds.bucket', type: 'text', required: true, placeholder: 'ds.phBucket', group: 'basic' },
            { key: 'credentialsJson', label: 'ds.credentialsJson', type: 'textarea', placeholder: 'ds.phCredentialsJson', group: 'auth' }
        ],
        'GCS 对象存储',
        null
    ),
    ALIYUN_OSS: mkNoAuth(
        '阿里云 OSS',
        'ObjectStorage',
        'oss://{bucket}',
        [
            ...akFields(),
            { key: 'endpoint', label: 'ds.endpoint', type: 'text', required: true, placeholder: 'ds.phEndpoint', group: 'basic' },
            { key: 'bucket', label: 'ds.bucket', type: 'text', required: true, placeholder: 'ds.phBucket', group: 'basic' }
        ],
        '',
        null
    ),
    MINIO: mkNoAuth(
        'MinIO',
        'ObjectStorage',
        'minio://{username}:{password}@{host}:{port}/{bucket}',
        [
            { key: 'bucket', label: 'ds.bucket', type: 'text', required: true, placeholder: 'ds.phBucket', group: 'basic' },
            { key: 'useSsl', label: 'ds.useSsl', type: 'switch', group: 'adv' }
        ],
        'S3 兼容对象存储',
        9000
    ),
    HDFS: mkNoAuth('HDFS', 'ObjectStorage', 'hdfs://{host}:{port}/{path}', [{ key: 'path', label: 'ds.path', type: 'text', default: '/', placeholder: 'ds.phPath', group: 'basic' }], 'Hadoop 分布式文件系统', 9000),
    DELTA_LAKE: mkNoAuth('Delta Lake', 'ObjectStorage', 'delta://{path}', [{ key: 'path', label: 'ds.path', type: 'text', required: true, placeholder: 'ds.phPath', group: 'basic' }], '开源数据湖格式', null),

    // ═══════════════════════════════════════════════════════════
    // Cloud — 云数据库 / 云服务 (20)
    // ═══════════════════════════════════════════════════════════
    REDSHIFT: mk('AWS Redshift', 'Cloud', 'redshift://{username}:{password}@{host}:{port}/{database}', [], '', 5439),
    SNOWFLAKE: mk(
        'Snowflake',
        'Cloud',
        'snowflake://{username}:{password}@{account}/{database}?warehouse={warehouse}',
        [
            { key: 'account', label: 'ds.account', type: 'text', required: true, placeholder: 'ds.phAccount', group: 'basic' },
            { key: 'warehouse', label: 'ds.warehouse', type: 'text', placeholder: 'ds.phWarehouse', group: 'adv' },
            { key: 'role', label: 'ds.role', type: 'text', placeholder: 'ds.phRole', group: 'adv' }
        ],
        '',
        443
    ),
    BIGQUERY: mkNoAuth(
        'Google BigQuery',
        'Cloud',
        'bigquery://{projectId}',
        [
            { key: 'projectId', label: 'ds.projectId', type: 'text', required: true, placeholder: 'ds.phProjectId', group: 'basic' },
            { key: 'credentialsJson', label: 'ds.credentialsJson', type: 'textarea', required: true, placeholder: 'ds.phCredentialsJson', group: 'auth' }
        ],
        '粘贴服务账号 JSON 凭据内容',
        null
    ),
    ATHENA: mk(
        'AWS Athena',
        'Cloud',
        'awsathena://{accessKey}@{region}/?s3_staging_dir={s3StagingDir}',
        [
            { key: 'region', label: 'ds.region', type: 'text', required: true, default: 'us-east-1', placeholder: 'ds.phRegion', group: 'basic' },
            { key: 's3StagingDir', label: 'ds.s3StagingDir', type: 'text', required: true, placeholder: 'ds.phS3StagingDir', group: 'basic' },
            ...akFields()
        ],
        '',
        null
    ),
    HOLOGRES: mk('Hologres', 'Cloud', 'postgresql://{username}:{password}@{host}:{port}/{database}', [], '', 80),
    AZURE_SQL: mk(
        'Azure SQL Database',
        'Cloud',
        'mssql://{username}:{password}@{host}:{port}/{database}',
        [
            {
                key: 'encrypt',
                label: 'ds.encrypt',
                type: 'select',
                options: [
                    { label: 'true', value: 'true' },
                    { label: 'false', value: 'false' }
                ],
                default: 'true',
                group: 'adv'
            }
        ],
        'Microsoft Azure SQL',
        1433
    ),
    AZURE_SYNAPSE: mk('Azure Synapse Analytics', 'Cloud', 'mssql://{username}:{password}@{host}:{port}/{database}', [], 'Azure SQL 数据仓库', 1433),
    AZURE_COSMOSDB: mk(
        'Azure Cosmos DB',
        'Cloud',
        'cosmos://{accountKey}@{host}:{port}/{database}',
        [
            { key: 'accountKey', label: 'ds.accountKey', type: 'password', required: true, placeholder: 'ds.phAccountKey', group: 'auth' },
            { key: 'database', label: 'ds.database', type: 'text', required: true, placeholder: 'ds.phDatabase', group: 'basic' }
        ],
        '多模型数据库',
        10255
    ),
    AZURE_DATALAKE: mk(
        'Azure Data Lake Storage',
        'Cloud',
        'abfs://{account}@{host}/{container}',
        [
            { key: 'account', label: 'ds.account', type: 'text', required: true, placeholder: 'ds.phAccount', group: 'basic' },
            { key: 'accountKey', label: 'ds.accountKey', type: 'password', placeholder: 'ds.phAccountKey', group: 'auth' },
            { key: 'container', label: 'ds.container', type: 'text', required: true, placeholder: 'ds.phContainer', group: 'basic' }
        ],
        '',
        null
    ),
    AURORA: mk('Amazon Aurora', 'Cloud', 'mysql://{username}:{password}@{host}:{port}/{database}', [], 'AWS MySQL/PG 兼容', 3306),
    DOCDB: mk('Amazon DocumentDB', 'Cloud', 'mongodb://{username}:{password}@{host}:{port}/{database}', [], 'AWS MongoDB 兼容', 27017),
    NEPTUNE: mk('Amazon Neptune', 'Cloud', 'neptune://{host}:{port}', [{ key: 'region', label: 'ds.region', type: 'text', default: 'us-east-1', placeholder: 'ds.phRegion', group: 'basic' }], 'AWS 图数据库', 8182),
    TIMESTREAM: mk('Amazon Timestream', 'Cloud', 'timestream://{region}', [...akFields(), { key: 'region', label: 'ds.region', type: 'text', required: true, default: 'us-east-1', placeholder: 'ds.phRegion', group: 'basic' }], 'AWS 时序数据库', null),
    CLOUD_SQL: mk('Google Cloud SQL', 'Cloud', 'mysql://{username}:{password}@{host}:{port}/{database}', [], 'GCP 托管 MySQL/PG', 3306),
    SPANNER: mk(
        'Google Cloud Spanner',
        'Cloud',
        'spanner://{instance}/{database}',
        [
            { key: 'instance', label: 'ds.instance', type: 'text', required: true, placeholder: 'ds.phInstance', group: 'basic' },
            { key: 'credentialsJson', label: 'ds.credentialsJson', type: 'textarea', placeholder: 'ds.phCredentialsJson', group: 'auth' }
        ],
        'GCP 全球分布式数据库',
        null
    ),
    ALLOYDB: mk('Google AlloyDB', 'Cloud', 'postgresql://{username}:{password}@{host}:{port}/{database}', [], 'GCP PostgreSQL 兼容', 5432),
    FIRESTORE: mk(
        'Google Firestore',
        'Cloud',
        'firestore://{projectId}',
        [
            { key: 'projectId', label: 'ds.projectId', type: 'text', required: true, placeholder: 'ds.phProjectId', group: 'basic' },
            { key: 'credentialsJson', label: 'ds.credentialsJson', type: 'textarea', placeholder: 'ds.phCredentialsJson', group: 'auth' }
        ],
        'NoSQL 文档数据库',
        null
    ),
    ALIYUN_RDS: mk('阿里云 RDS', 'Cloud', 'mysql://{username}:{password}@{host}:{port}/{database}', [], '阿里云托管数据库', 3306),
    TENCENT_CDB: mk('腾讯云 CDB', 'Cloud', 'mysql://{username}:{password}@{host}:{port}/{database}', [], '腾讯云数据库', 3306),
    HUAWEI_RDS: mk('华为云 RDS', 'Cloud', 'mysql://{username}:{password}@{host}:{port}/{database}', [], '华为云数据库', 3306),
    BAIDU_BCH: mk('百度云数据库', 'Cloud', 'mysql://{username}:{password}@{host}:{port}/{database}', [], '百度智能云数据库', 3306),

    // ═══════════════════════════════════════════════════════════
    // SaaS — SaaS 应用 / CRM / ERP (25)
    // ═══════════════════════════════════════════════════════════
    SALESFORCE: mkNoAuth('Salesforce', 'SaaS', 'https://{instance}.salesforce.com', [{ key: 'instance', label: 'ds.instance', type: 'text', required: true, placeholder: 'ds.phInstance', group: 'basic' }, ...oauthFields()], 'CRM 客户关系管理', null),
    HUBSPOT: mkNoAuth('HubSpot', 'SaaS', 'https://api.hubapi.com', [...oauthFields(), { key: 'portalId', label: 'ds.portalId', type: 'text', placeholder: 'ds.phPortalId', group: 'basic' }], '营销自动化平台', null),
    ZENDESK: mkNoAuth('Zendesk', 'SaaS', 'https://{subdomain}.zendesk.com', [{ key: 'subdomain', label: 'ds.subdomain', type: 'text', required: true, placeholder: 'ds.phSubdomain', group: 'basic' }, ...tokenFields()], '客服工单系统', null),
    JIRA: mkNoAuth(
        'Jira',
        'SaaS',
        'https://{domain}.atlassian.net',
        [
            { key: 'domain', label: 'ds.domain', type: 'text', required: true, placeholder: 'ds.phDomain', group: 'basic' },
            { key: 'email', label: 'ds.email', type: 'text', required: true, placeholder: 'ds.phEmail', group: 'auth' },
            { key: 'apiToken', label: 'ds.apiToken', type: 'password', required: true, placeholder: 'ds.phApiToken', group: 'auth' }
        ],
        '项目管理',
        null
    ),
    STRIPE: mkNoAuth('Stripe', 'SaaS', 'https://api.stripe.com', [...tokenFields()], '支付平台', null),
    SHOPIFY: mkNoAuth(
        'Shopify',
        'SaaS',
        'https://{store}.myshopify.com/admin/api/2024-01',
        [
            { key: 'store', label: 'ds.store', type: 'text', required: true, placeholder: 'ds.phStore', group: 'basic' },
            { key: 'accessToken', label: 'ds.accessToken', type: 'password', required: true, placeholder: 'ds.phAccessToken', group: 'auth' }
        ],
        '电商平台',
        null
    ),
    WORDPRESS: mkNoAuth('WordPress', 'SaaS', 'https://{site}/wp-json/wp/v2', [{ key: 'site', label: 'ds.site', type: 'text', required: true, placeholder: 'ds.phSite', group: 'basic' }, ...tokenFields()], 'CMS 内容管理', null),
    AIRTABLE: mkNoAuth('Airtable', 'SaaS', 'https://api.airtable.com/v0/{baseId}', [{ key: 'baseId', label: 'ds.baseId', type: 'text', required: true, placeholder: 'ds.phBaseId', group: 'basic' }, ...tokenFields()], '在线数据库', null),
    NOTION: mkNoAuth('Notion', 'SaaS', 'https://api.notion.com/v1', [{ key: 'integrationToken', label: 'ds.integrationToken', type: 'password', required: true, placeholder: 'ds.phIntegrationToken', group: 'auth' }], '协作知识库', null),
    TWILIO: mkNoAuth(
        'Twilio',
        'SaaS',
        'https://api.twilio.com/2010-04-01',
        [
            { key: 'accountSid', label: 'ds.accountSid', type: 'text', required: true, placeholder: 'ds.phAccountSid', group: 'basic' },
            { key: 'authToken', label: 'ds.authToken', type: 'password', required: true, placeholder: 'ds.phAuthToken', group: 'auth' }
        ],
        '通信 API',
        null
    ),
    SENDGRID: mkNoAuth('SendGrid', 'SaaS', 'https://api.sendgrid.com/v3', [...tokenFields()], '邮件服务', null),
    MARKETO: mkNoAuth(
        'Marketo',
        'SaaS',
        'https://{munchkin}.mktorest.com',
        [
            { key: 'munchkin', label: 'ds.munchkin', type: 'text', required: true, placeholder: 'ds.phMunchkin', group: 'basic' },
            { key: 'clientId', label: 'ds.clientId', type: 'text', required: true, placeholder: 'ds.phClientId', group: 'auth' },
            { key: 'clientSecret', label: 'ds.clientSecret', type: 'password', required: true, placeholder: 'ds.phClientSecret', group: 'auth' }
        ],
        '营销自动化',
        null
    ),
    SERVICENOW: mkNoAuth(
        'ServiceNow',
        'SaaS',
        'https://{instance}.service-now.com',
        [
            { key: 'instance', label: 'ds.instance', type: 'text', required: true, placeholder: 'ds.phInstance', group: 'basic' },
            { key: 'username', label: 'ds.username', type: 'text', required: true, placeholder: 'ds.phUsername', group: 'auth' },
            { key: 'password', label: 'ds.password', type: 'password', required: true, placeholder: 'ds.phPassword', group: 'auth' }
        ],
        'IT 服务管理',
        null
    ),
    WORKDAY: mkNoAuth('Workday', 'SaaS', 'https://{tenant}.myworkday.com', [{ key: 'tenant', label: 'ds.tenant', type: 'text', required: true, placeholder: 'ds.phTenant', group: 'basic' }, ...oauthFields()], 'HR/财务管理系统', null),
    DYNAMICS365: mkNoAuth('Microsoft Dynamics 365', 'SaaS', 'https://{org}.api.crm.dynamics.com', [{ key: 'org', label: 'ds.org', type: 'text', required: true, placeholder: 'ds.phOrg', group: 'basic' }, ...oauthFields()], 'CRM/ERP', null),
    SHAREPOINT: mkNoAuth('SharePoint Lists', 'SaaS', 'https://{tenant}.sharepoint.com', [{ key: 'tenant', label: 'ds.tenant', type: 'text', required: true, placeholder: 'ds.phTenant', group: 'basic' }, ...oauthFields()], '微软协作平台', null),
    SAP_BW: mkNoAuth(
        'SAP BW/4HANA',
        'SaaS',
        'sap://{host}:{port}',
        [
            { key: 'client', label: 'ds.client', type: 'text', default: '100', placeholder: 'ds.phClient', group: 'basic' },
            { key: 'sysNumber', label: 'ds.sysNumber', type: 'text', default: '00', placeholder: 'ds.phSysNumber', group: 'basic' }
        ],
        'SAP 数据仓库',
        3300
    ),
    SAP_ECC: mkNoAuth(
        'SAP ECC',
        'SaaS',
        'sap://{host}:{port}',
        [
            { key: 'client', label: 'ds.client', type: 'text', default: '100', placeholder: 'ds.phClient', group: 'basic' },
            { key: 'sysNumber', label: 'ds.sysNumber', type: 'text', default: '00', placeholder: 'ds.phSysNumber', group: 'basic' }
        ],
        'SAP ERP 核心组件',
        3300
    ),
    ORACLE_EBS: mkNoAuth('Oracle E-Business Suite', 'SaaS', 'oracle://{username}:{password}@{host}:{port}/{database}', [], 'Oracle ERP', 1521),
    PEOPLESOFT: mkNoAuth('PeopleSoft', 'SaaS', 'oracle://{username}:{password}@{host}:{port}/{database}', [], 'Oracle HR/财务', 1521),
    SIEBEL: mkNoAuth('Siebel CRM', 'SaaS', 'oracle://{username}:{password}@{host}:{port}/{database}', [], 'Oracle CRM', 1521),
    IBM_COGNOS: mkNoAuth('IBM Cognos', 'SaaS', 'cognos://{host}:{port}', [{ key: 'gateway', label: 'ds.gateway', type: 'text', placeholder: 'ds.phGateway', group: 'basic' }], 'BI 报表平台', 9300),
    INFORMATICA: mkNoAuth('Informatica', 'SaaS', 'informatica://{host}:{port}', [], 'ETL 数据集成', 8443),
    TIBCO: mkNoAuth('Tibco', 'SaaS', 'tibco://{host}:{port}', [], '数据集成平台', 8443),

    // ═══════════════════════════════════════════════════════════
    // Analytics — 分析 / 广告平台 (8)
    // ═══════════════════════════════════════════════════════════
    GOOGLE_ANALYTICS: mkNoAuth(
        'Google Analytics',
        'Analytics',
        'https://analyticsdata.googleapis.com',
        [{ key: 'propertyId', label: 'ds.propertyId', type: 'text', required: true, placeholder: 'ds.phPropertyId', group: 'basic' }, ...oauthFields()],
        'GA4 数据分析',
        null
    ),
    GOOGLE_ADS: mkNoAuth(
        'Google Ads',
        'Analytics',
        'https://googleads.googleapis.com',
        [
            { key: 'developerToken', label: 'ds.developerToken', type: 'password', required: true, placeholder: 'ds.phDeveloperToken', group: 'auth' },
            { key: 'customerId', label: 'ds.customerId', type: 'text', required: true, placeholder: 'ds.phCustomerId', group: 'basic' },
            ...oauthFields()
        ],
        '谷歌广告',
        null
    ),
    FACEBOOK_ADS: mkNoAuth(
        'Facebook Ads',
        'Analytics',
        'https://graph.facebook.com',
        [{ key: 'adAccountId', label: 'ds.adAccountId', type: 'text', required: true, placeholder: 'ds.phAdAccountId', group: 'basic' }, ...tokenFields()],
        'Meta 广告',
        null
    ),
    LINKEDIN_ADS: mkNoAuth(
        'LinkedIn Ads',
        'Analytics',
        'https://api.linkedin.com/v2',
        [{ key: 'adAccountId', label: 'ds.adAccountId', type: 'text', required: true, placeholder: 'ds.phAdAccountId', group: 'basic' }, ...tokenFields()],
        'LinkedIn 广告',
        null
    ),
    KLAVIYO: mkNoAuth('Klaviyo', 'Analytics', 'https://a.klaviyo.com/api', [...tokenFields()], '邮件营销分析', null),
    MIXPANEL: mkNoAuth('Mixpanel', 'Analytics', 'https://mixpanel.com/api', [{ key: 'projectToken', label: 'ds.projectToken', type: 'password', required: true, placeholder: 'ds.phProjectToken', group: 'auth' }], '用户行为分析', null),
    AMPLITUDE: mkNoAuth('Amplitude', 'Analytics', 'https://api.amplitude.com', [{ key: 'apiKey', label: 'ds.apiKey', type: 'password', required: true, placeholder: 'ds.phApiKey', group: 'auth' }], '产品分析', null),
    Segment: mkNoAuth('Segment', 'Analytics', 'https://api.segment.io/v1', [...tokenFields()], '客户数据平台', null),

    // ═══════════════════════════════════════════════════════════
    // DevOps — 开发运维 (6)
    // ═══════════════════════════════════════════════════════════
    GITHUB: mkNoAuth('GitHub', 'DevOps', 'https://api.github.com', [...tokenFields()], '代码托管', null),
    GITLAB: mkNoAuth('GitLab', 'DevOps', 'https://{host}/api/v4', [{ key: 'host', label: 'ds.host', type: 'text', default: 'gitlab.com', placeholder: 'ds.phHost', group: 'basic' }, ...tokenFields()], '代码托管', null),
    BITBUCKET: mkNoAuth(
        'Bitbucket',
        'DevOps',
        'https://api.bitbucket.org/2.0',
        [
            { key: 'appPassword', label: 'ds.appPassword', type: 'password', required: true, placeholder: 'ds.phAppPassword', group: 'auth' },
            { key: 'username', label: 'ds.username', type: 'text', required: true, placeholder: 'ds.phUsername', group: 'auth' }
        ],
        '代码托管',
        null
    ),
    AZURE_DEVOPS: mkNoAuth(
        'Azure DevOps',
        'DevOps',
        'https://dev.azure.com/{organization}',
        [{ key: 'organization', label: 'ds.organization', type: 'text', required: true, placeholder: 'ds.phOrganization', group: 'basic' }, ...tokenFields()],
        '微软 DevOps',
        null
    ),
    JENKINS: mkNoAuth(
        'Jenkins',
        'DevOps',
        'https://{host}:{port}',
        [
            { key: 'username', label: 'ds.username', type: 'text', required: true, placeholder: 'ds.phUsername', group: 'auth' },
            { key: 'apiToken', label: 'ds.apiToken', type: 'password', required: true, placeholder: 'ds.phApiToken', group: 'auth' }
        ],
        'CI/CD 平台',
        8080
    ),
    SONARQUBE: mkNoAuth('SonarQube', 'DevOps', 'https://{host}:{port}/api', [{ key: 'token', label: 'ds.token', type: 'password', required: true, placeholder: 'ds.phToken', group: 'auth' }], '代码质量平台', 9000),

    // ═══════════════════════════════════════════════════════════
    // IoT — 物联网 (4)
    // ═══════════════════════════════════════════════════════════
    AZURE_IOT: mkNoAuth(
        'Azure IoT Hub',
        'IoT',
        'https://{namespace}.azure-devices.net',
        [
            { key: 'namespace', label: 'ds.namespace', type: 'text', required: true, placeholder: 'ds.phNamespace', group: 'basic' },
            { key: 'sharedAccessKey', label: 'ds.sharedAccessKey', type: 'password', required: true, placeholder: 'ds.phSharedAccessKey', group: 'auth' }
        ],
        'Azure 物联网',
        null
    ),
    AWS_IOT: mkNoAuth(
        'AWS IoT Core',
        'IoT',
        'https://{endpoint}.iot.{region}.amazonaws.com',
        [
            { key: 'endpoint', label: 'ds.endpoint', type: 'text', required: true, placeholder: 'ds.phEndpoint', group: 'basic' },
            { key: 'region', label: 'ds.region', type: 'text', required: true, default: 'us-east-1', placeholder: 'ds.phRegion', group: 'basic' },
            ...akFields()
        ],
        'AWS 物联网',
        null
    ),
    MQTT: mkNoAuth(
        'MQTT Broker',
        'IoT',
        'mqtt://{host}:{port}',
        [
            { key: 'topic', label: 'ds.topic', type: 'text', placeholder: 'ds.phTopic', group: 'basic' },
            { key: 'username', label: 'ds.username', type: 'text', placeholder: 'ds.phUsername', group: 'auth' },
            { key: 'password', label: 'ds.password', type: 'password', placeholder: 'ds.phPassword', group: 'auth' }
        ],
        'MQTT 消息协议',
        1883
    ),
    OPC_UA: mkNoAuth('OPC UA', 'IoT', 'opc.tcp://{host}:{port}', [], '工业协议', 4840),

    // ═══════════════════════════════════════════════════════════
    // Specialized — 专用 / 领域数据库 (6)
    // ═══════════════════════════════════════════════════════════
    POSTGIS: mk('PostGIS', 'Specialized', 'postgresql://{username}:{password}@{host}:{port}/{database}', [], '地理空间数据库', 5432),
    ELASTICSEARCH_SQL: mk(
        'Elasticsearch SQL',
        'Specialized',
        'elasticsearch+{scheme}://{username}:{password}@{host}:{port}/',
        [
            {
                key: 'scheme',
                label: 'ds.scheme',
                type: 'select',
                options: [
                    { label: 'HTTP', value: 'http' },
                    { label: 'HTTPS', value: 'https' }
                ],
                default: 'http',
                group: 'adv'
            }
        ],
        'ES SQL 查询',
        9200
    ),
    IOTDB: mk('Apache IoTDB', 'Specialized', 'jdbc:iotdb://{host}:{port}/', [], '时序数据库（物联网）', 6667),
    PROMETHEUS: mkNoAuth('Prometheus', 'Specialized', 'http://{host}:{port}', [], '监控指标数据库', 9090),
    GRAFANA: mkNoAuth('Grafana', 'Specialized', 'http://{host}:{port}', [{ key: 'apiKey', label: 'ds.apiKey', type: 'password', placeholder: 'ds.phApiKey', group: 'auth' }], '可视化监控', 3000),
    OPENTSDB: mkNoAuth('OpenTSDB', 'Specialized', 'http://{host}:{port}', [], '时序数据库', 4242),

    // ═══════════════════════════════════════════════════════════
    // AI/ML — AI/ML 平台 (4)
    // ═══════════════════════════════════════════════════════════
    HUGGINGFACE: mkNoAuth('HuggingFace', 'AI/ML', 'https://api-inference.huggingface.co', [{ key: 'apiKey', label: 'ds.apiKey', type: 'password', required: true, placeholder: 'ds.phApiKey', group: 'auth' }], '模型推理 API', null),
    OPENAI: mkNoAuth(
        'OpenAI',
        'AI/ML',
        'https://api.openai.com/v1',
        [
            { key: 'apiKey', label: 'ds.apiKey', type: 'password', required: true, placeholder: 'ds.phApiKey', group: 'auth' },
            { key: 'organization', label: 'ds.organization', type: 'text', placeholder: 'ds.phOrganization', group: 'basic' }
        ],
        'GPT API',
        null
    ),
    ANTHROPIC: mkNoAuth('Anthropic', 'AI/ML', 'https://api.anthropic.com/v1', [{ key: 'apiKey', label: 'ds.apiKey', type: 'password', required: true, placeholder: 'ds.phApiKey', group: 'auth' }], 'Claude API', null),
    TONGYI: mkNoAuth('通义千问', 'AI/ML', 'https://dashscope.aliyuncs.com/api/v1', [{ key: 'apiKey', label: 'ds.apiKey', type: 'password', required: true, placeholder: 'ds.phApiKey', group: 'auth' }], '阿里云 AI', null),

    // ═══════════════════════════════════════════════════════════
    // Government — 政务 / 国产化 (5)
    // ═══════════════════════════════════════════════════════════
    GUANGUAN: mk('光GUAN数据库', 'Government', 'mysql://{username}:{password}@{host}:{port}/{database}', [], '国产数据库', 3306),
    SHENSHI: mk('神舟通用', 'Government', 'oracle://{username}:{password}@{host}:{port}/{database}', [], '国产数据库', 1521),
    GBASE: mk('南大通用 GBASE', 'Government', 'gbase://{username}:{password}@{host}:{port}/{database}', [], '国产数据库', 5258),
    HIGHGO: mk('瀚高数据库', 'Government', 'postgresql://{username}:{password}@{host}:{port}/{database}', [], '国产数据库', 5432),
    EZSQL: mk('易鲸捷', 'Government', 'mssql://{username}:{password}@{host}:{port}/{database}', [], '国产数据库', 1433)
};

// 非关系型分类（跳过"选择表"步骤）
export const SKIP_TABLE_STEP_CATEGORIES = ['Cache', 'Search', 'File', 'API', 'MQ', 'ObjectStorage', 'SaaS', 'Analytics', 'DevOps', 'IoT', 'AI/ML', 'Government', 'Specialized'];

// 按类别分组展示
export const CATEGORY_ORDER = ['RDBMS', 'OLAP', 'NoSQL', 'Cache', 'Search', 'File', 'API', 'MQ', 'ObjectStorage', 'Cloud', 'SaaS', 'Analytics', 'DevOps', 'IoT', 'Specialized', 'AI/ML', 'Government'];

export const CATEGORY_LABELS = {
    RDBMS: '关系型数据库',
    OLAP: 'OLAP 分析',
    NoSQL: '非关系型数据库',
    Cache: '缓存',
    Search: '搜索引擎',
    File: '文件格式',
    API: '接口',
    MQ: '消息队列',
    ObjectStorage: '对象存储 / 数据湖',
    Cloud: '云数据库 / 云服务',
    SaaS: 'SaaS 应用',
    Analytics: '分析 / 广告平台',
    DevOps: '开发运维',
    IoT: '物联网',
    Specialized: '专用数据库',
    'AI/ML': 'AI / ML 平台',
    Government: '政务 / 国产化'
};

// 大小写不敏感查找（DB 中 code 存大写，后端类型接口可能返回任意大小写）
const _typeIndex = Object.keys(DATASOURCE_TYPES).reduce((acc, code) => {
    acc[code.toLowerCase()] = DATASOURCE_TYPES[code];
    return acc;
}, {});

export const typeConfig = (code) => (code && _typeIndex[code.toLowerCase()]) || null;

export const connectionPreview = (code, values) => {
    const cfg = typeConfig(code);
    if (!cfg) return '';
    let uri = cfg.uriTemplate;
    if (!uri) return '';
    Object.entries(values || {}).forEach(([k, v]) => {
        if (
            k === 'password' ||
            k === 'secretKey' ||
            k === 'apiKey' ||
            k === 'apiToken' ||
            k === 'clientSecret' ||
            k === 'refreshToken' ||
            k === 'accountKey' ||
            k === 'sharedAccessKey' ||
            k === 'authToken' ||
            k === 'appPassword' ||
            k === 'credentialsJson' ||
            k === 'accessToken' ||
            k === 'integrationToken' ||
            k === 'developerToken'
        )
            return;
        uri = uri.replaceAll(`{${k}}`, v != null ? String(v) : '');
    });
    uri = uri.replace(/\{(username|password|apiKey|secretKey|apiToken|clientSecret|refreshToken|accountKey|sharedAccessKey|authToken|appPassword|credentialsJson|accessToken|integrationToken|developerToken)\}/g, '******');
    return uri;
};

// 数据源总数统计
export const DATASOURCE_COUNT = Object.keys(DATASOURCE_TYPES).length;

// ═══════════════════════════════════════════════════════════════
// Superset 风格：内置支持的核心数据源（新建向导第 1 步置顶展示）
// ═══════════════════════════════════════════════════════════════
export const SUPPORTED_TYPES = [
    { code: 'MYSQL', desc: '高性能 MySQL 连接器，支持 SSL 与连接池调优' },
    { code: 'POSTGRESQL', desc: '功能完整的 PostgreSQL 连接器，支持复杂查询' },
    { code: 'ORACLE', desc: '支持服务名 (Service Name) 的 Oracle 连接' },
    { code: 'SQLSERVER', desc: 'Microsoft SQL Server / Azure SQL 数据库' },
    { code: 'CLICKHOUSE', desc: '高性能列式 OLAP 分析数据库' },
    { code: 'DORIS', desc: 'Apache Doris MPP 分析型数据库' },
    { code: 'STARROCKS', desc: 'StarRocks 极速分析型数据库' },
    { code: 'MONGODB', desc: '文档型 NoSQL 数据库连接器' },
    { code: 'REDIS', desc: '内存键值缓存数据库' },
    { code: 'ELASTICSEARCH', desc: '分布式搜索与分析引擎' },
    { code: 'KAFKA', desc: '分布式流式消息队列' },
    { code: 'HIVE', desc: 'Apache Hive 数据仓库（Thrift 协议）' },
    { code: 'TRINO', desc: '分布式 SQL 查询引擎' },
    { code: 'SNOWFLAKE', desc: 'Snowflake 云数据仓库' },
    { code: 'BIGQUERY', desc: 'Google BigQuery 云数据仓库' },
    { code: 'REDSHIFT', desc: 'AWS Redshift 云数据仓库' },
    { code: 'DATABRICKS', desc: 'Databricks SQL 数据仓库' },
    { code: 'DMDB', desc: '信创：达梦 DM8 国产数据库' },
    { code: 'KINGBASE', desc: '信创：人大金仓 KingbaseES 国产数据库' },
    { code: 'EXCEL', desc: '读取 Excel 工作簿文件' },
    { code: 'CSV', desc: '读取 CSV 文本文件' },
    { code: 'RESTAPI', desc: 'RESTful HTTP 接口数据' }
];

// ═══════════════════════════════════════════════════════════════
// 每个数据源的初始化默认值（对标 Superset DatabaseModal）
// 选型后自动预填：连接名称 = 数据源名称、host = localhost、默认端口与库名
// ═══════════════════════════════════════════════════════════════
const FIELD_DEFAULTS = {
    MYSQL: { database: 'mysql' },
    MARIADB: { database: 'mysql' },
    TIDB: { database: 'test' },
    OCEANBASE: { database: 'test' },
    POLARDB: { database: 'mysql' },
    GREATSQL: { database: 'mysql' },
    SINGLESTORE: { database: 'memsql' },
    POSTGRESQL: { database: 'postgres' },
    OPENGAUSS: { database: 'postgres' },
    TIMESCALEDB: { database: 'postgres' },
    GREENPLUM: { database: 'postgres' },
    COCKROACHDB: { database: 'defaultdb' },
    ALLOYDB: { database: 'postgres' },
    MATERIALIZE: { database: 'materialize' },
    HOLOGRES: { database: 'postgres' },
    AURORA: { database: 'mysql' },
    CLOUD_SQL: { database: 'mysql' },
    ALIYUN_RDS: { database: 'mysql' },
    TENCENT_CDB: { database: 'mysql' },
    HUAWEI_RDS: { database: 'mysql' },
    BAIDU_BCH: { database: 'mysql' },
    ORACLE: { database: 'ORCL' },
    SHENSHI: { database: 'ORCL' },
    SQLSERVER: { database: 'master' },
    AZURE_SQL: { database: 'master' },
    AZURE_SYNAPSE: { database: 'master' },
    EZSQL: { database: 'master' },
    REDSHIFT: { database: 'dev' },
    SNOWFLAKE: { database: 'DEMO_DB' },
    CLICKHOUSE: { database: 'default' },
    HIVE: { database: 'default' },
    SPARKSQL: { database: 'default' },
    IMPALA: { database: 'default' },
    DRUID: { database: 'druid' },
    PINOT: { database: 'default' },
    KYLIN: { project: 'learn_kylin' },
    PRESTO: { catalog: 'hive' },
    TRINO: { catalog: 'hive' },
    MONGODB: { database: 'test' },
    DOCDB: { database: 'test' },
    COUCHBASE: { bucket: 'travel-sample' },
    NEO4J: { database: 'neo4j' },
    ARANGODB: { database: '_system' },
    REDIS: { database: '0' },
    VALKEY: { database: '0' },
    KEYDB: { database: '0' },
    CASSANDRA: { database: 'system' },
    SCYLLADB: { database: 'system' },
    AZURE_COSMOSDB: { database: 'test' },
    POSTGIS: { database: 'gis' },
    INFLUXDB: { database: 'mydb' }
};

/**
 * 按数据源类型初始化向导表单（Superset 风格）：
 * - 连接名称默认以数据源名称命名（如选择 MySQL → 连接名 "MySQL"）
 * - host 预填 localhost，端口预填该类型默认端口
 * - 库名/Schema/Catalog 等按类型预填常用默认值
 * @param {string} code 数据源类型编码（大小写不敏感）
 * @returns {Object|null} 初始表单值
 */
export function initFormValues(code) {
    const cfg = typeConfig(code);
    if (!cfg) return null;
    const form = { name: cfg.name };
    cfg.fields.forEach((f) => {
        if (f.default !== undefined) form[f.key] = f.default;
        else if (f.type === 'switch') form[f.key] = false;
        else if (f.type === 'number') form[f.key] = cfg.defaultPort != null ? String(cfg.defaultPort) : '';
        else form[f.key] = '';
    });
    const defaults = FIELD_DEFAULTS[cfg.code] || {};
    Object.entries(defaults).forEach(([k, v]) => {
        if (form[k] === '' || form[k] === undefined || form[k] == null) form[k] = v;
    });
    // 仅有 host 字段的类型才预填 localhost
    if ('host' in form && !form.host) form.host = 'localhost';
    return form;
}

/**
 * 数据源类型模糊搜索（按名称 / 编码，大小写不敏感）
 */
export function searchTypes(keyword) {
    const kw = String(keyword || '')
        .trim()
        .toLowerCase();
    if (!kw) return [];
    return Object.values(DATASOURCE_TYPES).filter((t) => t.name.toLowerCase().includes(kw) || t.code.toLowerCase().includes(kw));
}
