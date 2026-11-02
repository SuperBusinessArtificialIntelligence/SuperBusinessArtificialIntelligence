package ai.businessintelligence.governance.service;

import ai.businessintelligence.governance.entity.MaskingRule;
import ai.businessintelligence.governance.dao.MaskingRuleDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class MaskingRuleService {
    @Autowired private MaskingRuleDao maskingRuleDao;
    public List<MaskingRule> list() { return maskingRuleDao.findAll(); }
    public MaskingRule create(MaskingRule r) { maskingRuleDao.insert(r); return r; }
    public MaskingRule update(MaskingRule r) { maskingRuleDao.update(r); return r; }
    public void delete(Long id) { maskingRuleDao.delete(id); }
}
