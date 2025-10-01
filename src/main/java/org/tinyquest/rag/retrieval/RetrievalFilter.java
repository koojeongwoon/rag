package org.tinyquest.rag.retrieval;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RetrievalFilter(
        @JsonProperty("doc_type") String docType,
        String organization,
        @JsonProperty("confidentiality") String confidentiality,
        @JsonProperty("effective_on") LocalDate effectiveOn
) {
}
