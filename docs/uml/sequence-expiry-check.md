# Sequence: daily expiry check and notification

> **Status:** implemented on branch `feature/expiry-check` (`com.localready.document.expiry`).

Requirement FR-11: e-mail and in-app reminder 30, 7 and 1 days before a document expires; when a mandatory document expires, the supplier's qualification is suspended and both sides are told.

```mermaid
sequenceDiagram
    autonumber
    participant J as ExpiryCheckJob<br/>@Scheduled (daily, 06:00)
    participant DS as DocumentService
    participant R as ExpiryReminderRepository
    participant NS as NotificationService
    participant NF as NotificationFactory «AbstractFactory»
    participant AS as AssessmentService
    participant C as CriteriaVersionProvider
    participant E as ExpiredMandatoryDocument

    J->>J: today = LocalDate.now(clock)
    J->>DS: currentExpiringBetween(today, today + 30)
    loop every current document expiring soon
        J->>J: threshold = smallest of 1, 7, 30 ≥ days left
        J->>R: existsByDocumentIdAndThresholdDays(id, threshold)
        alt already sent
            R-->>J: true: skip (idempotent, TC-19)
        else first time
            J->>R: save(ExpiryReminder)
            J->>NS: notifyOrganization(supplierId, notice)
            loop each channel family (e-mail, in-app)
                NS->>NF: createFormatter(), createSender()
                NS->>NS: format(notice), send(user, message)
            end
        end
    end

    J->>DS: suppliersWithExpiryBefore(today)
    loop every such supplier
        J->>DS: currentOf(supplierId)
        J->>AS: qualifiedOf(supplierId)
        loop every QUALIFIED assessment
            J->>C: requirementsOf(criteriaVersionId)
            J->>E: reasonToSuspend(requirements, current documents, today)
            alt a mandatory DOCUMENT_VALID criterion lost its last valid document
                J->>AS: suspend(assessmentId, reason, null)
                Note right of AS: QUALIFIED → SUSPENDED<br/>audit actor = system (null)
                AS->>NS: AssessmentNotifier.suspended(assessment), after commit
                Note over NS: supplier and buyer are told (TC-20)
            end
        end
    end
```

## Decisions

- **Idempotency (TC-19):** table `expiry_reminder` (V8), unique on `(document_id, threshold_days)`. The row is saved before sending, so a second run the same day finds it and sends nothing.
- **Missed days:** the job does not need to run on the exact day. A document with 25 days left gets the 30-day reminder, one with 5 days left the 7-day reminder, each once.
- **Only current documents:** an older upload of the same type that was replaced by a renewed one gets no reminder and does not cause a suspension (`DocumentService.currentOf`).
- **Which assessments are suspended:** only if a mandatory `DOCUMENT_VALID` criterion of the assessment's version lists the expired type and none of its listed types is still valid today. The rule engine is *not* run again: a mandatory manual check would come back as "pending review" and the reviewer's overrides would be lost. `minRemainingDays` is ignored: it is checked when applying, but a qualification ends only when a document really expires.
- **Expiry day:** a document is still valid on its expiry day (assumption A-2); the suspension happens the day after.
- **Failures:** one failing document or supplier is logged and does not stop the job. Sending never rolls back the suspension (`AssessmentNotifier` sends after the commit).
- **Schedule:** `app.expiry-check.cron` (`EXPIRY_CHECK_CRON`, default every day at 06:00); `-` turns the job off, as in the tests.
