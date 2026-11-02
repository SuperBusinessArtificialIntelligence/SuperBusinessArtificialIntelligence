package ai.businessintelligence.governance.service;

import ai.businessintelligence.governance.entity.MaskingRule;
import ai.businessintelligence.governance.dao.MaskingDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class MaskingService {
    @Autowired private MaskingDao maskingDao;
    public List<MaskingRule> listRules() { return maskingDao.findAllRules(); }
    public String applyMasking(String data, String dataType) { return data; }
}
