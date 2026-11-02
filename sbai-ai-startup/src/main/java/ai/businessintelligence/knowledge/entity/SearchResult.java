package ai.businessintelligence.knowledge.entity;

import lombok.Data;

@Data
public class SearchResult {
    private Long chunkId;
    private Long documentId;
    private String documentName;
    private String content;
    private Double score;
}
