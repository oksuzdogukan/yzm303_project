# Sequence: evaluate and decide

Figure 6 of the project guide, drawn from the code. Three patterns work in one flow: **Singleton** (`RuleCatalog`), **Factory Method** (Creator → Evaluator) and **Abstract Factory** (`NotificationFactory`).

In the code, evaluating and deciding are two requests, because the reviewer must judge manual criteria in between.

Participants with a module name in brackets are ports: the assessment module calls an interface, and the module named implements it (see [shared-contracts.md](../design/shared-contracts.md#4-ports-between-modules)).

## 1. Run the automatic evaluation

```mermaid
sequenceDiagram
    autonumber
    actor R as Reviewer (React UI)
    participant C as AssessmentController
    participant ACC as AssessmentAccess
    participant S as AssessmentService
    participant ER as EvaluationRunner
    participant SF as SupplierFactsProvider<br/>(document module: DocumentSupplierFacts)
    participant CV as CriteriaVersionProvider<br/>(criteria module: CriteriaVersionProviderImpl)
    participant RC as RequirementChecker
    participant CAT as RuleCatalog «Singleton»
    participant CR as ConcreteCreator «Creator»
    participant E as Evaluator «Product»
    participant A as Assessment
    participant AU as AuditService

    R->>C: POST /api/assessments/{id}/evaluate
    C->>C: CurrentUserProvider.current()
    C->>S: get(id)
    C->>ACC: requireReviewerOf(user, assessment)
    Note right of ACC: 403 if not a reviewer<br/>of the buyer organization
    C->>S: runEvaluation(id, reviewerId)
    S->>ER: evaluate(supplierId, criteriaVersionId)
    ER->>SF: factsOf(supplierId)
    SF-->>ER: documents (with sha256) + experience years
    ER->>ER: EvaluationContext.builder(clock)...build()
    ER->>CV: requirementsOf(criteriaVersionId)
    CV-->>ER: List<RequirementSpec>
    loop every criterion
        ER->>RC: check(requirement, context)
        RC->>CAT: getInstance().creatorFor(ruleType)
        CAT-->>RC: creator
        RC->>CR: check(requirement, context)
        CR->>CR: createEvaluator(params) «factory method»
        CR->>E: «create»
        CR->>E: evaluate(context)
        E-->>CR: RequirementResult (status + reason)
        CR-->>RC: RequirementResult
        RC-->>ER: RequirementResult
        ER->>ER: CriterionResult.automatic(requirement, result)
    end
    ER-->>S: Evaluation(results, documents)
    S->>A: recordEvaluation(results, documents, now)
    Note right of A: allowed only IN_REVIEW;<br/>stores criterion copies + document snapshot
    S->>AU: record(ASSESSMENT, id, EVALUATED, reviewerId)
    S-->>C: assessment
    C-->>R: 200 OK + criteria with reasons
```

## 2. Judge manual criteria (optional, once per manual criterion)

```mermaid
sequenceDiagram
    autonumber
    actor R as Reviewer (React UI)
    participant C as AssessmentController
    participant S as AssessmentService
    participant A as Assessment
    participant AC as AssessmentCriterion
    participant AU as AuditService

    R->>C: POST /{id}/criteria/{requirementId}/override {status, reason}
    Note over C: @Valid: reason must not be blank (400)
    C->>S: overrideResult(id, requirementId, result, reviewerId)
    S->>A: overrideResult(requirementId, result, reviewerId, now)
    A->>AC: override(result, reviewerId, now)
    Note right of AC: keeps the automatic result;<br/>PENDING_REVIEW is refused
    S->>AU: record(..., RESULT_OVERRIDDEN, reviewerId, "requirement=4 -> MET: ...")
    C-->>R: 200 OK
```

## 3. Decide

```mermaid
sequenceDiagram
    autonumber
    actor R as Reviewer (React UI)
    participant C as AssessmentController
    participant S as AssessmentService
    participant P as DecisionPolicy<br/>(StrictDecisionPolicy)
    participant A as Assessment
    participant AU as AuditService
    participant N as AssessmentNotifier<br/>(AssessmentNotifications)
    participant NS as NotificationService
    participant NF as NotificationFactory «AbstractFactory»

    R->>C: POST /api/assessments/{id}/decide
    Note over C: same access check as in diagram 1
    C->>S: decide(id, reviewerId)
    S->>A: requireReadyToDecide()
    Note right of A: 409 if not in review, not evaluated,<br/>or a criterion is PENDING_REVIEW
    S->>A: effectiveResults()
    S->>P: decide(results)
    P-->>S: Decision(qualified, summary)
    S->>A: decide(qualified, summary, now)
    Note right of A: state transition IN_REVIEW → QUALIFIED / NOT_QUALIFIED<br/>(checks the same rules again)
    S->>AU: record(..., DECIDED, reviewerId, summary)
    S->>N: decided(assessment)
    N->>N: publish event (nothing is sent yet)
    Note over S,N: transaction commits
    N->>NS: notifyOrganization(supplierId, notice)
    loop each channel family (e-mail, in-app) and each user
        NS->>NF: createFormatter(), createSender()
        NS->>NS: format + send (a failure is logged, never thrown)
    end
    S-->>C: assessment
    C-->>R: 200 OK + decision and reasons
```

## Notes for the oral exam

- The controller never decides anything: who is calling, may they do it (`AssessmentAccess`), then one service call.
- `AssessmentService` knows only interfaces (`RequirementChecker`, `DecisionPolicy`, the providers): DIP. Its unit test replaces all of them with fakes.
- The engine loop never uses `switch` on the rule type: the catalog returns the Creator, the Creator's factory method builds the Evaluator (Factory Method, not Simple Factory).
- Everything in one request runs in one transaction: if the audit write fails, the evaluation is not saved either. Notifications are the exception: they are sent after the commit, so a failing mail server cannot undo a decision and a rolled back decision is never announced.
