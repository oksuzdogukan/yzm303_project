# LocalReady — Shared Contracts

> **What this is:** the agreements between modules: shared types, the interfaces each module implements for the others, identity, errors, data and versioning rules. With these fixed, everyone can build against fakes and merge in any order.
>
> **Status legend:** ✅ on `main` · 🔄 in an open PR · 📝 planned, not written yet · ❓ open decision (section 10)
>
> **Rule:** if code and this document disagree, fix one of them in the same PR. A change to a contract needs a review from every owner it affects.

---

## 1. Modules and owners

| Package | Owner | Contains |
|---|---|---|
| `organization`, `auth` | Berivan | Organizations, users, profiles, JWT login |
| `document` | Tunahan | Upload, storage, expiry job |
| `notification` | Tunahan | Abstract Factory: e-mail and in-app families |
| `criteria` | Yaman | Criteria sets, immutable versions, requirements |
| `evaluation` (contracts, creators, evaluators, `StrictDecisionPolicy`) | Ali | Factory Method |
| `evaluation.RuleCatalog` | Yaman | Singleton |
| `evaluation.policy.DecisionPolicy`, `Decision` (interfaces) | Doğukan | |
| `assessment`, `search`, `shared.audit`, `shared.security`, `shared.web` | Doğukan | Workflow, search, audit, identity and error contracts |

### Dependency direction

```
criteria ─────────┐
assessment ───────┼──► evaluation ──► (JDK only)
search ──► assessment
every module ──► shared        shared ──► (no module)
```

- `evaluation` uses only the JDK. No Spring, no JPA, no other module.
- `shared` depends on no module. A module maps its own exceptions in its own `@RestControllerAdvice` (section 6).
- A module never reads another module's repositories or entities. It uses the other module's **port** (section 4).

---

## 2. Rule engine contracts (`com.localready.evaluation`)

### 2.1 Rule types ✅

| `RuleType` | Checks | Parameters (`RuleParams`) |
|---|---|---|
| `DOCUMENT_VALID` | The supplier has a valid document of **any one** of the listed types, valid for at least `minRemainingDays` more days | `documentTypes`: non-empty `List<String>`; `minRemainingDays`: int ≥ 0 |
| `MIN_EXPERIENCE_YEARS` | Years of experience in the profile ≥ `years` | `years`: int ≥ 0 |
| `MANUAL_CHECK` | Nothing automatic; a reviewer decides | `guidance`: non-blank text shown to the reviewer |

Example parameters as stored in the `criteria` JSONB column:

```json
{ "documentTypes": ["ISO_45001", "OHSAS_18001"], "minRemainingDays": 30 }
{ "years": 5 }
{ "guidance": "Check the reference project documents." }
```

Adding a criterion is the buyer's job: combine existing rule types with new parameters, no code change. Adding a **rule type** is a developer's job: one Creator, one Evaluator, one line in `RuleCatalog` (OCP). A free-form rule language is deliberately not supported.

### 2.2 `RuleParams`

- Built with `RuleParams.of(Map<String, ?>)`. Unmodifiable. ✅
- Nested lists and maps are deep-copied, so copying a published version into a draft can never change the published one. ✅ #10
- Accessors throw `InvalidRuleParamsException` with an English message: `requireInt`, `requireNonNegativeInt`, `requireString`, `requireStringList`; `asMap()` returns the raw values. ✅
- `InvalidRuleParamsException` extends `IllegalArgumentException`, so the API answers 400 with the message as `detail` (section 6.2). ✅ #17

### 2.3 `RequirementSpec` ✅

What the engine needs about one criterion. The `criteria` module's `Requirement` entity implements it.

| Method | Meaning |
|---|---|
| `Long id()` | Database id; `null` only before saving |
| `String name()` | Shown to users, e.g. "Valid ISO 9001 (at least 30 days left)" |
| `RuleType ruleType()`, `RuleParams params()` | The rule |
| `boolean mandatory()` | A mandatory criterion that is not MET makes the supplier NOT QUALIFIED |
| `int weight()` | 0–10, used only for the comparison score |

### 2.4 Inputs: `EvaluationContext` and `DocumentFact` ✅

- `EvaluationContext` is built with `EvaluationContext.builder(clock)`: "today" always comes from the injected `Clock`, never from `LocalDate.now()`.
- It holds the supplier's `DocumentFact`s and the optional experience years. Evaluators read only from it and never touch the database.
- `DocumentFact(documentId, typeCode, issueDate, expiryDate)`:
  - `expiryDate == null` means the document does not expire.
  - A document is still valid on its expiry day.
  - If several alternatives are valid, the one that expires last is used.

### 2.5 Outputs

| Type | Contract |
|---|---|
| `ResultStatus` ✅ | `MET`, `NOT_MET` (evidence exists but is not enough), `MISSING` (no evidence), `PENDING_REVIEW` (manual) |
| `RequirementResult(status, reason, requiredAction)` ✅ | `reason` is mandatory: every result explains itself. `requiredAction` tells the supplier what to do, or is `null` |
| `CriterionResult` ✅ | One decision-table row: a copy of the criterion's id, name, type, mandatory, weight, plus the result and its `ResultSource` (`AUTOMATIC` / `REVIEWER`) |

**Evaluator contract (LSP):** an evaluator never throws because data is missing. Missing evidence is `MISSING`, not an exception. Only bad *parameters* throw `InvalidRuleParamsException`, and the Creator throws it before the evaluator exists.

### 2.6 Factory Method and Singleton

| Part | Contract | Status |
|---|---|---|
| `RuleEvaluatorCreator` | `type()`; `check(spec, ctx)`: builds the evaluator through the factory method `createEvaluator(params)` and runs it; `validate(params)`: the criteria module calls it before saving a requirement, so parameter rules live in one place | ✅ |
| `DocumentValidCreator`, `MinExperienceCreator`, `ManualCheckCreator` and their evaluators | Each Creator reads and checks its own parameters (section 2.1); every evaluator returns a reason for every status (`EvaluatorContractTest`) | ✅ #9 |
| `RuleCatalog` | Eager Singleton holding an immutable `Map<RuleType, RuleEvaluatorCreator>`; `getInstance()`, `creatorFor(type)` (throws `UnknownRuleTypeException`), `supportedTypes()` | 📝 Yaman |

### 2.7 Decision policy

- `DecisionPolicy.decide(List<CriterionResult>) → Decision(qualified, summary)`. ✅ Interface by Doğukan.
- `StrictDecisionPolicy` (Ali): ✅ class and tests; ✅ Spring bean, registered by `assessment.DecisionPolicyConfig` for every profile, dev included.
  - QUALIFIED only if every mandatory criterion is MET.
  - Optional criteria never change the decision; they only lower the comparison score.
  - Summary in English, e.g. `"NOT QUALIFIED: 1 mandatory criterion not met"`.
- The policy is never called while a criterion is `PENDING_REVIEW` or before the evaluation: `AssessmentService.decide` calls `Assessment.requireReadyToDecide()` first (409).

---

## 3. Identity and security (`com.localready.shared.security`) ✅

| Type | Contract |
|---|---|
| `UserRole` | `SUPPLIER`, `BUYER`, `REVIEWER`, `ADMIN`. Same names as `organization.Role` |
| `CurrentUser(long userId, UserRole role, Long organizationId)` | `organizationId` is required for every role except `ADMIN` |
| `CurrentUserProvider.current()` | The logged-in user; throws `UnauthenticatedException` (401) if there is none |

Rules:

- All ids (users, organizations, versions, documents) are `Long` / `BIGINT`.
- **Never trust ids from the client** for "who am I". Controllers take the supplier or buyer organization from `CurrentUserProvider`, never from the request body.
- Controllers depend on `CurrentUserProvider`, not on Spring Security classes, so they are tested with a fake user.
- Ownership:
  - A supplier sees only their own organization's data.
  - Buyers and reviewers see only what belongs to their own buyer organization.
  - A violation is `ForbiddenException` (403).
- Passwords are BCrypt hashes (NFR-01).

**Auth module (Berivan) must provide:**
- A JWT carrying `uid`, `role` **and `orgId`**.
- A filter that puts this into the security context.
- A `CurrentUserProvider` bean that reads it.

---

## 4. Ports between modules

A **port** is an interface owned by the module that *uses* it and implemented by the module that *has* the data. Until the implementing module is merged, a placeholder bean in a `NotIntegratedYet*` class answers with `UnsupportedOperationException` (HTTP 501).

**When you implement a port:**
1. Add your implementation as a Spring bean.
2. Delete the matching placeholder method in the same PR; otherwise Spring finds two beans and fails at startup.

| Port | Methods | Used by | Implemented by | Status |
|---|---|---|---|---|
| `assessment.port.CriteriaVersionProvider` | `List<RequirementSpec> requirementsOf(long versionId)`: criteria of a published version, in display order; `long ownerOrganizationOf(long versionId)`: the buyer organization that owns it; `VersionLabel labelOf(long versionId)`: set name and version number, which screens show instead of the id. All three also work for older versions and for versions of an archived set. `boolean isAvailableForNewApplication(long versionId)`: published, latest published version of its set, and the set is not archived. All three throw `IllegalArgumentException` for an unknown version | assessment, search | criteria (Yaman) | ✅ port · 🔄 `isAvailableForNewApplication` (#12) · 📝 impl |
| `assessment.port.RequirementChecker` | `RequirementResult check(RequirementSpec, EvaluationContext)`. Real implementation: `RuleCatalog.getInstance().creatorFor(spec.ruleType()).check(spec, ctx)` | assessment, search | Yaman (with `RuleCatalog`) | ✅ port · ✅ impl (`RequirementCheckerImpl`, #18) |
| `evaluation.policy.DecisionPolicy` | section 2.7 | assessment | Ali (`StrictDecisionPolicy`) | ✅ port · ✅ impl · ✅ bean (`DecisionPolicyConfig`) |
| `assessment.port.SupplierFactsProvider` | `SupplierFacts factsOf(long supplierId)` → current documents as `DocumentSnapshot(documentId, typeCode, issueDate, expiryDate, sha256)` + experience years (`Integer`, `null` if unknown). Current = newest upload of each type, expired ones included; experience = this year − `organizations.founded_year` | assessment, search | document (`DocumentSupplierFacts`) + organization (`SupplierExperience`), both by Tunahan | ✅ port · 🔄 impl `feature/supplier-facts` |
| `search.port.SupplierDirectory` | `List<SupplierProfile> allSuppliers()`, `Optional<SupplierProfile> find(long id)`; `SupplierProfile(id, name, sector, city)` | search | organization (`OrganizationSupplierDirectory`: every SUPPLIER organization, by name) | ✅ port · 🔄 impl `feature/supplier-directory` |
| `assessment.port.AssessmentNotifier` | `decided(a)`, `changesRequested(a)`, `suspended(a)`. **Must not throw**: it runs inside the assessment's transaction, and an exception would roll back the reviewer's decision. The implementation only publishes an event and sends after the commit | assessment | notification (Tunahan) | ✅ port · 🔄 `feature/notification` |
| `document.port.EvaluatedDocuments` | `boolean usedBy(long buyerOrganizationId, long supplierId, long documentId)`: the document is in the snapshot of an assessment between them; decides which files the buyer side may open (10.5) | document (`DocumentAccess`) | assessment (`AssessmentEvaluatedDocuments`) | ✅ port · ✅ impl |
| `notification.port.RecipientDirectory` | `List<Recipient> usersOf(long organizationId)` → `Recipient(userId, email)` of the enabled users of a company | notification | organization (`OrganizationRecipients`, written by Tunahan) | 🔄 `feature/notification` port · 🔄 impl `feature/recipient-directory` |
| `shared.security.CurrentUserProvider` | section 3 | every controller | auth (Berivan) | ✅ port · 🔄 impl `auth.JwtCurrentUserProvider` (branch `berivan-1`) |

**Calls into the assessment module** (Tunahan's expiry job):
- `AssessmentService.qualifiedOf(supplierId)`: the assessments to check.
- `AssessmentService.suspend(id, reason, null)`: when a mandatory document expired (`null` actor = system).
- The job also reads `CriteriaVersionProvider.requirementsOf` to find the mandatory document criteria. 🔄 `document.expiry.ExpiryCheckJob` on `feature/expiry-check` (rules: `docs/uml/sequence-expiry-check.md`).

### Development profile

`SPRING_PROFILES_ACTIVE=dev` loads `com.localready.dev` instead of the placeholders:
- demo data in place of the real supplier facts, supplier directory and notification recipients (the demo companies are not in the database),
- the demo criteria set of buyer 30, created and published at startup through the real `CriteriaService` (`DevCriteriaSeed`; skipped if the buyer already has a set),
- login through an `X-Dev-User: ROLE:userId:orgId` header.

**Never enable it outside development.** Delete the package when every port has a real implementation. 🔄 #8

---

## 5. Assessment workflow ✅

Statuses and allowed transitions (anything else throws `IllegalStateTransitionException` → 409):

```
DRAFT ─submit→ SUBMITTED ─startReview→ IN_REVIEW ─decide→ QUALIFIED ─suspend→ SUSPENDED ─reopenReview→ IN_REVIEW
                   ▲                       │      └decide→ NOT_QUALIFIED (final)
                   └──────resubmit── CHANGES_REQUESTED ◄─requestChanges┘
```

- Results can be recorded or overridden only while `IN_REVIEW`.
- A reviewer override:
  - needs a reason;
  - cannot be `PENDING_REVIEW`;
  - keeps the automatic result next to it.
- Deciding is refused before evaluation and while any criterion is `PENDING_REVIEW`.
- `resubmit` and `reopenReview` clear the old evaluation, so the reviewer must evaluate again.
- Every action writes an audit entry (`shared.audit.AuditService`) in the same transaction.

---

## 6. HTTP and errors

### 6.1 Response format ✅

Every error is an RFC 9457 problem detail:

```json
{ "status": 409, "title": "Conflict", "detail": "Assessment cannot move from DRAFT to QUALIFIED" }
```

Bean Validation errors add one message per field:

```json
{ "status": 400, "detail": "Invalid request", "fields": { "reason": "must not be blank" } }
```

Controllers contain no try/catch. Request and response bodies are DTOs (records), never entities.

### 6.2 Where exceptions are mapped

- `shared.web.ApiExceptionHandler` maps only shared exceptions (table below).
- Each module maps its own exceptions in its own `@RestControllerAdvice` in its `web` package (e.g. `assessment.web.AssessmentExceptionHandler`).
- There is **no** global `IllegalStateException → 409` and **no** catch-all: an unmapped exception is a 500 and means a bug or a missing mapping.

| Exception | HTTP | Mapped in | Status |
|---|---|---|---|
| `IllegalArgumentException` (and subclasses) | 400 | shared | ✅ |
| Bean Validation (`@Valid`) | 400 + `fields` | shared | ✅ |
| `UnauthenticatedException` | 401 | shared | ✅ |
| `ForbiddenException` | 403 | shared | ✅ |
| `ObjectOptimisticLockingFailureException` (two users saved at once) | 409 | shared | ✅ |
| `UnsupportedOperationException` (placeholder called) | 501 | shared | ✅ |
| `AssessmentNotFoundException` | 404 | assessment | ✅ |
| `NotificationNotFoundException` | 404 | notification | 🔄 `feature/notification` |
| `IllegalStateTransitionException`, `AssessmentRuleException` | 409 | assessment | ✅ |
| `InvalidRuleParamsException` | 400 | shared (it extends `IllegalArgumentException`) | ✅ #17 |
| `UnknownRuleTypeException` | 400 when a buyer saves it; 500 during evaluation (bad stored data) | criteria | 📝 Yaman |
| `ImmutableVersionException`, `InvalidVersionStateException` | 409 | criteria | 📝 Yaman |
| `InvalidUploadException` | 400 | shared (it extends `IllegalArgumentException`) | 🔄 `feature/document` |
| `MaxUploadSizeExceededException` | 400 (not Spring's default 413) | document | 🔄 `feature/document` |
| `DocumentNotFoundException` | 404 | document | 🔄 `feature/document` |
| `EmailAlreadyUsedException` (register, add reviewer) | 409 | organization (`OrganizationExceptionHandler`) | 🔄 `berivan-1` |
| Not found in other modules | 404 | each module, e.g. `CriteriaVersionNotFoundException` | 📝 |

---

## 7. Data, migrations and versioning

**Migrations** (Flyway, `backend/src/main/resources/db/migration`):

| File | Owner | Status |
|---|---|---|
| `V2__organization.sql` | Berivan | 🔄 branch `berivan-1` |
| `V3__document.sql` | Tunahan | 🔄 branch `feature/document` |
| `V4__criteria.sql` | Yaman | 📝 |
| `V5__assessment.sql`, `V6__assessment_buyer.sql` | Doğukan | ✅ |
| `V7__notification.sql` | Tunahan | 🔄 `feature/notification` |
| `V8__expiry_reminder.sql` | Tunahan | 🔄 `feature/expiry-check` |

Rules:
- Never edit a merged migration; add a new file.
- If you need a number that is already taken, take the next free one and tell the team.
- **No foreign keys across modules for now**, so merge order never breaks a migration. Cross-module FKs come in one later migration when all modules are merged.
- A database created before a lower-numbered migration arrived will refuse to start; reset it locally with `docker compose down -v`.

**Versioning and snapshots:**
- A published criteria version is immutable. Changes go into a new draft made with `copyAsDraft()`. At most one draft per criteria set (Yaman).
- New applications are accepted only on the **latest published version** of a criteria set that is **not archived** (`isAvailableForNewApplication`, checked only in `apply`; otherwise 409). Decided in #12.
- An assessment is pinned to **one** criteria version id, fixed when the supplier applies. A newer version or archiving the set never changes an existing assessment: open applications continue on their version, a QUALIFIED one stays QUALIFIED. Criteria sets are archived, never deleted.
- When an assessment is evaluated, it stores a copy of each criterion (name, type, mandatory, weight) and of the documents used (`DocumentSnapshot`, including `sha256`). An old decision is shown exactly as it was made (NFR-04).

---

## 8. Shared vocabulary

| Topic | Agreement |
|---|---|
| Document type codes | Upper-case codes shared by documents and criteria parameters: `ISO_9001`, `ISO_14001`, `ISO_45001`, `OHSAS_18001`, `TAX_CERTIFICATE`, `TRADE_REGISTRATION`. New codes are added to the document type catalog (Tunahan) |
| Alternatives | One `DOCUMENT_VALID` criterion with several types means "any one of them", e.g. `["ISO_45001", "OHSAS_18001"]` |
| Language | Everything a user can see is **English**: UI, `reason` and `requiredAction` texts, decision summaries, error `detail`s |
| Dates | API: ISO-8601 (`2027-08-14`, `2026-12-13T10:00:00Z`). Texts shown to users: `dd/MM/yyyy` |
| Time | Inject `java.time.Clock`; never call `now()` directly. Tests use `Clock.fixed(...)` |
| Weights | Integers 0–10 |

---

## 9. REST endpoints so far

| Endpoint | Who | Status |
|---|---|---|
| `GET /api/assessments`, `GET /api/assessments/{id}` | scoped by role | ✅ |
| `GET /api/assessments/{id}/history` | buyer side | ✅ |
| `POST /api/assessments` `{criteriaVersionId}`, `/{id}/submit`, `/resubmit`, `/reopen` | supplier (own) | ✅ · apply: unknown version 400, version not open 409 (🔄 #12) |
| `GET /api/criteria-sets?open=true`: open criteria sets with their latest published version id, for the apply screen | supplier | ✅ |
| `GET /api/criteria-sets` and the rest of the criteria API | buyer (own sets) | ✅ |
| `POST /api/assessments/{id}/start-review`, `/evaluate`, `/criteria/{requirementId}/override`, `/request-changes`, `/decide` | reviewer (own buyer org) | ✅ |
| `GET /api/notifications`, `POST /api/notifications/{id}/read` | any logged-in user (own) | 🔄 `feature/notification` |
| `GET /api/suppliers/search?name&sector&city&documentType*&status*` | buyer, reviewer, admin | ✅ |
| `POST /api/suppliers/compare` `{criteriaVersionId, supplierIds[2..5]}` | buyer side, own criteria | ✅ |
| `POST /api/documents` (multipart: `file`, `typeCode`, `issueDate`, optional `expiryDate`), `GET /api/documents` | supplier (own) | 🔄 `feature/document` |
| `GET /api/documents/{id}`, `GET /api/documents/{id}/file` | supplier (own), admin; buyer and reviewer: documents used in an evaluation of their own company (10.5) | 🔄 `feature/reviewer-document-access` |
| `GET /api/documents/types`: document type catalog | any logged-in user | 🔄 `feature/document` |
| `GET /api/organization/profile`, `PUT /api/organization/profile` `{name, sector, city, foundedYear, employeeCount}`: own company; `foundedYear` 1800 … this year, the source of the experience years | read: any user of the company; change: its SUPPLIER or BUYER user | 🔄 `feature/organization-profile` |
| `GET /api/dev/users` | dev profile only | ✅ |

Other modules add their endpoints here when they merge.

---

## 10. Open decisions

| # | Question | Proposal | Needs |
|---|---|---|---|
| 10.3 | Should there be one shared `ResourceNotFoundException` (404) that module-specific not-found exceptions extend? | Yes, in `shared.web`; `AssessmentNotFoundException` will extend it | everyone |
| 10.4 | When do cross-module foreign keys get added? | One migration after V2–V4 are merged | Doğukan |

**Decided:**

- 10.1 (which criteria version a new application may use) in #12; see section 7.
- 10.2 (`InvalidRuleParamsException` answered 500) in #17: it extends `IllegalArgumentException`, so it is a 400; see section 6.2.
- 10.5 (which supplier files the buyer side may open): the files in the document snapshot of an assessment at their own company. Narrower than the first proposal (every file of a supplier with a submitted assessment): nothing opens before an evaluation, and older uploads stay closed (NFR-07). The snapshot holds the supplier's current document of every type, also of types no criterion asks for.
