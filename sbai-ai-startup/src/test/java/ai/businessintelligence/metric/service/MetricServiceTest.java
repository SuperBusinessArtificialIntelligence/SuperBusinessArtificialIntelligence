package ai.businessintelligence.metric.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.metric.dao.MetricDao;
import ai.businessintelligence.metric.dao.MetricValueDao;
import ai.businessintelligence.metric.entity.MetricDefinition;
import ai.businessintelligence.metric.entity.MetricValue;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class MetricServiceTest {

    @Mock private MetricDao metricDao;
    @Mock private MetricValueDao metricValueDao;
    @InjectMocks private MetricService metricService;

    @Test
    @DisplayName("指标定义 CRUD 透传 DAO")
    void definitionCrudDelegates() {
        ReflectionTestUtils.setField(metricService, "metricDao", metricDao);
        MetricDefinition metric = new MetricDefinition();
        metric.setId(1L);
        metric.setCode("GMV");
        metric.setName("成交总额");

        when(metricDao.findAll()).thenReturn(List.of(metric));
        metricService.create(metric);
        metricService.update(metric);
        metricService.delete(1L);

        assertThat(metricService.list()).containsExactly(metric);
        verify(metricDao).insert(metric);
        verify(metricDao).update(metric);
        verify(metricDao).delete(1L);
    }

    @Test
    @DisplayName("指标值按指标 ID 透传查询")
    void valuesDelegate() {
        ReflectionTestUtils.setField(metricService, "metricDao", metricDao);
        ReflectionTestUtils.setField(metricService, "metricValueDao", metricValueDao);
        MetricValue value = new MetricValue();
        value.setMetricId(1L);
        value.setValue(new BigDecimal("100.00"));
        when(metricValueDao.findByMetricId(1L)).thenReturn(List.of(value));

        assertThat(metricService.getValues(1L)).containsExactly(value);
    }

    @Test
    @DisplayName("calculate 暂为占位：不抛异常")
    void calculateIsNoOp() {
        ReflectionTestUtils.setField(metricService, "metricDao", metricDao);
        metricService.calculate(1L);
    }
}
