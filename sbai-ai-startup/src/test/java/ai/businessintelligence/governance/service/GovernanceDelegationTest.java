package ai.businessintelligence.governance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.governance.dao.LineageDao;
import ai.businessintelligence.governance.dao.MaskingDao;
import ai.businessintelligence.governance.dao.MaskingRuleDao;
import ai.businessintelligence.governance.entity.LineageEdge;
import ai.businessintelligence.governance.entity.MaskingRule;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class GovernanceDelegationTest {

    @Mock private MaskingDao maskingDao;
    @Mock private MaskingRuleDao maskingRuleDao;
    @Mock private LineageDao lineageDao;
    @InjectMocks private MaskingService maskingService;
    @InjectMocks private MaskingRuleService maskingRuleService;
    @InjectMocks private LineageService lineageService;

    @Test
    @DisplayName("脱敏：启用规则列表透传，applyMasking 暂为恒等透传")
    void maskingDelegates() {
        ReflectionTestUtils.setField(maskingService, "maskingDao", maskingDao);
        MaskingRule rule = new MaskingRule();
        rule.setName("手机号脱敏");
        when(maskingDao.findAllRules()).thenReturn(List.of(rule));

        assertThat(maskingService.listRules()).containsExactly(rule);
        assertThat(maskingService.applyMasking("13800001111", "phone")).isEqualTo("13800001111");
    }

    @Test
    @DisplayName("脱敏规则 CRUD 透传 DAO")
    void maskingRuleCrudDelegates() {
        ReflectionTestUtils.setField(maskingRuleService, "maskingRuleDao", maskingRuleDao);
        MaskingRule rule = new MaskingRule();
        rule.setId(3L);
        rule.setName("身份证脱敏");

        maskingRuleService.create(rule);
        maskingRuleService.update(rule);
        maskingRuleService.delete(3L);

        verify(maskingRuleDao).insert(rule);
        verify(maskingRuleDao).update(rule);
        verify(maskingRuleDao).delete(3L);
    }

    @Test
    @DisplayName("血缘：全量与按表查询透传 DAO")
    void lineageDelegates() {
        ReflectionTestUtils.setField(lineageService, "lineageDao", lineageDao);
        LineageEdge edge = new LineageEdge();
        edge.setSourceTableId(1L);
        edge.setTargetTableId(2L);
        when(lineageDao.findAll()).thenReturn(List.of(edge));
        when(lineageDao.findByTableId(1L)).thenReturn(List.of(edge));

        assertThat(lineageService.list()).containsExactly(edge);
        assertThat(lineageService.getLineage(1L)).containsExactly(edge);
        assertThat(lineageService.getUpstream(1L)).containsExactly(edge);
        assertThat(lineageService.getDownstream(1L)).containsExactly(edge);
    }
}
