package ai.businessintelligence.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

class AiInvestigateServiceTest {

    @Test
    @DisplayName("缺少 question 抛错")
    void requiresQuestion() {
        AiInvestigateService service = new AiInvestigateService(nullProvider(), nullProvider());
        assertThatThrownBy(() -> service.investigate(1L, "  ", null))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("无下游服务时返回带错误步骤的调查报告")
    void investigateWithoutDownstream() {
        AiInvestigateService service = new AiInvestigateService(nullProvider(), nullProvider());
        Map<String, Object> report = service.investigate(1L, "上月销售额为什么下降", 4);
        assertThat(report.get("question")).isEqualTo("上月销售额为什么下降");
        assertThat(report.get("mode")).isEqualTo("agentic-investigate-v1");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> steps = (List<Map<String, Object>>) report.get("steps");
        assertThat(steps).hasSize(4);
        assertThat(steps.get(0).get("name")).isEqualTo("understand");
        assertThat(steps.get(3).get("name")).isEqualTo("conclude");
        assertThat(String.valueOf(report.get("conclusion"))).contains("未能完成");
    }

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> nullProvider() {
        return (ObjectProvider<T>) java.lang.reflect.Proxy.newProxyInstance(
            AiInvestigateServiceTest.class.getClassLoader(),
            new Class<?>[]{ObjectProvider.class},
            (proxy, method, args) -> {
                if ("getIfAvailable".equals(method.getName())) {
                    return null;
                }
                if ("getObject".equals(method.getName())) {
                    return null;
                }
                return null;
            });
    }
}
