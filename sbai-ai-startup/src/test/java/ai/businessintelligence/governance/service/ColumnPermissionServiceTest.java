package ai.businessintelligence.governance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.businessintelligence.datasource.entity.QueryColumn;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.governance.dao.ColumnPermissionDao;
import ai.businessintelligence.governance.entity.ColumnPermission;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

class ColumnPermissionServiceTest {

    private ColumnPermissionService service;
    private ColumnPermissionDao dao;

    @BeforeEach
    void setUp() {
        service = new ColumnPermissionService();
        dao = Mockito.mock(ColumnPermissionDao.class);
        ReflectionTestUtils.setField(service, "columnPermissionDao", dao);
        var authorities = java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER"));
        var authentication = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(1L, null, authorities);
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private QueryResult sampleResult() {
        QueryResult r = new QueryResult(
            List.of(new QueryColumn("id", "id", "INT"),
                new QueryColumn("phone", "phone", "VARCHAR"),
                new QueryColumn("salary", "salary", "DECIMAL")),
            List.of(List.of(1, "13812345678", "10000"),
                List.of(2, "13900000000", "20000")),
            2, false, 0, "SELECT id, phone, salary FROM emp");
        return r;
    }

    private ColumnPermission rule(String effect, String maskType, String column) {
        ColumnPermission p = new ColumnPermission();
        p.setDataSourceId(1L);
        p.setRoleCode("ROLE_USER");
        p.setColumnName(column);
        p.setEffect(effect);
        p.setMaskType(maskType);
        p.setEnabled(1);
        return p;
    }

    @Test
    @DisplayName("DENY 列从结果集中剔除")
    void denyRemovesColumn() {
        Mockito.when(dao.findEnabledByDataSource(1L))
            .thenReturn(List.of(rule("DENY", null, "phone")));
        QueryResult out = service.applyToResult(sampleResult(), 1L);
        assertThat(out.getColumns()).hasSize(2);
        assertThat(out.getColumns().get(1).getName()).isEqualTo("salary");
        assertThat(out.getRows().get(0)).containsExactly(1, "10000");
    }

    @Test
    @DisplayName("MASK FULL 掩码列值")
    void maskFull() {
        Mockito.when(dao.findEnabledByDataSource(1L))
            .thenReturn(List.of(rule("MASK", "FULL", "phone")));
        QueryResult out = service.applyToResult(sampleResult(), 1L);
        assertThat(out.getColumns()).hasSize(3);
        assertThat(out.getRows().get(0).get(1)).isEqualTo("******");
        assertThat(out.getRows().get(1).get(1)).isEqualTo("******");
    }

    @Test
    @DisplayName("MASK PARTIAL 保留首尾字符")
    void maskPartial() {
        Mockito.when(dao.findEnabledByDataSource(1L))
            .thenReturn(List.of(rule("MASK", "PARTIAL", "phone")));
        QueryResult out = service.applyToResult(sampleResult(), 1L);
        assertThat(String.valueOf(out.getRows().get(0).get(1))).startsWith("1");
        assertThat(String.valueOf(out.getRows().get(0).get(1))).endsWith("8");
        assertThat(String.valueOf(out.getRows().get(0).get(1))).contains("*");
    }

    @Test
    @DisplayName("无规则时原样返回")
    void noRulesPassthrough() {
        Mockito.when(dao.findEnabledByDataSource(1L)).thenReturn(List.of());
        QueryResult in = sampleResult();
        QueryResult out = service.applyToResult(in, 1L);
        assertThat(out.getColumns()).hasSize(3);
        assertThat(out.getRows().get(0).get(1)).isEqualTo("13812345678");
    }

    @Test
    @DisplayName("校验：缺列名与非法 effect 抛错")
    void validateRejectsInvalid() {
        ColumnPermission bad = rule("DENY", null, null);
        assertThatThrownBy(() -> service.create(bad)).isInstanceOf(IllegalArgumentException.class);

        ColumnPermission badEffect = rule("DROP", null, "phone");
        assertThatThrownBy(() -> service.create(badEffect)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("规则匹配：角色不符不生效")
    void roleMismatchIgnored() {
        ColumnPermission deny = rule("DENY", null, "phone");
        deny.setRoleCode("ROLE_OTHER");
        Mockito.when(dao.findEnabledByDataSource(1L)).thenReturn(List.of(deny));
        QueryResult out = service.applyToResult(sampleResult(), 1L);
        assertThat(out.getColumns()).hasSize(3);
    }
}
