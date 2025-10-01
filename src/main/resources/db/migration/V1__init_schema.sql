CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS documents (
    id UUID PRIMARY KEY,
    title TEXT NOT NULL,
    source TEXT,
    doc_type TEXT,
    version TEXT,
    effective_start_date DATE,
    effective_end_date DATE,
    organization TEXT,
    confidentiality TEXT,
    summary TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS document_chunks (
    id UUID PRIMARY KEY,
    document_id UUID NOT NULL REFERENCES documents (id) ON DELETE CASCADE,
    chunk_index INTEGER NOT NULL,
    content TEXT NOT NULL,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    embedding vector(1024) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_document_chunks_document_and_index
    ON document_chunks (document_id, chunk_index);

CREATE INDEX IF NOT EXISTS idx_document_chunks_metadata_gin
    ON document_chunks USING GIN (metadata);

CREATE INDEX IF NOT EXISTS idx_document_chunks_document
    ON document_chunks (document_id);

-- IVFFlat 인덱스는 대량 데이터 적재 후 재생성할 수 있도록 주석 처리
-- CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_document_chunks_embedding_ivfflat
--     ON document_chunks USING ivfflat (embedding vector_cosine_ops) WITH (lists = 100);
