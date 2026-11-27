CREATE TABLE paste (
    id UUID PRIMARY KEY,
    paste_id VARCHAR(8) NOT NULL UNIQUE,
    content TEXT,
    language VARCHAR(50),
    visibility VARCHAR(20) NOT NULL DEFAULT 'PRIVATE',
    owner_user_id UUID,
    blob_key VARCHAR(255),
    password_hash VARCHAR(255),
    burn_after_reading BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP,
    size_bytes BIGINT NOT NULL,
    deleted BOOLEAN DEFAULT false
);

CREATE INDEX idx_paste_id ON paste (paste_id);
CREATE INDEX idx_expires_at ON paste(expires_at);
CREATE INDEX idx_owner_user_id ON paste(owner_user_id);