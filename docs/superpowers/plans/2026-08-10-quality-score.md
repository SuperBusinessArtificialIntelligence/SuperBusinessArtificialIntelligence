# Quality Score Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add data quality score calculation, scorecard, trend tracking, and alert endpoints to the SBAI governance module.

**Architecture:** Extend existing QualityService/QualityDao/QualityController with a new QualityScoreService that aggregates rule results into weighted scores. New QualityScore entity maps to t_governance_quality_score table. Frontend adds ring chart + trend line + alert panel to Quality.vue.

**Tech Stack:** Spring Boot 3.3.5, Java 21, JdbcTemplate, Vue 3 + PrimeVue + ECharts

## Global Constraints

- Spring Boot 3.3.5 + Java 21
- Constructor injection, JdbcTemplate, RowMapper
- No comments in code
- Follow existing code patterns (DataSourceContextHolder, DruidConfig.MASTER)
- Test command: `mvn -q test -Dtest=QualityScoreServiceTest`

---

## File Structure

| File | Action | Purpose |
|------|--------|---------|
| `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/entity/QualityScore.java` | Create | Score entity |
| `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/dao/QualityDaoInterface.java` | Modify | Add score methods |
| `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/dao/QualityDao.java` | Modify | Implement score methods |
| `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/service/QualityScoreService.java` | Create | Score calculation engine |
| `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/controller/QualityController.java` | Modify | Add 3 endpoints |
| `sbai-ai-startup/src/test/java/ai/businessintelligence/governance/service/QualityScoreServiceTest.java` | Create | Unit tests |
| `sbai-vue-startup/src/api/governance.js` | Modify | Add 3 API calls |
| `sbai-vue-startup/src/views/governance/Quality.vue` | Modify | Scorecard + alerts UI |

---

### Task 1: QualityScore Entity

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/entity/QualityScore.java`

**Interfaces:**
- Produces: `QualityScore` used by QualityScoreService and QualityDao

- [ ] **Step 1: Write QualityScore entity**

```java
package ai.businessintelligence.governance.entity;

import java.time.LocalDateTime;

public class QualityScore {
    private Long id;
    private Long tenantId;
    private String sourceType;
    private Long sourceId;
    private Double score;
    private Integer ruleCount;
    private Integer passCount;
    private LocalDateTime checkedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public Long getSourceId() { return sourceId; }
    public void setSourceId(Long sourceId) { this.sourceId = sourceId; }
    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }
    public Integer getRuleCount() { return ruleCount; }
    public void setRuleCount(Integer ruleCount) { this.ruleCount = ruleCount; }
    public Integer getPassCount() { return passCount; }
    public void setPassCount(Integer passCount) { this.passCount = passCount; }
    public LocalDateTime getCheckedAt() { return checkedAt; }
    public void setCheckedAt(LocalDateTime checkedAt) { this.checkedAt = checkedAt; }
}
```

- [ ] **Step 2: Verify compilation**

Run: `mvn -q compile -pl sbai-ai-startup`
Expected: BUILD SUCCESS

- [ ] **Step 3: Commit**

```bash
git add sbai-ai-startup/src/main/java/ai/businessintelligence/governance/entity/QualityScore.java
git commit -m "feat(governance): add QualityScore entity"
```

---

### Task 2: QualityDao Extension

**Files:**
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/dao/QualityDaoInterface.java:8-17`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/dao/QualityDao.java:19-197`

**Interfaces:**
- Consumes: `QualityScore` entity from Task 1
- Produces: 5 new methods on QualityDaoInterface

- [ ] **Step 1: Add methods to QualityDaoInterface**

Add after the existing `findRecentResults` method (line 16):

```java
    long insertScore(QualityScore score);
    QualityScore findLatestScore(Long tenantId, String sourceType, Long sourceId);
    List<QualityScore> findScoresByTenant(Long tenantId, String sourceType);
    List<QualityScore> findScoreTrend(Long tenantId, String sourceType, Long sourceId, int days);
    List<QualityScore> findAlertScores(Long tenantId, Double threshold);
```

Add import at top:

```java
import ai.businessintelligence.governance.entity.QualityScore;
```

- [ ] **Step 2: Add RowMapper and methods to QualityDao**

Add `scoreRowMapper` field after `resultRowMapper` (line 63):

```java
    private final RowMapper<QualityScore> scoreRowMapper = (rs, rowNum) -> {
        QualityScore s = new QualityScore();
        s.setId(rs.getLong("id"));
        s.setTenantId(rs.getLong("tenant_id"));
        s.setSourceType(rs.getString("source_type"));
        s.setSourceId(rs.getLong("source_id"));
        s.setScore(rs.getDouble("score"));
        s.setRuleCount(rs.getInt("rule_count"));
        s.setPassCount(rs.getInt("pass_count"));
        s.setCheckedAt(rs.getTimestamp("checked_at") != null ? rs.getTimestamp("checked_at").toLocalDateTime() : null);
        return s;
    };
```

Add 5 methods before the closing `}` of the class:

```java
    public long insertScore(QualityScore score) {
        DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
        try {
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO t_governance_quality_score (tenant_id, source_type, source_id, score, rule_count, pass_count, checked_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS);
                ps.setLong(1, score.getTenantId());
                ps.setString(2, score.getSourceType());
                ps.setLong(3, score.getSourceId());
                ps.setDouble(4, score.getScore());
                ps.setInt(5, score.getRuleCount());
                ps.setInt(6, score.getPassCount());
                ps.setTimestamp(7, score.getCheckedAt() != null ? Timestamp.valueOf(score.getCheckedAt()) : null);
                return ps;
            }, keyHolder);
            return keyHolder.getKey().longValue();
        } finally {
            DataSourceContextHolder.clear();
        }
    }

    public QualityScore findLatestScore(Long tenantId, String sourceType, Long sourceId) {
        DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
        try {
            List<QualityScore> list = jdbcTemplate.query(
                    "SELECT * FROM t_governance_quality_score WHERE tenant_id = ? AND source_type = ? AND source_id = ? ORDER BY checked_at DESC LIMIT 1",
                    scoreRowMapper, tenantId, sourceType, sourceId);
            return list.isEmpty() ? null : list.get(0);
        } finally {
            DataSourceContextHolder.clear();
        }
    }

    public List<QualityScore> findScoresByTenant(Long tenantId, String sourceType) {
        DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
        try {
            return jdbcTemplate.query(
                    "SELECT * FROM t_governance_quality_score WHERE tenant_id = ? AND source_type = ? ORDER BY score ASC",
                    scoreRowMapper, tenantId, sourceType);
        } finally {
            DataSourceContextHolder.clear();
        }
    }

    public List<QualityScore> findScoreTrend(Long tenantId, String sourceType, Long sourceId, int days) {
        DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
        try {
            return jdbcTemplate.query(
                    "SELECT * FROM t_governance_quality_score WHERE tenant_id = ? AND source_type = ? AND source_id = ? AND checked_at >= DATE_SUB(NOW(), INTERVAL ? DAY) ORDER BY checked_at ASC",
                    scoreRowMapper, tenantId, sourceType, sourceId, days);
        } finally {
            DataSourceContextHolder.clear();
        }
    }

    public List<QualityScore> findAlertScores(Long tenantId, Double threshold) {
        DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
        try {
            return jdbcTemplate.query(
                    "SELECT * FROM t_governance_quality_score WHERE tenant_id = ? AND score < ? ORDER BY score ASC",
                    scoreRowMapper, tenantId, threshold);
        } finally {
            DataSourceContextHolder.clear();
        }
    }
```

- [ ] **Step 3: Verify compilation**

Run: `mvn -q compile -pl sbai-ai-startup`
Expected: BUILD SUCCESS

- [ ] **Step 4: Commit**

```bash
git add sbai-ai-startup/src/main/java/ai/businessintelligence/governance/dao/QualityDaoInterface.java sbai-ai-startup/src/main/java/ai/businessintelligence/governance/dao/QualityDao.java
git commit -m "feat(governance): add score CRUD methods to QualityDao"
```

---

### Task 3: QualityScoreService

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/service/QualityScoreService.java`

**Interfaces:**
- Consumes: QualityDaoInterface (with new score methods), QualityRule, QualityResult
- Produces: calculateScore, getScorecard, getTrend, getAlerts

- [ ] **Step 1: Write QualityScoreService**

```java
package ai.businessintelligence.governance.service;

import ai.businessintelligence.governance.dao.QualityDaoInterface;
import ai.businessintelligence.governance.entity.QualityResult;
import ai.businessintelligence.governance.entity.QualityRule;
import ai.businessintelligence.governance.entity.QualityScore;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class QualityScoreService {

    private static final Map<String, Double> SEVERITY_WEIGHT = Map.of(
            "CRITICAL", 1.0,
            "HIGH", 0.8,
            "MEDIUM", 0.5,
            "LOW", 0.2
    );

    private static final double DEFAULT_ALERT_THRESHOLD = 80.0;

    private final QualityDaoInterface qualityDao;

    public QualityScoreService(QualityDaoInterface qualityDao) {
        this.qualityDao = qualityDao;
    }

    public QualityScore calculateScore(Long tenantId, String sourceType, Long sourceId) {
        List<QualityRule> rules = qualityDao.findAllRules(tenantId);
        List<QualityRule> matched = rules.stream()
                .filter(r -> matchesSource(r, sourceType, sourceId))
                .toList();

        if (matched.isEmpty()) {
            return buildDefaultScore(tenantId, sourceType, sourceId);
        }

        double weightedSum = 0.0;
        double totalWeight = 0.0;
        int passCount = 0;

        for (QualityRule rule : matched) {
            List<QualityResult> results = qualityDao.findResultsByRuleId(rule.getId(), 1);
            if (results.isEmpty()) continue;

            QualityResult latest = results.get(0);
            double passRate = latest.getPassRate() != null ? latest.getPassRate() : 0.0;
            double weight = SEVERITY_WEIGHT.getOrDefault(rule.getSeverity() != null ? rule.getSeverity().toUpperCase() : "MEDIUM", 0.5);

            weightedSum += (passRate * weight);
            totalWeight += weight;

            if ("pass".equals(latest.getStatus())) {
                passCount++;
            }
        }

        double score = totalWeight > 0 ? weightedSum / totalWeight : 0.0;

        QualityScore qualityScore = new QualityScore();
        qualityScore.setTenantId(tenantId);
        qualityScore.setSourceType(sourceType);
        qualityScore.setSourceId(sourceId);
        qualityScore.setScore(Math.round(score * 100.0) / 100.0);
        qualityScore.setRuleCount(matched.size());
        qualityScore.setPassCount(passCount);
        qualityScore.setCheckedAt(LocalDateTime.now());

        long id = qualityDao.insertScore(qualityScore);
        qualityScore.setId(id);
        return qualityScore;
    }

    public List<QualityScore> getScorecard(Long tenantId, String sourceType) {
        return qualityDao.findScoresByTenant(tenantId, sourceType);
    }

    public List<QualityScore> getTrend(Long tenantId, String sourceType, Long sourceId, int days) {
        return qualityDao.findScoreTrend(tenantId, sourceType, sourceId, days);
    }

    public List<QualityScore> getAlerts(Long tenantId) {
        return qualityDao.findAlertScores(tenantId, DEFAULT_ALERT_THRESHOLD);
    }

    private boolean matchesSource(QualityRule rule, String sourceType, Long sourceId) {
        return switch (sourceType) {
            case "table" -> rule.getTargetTableId() != null && rule.getTargetTableId().equals(sourceId);
            case "column" -> rule.getTargetColumn() != null && rule.getTargetTableId() != null && rule.getTargetTableId().equals(sourceId);
            case "datasource" -> rule.getTargetTableId() != null;
            default -> false;
        };
    }

    private QualityScore buildDefaultScore(Long tenantId, String sourceType, Long sourceId) {
        QualityScore s = new QualityScore();
        s.setTenantId(tenantId);
        s.setSourceType(sourceType);
        s.setSourceId(sourceId);
        s.setScore(0.0);
        s.setRuleCount(0);
        s.setPassCount(0);
        s.setCheckedAt(LocalDateTime.now());
        return s;
    }
}
```

- [ ] **Step 2: Verify compilation**

Run: `mvn -q compile -pl sbai-ai-startup`
Expected: BUILD SUCCESS

- [ ] **Step 3: Commit**

```bash
git add sbai-ai-startup/src/main/java/ai/businessintelligence/governance/service/QualityScoreService.java
git commit -m "feat(governance): add QualityScoreService with weighted scoring"
```

---

### Task 4: QualityController Extension

**Files:**
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/governance/controller/QualityController.java:14-63`

**Interfaces:**
- Consumes: QualityScoreService from Task 3
- Produces: 3 new endpoints (scorecard, trend, alerts)

- [ ] **Step 1: Add QualityScoreService to controller**

Add import and field. After the existing `qualityService` field (line 17), add:

```java
    private final QualityScoreService qualityScoreService;
```

Update constructor:

```java
    public QualityController(QualityService qualityService, QualityScoreService qualityScoreService) {
        this.qualityService = qualityService;
        this.qualityScoreService = qualityScoreService;
    }
```

Add import:

```java
import ai.businessintelligence.governance.service.QualityScoreService;
import ai.businessintelligence.governance.entity.QualityScore;
```

- [ ] **Step 2: Add 3 new endpoints**

Add before the closing `}` of the class:

```java
    @GetMapping("/scorecard")
    public ApiResponse<List<QualityScore>> getScorecard(
            @RequestParam(defaultValue = "table") String sourceType) {
        Long userId = ai.businessintelligence.common.SecurityUtils.getCurrentUserId();
        return ApiResponse.success(qualityScoreService.getScorecard(userId, sourceType));
    }

    @GetMapping("/trend")
    public ApiResponse<List<QualityScore>> getTrend(
            @RequestParam String sourceType,
            @RequestParam Long sourceId,
            @RequestParam(defaultValue = "30") int days) {
        Long userId = ai.businessintelligence.common.SecurityUtils.getCurrentUserId();
        return ApiResponse.success(qualityScoreService.getTrend(userId, sourceType, sourceId, days));
    }

    @GetMapping("/alerts")
    public ApiResponse<List<QualityScore>> getAlerts() {
        Long userId = ai.businessintelligence.common.SecurityUtils.getCurrentUserId();
        return ApiResponse.success(qualityScoreService.getAlerts(userId));
    }
```

- [ ] **Step 3: Verify compilation**

Run: `mvn -q compile -pl sbai-ai-startup`
Expected: BUILD SUCCESS

- [ ] **Step 4: Commit**

```bash
git add sbai-ai-startup/src/main/java/ai/businessintelligence/governance/controller/QualityController.java
git commit -m "feat(governance): add scorecard, trend, alerts endpoints"
```

---

### Task 5: Unit Tests for QualityScoreService

**Files:**
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/governance/service/QualityScoreServiceTest.java`

**Interfaces:**
- Consumes: QualityScoreService, QualityDaoInterface (fake)

- [ ] **Step 1: Write QualityScoreServiceTest**

```java
package ai.businessintelligence.governance.service;

import ai.businessintelligence.governance.dao.QualityDaoInterface;
import ai.businessintelligence.governance.entity.QualityResult;
import ai.businessintelligence.governance.entity.QualityRule;
import ai.businessintelligence.governance.entity.QualityScore;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class QualityScoreServiceTest {

    private static class FakeQualityDao implements QualityDaoInterface {
        List<QualityRule> rules = new ArrayList<>();
        List<QualityResult> results = new ArrayList<>();
        List<QualityScore> scores = new ArrayList<>();
        long nextScoreId = 1L;

        @Override public List<QualityRule> findAllRules(Long tenantId) { return rules; }
        @Override public QualityRule findRuleById(Long id) { return null; }
        @Override public long insertRule(QualityRule rule) { return 0; }
        @Override public void updateRule(QualityRule rule) {}
        @Override public void deleteRule(Long id) {}
        @Override public long insertResult(QualityResult result) { return 0; }
        @Override public List<QualityResult> findResultsByRuleId(Long ruleId, int limit) { return results; }
        @Override public List<QualityResult> findRecentResults(Long tenantId, int limit) { return results; }
        @Override public long insertScore(QualityScore score) { score.setId(nextScoreId++); scores.add(score); return score.getId(); }
        @Override public QualityScore findLatestScore(Long tenantId, String sourceType, Long sourceId) { return scores.isEmpty() ? null : scores.get(scores.size() - 1); }
        @Override public List<QualityScore> findScoresByTenant(Long tenantId, String sourceType) { return scores; }
        @Override public List<QualityScore> findScoreTrend(Long tenantId, String sourceType, Long sourceId, int days) { return scores; }
        @Override public List<QualityScore> findAlertScores(Long tenantId, Double threshold) { return scores.stream().filter(s -> s.getScore() < threshold).toList(); }
    }

    private QualityRule buildRule(Long id, Long targetTableId, String targetColumn, String severity) {
        QualityRule r = new QualityRule();
        r.setId(id);
        r.setTenantId(1L);
        r.setTargetTableId(targetTableId);
        r.setTargetColumn(targetColumn);
        r.setSeverity(severity);
        return r;
    }

    private QualityResult buildResult(double passRate, String status) {
        QualityResult r = new QualityResult();
        r.setPassRate(passRate);
        r.setStatus(status);
        r.setCheckedAt(LocalDateTime.now());
        return r;
    }

    @Test
    void calculateScoreWeightedAverage() {
        FakeQualityDao dao = new FakeQualityDao();
        QualityRule rule1 = buildRule(1L, 10L, "email", "CRITICAL");
        QualityRule rule2 = buildRule(2L, 10L, "name", "LOW");
        dao.rules.add(rule1);
        dao.rules.add(rule2);
        dao.results.add(buildResult(90.0, "pass"));
        dao.results.add(buildResult(100.0, "pass"));

        QualityScoreService svc = new QualityScoreService(dao);
        QualityScore score = svc.calculateScore(1L, "table", 10L);

        assertNotNull(score);
        assertEquals(1L, score.getTenantId());
        assertEquals("table", score.getSourceType());
        assertEquals(10L, score.getSourceId());
        assertEquals(2, score.getRuleCount());
        assertEquals(2, score.getPassCount());
        assertTrue(score.getScore() > 0);
        // CRITICAL=1.0 * 90 + LOW=0.2 * 100 = 110 / 1.2 = 91.67
        assertEquals(91.67, score.getScore(), 0.1);
    }

    @Test
    void calculateScoreNoRulesReturnsDefault() {
        FakeQualityDao dao = new FakeQualityDao();

        QualityScoreService svc = new QualityScoreService(dao);
        QualityScore score = svc.calculateScore(1L, "table", 99L);

        assertNotNull(score);
        assertEquals(0.0, score.getScore());
        assertEquals(0, score.getRuleCount());
        assertEquals(0, score.getPassCount());
    }

    @Test
    void calculateScoreOnlyMatchesRelevantSource() {
        FakeQualityDao dao = new FakeQualityDao();
        QualityRule rule1 = buildRule(1L, 10L, "email", "HIGH");
        QualityRule rule2 = buildRule(2L, 20L, "name", "MEDIUM");
        dao.rules.add(rule1);
        dao.rules.add(rule2);
        dao.results.add(buildResult(80.0, "fail"));

        QualityScoreService svc = new QualityScoreService(dao);
        QualityScore score = svc.calculateScore(1L, "table", 10L);

        assertEquals(1, score.getRuleCount());
    }

    @Test
    void getScorecardReturnsScores() {
        FakeQualityDao dao = new FakeQualityDao();
        QualityScore s1 = new QualityScore();
        s1.setScore(95.0);
        s1.setSourceType("table");
        QualityScore s2 = new QualityScore();
        s2.setScore(72.0);
        s2.setSourceType("table");
        dao.scores.add(s1);
        dao.scores.add(s2);

        QualityScoreService svc = new QualityScoreService(dao);
        List<QualityScore> result = svc.getScorecard(1L, "table");

        assertEquals(2, result.size());
    }

    @Test
    void getAlertsFiltersLowScores() {
        FakeQualityDao dao = new FakeQualityDao();
        QualityScore low = new QualityScore();
        low.setScore(65.0);
        QualityScore high = new QualityScore();
        high.setScore(95.0);
        dao.scores.add(low);
        dao.scores.add(high);

        QualityScoreService svc = new QualityScoreService(dao);
        List<QualityScore> alerts = svc.getAlerts(1L);

        assertEquals(1, alerts.size());
        assertEquals(65.0, alerts.get(0).getScore());
    }

    @Test
    void getTrendReturnsOrderedScores() {
        FakeQualityDao dao = new FakeQualityDao();
        QualityScore s1 = new QualityScore();
        s1.setCheckedAt(LocalDateTime.now().minusDays(5));
        QualityScore s2 = new QualityScore();
        s2.setCheckedAt(LocalDateTime.now());
        dao.scores.add(s1);
        dao.scores.add(s2);

        QualityScoreService svc = new QualityScoreService(dao);
        List<QualityScore> trend = svc.getTrend(1L, "table", 10L, 30);

        assertEquals(2, trend.size());
    }

    @Test
    void calculateScoreWithNullSeverityUsesMedium() {
        FakeQualityDao dao = new FakeQualityDao();
        QualityRule rule = buildRule(1L, 10L, "col", null);
        dao.rules.add(rule);
        dao.results.add(buildResult(85.0, "pass"));

        QualityScoreService svc = new QualityScoreService(dao);
        QualityScore score = svc.calculateScore(1L, "table", 10L);

        assertEquals(85.0, score.getScore(), 0.1);
    }
}
```

- [ ] **Step 2: Run tests**

Run: `mvn -q test -Dtest=QualityScoreServiceTest -pl sbai-ai-startup`
Expected: 7 tests pass, 0 failures

- [ ] **Step 3: Commit**

```bash
git add sbai-ai-startup/src/test/java/ai/businessintelligence/governance/service/QualityScoreServiceTest.java
git commit -m "test(governance): add QualityScoreService unit tests"
```

---

### Task 6: Frontend API Extension

**Files:**
- Modify: `sbai-vue-startup/src/api/governance.js:49`

**Interfaces:**
- Consumes: 3 backend endpoints from Task 4
- Produces: 3 exported functions for Vue components

- [ ] **Step 1: Add API functions**

Add at the end of governance.js:

```javascript
export function getQualityScorecard(sourceType = 'table') {
    return request.get('/governance/quality/scorecard', { params: { sourceType } });
}

export function getQualityTrend(sourceType, sourceId, days = 30) {
    return request.get('/governance/quality/trend', { params: { sourceType, sourceId, days } });
}

export function getQualityAlerts() {
    return request.get('/governance/quality/alerts');
}
```

- [ ] **Step 2: Commit**

```bash
git add sbai-vue-startup/src/api/governance.js
git commit -m "feat(frontend): add quality score API functions"
```

---

### Task 7: Frontend Quality.vue Enhancement

**Files:**
- Modify: `sbai-vue-startup/src/views/governance/Quality.vue:1-181`

**Interfaces:**
- Consumes: getQualityScorecard, getQualityTrend, getQualityAlerts from Task 6

- [ ] **Step 1: Update script section**

Add imports after existing imports:

```javascript
import { getQualityScorecard, getQualityTrend, getQualityAlerts } from '@/api/governance';
```

Add reactive state after `runningAll`:

```javascript
const scorecard = ref([]);
const scoreTrend = ref({ labels: [], datasets: [] });
const qualityAlerts = ref([]);
const selectedSourceType = ref('table');
const sourceTypes = ['datasource', 'table', 'column'];
```

Add data loading functions before `onMounted`:

```javascript
async function loadScorecard() {
    try {
        const res = await getQualityScorecard(selectedSourceType.value);
        scorecard.value = res.data || [];
    } catch (e) {
        console.error('Failed to load scorecard:', e);
    }
}

async function loadAlerts() {
    try {
        const res = await getQualityAlerts();
        qualityAlerts.value = res.data || [];
    } catch (e) {
        console.error('Failed to load alerts:', e);
    }
}

async function loadTrend(sourceId) {
    try {
        const res = await getQualityTrend(selectedSourceType.value, sourceId, 30);
        const data = res.data || [];
        scoreTrend.value = {
            labels: data.map(d => d.checkedAt ? new Date(d.checkedAt).toLocaleDateString() : ''),
            datasets: [{ label: 'Score', data: data.map(d => d.score), fill: false, borderColor: '#22c55e', tension: 0.4 }]
        };
    } catch (e) {
        console.error('Failed to load trend:', e);
    }
}
```

Update `onMounted` to also load scorecard and alerts:

```javascript
onMounted(async () => {
    loading.value = true;
    try {
        const res = await listQualityRules();
        qualityRules.value = res.data || [];
    } catch (e) {
        console.error('Failed to load quality rules:', e);
    } finally {
        loading.value = false;
    }
    loadScorecard();
    loadAlerts();
});
```

- [ ] **Step 2: Update template - add scorecard tab and alerts panel**

Replace the `<TabView>` section (lines 113-151) with:

```vue
<TabView v-model:activeIndex="activeTab">
    <TabPanel :header="t('gov.tabQuality')">
        <div class="grid grid-cols-12 gap-6">
            <div class="col-span-12 lg:col-span-7">
                <div class="flex flex-wrap gap-2 mb-4">
                    <Button :label="t('gov.newRule')" icon="pi pi-plus" severity="primary" size="small" @click="showNewRuleDialog = true" />
                    <Button :label="t('gov.runAllChecks')" icon="pi pi-play" severity="secondary" outlined size="small" :loading="runningAll" @click="handleRunAllChecks" />
                </div>
                <DataTable :value="qualityRules" paginator :rows="5">
                    <Column field="ruleCode" :header="t('gov.ruleCode')" headerClass="whitespace-nowrap" style="min-width: 100px">
                        <template #body="{ data }">
                            <span class="font-medium">{{ data.ruleCode }}</span>
                        </template>
                    </Column>
                    <Column field="table" :header="t('gov.table')" headerClass="whitespace-nowrap" style="min-width: 150px" />
                    <Column field="type" :header="t('gov.type')" headerClass="whitespace-nowrap" style="min-width: 90px">
                        <template #body="{ data }">
                            <Tag :value="data.type" :severity="ruleTypeSeverity[data.type]" />
                        </template>
                    </Column>
                    <Column field="threshold" :header="t('gov.threshold')" headerClass="whitespace-nowrap" style="min-width: 110px" />
                    <Column field="status" :header="t('gov.status')" headerClass="whitespace-nowrap" style="min-width: 80px">
                        <template #body="{ data }">
                            <Tag :value="data.status" :severity="data.status === 'Active' ? 'success' : 'secondary'" />
                        </template>
                    </Column>
                    <Column field="result" :header="t('gov.result')" headerClass="whitespace-nowrap" style="min-width: 80px">
                        <template #body="{ data }">
                            <Tag :value="data.result" :severity="data.result === 'Pass' ? 'success' : data.result === 'Fail' ? 'danger' : 'secondary'" />
                        </template>
                    </Column>
                </DataTable>
            </div>
            <div class="col-span-12 lg:col-span-5">
                <Chart type="line" :data="qualityChartData" :options="qualityChartOptions" class="h-64" />
            </div>
        </div>
    </TabPanel>
    <TabPanel header="Quality Scorecard">
        <div class="grid grid-cols-12 gap-4 mb-4">
            <div class="col-span-12 sm:col-span-4">
                <label class="text-surface-500 dark:text-surface-400 text-sm block mb-1">Source Type</label>
                <Dropdown v-model="selectedSourceType" :options="sourceTypes" class="w-full" @change="loadScorecard" />
            </div>
        </div>
        <div class="grid grid-cols-12 gap-4 mb-6">
            <div v-for="item in scorecard" :key="item.id" class="col-span-12 sm:col-span-6 lg:col-span-4">
                <div class="p-4 rounded-lg border border-surface-200 dark:border-surface-700">
                    <div class="flex items-center justify-between mb-2">
                        <span class="text-sm text-surface-600 dark:text-surface-300">Source #{{ item.sourceId }}</span>
                        <Tag :value="item.sourceType" severity="info" />
                    </div>
                    <div class="text-3xl font-bold mb-1" :class="item.score >= 80 ? 'text-green-500' : item.score >= 60 ? 'text-yellow-500' : 'text-red-500'">
                        {{ item.score }}%
                    </div>
                    <div class="text-xs text-surface-500">{{ item.passCount }}/{{ item.ruleCount }} rules passed</div>
                </div>
            </div>
            <div v-if="scorecard.length === 0" class="col-span-12 text-center text-surface-400 py-8">
                No quality scores available. Run checks first.
            </div>
        </div>
        <div class="card" v-if="scoreTrend.labels.length > 0">
            <div class="text-lg font-medium mb-3">Score Trend (30 days)</div>
            <Chart type="line" :data="scoreTrend" :options="{ responsive: true, maintainAspectRatio: false, plugins: { legend: { position: 'bottom' } }, scales: { y: { beginAtZero: false, min: 0, max: 100 } } }" class="h-64" />
        </div>
    </TabPanel>
    <TabPanel header="Quality Alerts">
        <DataTable :value="qualityAlerts" paginator :rows="5" v-if="qualityAlerts.length > 0">
            <Column field="sourceType" header="Source Type" />
            <Column field="sourceId" header="Source ID" />
            <Column field="score" header="Score">
                <template #body="{ data }">
                    <Tag :value="data.score + '%'" :severity="data.score >= 80 ? 'success' : data.score >= 60 ? 'warn' : 'danger'" />
                </template>
            </Column>
            <Column field="ruleCount" header="Rules" />
            <Column field="passCount" header="Passed" />
            <Column field="checkedAt" header="Checked At">
                <template #body="{ data }">
                    {{ data.checkedAt ? new Date(data.checkedAt).toLocaleString() : '' }}
                </template>
            </Column>
        </DataTable>
        <div v-else class="text-center text-surface-400 py-8">
            No quality alerts. All scores are above threshold.
        </div>
    </TabPanel>
</TabView>
```

- [ ] **Step 3: Verify frontend builds**

Run: `cd sbai-vue-startup && npm run build 2>&1 | tail -5`
Expected: Build succeeds with no errors

- [ ] **Step 4: Commit**

```bash
git add sbai-vue-startup/src/views/governance/Quality.vue
git commit -m "feat(frontend): add quality scorecard and alerts to Quality.vue"
```

---

### Task 8: Final Verification

**Files:** All files from Tasks 1-7

- [ ] **Step 1: Run full test suite**

Run: `mvn -q test -Dtest=QualityScoreServiceTest -pl sbai-ai-startup`
Expected: 7 tests pass, 0 failures

- [ ] **Step 2: Run lint/typecheck if available**

Run: `mvn -q compile -pl sbai-ai-startup`
Expected: BUILD SUCCESS

- [ ] **Step 3: Write report**

Write findings to `.superpowers/sdd/quality-score-report.md`
