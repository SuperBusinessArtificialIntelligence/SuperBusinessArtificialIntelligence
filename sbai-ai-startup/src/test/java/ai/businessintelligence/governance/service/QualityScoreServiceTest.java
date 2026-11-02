package ai.businessintelligence.governance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.governance.dao.QualityDao;
import ai.businessintelligence.governance.entity.QualityScore;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class QualityScoreServiceTest {

    @Mock private QualityDao qualityDao;
    @InjectMocks private QualityScoreService qualityScoreService;

    @Test
    @DisplayName("计算评分：默认满分并落库")
    void calculateScoreDefaultsToHundred() {
        ReflectionTestUtils.setField(qualityScoreService, "qualityDao", qualityDao);
        when(qualityDao.insertScore(any(QualityScore.class))).thenReturn(1);

        QualityScore score = qualityScoreService.calculateScore("datasource", 5L);

        assertThat(score.getSourceType()).isEqualTo("datasource");
        assertThat(score.getSourceId()).isEqualTo(5L);
        assertThat(score.getScore()).isEqualTo(100.0);
        assertThat(score.getCheckedAt()).isNotNull();
        verify(qualityDao).insertScore(score);
    }

    @Test
    @DisplayName("记分卡透传最近一次评分")
    void getScorecardDelegates() {
        ReflectionTestUtils.setField(qualityScoreService, "qualityDao", qualityDao);
        QualityScore latest = new QualityScore();
        latest.setScore(88.5);
        when(qualityDao.findLatestScore("datasource", 1L)).thenReturn(latest);

        assertThat(qualityScoreService.getScorecard("datasource", 1L)).isSameAs(latest);
    }

    @Test
    @DisplayName("告警列表透传低于阈值的评分")
    void getAlertsDelegates() {
        ReflectionTestUtils.setField(qualityScoreService, "qualityDao", qualityDao);
        QualityScore alert = new QualityScore();
        alert.setScore(42.0);
        when(qualityDao.findAlertScores(60.0)).thenReturn(List.of(alert));

        assertThat(qualityScoreService.getAlerts()).containsExactly(alert);
        verify(qualityDao).findAlertScores(60.0);
    }

    @Test
    @DisplayName("趋势：无历史时返回空列表而非 null")
    void getTrendEmptyWhenNoScore() {
        ReflectionTestUtils.setField(qualityScoreService, "qualityDao", qualityDao);
        when(qualityDao.findLatestScore("etl", 9L)).thenReturn(null);

        assertThat(qualityScoreService.getTrend("etl", 9L)).isEmpty();
    }

    @Test
    @DisplayName("趋势：有历史时返回单条快照")
    void getTrendReturnsSnapshot() {
        ReflectionTestUtils.setField(qualityScoreService, "qualityDao", qualityDao);
        QualityScore latest = new QualityScore();
        when(qualityDao.findLatestScore(eq("etl"), eq(9L))).thenReturn(latest);

        assertThat(qualityScoreService.getTrend("etl", 9L)).containsExactly(latest);
    }
}
