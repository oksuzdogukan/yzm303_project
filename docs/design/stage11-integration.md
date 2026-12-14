# Stage 11 — Singleton and integration ports

RuleCatalog is an eager, JDK-only Singleton with an immutable registry. It delegates to Ali's Factory Method creators; it does not implement rule logic. The criteria validator maps invalid input to IllegalArgumentException at the save boundary, while evaluation failures are not converted to client errors.

The provider returns detached RequirementSpec records, ordered by displayOrder. Owner lookup includes drafts to support PR #14's validation order. Requirements are published-only, including archived and historical versions. Eligibility is calculated in one PostgreSQL statement; unknown IDs throw IllegalArgumentException. The query does not lock against concurrent publication/archiving through the entire assessment transaction; if strict serialization is required, coordinate a cross-module transaction protocol.

## Integration prerequisites
- Merge/synchronize PR #14 and Ali's concrete creators. The archive assumes concrete creators and InvalidRuleParamsException are in com.localready.evaluation and creators have no-argument constructors. Verify actual packages and constructors; adjust imports if necessary. Do not duplicate existing exceptions or catalog files.
- Find all CriteriaVersionProvider and RequirementChecker bean definitions (including dev fakes). Remove only the corresponding placeholder and dev fake bean methods in the same integration commit, preserving other ports. If a class implements multiple ports, adapt only the affected interfaces/beans. Real beans are active in all profiles; dev demo version IDs must be replaced by actual persisted criteria IDs or a coordinated dev seed. Do not enable dev outside development.
- Run compile, focused tests and complete backend tests. Provider unit tests mock repository results; native SQL and real Spring wiring require PostgreSQL integration tests. Verify draft/old/latest/archived/unknown cases, and historical evaluation after archiving. No migration changes.

AI contribution: ChatGPT GPT-6.2, 2026-12-13, prompt “ok, stage 11”, generated implementation and tests based on Stage 9/10 archives and user-supplied shared contracts. Actual teammate source, bean definitions and compilation not verified. Review and record test results before merging.
