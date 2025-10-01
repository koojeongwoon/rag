package org.tinyquest.rag.embedding;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.AbstractEmbeddingModel;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.embedding.EmbeddingResponseMetadata;
import org.springframework.ai.embedding.EmbeddingResultMetadata;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Adapter that exposes {@link EmbeddingClient} as a Spring AI {@link EmbeddingModel}.
 */
@Component
@Primary
public class RemoteEmbeddingModel extends AbstractEmbeddingModel {

    private final EmbeddingClient embeddingClient;

    public RemoteEmbeddingModel(EmbeddingClient embeddingClient) {
        this.embeddingClient = Objects.requireNonNull(embeddingClient, "embeddingClient must not be null");
        this.embeddingDimensions.set(this.embeddingClient.dimensions());
    }

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        List<String> inputs = request.getInstructions();
        if (inputs == null || inputs.isEmpty()) {
            return new EmbeddingResponse(Collections.emptyList(), new EmbeddingResponseMetadata());
        }

        List<float[]> vectors = embeddingClient.embed(inputs);
        if (vectors.size() != inputs.size()) {
            throw new IllegalStateException("Embedding service returned " + vectors.size() + " vectors for " + inputs.size() + " inputs");
        }

        List<Embedding> embeddings = new ArrayList<>(vectors.size());
        for (int i = 0; i < vectors.size(); i++) {
            embeddings.add(new Embedding(vectors.get(i), i, EmbeddingResultMetadata.EMPTY));
        }
        return new EmbeddingResponse(embeddings, new EmbeddingResponseMetadata());
    }

    @Override
    public float[] embed(Document document) {
        Objects.requireNonNull(document, "document must not be null");
        String text = document.getFormattedContent();
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Document content must not be blank");
        }
        List<float[]> result = embeddingClient.embed(List.of(text));
        if (result.isEmpty()) {
            throw new IllegalStateException("Embedding service returned no vector for document");
        }
        return result.get(0);
    }

    @Override
    public int dimensions() {
        return embeddingClient.dimensions();
    }
}
