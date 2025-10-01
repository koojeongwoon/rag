package org.tinyquest.rag.qa;

import java.util.Map;
import java.util.UUID;

public record AnswerChunk(
        UUID chunkId,
        UUID documentId,
        String documentTitle,
        String content,
        Map<String, Object> metadata,
        double similarity,
        Double rerankScore
) {
}
