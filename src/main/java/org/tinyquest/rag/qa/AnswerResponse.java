package org.tinyquest.rag.qa;

import java.util.List;

public record AnswerResponse(
        String question,
        String answer,
        List<AnswerChunk> contexts
) {
}
