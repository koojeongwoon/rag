package org.tinyquest.rag.document;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Immutable representation of a document's high-level metadata stored in the {@code documents} table.
 */
public record DocumentMetadata(
        UUID id,
        String title,
        String source,
        String docType,
        String version,
        LocalDate effectiveStartDate,
        LocalDate effectiveEndDate,
        String organization,
        String confidentiality,
        String summary,
        Instant createdAt,
        Instant updatedAt
) {
    public DocumentMetadata withTimestamps(Instant createdAt, Instant updatedAt) {
        return new DocumentMetadata(id, title, source, docType, version, effectiveStartDate,
                effectiveEndDate, organization, confidentiality, summary, createdAt, updatedAt);
    }
}
