-- V8: expiry reminders already sent (owner: document module, daily expiry job).
-- One row per (document, threshold), so running the job twice never sends a reminder twice (TC-19).

CREATE TABLE expiry_reminder (
    id              BIGSERIAL PRIMARY KEY,
    document_id     BIGINT  NOT NULL REFERENCES document(id),
    threshold_days  INTEGER NOT NULL,                     -- 30, 7 or 1 (FR-11)
    sent_at         TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT expiry_reminder_once UNIQUE (document_id, threshold_days)
);
