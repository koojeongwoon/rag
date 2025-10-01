package org.tinyquest.rag.embedding;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Deterministic pseudo-embedding generator for local testing before wiring the real bge-m3 model.
 */
@Component
@Profile("mock-embedding")
public class MockEmbeddingClient implements EmbeddingClient {

    private static final int DIMENSIONS = 1024;

    @Override
    public List<float[]> embed(List<String> texts) {
        List<float[]> vectors = new ArrayList<>(texts.size());
        for (String text : texts) {
            vectors.add(generateVector(text == null ? "" : text));
        }
        return vectors;
    }

    @Override
    public int dimensions() {
        return DIMENSIONS;
    }

    private float[] generateVector(String text) {
        byte[] seed = hash(text);
        Random random = new Random(bytesToLong(seed));
        float[] vector = new float[DIMENSIONS];
        float norm = 0.0f;
        for (int i = 0; i < DIMENSIONS; i++) {
            // Generate values in [-1, 1]
            float value = (random.nextFloat() * 2.0f) - 1.0f;
            vector[i] = value;
            norm += value * value;
        }
        float magnitude = (float) Math.sqrt(norm);
        if (magnitude == 0.0f) {
            return vector;
        }
        for (int i = 0; i < DIMENSIONS; i++) {
            vector[i] = vector[i] / magnitude;
        }
        return vector;
    }

    private byte[] hash(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(text.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private long bytesToLong(byte[] bytes) {
        long value = 0L;
        for (int i = 0; i < Math.min(8, bytes.length); i++) {
            value = (value << 8) | (bytes[i] & 0xFF);
        }
        return value;
    }
}
