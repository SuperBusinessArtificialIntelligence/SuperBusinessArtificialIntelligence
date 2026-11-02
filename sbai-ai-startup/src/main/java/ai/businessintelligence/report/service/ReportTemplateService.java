package ai.businessintelligence.report.service;

import ai.businessintelligence.report.entity.ReportTemplate;
import ai.businessintelligence.report.dao.ReportTemplateDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ReportTemplateService {
    @Autowired private ReportTemplateDao reportTemplateDao;
    public List<ReportTemplate> list(String category, String search) { return reportTemplateDao.findAll(); }
    public ReportTemplate create(ReportTemplate t) { reportTemplateDao.insert(t); return t; }
    public void delete(Long id) { reportTemplateDao.delete(id); }
}
