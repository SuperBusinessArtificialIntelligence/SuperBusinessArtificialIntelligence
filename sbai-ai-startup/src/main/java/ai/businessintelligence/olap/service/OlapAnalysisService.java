package ai.businessintelligence.olap.service;

import ai.businessintelligence.common.SecurityUtils;
import ai.businessintelligence.olap.dao.OlapAnalysisDao;
import ai.businessintelligence.olap.entity.OlapAnalysis;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class OlapAnalysisService {

    @Autowired private OlapAnalysisDao analysisDao;

    public List<OlapAnalysis> list() {
        return analysisDao.findAll();
    }

    public OlapAnalysis get(Long id) {
        OlapAnalysis analysis = analysisDao.findById(id);
        if (analysis == null) {
            throw new IllegalArgumentException("分析不存在：" + id);
        }
        return analysis;
    }

    public OlapAnalysis create(OlapAnalysis request) {
        validate(request);
        if (SecurityUtils.isAuthenticated()) {
            request.setCreatedBy(String.valueOf(SecurityUtils.getCurrentUserId()));
        }
        Long id = analysisDao.insert(request);
        request.setId(id);
        return request;
    }

    public OlapAnalysis update(Long id, OlapAnalysis request) {
        OlapAnalysis existing = get(id);
        if (request.getName() != null) existing.setName(request.getName());
        if (request.getCubeId() != null) existing.setCubeId(request.getCubeId());
        if (request.getQueryConfigJson() != null) existing.setQueryConfigJson(request.getQueryConfigJson());
        if (request.getDescription() != null) existing.setDescription(request.getDescription());
        if (request.getShared() != null) existing.setShared(request.getShared());
        if (SecurityUtils.isAuthenticated()) {
            existing.setUpdatedBy(String.valueOf(SecurityUtils.getCurrentUserId()));
        }
        validate(existing);
        analysisDao.update(existing);
        return get(id);
    }

    public void delete(Long id) {
        get(id);
        analysisDao.softDelete(id);
    }

    private void validate(OlapAnalysis analysis) {
        if (analysis == null || !StringUtils.hasText(analysis.getName())) {
            throw new IllegalArgumentException("分析名称不能为空");
        }
        if (analysis.getCubeId() == null) {
            throw new IllegalArgumentException("缺少 cubeId");
        }
    }
}
