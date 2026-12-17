-- V7: in-app notifications (owner: notification module). E-mails are not stored.
-- user_id is a plain BIGINT for now: no foreign keys across modules (shared-contracts section 7).

CREATE TABLE notification (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    subject     VARCHAR(200) NOT NULL,
    body        VARCHAR(500) NOT NULL,
    link        VARCHAR(200),                          -- page in the UI, e.g. /assessments/5
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    read_at     TIMESTAMP WITH TIME ZONE               -- null = unread
);

CREATE INDEX idx_notification_user ON notification(user_id, id DESC);
