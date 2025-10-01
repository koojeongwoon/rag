package org.tinyquest.rag.embedding;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

@Component
public class RemoteEmbeddingClient implements EmbeddingClient {

    private static final Logger log = LoggerFactory.getLogger(RemoteEmbeddingClient.class);

    private final RestClient restClient;
    private final int dimensions;

    public RemoteEmbeddingClient(
            RestClient.Builder restClientBuilder,
            @Value("${rag.embedding.base-url}") String baseUrl,
            @Value("${rag.embedding.username:}") String username,
            @Value("${rag.embedding.password:}") String password,
            @Value("${rag.embedding.dimensions:1024}") int dimensions
    ) {
        RestClient.Builder builder = restClientBuilder
                .baseUrl(Objects.requireNonNull(baseUrl, "baseUrl must not be null"));

        if (username != null && !username.isBlank()) {
            builder = builder.defaultHeaders(headers -> headers.setBasicAuth(username, password));
        }

        // 인터셉터 정의
        ClientHttpRequestInterceptor logging = (request, body, execution) -> {
            log.debug(">>> {} {}", request.getMethod(), request.getURI());
            log.debug(">>> Headers: {}", request.getHeaders());
            log.debug(">>> Body: {}", body == null ? "null" : new String(body, StandardCharsets.UTF_8));

            var response = execution.execute(request, body);
            var respBody = StreamUtils.copyToString(response.getBody(), StandardCharsets.UTF_8);

            log.debug("<<< Status: {}", response.getStatusCode());
            log.debug("<<< Headers: {}", response.getHeaders());
            log.debug("<<< Body: {}", respBody);

            return response;
        };

        this.restClient = builder
                .requestFactory(new BufferingClientHttpRequestFactory(new SimpleClientHttpRequestFactory()))
                .requestInterceptor(logging)
                .build();

        this.dimensions = dimensions;
    }

    @Override
    public List<float[]> embed(List<String> texts) {
        if (texts == null || texts.isEmpty()) {
            return List.of();
        }

        EmbedRequest request = new EmbedRequest("BAAI/bge-m3", texts);
        EmbedResponse response = restClient.post()
                .uri("/v1/embeddings")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(EmbedResponse.class);

        if (response == null || response.data() == null) {
            throw new IllegalStateException("Embedding service returned no embeddings");
        }

        return response.data().stream()
                .map(ed -> toVector(ed.embedding()))
                .toList();
    }

    private float[] toVector(List<Double> values) {
        if (values.size() != dimensions) {
            log.warn("Received embedding size {} but expected {}", values.size(), dimensions);
        }
        float[] vector = new float[values.size()];
        for (int i = 0; i < values.size(); i++) {
            vector[i] = values.get(i).floatValue();
        }
        return vector;
    }

    @Override
    public int dimensions() {
        return dimensions;
    }

    private record EmbedRequest(String model, Object input) {}

    private record EmbedResponse(List<EmbeddingData> data, String model) {}

    private record EmbeddingData(List<Double> embedding, int index) {}
}
