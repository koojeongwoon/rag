package org.tinyquest.rag.chunking;

/**
 * Simple value object representing a chunked slice of a document.
 */
public record TextChunk(int index, String content) {
}
