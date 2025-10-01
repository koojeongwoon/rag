package org.tinyquest.rag.chunking;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Naive sliding window chunker that splits text by character count with overlap.
 */
@Component
public class SlidingWindowChunker {

    private final int chunkSize;
    private final int overlap;

    public SlidingWindowChunker() {
        this(900, 200);
    }

    public SlidingWindowChunker(int chunkSize, int overlap) {
        if (chunkSize <= 0) {
            throw new IllegalArgumentException("chunkSize must be positive");
        }
        if (overlap < 0 || overlap >= chunkSize) {
            throw new IllegalArgumentException("overlap must be between 0 (inclusive) and chunkSize (exclusive)");
        }
        this.chunkSize = chunkSize;
        this.overlap = overlap;
    }

    public List<TextChunk> chunk(String content) {
        if (content == null || content.isBlank()) {
            return List.of();
        }

        String normalized = normalizeWhitespace(content);
        List<TextChunk> chunks = new ArrayList<>();
        int index = 0;
        int start = 0;
        while (start < normalized.length()) {
            int end = Math.min(start + chunkSize, normalized.length());
            String slice = normalized.substring(start, end).trim();
            if (!slice.isEmpty()) {
                chunks.add(new TextChunk(index++, slice));
            }
            if (end == normalized.length()) {
                break;
            }
            start = end - overlap;
            if (start < 0) {
                start = 0;
            }
        }
        return chunks;
    }

    private String normalizeWhitespace(String input) {
        return input.replaceAll("\r\n", "\n")
                .replaceAll("[\t\f]", " ")
                .replaceAll("\n{2,}", "\n\n")
                .trim();
    }
}
