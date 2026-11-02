package ai.businessintelligence.ai.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.util.ReflectionTestUtils.setField;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LlmClientFactoryTest {

    private final MockLlmClient mockClient = new MockLlmClient();
    private final LlmClientFactory factory = new LlmClientFactory();

    @BeforeEach
    void setUp() {
        setField(factory, "clients", List.of(mockClient));
    }

    @Test
    @DisplayName("按类型名模糊匹配客户端（mock → MockLlmClient）")
    void resolvesClientBySimpleName() {
        assertThat(factory.getClient("mock")).isSameAs(mockClient);
        assertThat(factory.getClient("MOCK")).isSameAs(mockClient);
    }

    @Test
    @DisplayName("无法匹配时回退到首个已注册客户端")
    void fallsBackToFirstClient() {
        assertThat(factory.getClient("unknown-provider")).isSameAs(mockClient);
    }

    @Test
    @DisplayName("MockLlmClient.chat 回显提示词，chatWithSystem 返回固定应答")
    void mockClientContract() {
        assertThat(mockClient.chat("你好")).isEqualTo("Mock LLM response to: 你好");
        assertThat(mockClient.chatWithSystem("system", "user")).isEqualTo("Mock LLM response");
    }
}
