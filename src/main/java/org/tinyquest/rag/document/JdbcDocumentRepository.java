package org.tinyquest.rag.document;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.postgresql.util.PGobject;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.tinyquest.rag.retrieval.RetrievalFilter;
import org.tinyquest.rag.retrieval.RetrievedChunk;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
public class JdbcDocumentRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcDocumentRepository(NamedParameterJdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public DocumentMetadata save(DocumentMetadata metadata) {
        DocumentMetadata record = metadata;
        String sql = """
                INSERT INTO documents (id, title, source, doc_type, version, effective_start_date,
                                        effective_end_date, organization, confidentiality, summary,
                                        created_at, updated_at)
                VALUES (:id, :title, :source, :docType, :version, :effectiveStartDate,
                        :effectiveEndDate, :organization, :confidentiality, :summary,
                        NOW(), NOW())
                ON CONFLICT (id) DO UPDATE SET
                    title = EXCLUDED.title,
                    source = EXCLUDED.source,
                    doc_type = EXCLUDED.doc_type,
                    version = EXCLUDED.version,
                    effective_start_date = EXCLUDED.effective_start_date,
                    effective_end_date = EXCLUDED.effective_end_date,
                    organization = EXCLUDED.organization,
                    confidentiality = EXCLUDED.confidentiality,
                    summary = EXCLUDED.summary,
                    updated_at = EXCLUDED.updated_at
                RETURNING created_at, updated_at
                """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", record.id())
                .addValue("title", record.title())
                .addValue("source", record.source())
                .addValue("docType", record.docType())
                .addValue("version", record.version())
                .addValue("effectiveStartDate", record.effectiveStartDate(), Types.DATE)
                .addValue("effectiveEndDate", record.effectiveEndDate(), Types.DATE)
                .addValue("organization", record.organization())
                .addValue("confidentiality", record.confidentiality())
                .addValue("summary", record.summary());

        return jdbcTemplate.query(sql, params, rs -> {
            if (rs.next()) {
                Instant createdAt = rs.getTimestamp("created_at").toInstant();
                Instant updatedAt = rs.getTimestamp("updated_at").toInstant();
                return record.withTimestamps(createdAt, updatedAt);
            }
            return record;
        });
    }

    public void batchInsertChunks(List<DocumentChunkRecord> chunks) {
        if (chunks.isEmpty()) {
            return;
        }

        String sql = """
                INSERT INTO document_chunks (id, document_id, chunk_index, content, metadata, embedding)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (id) DO NOTHING
                """;

        jdbcTemplate.getJdbcTemplate().batchUpdate(sql, new BatchPreparedStatementSetter() {
            @Override
            public void setValues(PreparedStatement ps, int i) throws SQLException {
                DocumentChunkRecord chunk = chunks.get(i);
                ps.setObject(1, chunk.id());
                ps.setObject(2, chunk.documentId());
                ps.setInt(3, chunk.chunkIndex());
                ps.setString(4, chunk.content());
                ps.setObject(5, toJsonb(chunk.metadata()));
                ps.setObject(6, toVector(chunk.embedding()));
            }

            @Override
            public int getBatchSize() {
                return chunks.size();
            }
        });
    }

    public List<RetrievedChunk> search(float[] queryEmbedding, RetrievalFilter filter, int limit) {
        if (limit <= 0) {
            return List.of();
        }

        String sql = """
                SELECT c.id AS chunk_id,
                       c.document_id,
                       c.content,
                       c.metadata,
                       d.title,
                       d.doc_type,
                       d.organization,
                       d.confidentiality,
                       1 - (c.embedding <=> :embedding) AS similarity
                FROM document_chunks c
                INNER JOIN documents d ON d.id = c.document_id
                WHERE (:docType IS NULL OR d.doc_type = :docType)
                  AND (:organization IS NULL OR d.organization = :organization)
                  AND (:confidentiality IS NULL OR d.confidentiality = :confidentiality)
                  AND (:effectiveOn IS NULL OR (
                        (d.effective_start_date IS NULL OR d.effective_start_date <= :effectiveOn)
                    AND (d.effective_end_date IS NULL OR d.effective_end_date >= :effectiveOn)
                  ))
                ORDER BY c.embedding <=> :embedding
                LIMIT :limit
                """;

        PGobject embeddingObject;
        try {
            embeddingObject = toVector(queryEmbedding);
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to convert embedding vector", e);
        }

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("embedding", embeddingObject)
                .addValue("docType", filter == null ? null : filter.docType(), Types.VARCHAR)
                .addValue("organization", filter == null ? null : filter.organization(), Types.VARCHAR)
                .addValue("confidentiality", filter == null ? null : filter.confidentiality(), Types.VARCHAR)
                .addValue("effectiveOn", filter == null ? null : filter.effectiveOn(), Types.DATE)
                .addValue("limit", limit);

        RowMapper<RetrievedChunk> rowMapper = (ResultSet rs, int rowNum) -> {
            UUID chunkId = rs.getObject("chunk_id", UUID.class);
            UUID documentId = rs.getObject("document_id", UUID.class);
            String title = rs.getString("title");
            String content = rs.getString("content");
            double similarity = rs.getDouble("similarity");
            Map<String, Object> metadata = readMetadata(rs.getString("metadata"));
            metadata.putIfAbsent("doc_type", rs.getString("doc_type"));
            metadata.putIfAbsent("organization", rs.getString("organization"));
            metadata.putIfAbsent("confidentiality", rs.getString("confidentiality"));
            return new RetrievedChunk(chunkId, documentId, title, content, metadata, similarity, null);
        };

        return jdbcTemplate.query(sql, params, rowMapper);
    }

    private PGobject toJsonb(Object value) throws SQLException {
        try {
            PGobject jsonObject = new PGobject();
            jsonObject.setType("jsonb");
            jsonObject.setValue(objectMapper.writeValueAsString(value));
            return jsonObject;
        } catch (JsonProcessingException ex) {
            throw new SQLException("Failed to serialize metadata to JSON", ex);
        }
    }

    private PGobject toVector(float[] embedding) throws SQLException {
        PGobject vectorObject = new PGobject();
        vectorObject.setType("vector");
        vectorObject.setValue(formatVector(embedding));
        return vectorObject;
    }

    private String formatVector(float[] embedding) {
        StringBuilder builder = new StringBuilder();
        builder.append('[');
        for (int i = 0; i < embedding.length; i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(String.format(java.util.Locale.ROOT, "%f", embedding[i]));
        }
        builder.append(']');
        return builder.toString();
    }

    private Map<String, Object> readMetadata(String metadataJson) throws SQLException {
        if (metadataJson == null || metadataJson.isBlank()) {
            return new java.util.HashMap<>();
        }
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = objectMapper.readValue(metadataJson, Map.class);
            return new java.util.HashMap<>(map);
        } catch (JsonProcessingException e) {
            throw new SQLException("Failed to parse metadata JSON", e);
        }
    }
}
