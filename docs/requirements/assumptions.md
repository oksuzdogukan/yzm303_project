# Assumptions

These are the assumptions we made so we could build the rule engine and the auth / organization module. Each one comes either from the project guide or is our own decision, and the table says which.

We could not do the site visit. Instead we checked the assumptions against published rules; the findings (D-x) and their sources are in [`desk-research.md`](desk-research.md). Statuses:

- **Open:** no source checks it yet.
- **Confirmed (D-x):** a finding supports it.
- **Kept (D-x):** a finding shows a different practice, but we keep the assumption for this term; the finding says why.
- **Changed (D-x):** a finding says something else. Update the requirement and the code, and put the finding number in the commit message, e.g. `feat(evaluation): ... (finding D-3)`.

Every finding names its source. Do not invent findings.

## Document criteria (`DOCUMENT_VALID`)

| ID | Assumption | Source | In code | Status |
|---|---|---|---|---|
| A-1 | The point at which a document stops being good enough depends on the criterion: the buyer sets `minRemainingDays` on each one (30 in the guide's example). Exactly 30 days before expiry the document still qualifies; 29 days before, it does not. | Guide §3.1, FR-04 | `DocumentFact.isValidFor` | Confirmed (D-1) |
| A-2 | A document is still valid on its expiry date (MET when `minRemainingDays = 0`). | Our decision | `DocumentFact.isValidFor` | Open |
| A-3 | If any one of the alternative documents (e.g. ISO 45001 or OHSAS 18001) is valid, the criterion is met. If several are valid, the reason names the one that expires last. | Guide §3.1, §15.2 | `EvaluationContext.findValidDocument` | Confirmed (D-5); demo data: D-4 |
| A-4 | A document without an expiry date is valid indefinitely. | Our decision | `DocumentFact.isValidFor` | Open |
| A-5 | A document that was never uploaded counts as MISSING, not NOT_MET, and the supplier is told what to upload. | Guide §6.1 (LSP), §3.2 | `DocumentValidEvaluator` | Confirmed (D-7) |
| A-17 | A document is judged by its dates only. The engine does not check who issued it; that is left to the reviewer. | Our decision (gap found in D-2) | `DocumentFact` has no issuer | Kept (D-2) |

## Experience criterion (`MIN_EXPERIENCE_YEARS`)

| ID | Assumption | Source | In code | Status |
|---|---|---|---|---|
| A-6 | Experience is a single number of years in the supplier's profile. How it is worked out (from the founding year or as declared) is decided in the profile module. | Guide §3.2 ("8 years in the profile") | `EvaluationContext.experienceYears` | Kept (D-6); worked out from the founding year (D-9, A-18) |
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
| A-11 | If any mandatory criterion is not met or missing, the decision is NOT QUALIFIED; there is no conditional approval. | Guide §3.2 (`StrictDecisionPolicy`) | `StrictDecisionPolicy` | Confirmed (D-7, D-8) |
| A-12 | An optional criterion does not change the decision; it only lowers the comparison score. | Guide §3.2 | `StrictDecisionPolicy` | Confirmed (D-8) |
| A-13 | While any criterion, mandatory or optional, is still under review, no decision is made: the reviewer judges it first. | Our decision | `Assessment.decide` (409), `StrictDecisionPolicy` | Open |
| A-14 | A version with only optional criteria qualifies every supplier: nothing mandatory can fail. A buyer may publish one on purpose, to compare suppliers without filtering anyone. | Follows from A-11 and A-12 (raised in the #20 review) | `StrictDecisionPolicy`; `CriteriaSetVersion.publish` allows it | Open |

## Expiry check (FR-11)

| ID | Assumption | Source | In code | Status |
|---|---|---|---|---|
| A-15 | A qualified assessment is suspended only when a mandatory `DOCUMENT_VALID` criterion lists the expired document type and none of its listed types is still valid. Manual criteria, reviewer overrides and `minRemainingDays` do not cause a suspension. | Our decision | `ExpiredMandatoryDocument` | Open |
| A-16 | Reminders go to every user of the supplier company, once per threshold (30, 7, 1 days) and only for the newest upload of each type. A missed day is caught up with the nearest threshold. | Guide FR-11, our decision | `ExpiryCheckJob`, `expiry_reminder` (V8) | Open |

## Auth, roles and supplier profile

| ID | Assumption | Source | In code | Status |
|---|---|---|---|---|
| A-18 | Experience years = this year − the founding year in the profile. The supplier states the founding year; the application does not verify it, but a reviewer can check it in the Trade Registry Gazette. | Our decision, D-9, guide §1.5 | `SupplierExperience`, `OrganizationProfileService` | Confirmed (D-9) |
| A-19 | Company profile fields are not personal data; a user's full name and e-mail are. | D-10 | `Organization`, `User` | Confirmed (D-10) |
| A-20 | A user account holds only full name, e-mail and a password hash, on a contract basis without consent. The user is informed where the data is collected. | D-11 | `RegisterRequest`, `OrganizationUserController`; notice: `PrivacyNotice` | Changed (D-11): information notice added |
| A-21 | Passwords have 15 to 72 characters, no composition rules, and are stored as BCrypt hashes. | Our decision, D-12 | `Passwords`, `RegisterRequest`, `OrganizationUserController`, `AdminBootstrap` | Changed (D-12): minimum raised to 15 |
| A-22 | Only SUPPLIER and BUYER users can sign up. A BUYER adds REVIEWERs to its own company. The first ADMIN is created at startup from environment variables. | Our decision (guide §1.3 roles) | `AuthService`, `OrganizationUserService`, `AdminBootstrap` | Open |

## Questions for an interview

These were written for the site visit, which did not take place. They stay valid for a later interview with a buyer; each one checks one or more of the assumptions above.

1. How many days before a document expires do you stop accepting the supplier? Does it depend on the document type? (A-1, A-2)
2. Do you accept alternative documents for the same requirement? Which ones? (A-3)
3. Are there document types that never expire? (A-4)
4. How do you measure a company's experience: founding year, years in the sector, or reference projects? (A-6, A-7)
5. Which requirements need a person to judge them, and which could be checked automatically? (A-8)
6. If a mandatory requirement is missing, do you reject the supplier or approve them on conditions? (A-11)
7. Do optional requirements affect the decision, or only how you rank suppliers? (A-12)
8. How often, and for what reasons, does a reviewer change an automatic result? (A-8, A-13)
9. Would you use a list with no mandatory requirement, only preferred ones? If so, should everyone who applies with it count as qualified, or must a list have at least one mandatory requirement? (A-14)
