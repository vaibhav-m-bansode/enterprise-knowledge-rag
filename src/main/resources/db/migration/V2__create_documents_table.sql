CREATE TABLE IF NOT EXISTS documents (
                                         id UUID PRIMARY KEY,
                                         file_name VARCHAR(255) NOT NULL,
    sha256_hash VARCHAR(64) NOT NULL UNIQUE,
    file_size_bytes BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL,
    pages_extracted INTEGER NOT NULL DEFAULT 0,
    chunks_stored INTEGER NOT NULL DEFAULT 0,
    error_message TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
    );

CREATE INDEX IF NOT EXISTS idx_documents_status ON documents (status);