package ai.businessintelligence.ai.entity;

import lombok.Data;

@Data
public class RagSearchResult {
    private Long chunkId;
    private Long documentId;
    private String documentName;
    private String content;
    private Double score;
}
