# LocalReady — Test Report

Test cases TC-01 … TC-20 come from section 13 of the project guide. Every member writes the unit and integration tests of their own module; this report collects them.

- **Sections 1–3** are written by hand.
- **Section 4** is generated from the latest test run; do not edit it.

## 1. How to run and update

```bash
cd backend
./mvnw clean test               # clean: old build output would show deleted tests. Docker must be running
cd ..
python3 docs/testing/update_test_report.py
```

Without a local JDK, run the tests in Docker:

```bash
cd backend
docker run --rm -v "$PWD":/app -w /app -v ~/.m2:/root/.m2 \
  -v /var/run/docker.sock:/var/run/docker.sock \
  -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal \
  maven:3.9-eclipse-temurin-21 mvn -B clean test
```

**Linking a test to a test case:** start its `@DisplayName` with the id, e.g. `@DisplayName("TC-07 (error): ...")`, or start the method name with it, e.g. `tc12_decideOnDraftIsRejected`. The script finds it automatically. Only tag a test with a TC id if it covers the **whole** case; partial coverage goes in the "Notes" column of section 2.

**Before submission:** run the script on the final `main` and add a screenshot of a green CI run (section 5).

## 2. Test case catalog

| ID | Type | Scenario | Precondition | Steps | Expected | Owner | Notes |
|---|---|---|---|---|---|---|---|
| TC-01 | Unit | `DocumentValidEvaluator`: valid ISO 9001 with 90 days left | Context with ISO 9001 expiring in 90 days; `minRemainingDays = 30` | Evaluate | MET, reason names the document and its expiry | Ali | |
| TC-02 | Unit (boundary) | 29 days left, `minRemainingDays = 30` | ISO 9001 expiring in 29 days | Evaluate | NOT_MET | Ali | "Exactly 30 days is MET" is tested too |
| TC-03 | Unit (error) | Required document never uploaded | Context without that type | Evaluate | MISSING, no exception (LSP) | Ali | |
| TC-04 | Unit | Alternatives: no ISO 45001, valid OHSAS 18001 | Criterion lists both types | Evaluate | MET | Ali | |
| TC-05 | Unit (error) | Factory Method: `DocumentValidCreator` without `minRemainingDays` | Params missing the key | `check()` / `validate()` | `InvalidRuleParamsException` | Ali | |
| TC-06 | Unit | Factory Method: each Creator builds the right Evaluator | All three Creators | `createEvaluator()` | Correct Evaluator class (instanceof) | Ali | |
| TC-07 | Unit (error) | Singleton: `creatorFor()` with an unregistered type | `RuleCatalog` | Call with an unknown type | `UnknownRuleTypeException` | Yaman | |
| TC-08 | Unit | Singleton: `getInstance()` twice and from 100 parallel threads | — | Call concurrently | Always the same object (`assertSame`) | Yaman | |
| TC-09 | Unit | Singleton: adding to `supportedTypes()` | — | `supportedTypes().add(...)` | `UnsupportedOperationException` | Yaman | |
| TC-10 | Unit | Abstract Factory: products of `EmailNotificationFactory` | — | `createFormatter()`, `createSender()` | `HtmlEmailFormatter` + `SmtpMessageSender` (consistent family) | Tunahan | |
| TC-11 | Unit | Abstract Factory: fake factory given to `NotificationService` | Fake factory | Send a notification | Message reaches the fake sender | Tunahan | |
| TC-12 | Unit (error) | State: `decide()` on a DRAFT | Assessment in DRAFT | `decide()` | `IllegalStateTransitionException` | Doğukan | All 49 state × action pairs are also tested |
| TC-13 | Unit | State: IN_REVIEW → requestChanges → resubmit | Assessment IN_REVIEW | `requestChanges(note)`, `resubmit()` | CHANGES_REQUESTED → SUBMITTED | Doğukan | |
| TC-14 | Unit | `copyAsDraft()` then add a criterion to the copy | Published version | Copy, add a requirement | Original version unchanged | Yaman | Deep copy of `RuleParams` is in Ali's #10 |
| TC-15 | Unit (error) | Upload a 30 MB file / an `.exe` renamed to `.pdf` | — | Upload | 400 + clear message | Tunahan | |
| TC-16 | Integration (security) | Supplier A downloads supplier B's document | Two suppliers, B has a document | `GET` B's file as A | 403 Forbidden | Tunahan | Same rule for assessments already tested: `AssessmentControllerTest.otherSupplierCannotSeeOrSubmit`, `DevProfileFlowTest` |
| TC-17 | Integration | Upload → apply → evaluate → decide | Running app, Mailpit | Full flow | Decision + reasons per criterion + e-mail in Mailpit | everyone | Apply → decide over HTTP with a real database: `DevProfileFlowTest.demoScenarioEndToEnd` (#8). Upload → decision → e-mail with the real modules and Mailpit: `UploadToDecisionTest` |
| TC-18 | Integration | Assessment made with v1, then v2 is published | Decided assessment on v1 | Publish v2, read the assessment | Still shows v1 results | Yaman + Doğukan | Copies of criteria and documents survive a reload: `AssessmentPersistenceTest`. Needs the criteria module for the full case |
| TC-19 | Integration | Scheduler, clock 7 days before expiry, run twice the same day | Document expiring in 7 days | Run the job twice | One reminder (idempotent) | Tunahan | `ExpiryCheckJobTest.reminderIsSentOncePerThreshold`: also the next threshold (1 day) and no reminder for a replaced document |
| TC-20 | Integration | A QUALIFIED supplier's mandatory document expires | QUALIFIED assessment | Run the expiry job | SUSPENDED + both sides notified | Tunahan + Doğukan | Assessment side: `AssessmentServiceTest.requestChangesAndSuspendNotify`. Full case: `ExpiryCheckJobTest.expiredMandatoryDocumentSuspends` (real rule engine, Mailpit). Which criteria suspend: `ExpiredMandatoryDocumentTest` |

## 3. Coverage beyond the catalog

| Area | What else is tested | Classes |
|---|---|---|
| Assessment workflow | Every state × action pair; guards inside IN_REVIEW; override keeps the automatic result; results frozen after the decision; snapshot is a copy | `AssessmentTransitionTest`, `AssessmentReviewTest` |
| Assessment service | Evaluation uses the injected clock and the supplier's facts; overrides reach the decision policy; failed actions write no audit entry; duplicate applications rejected | `AssessmentServiceTest` |
| Persistence | Full workflow against PostgreSQL with Flyway; reload from the database; audit trail order | `AssessmentPersistenceTest` |
| API and security | Role and ownership checks (403), validation (400 with fields), conflicts (409), not found (404), no login (401) | `AssessmentControllerTest`, `SearchControllerTest` |
| Search and compare | Turkish-insensitive matching, expired documents, AND of filters, lazy document loading, stored vs preview results, weighted score | `SupplierFilterTest`, `SearchServiceTest` |
| Rule engine contracts | Parameter validation, context, results, LSP contract for every evaluator | `RuleParamsTest`, `EvaluationContextTest`, `RequirementResultTest`, `CriterionResultTest`, `EvaluatorContractTest` (#9) |

## 4. Results (generated)

<!-- generated:start -->

**Last run:** 14/12/2026 07:49 UTC · commit `e804e4e` · **175 test runs, 175 passed, 0 failed, 0 skipped**

### Test case results

| Test case | Automated by | Result |
|---|---|---|
| TC-01 | `DocumentValidEvaluatorTest.validDocumentIsMetWithItsExpiry` | ✅ passed |
| TC-02 | `DocumentValidEvaluatorTest.oneDayShortOfTheMinimumIsNotMet` | ✅ passed |
| TC-03 | `DocumentValidEvaluatorTest.noDocumentIsMissingNotAnException` | ✅ passed |
| TC-04 | `DocumentValidEvaluatorTest.anyAlternativeDocumentIsEnough` | ✅ passed |
| TC-05 | `ConcreteCreatorsTest.documentValidWithoutMinRemainingDaysIsRejected` | ✅ passed |
| TC-06 | `ConcreteCreatorsTest.eachCreatorBuildsItsOwnProduct` | ✅ passed |
| TC-07 | — | ⬜ not automated yet |
| TC-08 | — | ⬜ not automated yet |
| TC-09 | — | ⬜ not automated yet |
| TC-10 | — | ⬜ not automated yet |
| TC-11 | — | ⬜ not automated yet |
| TC-12 | `AssessmentTransitionTest.tc12_decideOnDraftIsRejected` | ✅ passed |
| TC-13 | `AssessmentTransitionTest.tc13_requestChangesThenResubmit` | ✅ passed |
| TC-14 | — | ⬜ not automated yet |
| TC-15 | — | ⬜ not automated yet |
| TC-16 | — | ⬜ not automated yet |
| TC-17 | — | ⬜ not automated yet |
| TC-18 | — | ⬜ not automated yet |
| TC-19 | — | ⬜ not automated yet |
| TC-20 | — | ⬜ not automated yet |

### All tests by module

| Module | Owner | Test class | Methods | Runs | Result |
|---|---|---|---|---|---|
| app | — | `LocalReadyApplicationTests` | 1 | 1 | ✅ passed |
| assessment | Doğukan | `AssessmentPersistenceTest` | 1 | 1 | ✅ passed |
| assessment | Doğukan | `AssessmentReviewTest` | 8 | 8 | ✅ passed |
| assessment | Doğukan | `AssessmentServiceTest` | 9 | 9 | ✅ passed |
| assessment | Doğukan | `AssessmentTransitionTest` | 6 | 54 | ✅ passed |
| assessment | Doğukan | `AssessmentControllerTest` | 13 | 13 | ✅ passed |
| dev | Doğukan | `DevProfileFlowTest` | 3 | 3 | ✅ passed |
| evaluation | Ali | `CriterionResultTest` | 2 | 2 | ✅ passed |
| evaluation | Ali | `EvaluationContextTest` | 10 | 10 | ✅ passed |
| evaluation | Ali | `EvaluatorContractTest` | 3 | 13 | ✅ passed |
| evaluation | Ali | `InvalidRuleParamsExceptionTest` | 2 | 2 | ✅ passed |
| evaluation | Ali | `RequirementResultTest` | 5 | 5 | ✅ passed |
| evaluation | Ali | `RuleParamsTest` | 13 | 13 | ✅ passed |
| evaluation | Ali | `ConcreteCreatorsTest` | 6 | 8 | ✅ passed |
| evaluation | Ali | `RuleEvaluatorCreatorTest` | 3 | 3 | ✅ passed |
| evaluation | Ali | `DocumentValidEvaluatorTest` | 8 | 8 | ✅ passed |
| evaluation | Ali | `ManualCheckEvaluatorTest` | 1 | 1 | ✅ passed |
| evaluation | Ali | `MinExperienceEvaluatorTest` | 4 | 4 | ✅ passed |
| search | Doğukan | `SearchServiceTest` | 6 | 6 | ✅ passed |
| search | Doğukan | `SupplierFilterTest` | 5 | 5 | ✅ passed |
| search | Doğukan | `SearchControllerTest` | 5 | 5 | ✅ passed |
| shared | shared | `HealthControllerTest` | 1 | 1 | ✅ passed |

<!-- generated:end -->

## 5. CI

_Add a screenshot of the GitHub Actions run on `main` here before submission (CI: Berivan)._
