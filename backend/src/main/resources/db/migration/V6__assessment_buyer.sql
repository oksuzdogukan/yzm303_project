-- V6: store which buyer organization owns the assessed criteria set, so a reviewer
-- sees only their own company's assessments without asking the criteria module each time.
-- NOT NULL without a default: works because no environment has assessment rows yet.
-- If your local database has some, reset it: docker compose down -v
ALTER TABLE assessment ADD COLUMN buyer_organization_id BIGINT NOT NULL;

CREATE INDEX idx_assessment_buyer ON assessment(buyer_organization_id);
