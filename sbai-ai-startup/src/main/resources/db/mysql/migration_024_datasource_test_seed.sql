-- migration_024_datasource_test_seed.sql
-- 以每个数据源类型名称命名，为全部数据源类型初始化一条测试数据源（对标 Superset 示例数据库）。
-- 幂等：按 name 去重，重复执行不会产生重复数据；存量库与新库均可执行。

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
