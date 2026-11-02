package ai.businessintelligence.ai.service;

import ai.businessintelligence.ai.entity.RagSearchResult;
import org.springframework.stereotype.Service;
import java.util.Collections;
import java.util.List;

@Service
public class RagService {
    public List<RagSearchResult> search(Long dataSourceId, String query) { return Collections.emptyList(); }
    public String answer(Long dataSourceId, String question) { return "RAG answer for: " + question; }
}
