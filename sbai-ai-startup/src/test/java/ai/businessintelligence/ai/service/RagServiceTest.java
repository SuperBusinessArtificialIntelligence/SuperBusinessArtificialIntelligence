package ai.businessintelligence.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import ai.businessintelligence.ai.entity.RagSearchResult;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RagServiceTest {

    private final RagService ragService = new RagService();

    @Test
    @DisplayName("search 无知识库时返回空列表而非 null")
    void searchReturnsEmptyList() {
        List<RagSearchResult> results = ragService.search(1L, "退款流程");
        assertThat(results).isNotNull().isEmpty();
    }

    @Test
    @DisplayName("answer 回显问题以便前端展示来源问题")
    void answerEchoesQuestion() {
        assertThat(ragService.answer(1L, "如何审批报销")).isEqualTo("RAG answer for: 如何审批报销");
    }
}
