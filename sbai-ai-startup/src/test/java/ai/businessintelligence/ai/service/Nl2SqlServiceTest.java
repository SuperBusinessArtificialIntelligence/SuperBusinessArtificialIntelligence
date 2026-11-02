package ai.businessintelligence.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import ai.businessintelligence.ai.entity.Nl2SqlResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class Nl2SqlServiceTest {

    private final Nl2SqlService nl2SqlService = new Nl2SqlService();

    @Test
    @DisplayName("execute 返回非空 SQL 并在说明中回显问题")
    void executeReturnsSqlAndExplanation() {
        Nl2SqlResult result = nl2SqlService.execute(1L, "上季度华东区销售额");

        assertThat(result.getSql()).isEqualTo("SELECT * FROM sample_table");
        assertThat(result.getExplanation()).contains("上季度华东区销售额");
    }
}
