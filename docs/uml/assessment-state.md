# Assessment state diagram

Figure 5 of the project guide, as implemented in `backend/src/main/java/com/localready/assessment/Assessment.java`.
The `ALLOWED` map in that class is this diagram. A transition that is not drawn here throws `IllegalStateTransitionException` (HTTP 409).

```mermaid
stateDiagram-v2
    direction LR
    [*] --> DRAFT : apply()
    DRAFT --> SUBMITTED : submit()
    SUBMITTED --> IN_REVIEW : startReview()
    IN_REVIEW --> CHANGES_REQUESTED : requestChanges(note)
    CHANGES_REQUESTED --> SUBMITTED : resubmit()
    IN_REVIEW --> QUALIFIED : decide() [qualified]
    IN_REVIEW --> NOT_QUALIFIED : decide() [not qualified]
    QUALIFIED --> SUSPENDED : suspend(reason) [mandatory document expired]
    SUSPENDED --> IN_REVIEW : reopenReview() [document renewed]
    NOT_QUALIFIED --> [*]

    state IN_REVIEW {
        direction LR
        [*] --> NotEvaluated
        NotEvaluated --> Evaluated : recordEvaluation()
        Evaluated --> Evaluated : recordEvaluation() / overrideResult()
    }
```

## Transitions

| Action (method) | From | To | Who | Endpoint | Guard / effect |
|---|---|---|---|---|---|
| `Assessment.draft()` via `AssessmentService.apply` | — | DRAFT | Supplier | `POST /api/assessments` | No other open application of this supplier for the same criteria version |
| `submit()` | DRAFT | SUBMITTED | Supplier (own) | `POST /{id}/submit` | |
| `startReview()` | SUBMITTED | IN_REVIEW | Reviewer (buyer org) | `POST /{id}/start-review` | |
| `recordEvaluation()` via `runEvaluation` | IN_REVIEW | IN_REVIEW | Reviewer | `POST /{id}/evaluate` | Replaces earlier results; stores the document snapshot |
| `overrideResult()` | IN_REVIEW | IN_REVIEW | Reviewer | `POST /{id}/criteria/{rid}/override` | Reason required; cannot be PENDING_REVIEW; automatic result is kept |
| `requestChanges(note)` | IN_REVIEW | CHANGES_REQUESTED | Reviewer | `POST /{id}/request-changes` | Note required |
| `resubmit()` | CHANGES_REQUESTED | SUBMITTED | Supplier (own) | `POST /{id}/resubmit` | Clears the evaluation: the reviewer must evaluate again |
| `decide()` | IN_REVIEW | QUALIFIED / NOT_QUALIFIED | Reviewer | `POST /{id}/decide` | Evaluated, and no criterion is PENDING_REVIEW. The `DecisionPolicy` picks the target |
| `suspend(reason)` | QUALIFIED | SUSPENDED | System (expiry job) | — | Reason required |
| `reopenReview()` | SUSPENDED | IN_REVIEW | Supplier (own) | `POST /{id}/reopen` | Clears the evaluation |

## Why it is built this way

- **Encapsulation:** `status` has no setter. It changes only through the action methods above, and every one of them goes through the single private method `moveTo()`, which checks the `ALLOWED` table.
- **Two actions, one target:** `submit()` and `resubmit()` both lead to SUBMITTED, so the table alone cannot tell them apart. `requireStatus()` makes each action start from its own state.
- **A failed action changes nothing:** the checks run before any field is written (`AssessmentTransitionTest.onlyTransitionsInTheDiagramAreAllowed` tries every action in every state).
- **Future candidate:** if the State pattern is covered in class, each state becomes a class with the same transitions; the diagram and the callers stay the same.

## Tests

| Test | What it proves |
|---|---|
| `AssessmentTransitionTest.onlyTransitionsInTheDiagramAreAllowed` | 7 states × 7 actions: exactly the arrows above are allowed |
| `AssessmentTransitionTest.tc12_decideOnDraftIsRejected` | TC-12 |
| `AssessmentTransitionTest.tc13_requestChangesThenResubmit` | TC-13 |
| `AssessmentReviewTest` | Guards inside IN_REVIEW: evaluate before deciding, pending manual criteria, frozen results after the decision |
