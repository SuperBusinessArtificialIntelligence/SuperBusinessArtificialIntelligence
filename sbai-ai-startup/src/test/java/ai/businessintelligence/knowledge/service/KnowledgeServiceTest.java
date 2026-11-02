package ai.businessintelligence.knowledge.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.knowledge.dao.KnowledgeDocumentDao;
import ai.businessintelligence.knowledge.entity.KnowledgeDocument;
import ai.businessintelligence.knowledge.entity.SearchResult;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class KnowledgeServiceTest {

    @Mock private KnowledgeDocumentDao documentDao;
    @InjectMocks private KnowledgeService knowledgeService;

    @Test
    @DisplayName("上传文档：落库并回传实体")
    void uploadPersistsDocument() {
        ReflectionTestUtils.setField(knowledgeService, "documentDao", documentDao);
        KnowledgeDocument doc = new KnowledgeDocument();
        doc.setName("产品手册.pdf");
        doc.setType("pdf");
        doc.setCreatedBy("admin");

        KnowledgeDocument saved = knowledgeService.upload(doc);

        assertThat(saved).isSameAs(doc);
        verify(documentDao).insert(doc);
    }

    @Test
    @DisplayName("文档列表：list 与 listDocuments 均透传 DAO")
    void listsDelegateToDao() {
        ReflectionTestUtils.setField(knowledgeService, "documentDao", documentDao);
        KnowledgeDocument doc = new KnowledgeDocument();
        doc.setId(1L);
        when(documentDao.findAll()).thenReturn(List.of(doc));

        assertThat(knowledgeService.list()).containsExactly(doc);
        assertThat(knowledgeService.listDocuments()).containsExactly(doc);
    }

    @Test
    @DisplayName("删除文档委托 DAO 软删除")
    void deleteDelegates() {
        knowledgeService.delete(5L);
        verify(documentDao).delete(5L);
    }

    @Test
    @DisplayName("检索暂为空实现：返回空列表而非 null")
    void searchReturnsEmptyList() {
        List<SearchResult> results = knowledgeService.search("报销流程");
        assertThat(results).isNotNull().isEmpty();
    }

    @Test
    @DisplayName("设置读写为占位：不抛异常")
    void settingsAreNoOps() {
        assertThat(knowledgeService.getSettings()).isNotNull();
        knowledgeService.updateSettings(new Object());
        knowledgeService.reindex(1L);
    }
}
