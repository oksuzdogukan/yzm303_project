# LocalReady — Shared Contracts & Module Integration Agreements

> **Status:** Draft v1.0  
> **Purpose:** Establish clear data structures, Java interfaces, error contracts, and ownership boundaries across modules so all team members can develop independently using mock objects.

---

## 1. Module Ownership & Dependency Direction

`evaluation` depends **only on the standard JDK** (plus `shared` exceptions if separated).  
Both `criteria` and `assessment` depend on `evaluation`, never the reverse.

| Package / Component | Owner | Status |
| :--- | :--- | :--- |
| `com.localready.criteria.*` | Yaman | In Progress |
| `com.localready.evaluation.RuleCatalog` | Yaman | Planned |
| `com.localready.evaluation.*` (Contracts, Creators, Evaluators, Policies) | Ali | Confirmed (PR Opened) |
| `com.localready.assessment.*` | Doğukan | Pending Confirmation |
| `com.localready.organization.*` | Berivan | Pending Confirmation |
| `com.localready.document.*` | Tunahan | Pending Confirmation |

---

## 2. Rule Engine Contracts (`com.localready.evaluation`) — [CONFIRMED]

### 2.1 Supported Rule Types (`RuleType`)
MVP rule types supported by the evaluation engine:

| Constant | Purpose | Required `RuleParams` Keys |
| :--- | :--- | :--- |
| `DOCUMENT_VALID` | Checks if at least one listed document type is uploaded and valid for the required duration (`ANY` / OR semantics for MVP). | `documentTypes` (`List<String>`), `minRemainingDays` (`int`, non-negative) |
| `MIN_EXPERIENCE_YEARS` | Checks if the supplier meets minimum industry experience. | `years` (`int`, non-negative) |
| `MANUAL_CHECK` | Flags criterion for manual reviewer inspection. | `guidance` (`String`, non-blank) |

*Note: Configurable `ANY` / `ALL` matching (`DocumentMatchMode`) is deferred as a post-MVP extension.*

### 2.2 Rule Parameters (`RuleParams`)
* Stored as `JSONB` in PostgreSQL by the `criteria` module and passed into `evaluation` as an immutable `RuleParams` wrapper (`RuleParams.of(Map<String, ?>)`).
* **Immutability requirement:** `RuleParams` must deep-copy nested collections so copying a published criteria version into a new draft cannot mutate the published version.
* **Typed accessors:** `requireInt(key)`, `requireNonNegativeInt(key)`, `requireString(key)`, `requireStringList(key)`, `asMap()`.

**Example JSON payloads:**
```json
// DOCUMENT_VALID
{
  "documentTypes": ["ISO_9001", "ISO_45001"],
  "minRemainingDays": 30
}

// MIN_EXPERIENCE_YEARS
{
  "years": 5
}

// MANUAL_CHECK
{
  "guidance": "Inspect production capabilities and reference projects."
}
```

### 2.3 Criterion Specification (`RequirementSpec`)
Implemented by `Requirement` in `com.localready.criteria.model`:

* `Long id()` — Database ID (or `null` before persistence)
* `String name()` — Display name shown to buyers/suppliers
* `RuleType ruleType()` — Evaluation rule type
* `RuleParams params()` — Validated rule configuration
* `boolean mandatory()` — If `true`, failing this criterion disqualifies the supplier
* `int weight()` — Relative weight (`0–10`) used for comparison scoring

### 2.4 Evaluator Creation & Pre-Save Validation (`RuleEvaluatorCreator`)
* `RuleType type()` — Identifies the creator's rule type
* `RequirementResult check(RequirementSpec requirement, EvaluationContext ctx)` — Instantiates the evaluator and evaluates the supplier context
* `void validate(RuleParams params)` — Called by `CriteriaService` before saving/publishing a requirement so parameter validation lives in one place (`InvalidRuleParamsException` thrown on invalid input)

### 2.5 Central Registry (`RuleCatalog` — Singleton)
* Owned by **Yaman** in `com.localready.evaluation.RuleCatalog`.
* Eagerly initialized Singleton holding an immutable `Map<RuleType, RuleEvaluatorCreator>`.
* Public API:
  * `RuleCatalog.getInstance()`
  * `creatorFor(RuleType type)` (throws `UnknownRuleTypeException` if unsupported)
  * `supportedTypes()` (`Set<RuleType>`)

---

## 3. Error & Validation Contracts — [CONFIRMED / PROPOSED]

| Scenario | Behavior | Proposed HTTP Mapping |
| :--- | :--- | :--- |
| Supplier lacks required document | Return status `MISSING` (normal evaluation outcome) | `200 OK` |
| Document expired or experience insufficient | Return status `NOT_MET` (normal evaluation outcome) | `200 OK` |
| Manual inspection required | Return status `PENDING_REVIEW` (normal evaluation outcome) | `200 OK` |
| Missing or wrong-type parameter in `RuleParams` | Throw `InvalidRuleParamsException` | `400 Bad Request` |
| Unsupported `RuleType` requested | Throw `UnknownRuleTypeException` | `400 Bad Request` |
| Attempt to edit/delete a published criteria version | Throw `ImmutableVersionException` | `409 Conflict` |
| Invalid lifecycle transition (e.g., publishing empty draft) | Throw `InvalidVersionStateException` | `409 Conflict` |
| Requested resource does not exist | Throw `ResourceNotFoundException` | `404 Not Found` |

---

## 4. Cross-Module Integration Contracts — [NEEDS TEAM CONFIRMATION]

### 4.1 Assessment Module (`@Doğukan`)
* **Evaluation persistence types (from Ali's PR):** Confirm whether `CriterionResult` and `DocumentFact` fields meet your persistence requirements.
* **Criteria query boundary:** `assessment` must not query `criteria` repositories directly. `criteria` will expose:
  * `findPublishedVersion(Long versionId)`
  * `findLatestPublishedVersion(Long criteriaSetId)`
  * `getRequirements(Long versionId)`
* **Versioning guarantee:** Assessments remain pinned to the exact `CriteriaSetVersion` ID used at evaluation time; publishing a newer version does not alter historical assessments.

### 4.2 Auth & Organization Module (`@Berivan`)
* **Identifier type:** Confirm `Long` (matching `RequirementSpec.id()`) for `userId` and `organizationId` across all modules.
* **Organization roles:** Confirm `BUYER`, `SUPPLIER`, `REVIEWER`, `ADMIN`.
* **Ownership security:** `criteria` services will resolve the acting user's `organizationId` and role from the authenticated security context rather than trusting client-supplied IDs.

### 4.3 Document Management Module (`@Tunahan`)
* **Document type identifiers:** Confirm canonical uppercase string codes shared between `Document` records and `RuleParams.documentTypes` (e.g., `ISO_9001`, `ISO_45001`, `ISO_14001`, `TAX_CERTIFICATE`, `TRADE_REGISTRATION`).
* **Expiry representation:** Confirm how perpetual/non-expiring documents are represented (`expiryDate == null` treated as valid indefinitely).

---

## 5. Agreed Criteria Management Policies (Carried From Stage 5)

* **Draft limit:** At most one active `DRAFT` version per `CriteriaSet` at a time.
* **Applications:** New supplier applications evaluate against the latest `PUBLISHED` version only.
* **Requirement weights:** Integer scale `0–10`.
* **Archiving:** Criteria sets can be archived while preserving historical versions and past assessment links.