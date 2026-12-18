CREATE TABLE account_sessions (
    token_hash TEXT PRIMARY KEY NOT NULL,
    subject TEXT NOT NULL,
    idle_expires_at INTEGER NOT NULL,
    expires_at INTEGER NOT NULL
);
CREATE INDEX account_sessions_expiry ON account_sessions(expires_at);
