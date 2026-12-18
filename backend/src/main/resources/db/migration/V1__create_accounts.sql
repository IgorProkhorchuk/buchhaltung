CREATE TABLE accounts (
    id TEXT PRIMARY KEY NOT NULL,
    email TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    verified_at INTEGER,
    verification_hash TEXT UNIQUE,
    verification_expires_at INTEGER,
    CHECK ((verification_hash IS NULL) = (verification_expires_at IS NULL))
);
