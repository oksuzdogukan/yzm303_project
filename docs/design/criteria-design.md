# LocalReady — Stage 7 criteria design

Status: proposed design, not as-built. Basis: team Shared Contracts (sections 1–10) and LocalReady project guide (sections 6–11, 16). Review with Ali and Doğukan before implementation.

## Responsibilities and boundaries

CriteriaSet owns versions and allocates version numbers. CriteriaSetVersion owns requirements and controls editing/publication. Requirement implements evaluation.RequirementSpec; RuleParams and RuleType are reused from evaluation, not recreated. The evaluation package stays JDK-only. Controllers obtain identity through CurrentUserProvider and pass trusted identity into service operations. Services enforce buyer ownership and transactions; repositories are private to criteria. DTO records are used at HTTP boundaries. RuleCatalog is an eager immutable Singleton, with one creator per supported type. Creators validate parameters before saving and evaluate via Factory Method. CriteriaVersionProviderImpl and RequirementCheckerImpl are Spring adapters outside evaluation; names are proposals. Remove matching placeholder beans when real adapters are registered; inspect dev-profile beans as well to prevent duplicate candidates.

## Invariants

- A criteria set belongs to one buyer organization, identified by Long; no cross-module JPA association or foreign key initially.
- Create a set and its initial draft atomically. At most one draft per set; allocate unique increasing version numbers under a transaction with concurrency protection. Stage 8 will specify constraints and locking.
- Draft requirements may be added, replaced or removed. A published version and its requirements are never mutated or deleted. Do not expose mutable collections or mutable parameter aliases. Replace draft requirements through the version, not public unrestricted setters.
- Publication requires a nonempty list of valid requirements. Use creator.validate(params), enforce weight 0–10 and nonblank names. DOCUMENT_VALID uses any listed document type, not AND/OR configuration. Codes follow the team vocabulary (e.g. ISO_9001).
- Copying a published version creates new requirement identities, independent configuration and preserved display order. Deep immutability of RuleParams depends on the team's PR #10 or equivalent verified implementation.
- Use injected Clock for timestamps. All user-facing text is English.
- Archive is a proposed set-level operation: prevent new applications and edits, preserve historical reads. Confirm with team before implementing.

## Ports

| Port | Proposed implementation | Behavior |
|---|---|---|
| assessment.port.CriteriaVersionProvider | CriteriaVersionProviderImpl | requirementsOf(long): return immutable RequirementSpec views in display order for a published version; ownerOrganizationOf(long): return buyer ID. Unknown version follows contract IllegalArgumentException. |
| assessment.port.RequirementChecker | RequirementCheckerImpl | Delegate to RuleCatalog.getInstance().creatorFor(spec.ruleType()).check(spec, ctx). |

Use a detached immutable projection for returned specs if JPA entities would otherwise escape the module. Requirement still implements RequirementSpec as required. Exact package placement and signatures must be checked against main.

## Open decision 10.1 — recommended resolution

Keep historical published versions readable through both existing provider methods. Enforce latest-published eligibility only when a new application is created. Propose a separate port operation isLatestPublished(long versionId), or a dedicated application eligibility operation that also checks archive status. Do not change the shared port unilaterally. Doğukan must agree and implement the application-time check. Existing assessments remain pinned to their version. Until agreement, do not reject historical versions globally.

## Error handling

Use shared RFC 9457 handling and module-specific criteria advice. Map immutable/invalid version state to 409 and missing resources to 404 for criteria REST endpoints. Preserve the agreed IllegalArgumentException behavior at the assessment port boundary. InvalidRuleParamsException mapping to 400 needs confirmation of Ali's fix or local advice. Unknown rule types supplied by buyers are 400; corrupt stored rule data during evaluation is a server error. Never add a catch-all handler.

## Traceability

| Requirement | Design | Planned verification |
|---|---|---|
| FR05 | Requirement, RuleParams, creator validation | valid/invalid parameter and weight tests |
| FR06 | CriteriaSet, CriteriaSetVersion | one draft, publication, independent copy, immutable published version |
| FR07/08/10 | provider/checker ports, RuleCatalog | ordered requirements, delegation, reason preservation |
| NFR01 | CurrentUserProvider, service ownership | wrong organization rejected |
| NFR03 | RuleType, creator registry | new configuration without new algorithm |
| NFR04 | pinned version, snapshots | historical reads after new publication |

## Diagrams and review

- uml/domain-model.puml: conceptual cross-module overview; not a verified entity or database map.
- uml/criteria-management.puml: proposed detailed criteria design; review with Ali and Doğukan.
- uml/rule-engine.puml: rule engine and decision policy; names and signatures checked against the code on 19/12/2026 (Ali).
- uml/notification-system.puml: guide-based Abstract Factory; review with Tunahan.
- uml/criteria-version-lifecycle.puml: lifecycle and copy semantics; review with Doğukan.

The diagrams intentionally omit unverified teammate internals. Service method signatures, adapter names, archive policy and persistence strategy are proposals. Database design and migration V4 are deferred to Stage 8; coordinate Flyway ordering because V5/V6 are already reported merged. No source code or migrations changed in this deliverable. PlantUML rendering and actual repository compatibility have not been verified.

## AI contribution record

Date: 2026-12-13. Tool: ChatGPT (GPT-6.2). Purpose: draft UML and criteria design based on the team shared contracts and project guide. Prompt: continue Stage 7 as practical deliverable. Generated: five PlantUML files and this design note. Limitations: no live repository inspection, no PlantUML render validation, no tests executed. Human review and approval pending; retain conversation evidence according to course instructions.
