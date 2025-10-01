package org.tinyquest.rag.retrieval;

import java.util.Map;
import java.util.UUID;

public record RetrievedChunk(
        UUID chunkId,
        UUID documentId,
        String documentTitle,
        String content,
        Map<String, Object> metadata,
        double similarity,
        Double rerankScore
) {

    public RetrievedChunk withRerankScore(double rerankScore) {
        return new RetrievedChunk(chunkId, documentId, documentTitle, content, metadata, similarity, rerankScore);
    }
}
