package org.tinyquest.rag.document;

import java.util.Map;
import java.util.UUID;

/**
 * Represents a single chunk of a document including the embedding vector payload.
 */
public record DocumentChunkRecord(
        UUID id,
        UUID documentId,
        int chunkIndex,
        String content,
        Map<String, Object> metadata,
        float[] embedding
) {
}
