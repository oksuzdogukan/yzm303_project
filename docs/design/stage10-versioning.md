# Stage 10 — Versioning and immutability

Based on the supplied Stage 9 archive, V4 migration and Issue #12 contract. Replace only the three Java production files in this archive; add the test and this document. No migration changes.

- `publish(user,setId,versionId)` locks the parent, verifies buyer ownership and draft state, revalidates all rules, then publishes atomically using the injected Clock. Empty versions are rejected.
- `createDraft(user,setId)` locks the parent, rejects archived sets and existing drafts, copies the latest published version with fresh entity identities and independent JSON parameters. Display order (including gaps) is preserved. Version number is max + 1.
- `archive(user,setId)` locks the parent and sets archived=true; idempotent, irreversible for this MVP. Existing drafts remain stored but frozen. No published status or assessment is modified.
- Stage 11 supplies the rule validator and historical/eligibility ports. Until then service publication of nonempty drafts is deliberately unavailable (501 mapping); domain tests do not require that validator.
- All writes must go through the service locking convention. V4 unique indexes provide a second line of defense. Direct SQL is not protected against published-row changes. Cross-module eligibility races are not solved by this stage.
- No new shared contract or teammate file is changed. Audit integration and HTTP mappings are deferred; verify actual team audit contract before adding calls.

## Verification
Run `mvnw.cmd "-Dtest=CriteriaDomainTest,CriteriaVersionLifecycleTest" test` and then `mvnw.cmd test` with Docker running. Database integration tests must verify generated IDs, JSON round-trip, cascade persistence, rollback and concurrent draft creation. The archive was generated from the supplied Stage 9 source, not the live repository; compilation and runtime tests have not been executed here.

## AI contribution
2026-12-13 — ChatGPT (GPT-6.2), requested Stage 10 implementation based on prior artifacts and shared contracts. Generated lifecycle methods, tests and documentation. Human review and local compilation/testing pending; record actual results and prompt evidence in the team AI log.
