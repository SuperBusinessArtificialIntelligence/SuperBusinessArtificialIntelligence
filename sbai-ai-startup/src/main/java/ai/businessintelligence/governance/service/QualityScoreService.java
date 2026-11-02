package ai.businessintelligence.governance.service;

import ai.businessintelligence.governance.entity.QualityScore;
import ai.businessintelligence.governance.dao.QualityDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class QualityScoreService {
    @Autowired private QualityDao qualityDao;
    public QualityScore calculateScore(String sourceType, Long sourceId) { QualityScore score = new QualityScore(); score.setSourceType(sourceType); score.setSourceId(sourceId); score.setScore(100.0); score.setCheckedAt(java.time.LocalDateTime.now()); qualityDao.insertScore(score); return score; }
    public QualityScore getScorecard(String sourceType, Long sourceId) { return qualityDao.findLatestScore(sourceType, sourceId); }
    public List<QualityScore> getAlerts() { return qualityDao.findAlertScores(60.0); }
    public List<QualityScore> getTrend(String sourceType, Long sourceId) { return qualityDao.findLatestScore(sourceType, sourceId) != null ? java.util.Arrays.asList(qualityDao.findLatestScore(sourceType, sourceId)) : java.util.Collections.emptyList(); }
}
