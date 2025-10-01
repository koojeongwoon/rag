package org.tinyquest.rag.reranker;

import java.util.List;

public interface RerankerClient {

    List<RerankerResult> rerank(String query, List<RerankerDocument> documents, int topN);

    record RerankerDocument(String id, String text) {
    }

    record RerankerResult(String id, double score) {
    }
}
