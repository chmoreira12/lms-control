CREATE TABLE central_session (
    token_hash CHAR(64) PRIMARY KEY,
    actor_id BIGINT NOT NULL CHECK (actor_id > 0),
    actor_scope VARCHAR(16) NOT NULL CHECK (actor_scope IN ('SYSTEM', 'CATEGORY')),
    authority_handle CHAR(64) NOT NULL UNIQUE,
    authority_expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CHECK (expires_at > created_at AND expires_at <= authority_expires_at)
);
CREATE INDEX idx_central_session_expiry ON central_session(expires_at);
