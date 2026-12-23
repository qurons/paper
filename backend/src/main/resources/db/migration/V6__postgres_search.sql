-- FolioMind — Postgres full-text search + pgvector embeddings
-- Runs only on PostgreSQL (Flyway). H2 tests use Hibernate auto-DDL and the portable lexical path.

CREATE EXTENSION IF NOT EXISTS vector;

-- Full-text search: stored tsvector column over extracted text + GIN index.
ALTER TABLE document_page
    ADD COLUMN IF NOT EXISTS textsearch tsvector
    GENERATED ALWAYS AS (to_tsvector('simple', coalesce(extracted_text, ''))) STORED;

CREATE INDEX IF NOT EXISTS idx_document_page_textsearch
    ON document_page USING GIN (textsearch);

-- Semantic search: chunk embeddings (dimension must match the embedding provider).
ALTER TABLE document_chunk
    ADD COLUMN IF NOT EXISTS embedding vector(384);

CREATE INDEX IF NOT EXISTS idx_document_chunk_embedding
    ON document_chunk USING ivfflat (embedding vector_cosine_ops) WITH (lists = 100);
