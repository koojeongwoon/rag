package org.tinyquest.rag.reranker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Objects;

@Component
public class RemoteRerankerClient implements RerankerClient {

    private static final Logger log = LoggerFactory.getLogger(RemoteRerankerClient.class);

    private final RestClient restClient;
    private final boolean enabled;

    public RemoteRerankerClient(
            RestClient.Builder restClientBuilder,
            @Value("${rag.reranker.base-url:}") @Nullable String baseUrl,
            @Value("${rag.reranker.enabled:true}") boolean enabled,
            @Value("${rag.reranker.username:}") String username,
            @Value("${rag.reranker.password:}") String password
    ) {
        this.enabled = enabled && baseUrl != null && !baseUrl.isBlank();
        if (this.enabled) {
            RestClient.Builder builder = restClientBuilder.baseUrl(baseUrl);
            if (username != null && !username.isBlank()) {
                builder = builder.defaultHeaders(headers -> headers.setBasicAuth(username, password));
            }
            this.restClient = builder.build();
            log.info("Initialized RemoteRerankerClient with baseUrl={}", baseUrl);
        } else {
            this.restClient = null;
            log.warn("RemoteRerankerClient is disabled");
        }
    }

    @Override
    public List<RerankerResult> rerank(String query, List<RerankerDocument> documents, int topN) {
        if (!enabled || restClient == null) {
            return List.of();
        }
        Objects.requireNonNull(query, "query must not be null");
        if (documents == null || documents.isEmpty()) {
            return List.of();
        }

        RerankRequest request = new RerankRequest(query, documents, topN);
        RerankResponse response = restClient.post()
                .uri("/rerank")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(RerankResponse.class);

        if (response == null || response.results() == null) {
            return List.of();
        }
        return response.results().stream()
                .map(result -> new RerankerResult(result.id(), result.score()))
                .toList();
    }

    private record RerankRequest(String query, List<RerankerDocument> documents, int top_n) {
    }

    private record ResultPayload(String id, double score) {
    }

    private record RerankResponse(List<ResultPayload> results) {
    }
}
