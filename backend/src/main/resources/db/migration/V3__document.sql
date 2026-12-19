-- V3: document type catalog and uploaded documents (owner: document module).
-- supplier_id and uploaded_by are plain BIGINT for now: no foreign keys across modules
-- (shared-contracts section 7).

-- Codes are shared with the criteria parameters (documentTypes), see shared-contracts section 8.
CREATE TABLE document_type (
    code  VARCHAR(100) PRIMARY KEY,
    name  VARCHAR(200) NOT NULL
);

INSERT INTO document_type (code, name) VALUES
    ('ISO_9001',           'ISO 9001 Quality Management'),
    ('ISO_14001',          'ISO 14001 Environmental Management'),
    ('ISO_45001',          'ISO 45001 Occupational Health and Safety'),
    ('OHSAS_18001',        'OHSAS 18001 Occupational Health and Safety'),
    ('TAX_CERTIFICATE',    'Tax certificate'),
    ('TRADE_REGISTRATION', 'Trade registration');

-- One row per upload. The file itself is in FileStorage under storage_key.
CREATE TABLE document (
    id                 BIGSERIAL PRIMARY KEY,
    supplier_id        BIGINT       NOT NULL,
    type_code          VARCHAR(100) NOT NULL REFERENCES document_type(code),
    issue_date         DATE         NOT NULL,
    expiry_date        DATE,                              -- null = does not expire
    original_filename  VARCHAR(255) NOT NULL,             -- shown to users, never used as a path
    content_type       VARCHAR(100) NOT NULL,             -- detected from the content
    size_bytes         BIGINT       NOT NULL,
    sha256             VARCHAR(64)  NOT NULL,
    storage_key        VARCHAR(100) NOT NULL UNIQUE,
    uploaded_by        BIGINT       NOT NULL,
    uploaded_at        TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT document_expiry_after_issue CHECK (expiry_date IS NULL OR expiry_date > issue_date)
);

CREATE INDEX idx_document_supplier ON document(supplier_id);
CREATE INDEX idx_document_expiry ON document(expiry_date);    -- daily expiry job
