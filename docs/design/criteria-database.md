# Criteria persistence design — Stage 8

Basis: Shared Contracts §§2, 3, 4, 7, 8 and the subsequent agreement with Doğukan on §10.1. Migration V4 is reserved; verify it is still unused before applying. This is a proposed implementation, not an inspected live schema.

## Mapping specification

| Java class | Table | Mapping |
|---|---|---|
| CriteriaSet | criteria_sets | Long identity id; buyerOrganizationId scalar; name, description, archived |
| CriteriaSetVersion | criteria_set_versions | Long identity id; lazy ManyToOne criteriaSet; versionNumber; status EnumType.STRING; Instant createdAt/publishedAt |
| Requirement | criteria_requirements | Long identity id; lazy ManyToOne version; name, description, ruleType EnumType.STRING; params JSONB; mandatory, weight, displayOrder |

Parent collections use mappedBy, lazy loading and explicit ordering (versionNumber / displayOrder); persist new children explicitly or with CascadeType.PERSIST. Avoid CascadeType.REMOVE and orphanRemoval on versions. Draft requirement deletion is explicit. No cross-module entity associations. Requirement implements evaluation.RequirementSpec; map a private Map<String,Object> field with Hibernate @JdbcTypeCode(SqlTypes.JSON) and reconstruct immutable RuleParams via RuleParams.of when exposing params(). Copy nested values independently; verify PR #10. Do not expose the persistence map. Use explicit column names and protected no-arg constructors. Inject Clock in services; pass Instant to domain methods. No Java entities are generated in this stage.

## Transaction and invariants

All criteria writes acquire a pessimistic write lock on the owning criteria_sets row first, then load/recheck version state and ownership in the same transaction. Allocate max(version_number)+1 under that lock. Create set and initial draft atomically. Publish only a nonempty valid draft; validate with creator.validate(params). No edits/deletes to published versions or requirements, including through repository methods. Copy into new draft with fresh IDs, independent params and preserved ordering. Archive under the same lock; historical reads do not filter archived sets. No public hard-delete operation. Internal policy: reject edits on archived sets. SQL constraints enforce shape, one draft, uniqueness, FK and weight; they do NOT enforce historical immutability, nonempty publication, ownership or full rule semantics. Those are application invariants; database triggers deliberately deferred to avoid complicating ORM flush ordering. Use transactions and integration tests to verify. Deferred order uniqueness permits swaps within one transaction.

## Eligibility query specification

Find version by ID first; unknown throws IllegalArgumentException. For a known version, availability = status PUBLISHED AND parent not archived AND version_number equals maximum published version_number for that parent. Prefer a single statement for known/available result (LEFT JOIN or scalar subquery). requirementsOf and ownerOrganizationOf must accept any published version including archived and older ones; return detached immutable specs ordered by display_order. No eligibility filter in historical retrieval. Draft retrieval through historical port is invalid. Supplier discovery lists non-archived sets with latest published ID, no drafts; exact DTO/endpoint pending. Apply-time check is owned by Doğukan; concurrent archive/publication vs application transaction semantics should be confirmed at integration (no stronger cross-module atomicity claimed).

## Migration procedure

V5/V6 reportedly already merged. Flyway normally rejects missing lower-numbered migrations in an existing database; coordinate with team. Prefer fresh disposable local database for verification; do not enable outOfOrder globally or edit applied migrations. `docker compose down -v` deletes ALL compose volumes including database and uploads: only use with explicit confirmation that data is disposable or backed up. Testcontainers fresh database is preferred. Verify migration number, actual application.yml and naming conventions against main. Run backend Maven tests after adding migration. No PostgreSQL server or Flyway execution was available during preparation.

## Planned tests

- Fresh migration applies alongside other migrations; Hibernate validates mappings after Stage 9.
- Reject duplicate version number, second draft, invalid status/timestamp, weight outside 0–10, non-object JSON, duplicate display order and missing internal FK.
- Concurrent draft creation; concurrent edit/publication; empty publication rejected; published edits/deletes rejected by service; deep independent copy; stable display order.
- Eligibility: latest true, old/draft/archived false, unknown throws; historical retrieval works after publication and archive.
- Ownership and supplier discovery visibility; parameter validation delegated to creators.

## AI contribution

2026-12-13, ChatGPT GPT-6.2. Prompt: ok stage 8. Generated migration, ER source, mapping and transaction specification, and updated Stage 7 design. Reviewed against supplied contracts and prior design; no live repository inspection, SQL execution, UML rendering or integration testing. Human review and testing pending.
