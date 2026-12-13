# Sequence: daily expiry check and notification

> **Status: design.** The document and notification modules (Tunahan) are not merged yet. The assessment side (`qualifiedOf`, `suspend`, `AssessmentNotifier`) is on `main`. **Tunahan: please correct the class names when your code lands.**

Requirement FR-11: e-mail and in-app reminder 30, 7 and 1 days before a document expires; when a mandatory document expires, the supplier's qualification is suspended and both sides are told.

```mermaid
sequenceDiagram
    autonumber
    participant J as ExpiryCheckJob<br/>@Scheduled (daily)
    participant DR as DocumentRepository
    participant NS as NotificationService
    participant NF as NotificationFactory «AbstractFactory»
    participant F as MessageFormatter «Product»
    participant MS as MessageSender «Product»
    participant AS as AssessmentService
    participant A as Assessment

    J->>J: today = LocalDate.now(clock)
    J->>DR: documents expiring in 30, 7 or 1 days
    loop every such document
        J->>NS: remindExpiry(document, daysLeft)
        alt reminder for (document, daysLeft) already sent
            NS-->>J: skip (idempotent, TC-19)
        else first time
            loop each channel family (e-mail, in-app)
                NS->>NF: createFormatter()
                NF-->>NS: HtmlEmailFormatter / ShortTextFormatter
                NS->>NF: createSender()
                NF-->>NS: SmtpMessageSender / DatabaseMessageSender
                NS->>F: format(reminder)
                NS->>MS: send(message)
            end
        end
    end

    J->>DR: documents that expired today
    loop every expired document
        J->>AS: qualifiedOf(supplierId)
        loop every qualified assessment
            alt the expired type is needed by a mandatory criterion<br/>and no valid alternative exists
                J->>AS: suspend(assessmentId, reason, null)
                AS->>A: suspend(reason)
                Note right of A: QUALIFIED → SUSPENDED<br/>audit actor = system (null)
                AS->>NS: AssessmentNotifier.suspended(assessment)
                Note over NS: supplier and buyer are told (TC-20)
            end
        end
    end
```

## Points to agree on

- **Idempotency (TC-19):** running the job twice on the same day must not send a second reminder. Store "reminder sent for (document id, days left)" and check it first.
- **Which assessments to suspend:** only if the expired document type is required by a *mandatory* `DOCUMENT_VALID` criterion of that assessment's version and no other listed alternative is still valid. The simplest correct way is to re-run the rule engine for that assessment (`EvaluationRunner`) and suspend if a mandatory criterion is no longer MET.
- **Failures:** a failing e-mail must not stop the job or roll back the suspension (`AssessmentNotifier` must not throw).
