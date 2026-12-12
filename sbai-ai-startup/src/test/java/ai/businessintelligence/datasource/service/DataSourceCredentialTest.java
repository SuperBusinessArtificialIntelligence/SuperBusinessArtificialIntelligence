package ai.businessintelligence.datasource.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import ai.businessintelligence.datasource.dao.DataSourceDao;
import ai.businessintelligence.datasource.dao.DataSourceTypeDao;
import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import ai.businessintelligence.datasource.entity.DataSourceType;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.datasource.support.CredentialCipher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

/**
 * 连接凭据加密端到端：落库加密 → 用时解密 → 出参掩码 → 掩码哨兵保真。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DataSourceCredentialTest {

    private static final String JDBC_URL = "jdbc:h2:mem:sbaicred;DB_CLOSE_DELAY=-1";
    private static final String KEY = "cred-test-key";

    @Mock private DataSourceDao dataSourceDao;
    @Mock private DataSourceTypeDao dataSourceTypeDao;
    private DataSourceService service;
    private CredentialCipher cipher;

    @BeforeEach
    void setUp() throws Exception {
        service = new DataSourceService();
        ReflectionTestUtils.setField(service, "dataSourceDao", dataSourceDao);
        ReflectionTestUtils.setField(service, "dataSourceTypeDao", dataSourceTypeDao);
        cipher = new CredentialCipher();
        ReflectionTestUtils.setField(cipher, "keyMaterial", KEY);
        cipher.init();
        ReflectionTestUtils.setField(service, "credentialCipher", cipher);

        DataSourceType h2 = new DataSourceType();
        h2.setCode("H2");
        h2.setUrlTemplate(JDBC_URL);
        when(dataSourceTypeDao.findByCode("H2")).thenReturn(h2);

        try (Connection connection = DriverManager.getConnection(JDBC_URL, "sa", "s3cret");
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS demo (id INT PRIMARY KEY)");
            statement.execute("DELETE FROM demo");
            statement.execute("INSERT INTO demo VALUES (1)");
        }
    }

    @AfterEach
    void tearDown() {
        service.evictAll();
    }

    @Test
    @DisplayName("创建数据源：password 落库前加密，响应中掩码且无密文回显")
    void createEncryptsAndMasks() {
        DataSourceConfig request = config("{\"host\":\"h\",\"password\":\"s3cret\",\"username\":\"sa\"}");
        when(dataSourceDao.insert(any())).thenReturn(5L);

        DataSourceConfig returned = service.create(request);
        ArgumentCaptor<DataSourceConfig> captor = ArgumentCaptor.forClass(DataSourceConfig.class);
        verify(dataSourceDao).insert(captor.capture());

        String stored = captor.getValue().getConnConfigJson();
        assertThat(stored).contains("enc:v1:").doesNotContain("s3cret");

        assertThat(returned.getConnConfigJson()).contains("******");
        assertThat(returned.getConnConfigJson()).doesNotContain("enc:v1:").doesNotContain("s3cret");
        assertThat(returned.getConnConfigJson()).contains("\"host\":\"h\"");
    }

    @Test
    @DisplayName("查询：库里密文在构建连接池时被解密（解密失败会显式报错，成功即证明链路可用）")
    void queryDecryptsStoredCiphertext() {
        String encrypted = cipher.encryptConfigJson("{\"username\":\"sa\",\"password\":\"s3cret\"}");
        DataSourceConfig stored = config(encrypted);
        stored.setId(1L);
        when(dataSourceDao.findById(1L)).thenReturn(stored);

        SqlExecuteRequest req = new SqlExecuteRequest();
        req.setDataSourceId(1L);
        req.setSql("SELECT id FROM demo ORDER BY id");

        QueryResult result = service.query(req);
        assertThat(result.getRows()).hasSize(1);
    }

    @Test
    @DisplayName("详情出参：密文被掩码，不泄露 enc:v1 或明文")
    void getMasksSecrets() {
        String encrypted = cipher.encryptConfigJson("{\"password\":\"s3cret\",\"apiKey\":\"ak\"}");
        DataSourceConfig stored = config(encrypted);
        stored.setId(1L);
        when(dataSourceDao.findById(1L)).thenReturn(stored);

        DataSourceConfig returned = service.get(1L);

        assertThat(returned.getConnConfigJson()).contains("******");
        assertThat(returned.getConnConfigJson()).doesNotContain("enc:v1:").doesNotContain("s3cret").doesNotContain("ak");
    }

    @Test
    @DisplayName("编辑回传掩码 ******：哨兵字段保留库里密文，不被覆盖为占位符")
    void updatePreservesMaskedSecrets() {
        String storedEncrypted = cipher.encryptConfigJson("{\"password\":\"s3cret\"}");
        DataSourceConfig existing = config(storedEncrypted);
        existing.setId(1L);
        when(dataSourceDao.findById(1L)).thenReturn(existing);

        DataSourceConfig incoming = config("{\"password\":\"******\",\"description\":\"updated\"}");
        incoming.setId(1L);
        service.update(incoming);

        ArgumentCaptor<DataSourceConfig> captor = ArgumentCaptor.forClass(DataSourceConfig.class);
        verify(dataSourceDao).update(captor.capture());
        String saved = captor.getValue().getConnConfigJson();

        // 哨兵字段保留库里密文（描述字段并入），未重复加密、未变明文/掩码
        assertThat(saved).contains("enc:v1:").contains("\"description\":\"updated\"");
        assertThat(saved).doesNotContain("******").doesNotContain("s3cret");
    }

    @Test
    @DisplayName("编辑回传新密码：新明文被加密落库")
    void updateEncryptsNewSecret() {
        String storedEncrypted = cipher.encryptConfigJson("{\"password\":\"old\"}");
        DataSourceConfig existing = config(storedEncrypted);
        existing.setId(1L);
        when(dataSourceDao.findById(1L)).thenReturn(existing);

        DataSourceConfig incoming = config("{\"password\":\"new-secret\"}");
        incoming.setId(1L);
        DataSourceConfig returned = service.update(incoming);

        ArgumentCaptor<DataSourceConfig> captor = ArgumentCaptor.forClass(DataSourceConfig.class);
        verify(dataSourceDao).update(captor.capture());
        String saved = captor.getValue().getConnConfigJson();

        assertThat(saved).doesNotContain("new-secret").contains("enc:v1:");
        assertThat(returned.getConnConfigJson()).contains("******");
    }

    private DataSourceConfig config(String connConfigJson) {
        DataSourceConfig ds = new DataSourceConfig();
        ds.setId(1L);
        ds.setName("test-h2");
        ds.setTypeCode("H2");
        ds.setConnConfigJson(connConfigJson);
        return ds;
    }
}
