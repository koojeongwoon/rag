package org.tinyquest.rag.retrieval;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;
import org.tinyquest.rag.document.JdbcDocumentRepository;
import org.tinyquest.rag.embedding.EmbeddingClient;
import org.tinyquest.rag.reranker.RerankerClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class RetrievalService {

    private static final Logger log = LoggerFactory.getLogger(RetrievalService.class);

    private final JdbcDocumentRepository repository;
    private final EmbeddingClient embeddingClient;
    private final RerankerClient rerankerClient;
    private final int defaultTopK;
    private final int defaultRerankTopN;

    public RetrievalService(JdbcDocumentRepository repository,
                           EmbeddingClient embeddingClient,
                           @Nullable RerankerClient rerankerClient,
                           @Value("${rag.retrieval.top-k-default:10}") int defaultTopK,
                           @Value("${rag.retrieval.rerank-top-n-default:5}") int defaultRerankTopN) {
        this.repository = repository;
        this.embeddingClient = embeddingClient;
        this.rerankerClient = rerankerClient;
        this.defaultTopK = defaultTopK;
        this.defaultRerankTopN = defaultRerankTopN;
    }

    public List<RetrievedChunk> search(RetrievalRequest request) {
        Objects.requireNonNull(request, "request");
        if (request.query() == null || request.query().isBlank()) {
            throw new IllegalArgumentException("query is required");
        }
        int topK = request.topK() != null && request.topK() > 0 ? request.topK() : defaultTopK;
        List<float[]> queryEmbedding = embeddingClient.embed(List.of(request.query()));
        if (queryEmbedding.isEmpty()) {
            throw new IllegalStateException("Embedding service returned empty vector for query");
        }
        float[] embedding = queryEmbedding.get(0);
        List<RetrievedChunk> initial = repository.search(embedding, request.filters(), topK);

        int rerankTopN = request.rerankTopN() != null && request.rerankTopN() > 0
                ? Math.min(request.rerankTopN(), topK)
                : Math.min(defaultRerankTopN, topK);

        if (rerankerClient == null || rerankTopN <= 0 || initial.isEmpty()) {
            return initial.stream().limit(rerankTopN > 0 ? rerankTopN : initial.size()).toList();
        }

        try {
            List<RerankerClient.RerankerDocument> documents = initial.stream()
                    .map(chunk -> new RerankerClient.RerankerDocument(chunk.chunkId().toString(), chunk.content()))
                    .toList();
            List<RerankerClient.RerankerResult> results = rerankerClient.rerank(request.query(), documents, rerankTopN);
            if (results == null || results.isEmpty()) {
                return initial.stream().limit(rerankTopN).toList();
            }

            Map<UUID, RetrievedChunk> chunkById = new LinkedHashMap<>();
            for (RetrievedChunk chunk : initial) {
                chunkById.put(chunk.chunkId(), chunk);
            }

            List<RetrievedChunk> reranked = new ArrayList<>();
            for (RerankerClient.RerankerResult result : results) {
                try {
                    UUID chunkId = UUID.fromString(result.id());
                    RetrievedChunk chunk = chunkById.get(chunkId);
                    if (chunk != null) {
                        reranked.add(chunk.withRerankScore(result.score()));
                    }
                } catch (IllegalArgumentException ex) {
                    log.warn("Invalid chunk UUID returned from reranker: {}", result.id());
                }
            }

            if (reranked.size() < rerankTopN) {
                for (RetrievedChunk chunk : initial) {
                    if (reranked.size() >= rerankTopN) {
                        break;
                    }
                    if (reranked.stream().noneMatch(existing -> existing.chunkId().equals(chunk.chunkId()))) {
                        reranked.add(chunk);
                    }
                }
            }

            return reranked;
        } catch (Exception ex) {
            log.warn("Reranker failed, falling back to vector similarity ordering", ex);
            return initial.stream().limit(rerankTopN).toList();
        }
    }
}
