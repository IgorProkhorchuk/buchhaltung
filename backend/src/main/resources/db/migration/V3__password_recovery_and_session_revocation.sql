ALTER TABLE accounts ADD COLUMN session_subject TEXT NOT NULL DEFAULT '';
UPDATE accounts SET session_subject = lower(hex(randomblob(16)));
CREATE UNIQUE INDEX accounts_session_subject ON accounts(session_subject);

ALTER TABLE accounts ADD COLUMN password_reset_hash TEXT;
ALTER TABLE accounts ADD COLUMN password_reset_expires_at INTEGER
    CHECK ((password_reset_hash IS NULL) = (password_reset_expires_at IS NULL));
ALTER TABLE accounts ADD COLUMN password_reset_sent_at INTEGER;
CREATE UNIQUE INDEX accounts_password_reset_hash ON accounts(password_reset_hash);
