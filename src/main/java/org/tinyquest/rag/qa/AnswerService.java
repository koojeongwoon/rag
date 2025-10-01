package org.tinyquest.rag.qa;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.tinyquest.rag.retrieval.RetrievalRequest;
import org.tinyquest.rag.retrieval.RetrievalService;
import org.tinyquest.rag.retrieval.RetrievedChunk;

import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

@Service
public class AnswerService {

    private final RetrievalService retrievalService;
    private final String systemPrompt;

    public AnswerService(RetrievalService retrievalService,
                         @Value("${rag.qa.system-prompt:}") String systemPrompt) {
        this.retrievalService = retrievalService;
        this.systemPrompt = systemPrompt;
    }

    public AnswerResponse answer(AnswerRequest request) {
        Objects.requireNonNull(request, "request");
        if (request.question() == null || request.question().isBlank()) {
            throw new IllegalArgumentException("question is required");
        }
        RetrievalRequest retrievalRequest = new RetrievalRequest(
                request.question(),
                request.topK(),
                request.filters(),
                request.rerankTopN()
        );
        List<RetrievedChunk> chunks = retrievalService.search(retrievalRequest);
        String answer = synthesizeAnswer(request.question(), chunks);
        List<AnswerChunk> contexts = chunks.stream()
                .map(chunk -> new AnswerChunk(chunk.chunkId(), chunk.documentId(), chunk.documentTitle(),
                        chunk.content(), chunk.metadata(), chunk.similarity(), chunk.rerankScore()))
                .toList();
        return new AnswerResponse(request.question(), answer, contexts);
    }

    private String synthesizeAnswer(String question, List<RetrievedChunk> chunks) {
        if (chunks.isEmpty()) {
            return "관련 문서를 찾을 수 없습니다.";
        }

        StringBuilder builder = new StringBuilder();
        builder.append("다음 문서 조각을 참고해 질문을 검토하세요.\n");
        if (!systemPrompt.isBlank()) {
            builder.append("\n").append(systemPrompt.trim()).append("\n");
        }
        IntStream.range(0, chunks.size())
                .forEach(i -> builder.append(formatChunk(i + 1, chunks.get(i))));
        builder.append("\n질문: ").append(question).append("\n");
        builder.append("\n이 요약을 바탕으로 사용자가 직접 답변을 정리하거나, 필요 시 별도의 LLM 서비스에 전달하세요.");
        return builder.toString();
    }

    private String formatChunk(int index, RetrievedChunk chunk) {
        return "[Chunk " + index + "] Document: " + chunk.documentTitle() + "\n" + chunk.content() + "\n\n";
    }
}
