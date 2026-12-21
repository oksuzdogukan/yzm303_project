# Software Requirements Specification (SRS)

LocalReady, the local supplier qualification platform. YZM303 term project.

This document says what the system must do and how far the code does it today. The requirement ids (FR, NFR) come from section 2 of the project guide. A requirement is marked **Done** only if the code and a test show it; gaps are listed openly in [section 8](#8-known-limitations).

## 1. Purpose and scope

A buyer, such as a factory, approves a local supplier only after checking its documents and experience. Today this often runs on e-mail and spreadsheets: documents get lost, expired certificates go unnoticed, and a rejected supplier does not learn why.

LocalReady keeps a supplier's documents in one profile, checks them against criteria the buyer defines, and gives a decision with a reason for every criterion.

**In scope**

- Company registration and profile
- Document upload and expiry tracking
- Configurable, versioned criteria sets
- Assessment with a reasoned decision
- Expiry reminders and suspension
- Supplier search and comparison

**Out of scope**

- Checking a document with e-Devlet or the certification body
- E-signature, tenders, bids and payments
- A mobile application
- A microservice architecture
- A free rule language written by users: it would be a security risk, so buyers combine fixed rule types instead

## 2. Actors

| Actor | Description | How the account is created |
|---|---|---|
| Supplier | Uploads documents, applies to criteria sets, completes what is missing, reads the result and its reasons | Registers with a company |
| Buyer | Defines and publishes criteria sets, adds reviewers, searches and compares suppliers | Registers with a company |
| Reviewer | Works for the buyer company: evaluates applications, judges manual criteria, decides | Added by the buyer |
| Admin | Can read every assessment and document; lists companies and users and disables or enables users | Created at startup from the configuration |
| System (scheduler) | Checks document expiry every day, sends reminders, suspends qualifications | — |

## 3. Main flow

1. The supplier fills in its profile and uploads its documents.
2. The buyer creates a criteria set and publishes it. The published version can no longer change.
3. The supplier applies to the criteria set and submits the application.
4. The reviewer starts the review. The system evaluates each criterion and gives a result and a reason.
5. The reviewer judges the manual criteria. If something is missing, the reviewer asks for changes and the supplier submits again.
6. The reviewer asks for the decision. The system applies the decision policy; both sides can read the decision and its reasons, and the supplier is notified.
7. Before a document expires, the supplier is reminded. If a mandatory document expires, the qualification is suspended.
8. The buyer searches for suppliers and compares them against its own criteria.

The use cases are in [`../uml/use-cases.md`](../uml/use-cases.md), the states of an assessment in [`../uml/assessment-state.md`](../uml/assessment-state.md).

## 4. Functional requirements

| ID | Requirement | Status | Verified by |
|---|---|---|---|
| FR-01 | A company registers and manages its profile: name, sector, city, founding year, number of employees | Done, except production capacity (L-3) | `OrganizationProfileServiceTest`, `OrganizationProfileFlowTest` |
| FR-02 | A supplier records its experience and reference projects | Partly: years of experience come from the founding year; reference projects are not recorded (L-2) | `SupplierExperienceTest` |
| FR-03 | A supplier uploads a document with its type, issue date and expiry date. Only PDF, JPG or PNG, at most 10 MB | Done | `UploadValidatorsTest` (TC-15), `DocumentFlowTest` |
| FR-04 | The system works out a document's status: valid, expiring within 30 days, expired | Done | `DocumentStatusTest` |
| FR-05 | A buyer defines criteria: rule type, parameters, mandatory or optional, weight, alternative documents | Done | `CriteriaDomainTest`, `CriteriaControllerTest`, `ConcreteCreatorsTest` (TC-05) |
| FR-06 | Criteria sets are versioned. A published version cannot change; a change starts a new version | Done | `CriteriaVersionLifecycleTest` |
| FR-07 | A supplier applies to a criteria set | Done | `AssessmentServiceTest`, `UploadToDecisionTest` (TC-17) |
| FR-08 | The system evaluates every criterion it can check automatically | Done | `DocumentValidEvaluatorTest` (TC-01..TC-04), `GuideScenarioGoldenTest` |
| FR-09 | A reviewer judges manual criteria, overrides an automatic result with a reason, and asks for missing documents. The reviewer can open the documents the evaluation used | Done | `AssessmentReviewTest`, `AssessmentTransitionTest` (TC-13), `DocumentFlowTest` |
| FR-10 | Every decision shows a result and a reason per criterion, to the supplier and to the buyer | Done | `EvaluatorContractTest`, `StrictDecisionPolicyTest` |
| FR-11 | The supplier is reminded 30, 7 and 1 days before a document expires, by e-mail and in the application. When a mandatory document expires, the qualification is suspended and both sides are told | Done | `ExpiryCheckJobTest` (TC-19, TC-20), `NotificationFlowTest` |
| FR-12 | A buyer searches suppliers by name, sector, city, valid document and status, and compares 2 to 5 of them against one of its criteria versions | Done | `SearchServiceTest`, `SupplierFilterTest`, `OrganizationSupplierDirectoryTest` |
| FR-13 | Every action on an assessment is recorded: who, when, what | Done | `AssessmentPersistenceTest` |

## 5. Non-functional requirements

| ID | Requirement | How it is met | Verified by |
|---|---|---|---|
| NFR-01 | Security: access by role and ownership; a supplier sees only its own data; passwords are stored with BCrypt | JWT login. `AssessmentAccess` and `DocumentAccess` hold the access rules. The company always comes from the token, never from the request. Passwords have 15 to 72 characters and no composition rules (`Passwords`, desk research D-12) | `JwtSecurityTest`, `AssessmentControllerTest`, `DocumentFlowTest` (TC-16), `RegisterRequestTest` |
| NFR-02 | Every input is validated on the server | Bean Validation on requests, business rules in the domain, file type checked from the file's content. Errors are returned as problem details (RFC 9457) | `UploadValidatorsTest`, `CriteriaControllerTest` |
| NFR-03 | A new criterion needs no code change. A new rule type does not change the existing evaluators | Criteria are data (rule type + parameters, stored as JSONB). A new rule type is a Creator and an Evaluator, plus an enum value, a line in `RuleCatalog` and its fields in the criteria form | `EvaluatorContractTest`, `RuleCatalogTest` |
| NFR-04 | Past assessments stay as they were, with the criteria version and the document data they used | Published versions are immutable; an assessment stores copies of its criteria and documents | `AssessmentPersistenceTest`, `AssessmentServiceTest` |
| NFR-05 | The system starts with one command | `docker compose up --build` | Run by hand; see the [README](../../README.md) |
| NFR-06 | Time-dependent logic can be tested deterministically | An injected `Clock`; production code never calls `now()` without it | `EvaluationContextTest`, `ExpiryCheckJobTest` |
| NFR-07 | Personal data is used only for its purpose and seen only by authorised people (KVKK) | See [section 7](#7-personal-data-kvkk) | `AssessmentControllerTest`, `DocumentFlowTest` |

## 6. Business rules

| Rule | Where it is decided |
|---|---|
| A supplier is QUALIFIED only if every mandatory criterion is met. There is no conditional approval. | A-11, `StrictDecisionPolicy` |
| An optional criterion never changes the decision; it only affects the comparison score. | A-12 |
| No decision is made while a criterion waits for the reviewer. | A-13, `Assessment.requireReadyToDecide` |
| An override needs a reason, and the automatic result is kept next to it. | `Assessment.overrideResult` |
| A supplier can apply only to the latest published version of a set that is not archived. It can apply to the same version again only after a NOT QUALIFIED decision. | `AssessmentService.apply` |
| After a resubmission, or after a suspended qualification is reopened, the reviewer must run the evaluation again before deciding. | `Assessment.resubmit`, `Assessment.reopenReview` |
| Only a supplier or a buyer can register. Reviewers are added by their buyer. | `AuthService`, `OrganizationUserService` |

All rule engine assumptions (A-x) are in [`assumptions.md`](assumptions.md). We could not do the site visit; the assumptions were checked against published rules instead, in [`desk-research.md`](desk-research.md).

## 7. Personal data (KVKK)

- **What is stored:** a user's full name and e-mail address, and a BCrypt hash of the password. An uploaded document may contain personal data too, for example the name on a tax certificate.
- **Why:** to log in, to send notifications, and to show a buyer that a supplier meets its criteria. Nothing is shared with a third party.
- **Who can see it:** a supplier's files can be opened by the supplier itself and the admin. A buyer company can open only the files recorded in an evaluation of its own: none before the evaluation, and no older uploads (see also L-1). A team list is visible only inside the company.
- **Protection:** files are stored outside the web root under random names and are downloaded only through an endpoint that checks access.
- **Informing (KVKK article 10):** the register and add-reviewer forms show an information notice (aydınlatma metni). No consent is asked: the data is needed to provide the account (article 5(2)(c)); see finding D-11 in [`desk-research.md`](desk-research.md).
- **Missing:** there is no screen to delete an account or export its data. A real deployment would need one, and the notice would name the operator's legal entity.

## 8. Known limitations

| ID | Limitation | Effect |
|---|---|---|
| L-1 | An evaluation records the supplier's current document of every type, not only the types the criteria ask for | The buyer company can also open a document that no criterion needs, for example a tax certificate |
| L-2 | Reference projects are not recorded | A `MANUAL_CHECK` criterion covers them: the reviewer checks and writes the reason |
| L-3 | The profile has no production capacity field | A buyer cannot search or check by capacity |
| L-4 | The admin can list companies and users and disable or enable a user, but cannot edit them. Document types are fixed in migration V3. A disabled user's token stays valid until it expires (at most 60 minutes) | A new document type needs a migration |
| L-5 | A buyer cannot invite a supplier | The supplier finds the criteria set in its list of open sets |
| L-6 | The buyer side is not notified when an application is submitted | Reviewers look at the application list |
| L-7 | The system does not check who issued a certificate | See finding D-2 in [`desk-research.md`](desk-research.md) |
