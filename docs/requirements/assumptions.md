# Rule engine assumptions

These are the assumptions we made so we could build the rule engine before the site visit. Each one comes either from the project guide or is our own decision, and the table says which. After the visit, update the status of every row:

- **Open:** not checked yet.
- **Confirmed:** the visit confirmed it; add the finding number (F-x) as its source.
- **Changed (F-x):** the visit said something else. Update the requirement and the code, and put the finding number in the commit message, e.g. `feat(evaluation): ... (finding F-3)`.

Findings come from the site visit report. Do not invent findings.

## Document criteria (`DOCUMENT_VALID`)

| ID | Assumption | Source | In code | Status |
|---|---|---|---|---|
| A-1 | The point at which a document stops being good enough depends on the criterion: the buyer sets `minRemainingDays` on each one (30 in the guide's example). Exactly 30 days before expiry the document still qualifies; 29 days before, it does not. | Guide §3.1, FR-04 | `DocumentFact.isValidFor` | Open |
| A-2 | A document is still valid on its expiry date (MET when `minRemainingDays = 0`). | Our decision | `DocumentFact.isValidFor` | Open |
| A-3 | If any one of the alternative documents (e.g. ISO 45001 or OHSAS 18001) is valid, the criterion is met. If several are valid, the reason names the one that expires last. | Guide §3.1, §15.2 | `EvaluationContext.findValidDocument` | Open |
| A-4 | A document without an expiry date is valid indefinitely. | Our decision | `DocumentFact.isValidFor` | Open |
| A-5 | A document that was never uploaded counts as MISSING, not NOT_MET, and the supplier is told what to upload. | Guide §6.1 (LSP), §3.2 | `DocumentValidEvaluator` | Open |

## Experience criterion (`MIN_EXPERIENCE_YEARS`)

| ID | Assumption | Source | In code | Status |
|---|---|---|---|---|
| A-6 | Experience is a single number of years in the supplier's profile. How it is worked out (from the founding year or as declared) is decided in the profile module. | Guide §3.2 ("8 years in the profile") | `EvaluationContext.experienceYears` | Open |
| A-7 | No experience in the profile gives MISSING, which the supplier can fix. Too few years gives NOT_MET, and there is no action to ask of the supplier. | Our decision | `MinExperienceEvaluator` | Open |

## Manual criterion (`MANUAL_CHECK`)

| ID | Assumption | Source | In code | Status |
|---|---|---|---|---|
| A-8 | The system does not judge a manual criterion; it stays PENDING_REVIEW until a reviewer decides. | Guide §3.1, Figure 2 | `ManualCheckEvaluator` | Open |

## Reason texts

| ID | Assumption | Source | In code | Status |
|---|---|---|---|---|
| A-9 | Reasons use the document type code (`ISO_9001`). The display name ("ISO 9001") will come from the document type catalog later. | Our decision | `DocumentValidEvaluator` | Open |
| A-10 | Dates in reasons use the same format as the UI (14/08/2027). Day counts are calendar days, and "today" comes from the server clock (`Clock`). | Our decision (matches `formatDate` in the frontend), NFR-06 | `DocumentValidEvaluator`, `EvaluationContext` | Open |

## Decision policy

| ID | Assumption | Source | In code | Status |
|---|---|---|---|---|
| A-11 | If any mandatory criterion is not met or missing, the decision is NOT QUALIFIED; there is no conditional approval. | Guide §3.2 (`StrictDecisionPolicy`) | `StrictDecisionPolicy` | Open |
| A-12 | An optional criterion does not change the decision; it only lowers the comparison score. | Guide §3.2 | `StrictDecisionPolicy` | Open |
| A-13 | While any criterion, mandatory or optional, is still under review, no decision is made: the reviewer judges it first. | Our decision | `Assessment.decide` (409), `StrictDecisionPolicy` | Open |
| A-14 | A version with only optional criteria qualifies every supplier: nothing mandatory can fail. A buyer may publish one on purpose, to compare suppliers without filtering anyone. | Follows from A-11 and A-12 (raised in the #20 review) | `StrictDecisionPolicy`; `CriteriaSetVersion.publish` allows it | Open |

## Expiry check (FR-11)

| ID | Assumption | Source | In code | Status |
|---|---|---|---|---|
| A-15 | A qualified assessment is suspended only when a mandatory `DOCUMENT_VALID` criterion lists the expired document type and none of its listed types is still valid. Manual criteria, reviewer overrides and `minRemainingDays` do not cause a suspension. | Our decision | `ExpiredMandatoryDocument` | Open |
| A-16 | Reminders go to every user of the supplier company, once per threshold (30, 7, 1 days) and only for the newest upload of each type. A missed day is caught up with the nearest threshold. | Guide FR-11, our decision | `ExpiryCheckJob`, `expiry_reminder` (V8) | Open |

## Questions for the site visit

Add these to the site visit question list. Each one checks one or more of the assumptions above.

1. How many days before a document expires do you stop accepting the supplier? Does it depend on the document type? (A-1, A-2)
2. Do you accept alternative documents for the same requirement? Which ones? (A-3)
3. Are there document types that never expire? (A-4)
4. How do you measure a company's experience: founding year, years in the sector, or reference projects? (A-6, A-7)
5. Which requirements need a person to judge them, and which could be checked automatically? (A-8)
6. If a mandatory requirement is missing, do you reject the supplier or approve them on conditions? (A-11)
7. Do optional requirements affect the decision, or only how you rank suppliers? (A-12)
8. How often, and for what reasons, does a reviewer change an automatic result? (A-8, A-13)
9. Would you use a list with no mandatory requirement, only preferred ones? If so, should everyone who applies with it count as qualified, or must a list have at least one mandatory requirement? (A-14)
