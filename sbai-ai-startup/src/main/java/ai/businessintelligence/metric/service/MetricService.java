package ai.businessintelligence.metric.service;

import ai.businessintelligence.metric.entity.MetricDefinition;
import ai.businessintelligence.metric.entity.MetricValue;
import ai.businessintelligence.metric.dao.MetricValueDao;
import ai.businessintelligence.metric.dao.MetricDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class MetricService {
    @Autowired private MetricDao metricDao;
    @Autowired private MetricValueDao metricValueDao;
    public List<MetricDefinition> list() { return metricDao.findAll(); }
    public MetricDefinition get(Long id) { return metricDao.findById(id); }
    public MetricDefinition create(MetricDefinition m) { metricDao.insert(m); return m; }
    public MetricDefinition update(MetricDefinition m) { metricDao.update(m); return m; }
    public void delete(Long id) { metricDao.delete(id); }
    public void calculate(Long id) {}
    public List<MetricValue> getValues(Long metricId) { return metricValueDao.findByMetricId(metricId); }
}
