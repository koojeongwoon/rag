package org.tinyquest.rag.qa;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.tinyquest.rag.retrieval.RetrievalFilter;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AnswerRequest(
        String question,
        @JsonProperty("top_k") Integer topK,
        @JsonProperty("rerank_top_n") Integer rerankTopN,
        RetrievalFilter filters
) {
}
