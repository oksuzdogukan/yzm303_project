-- V5: assessments, their criterion results, document snapshots and the audit log
-- (owner: assessment module).
-- supplier_id / criteria_version_id / reviewer ids are plain BIGINT for now. Foreign keys to
-- organizations (V2) and criteria versions (V4) are added in a later migration once those
-- modules are merged, so this file never depends on another module's merge order.

CREATE TABLE assessment (
    id                   BIGSERIAL PRIMARY KEY,
    version              BIGINT       NOT NULL,           -- optimistic locking (@Version)
    supplier_id          BIGINT       NOT NULL,
    criteria_version_id  BIGINT       NOT NULL,
    status               VARCHAR(30)  NOT NULL,           -- AssessmentStatus
    evaluated_at         TIMESTAMP WITH TIME ZONE,
    change_request_note  VARCHAR(2000),
    qualified            BOOLEAN,                         -- null until decided
    decision_summary     VARCHAR(2000),
    decided_at           TIMESTAMP WITH TIME ZONE,
    suspend_reason       VARCHAR(2000)
);

CREATE INDEX idx_assessment_supplier ON assessment(supplier_id);
CREATE INDEX idx_assessment_status ON assessment(status);

-- One row per criterion. The criterion is copied (name, type, mandatory, weight) so an old
-- decision stays readable after the buyer publishes a new criteria version.
CREATE TABLE assessment_criterion (
    id                        BIGSERIAL PRIMARY KEY,
    assessment_id             BIGINT       NOT NULL REFERENCES assessment(id) ON DELETE CASCADE,
    position                  INTEGER      NOT NULL,
    requirement_id            BIGINT,
    name                      VARCHAR(300) NOT NULL,
    rule_type                 VARCHAR(50)  NOT NULL,
    mandatory                 BOOLEAN      NOT NULL,
    weight                    INTEGER      NOT NULL,
    auto_status               VARCHAR(20)  NOT NULL,
    auto_reason               VARCHAR(2000) NOT NULL,
    auto_required_action      VARCHAR(2000),
    override_status           VARCHAR(20),                -- null until a reviewer overrides
    override_reason           VARCHAR(2000),
    override_required_action  VARCHAR(2000),
    overridden_by             BIGINT,
    overridden_at             TIMESTAMP WITH TIME ZONE,
    CONSTRAINT override_needs_reason CHECK (override_status IS NULL OR override_reason IS NOT NULL)
);

CREATE INDEX idx_assessment_criterion_assessment ON assessment_criterion(assessment_id);

-- Documents as they were when the assessment was evaluated (NFR-04).
CREATE TABLE assessment_document_snapshot (
    assessment_id  BIGINT       NOT NULL REFERENCES assessment(id) ON DELETE CASCADE,
    position       INTEGER      NOT NULL,
    document_id    BIGINT,
    type_code      VARCHAR(100) NOT NULL,
    issue_date     DATE,
    expiry_date    DATE,
    sha256         VARCHAR(64),
    PRIMARY KEY (assessment_id, position)
);

-- Audit trail (FR-13). Append-only: the application never updates or deletes rows.
CREATE TABLE audit_log (
    id           BIGSERIAL PRIMARY KEY,
    occurred_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    actor_id     BIGINT,                                  -- null = system (e.g. expiry job)
    entity_type  VARCHAR(50)  NOT NULL,
    entity_id    BIGINT       NOT NULL,
    action       VARCHAR(50)  NOT NULL,
    details      VARCHAR(2000)
);

CREATE INDEX idx_audit_log_entity ON audit_log(entity_type, entity_id);
