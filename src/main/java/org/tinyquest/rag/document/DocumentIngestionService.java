package org.tinyquest.rag.document;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.tinyquest.rag.chunking.SlidingWindowChunker;
import org.tinyquest.rag.chunking.TextChunk;
import org.tinyquest.rag.embedding.EmbeddingClient;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class DocumentIngestionService {

    private static final Logger log = LoggerFactory.getLogger(DocumentIngestionService.class);

    private final JdbcDocumentRepository repository;
    private final SlidingWindowChunker chunker;
    private final EmbeddingClient embeddingClient;

    public DocumentIngestionService(JdbcDocumentRepository repository,
                                    SlidingWindowChunker chunker,
                                    EmbeddingClient embeddingClient) {
        this.repository = repository;
        this.chunker = chunker;
        this.embeddingClient = embeddingClient;
    }

    public DocumentIngestionResult ingest(DocumentIngestionRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        validate(request);

        UUID documentId = UUID.randomUUID();
        DocumentMetadata metadata = new DocumentMetadata(
                documentId,
                request.title(),
                request.source(),
                request.docType(),
                request.version(),
                request.effectiveStartDate(),
                request.effectiveEndDate(),
                request.organization(),
                request.confidentiality(),
                request.summary(),
                Instant.EPOCH,
                Instant.EPOCH
        );
        DocumentMetadata persisted = repository.save(metadata);

        List<TextChunk> chunks = chunker.chunk(request.content());
        List<String> chunkContents = chunks.stream().map(TextChunk::content).toList();
        List<float[]> embeddings = embeddingClient.embed(chunkContents);
        if (embeddings.size() != chunks.size()) {
            throw new IllegalStateException("Embedding count " + embeddings.size() + " does not match chunk count " + chunks.size());
        }

        List<DocumentChunkRecord> chunkRecords = new ArrayList<>(chunks.size());
        for (int i = 0; i < chunks.size(); i++) {
            TextChunk chunk = chunks.get(i);
            float[] embedding = embeddings.get(i);
            Map<String, Object> metadataMap = buildChunkMetadata(request, chunk.index(), persisted.id());
            chunkRecords.add(new DocumentChunkRecord(UUID.randomUUID(), persisted.id(), chunk.index(),
                    chunk.content(), metadataMap, embedding));
        }
        repository.batchInsertChunks(chunkRecords);
        log.info("Ingested document {} with {} chunks", persisted.id(), chunkRecords.size());
        return new DocumentIngestionResult(persisted, chunkRecords.size());
    }

    private void validate(DocumentIngestionRequest request) {
        if (request.title() == null || request.title().isBlank()) {
            throw new IllegalArgumentException("title is required");
        }
        if (request.content() == null || request.content().isBlank()) {
            throw new IllegalArgumentException("content is required");
        }
    }

    private Map<String, Object> buildChunkMetadata(DocumentIngestionRequest request, int chunkIndex, UUID documentId) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("document_id", documentId.toString());
        metadata.put("chunk_index", chunkIndex);
        metadata.put("doc_type", request.docType());
        metadata.put("organization", request.organization());
        metadata.put("confidentiality", request.confidentiality());
        if (request.effectiveStartDate() != null) {
            metadata.put("effective_start_date", request.effectiveStartDate().toString());
        }
        if (request.effectiveEndDate() != null) {
            metadata.put("effective_end_date", request.effectiveEndDate().toString());
        }
        if (request.tags() != null && !request.tags().isEmpty()) {
            metadata.put("tags", request.tags());
        }
        return metadata;
    }

    public int getEmbeddingDimensions() {
        return embeddingClient.dimensions();
    }
}
