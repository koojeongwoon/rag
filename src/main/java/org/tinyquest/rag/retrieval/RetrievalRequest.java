package org.tinyquest.rag.retrieval;

import com.fasterxml.jackson.annotation.JsonProperty;

public record RetrievalRequest(
        String query,
        @JsonProperty("top_k") Integer topK,
        @JsonProperty("filters") RetrievalFilter filters,
        @JsonProperty("rerank_top_n") Integer rerankTopN
) {
}
