package org.tinyquest.rag.document;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DocumentIngestionRequest(
        String title,
        String source,
        @JsonProperty("doc_type") String docType,
        String version,
        @JsonProperty("effective_start_date") LocalDate effectiveStartDate,
        @JsonProperty("effective_end_date") LocalDate effectiveEndDate,
        String organization,
        String confidentiality,
        String summary,
        String content,
        Map<String, Object> tags
) {
}
