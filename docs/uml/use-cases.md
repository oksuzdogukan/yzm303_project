# Use-case diagram

The actors and use cases of section 11.1 of the project guide, as the code implements them. The requirements behind them (FR-x) and the known limitations (L-x) are in the [SRS](../requirements/srs.md).

![LocalReady use-case diagram](use-cases.svg)

**How to read it:** `«include»` means the use case always runs the other one; `«extend»` means it may add to the other one. Grey dashed use cases are in the guide but not implemented. The diagram shows each actor's main use cases; the table below lists every role that can use them.

The diagram is an SVG file, because Mermaid has no use-case notation. To change a label, edit the text in [`use-cases.svg`](use-cases.svg).

## Use cases

| Use case | Actor | Requirement | Where in the application |
|---|---|---|---|
| Register / log in | Supplier, buyer (reviewer and admin only log in) | FR-01, NFR-01 | `/register`, `/login` |
| Manage company profile | Supplier, buyer | FR-01 | My company |
| Upload document, including its validation | Supplier | FR-03, FR-04 | My documents |
| Apply to a criteria set | Supplier | FR-07 | My applications |
| Complete missing items and resubmit | Supplier | FR-09 | Application page |
| View result and reasons | Supplier, buyer, reviewer | FR-10 | Application page |
| Open a document used in the evaluation | Supplier, buyer, reviewer, admin | FR-09 | Application page, *Download* |
| View notifications | Every logged-in user | FR-11 | Notifications |
| Add a reviewer | Buyer | — | My team |
| Create or edit a criteria set; create a new version; publish | Buyer | FR-05, FR-06 | Criteria |
| Search and compare suppliers | Buyer, reviewer, admin | FR-12 | Find suppliers |
| View assessment history | Buyer, reviewer, admin | FR-13 | Application page, History |
| List and evaluate applications; override a result; request missing documents; decide | Reviewer | FR-08, FR-09, FR-10 | Applications |
| Check document expiry, send reminder, suspend qualification | System | FR-11 | `ExpiryCheckJob`, every day at 06:00 |
| Read all assessments and documents | Admin | NFR-01 | Applications; documents only through the API |
| Manage users and companies: list them, disable or enable a user | Admin | NFR-01 | Admin |

## Differences from the guide

- **Create a new version** extends "Create or edit a criteria set" instead of being included in it. A draft is edited directly; a new version is needed only after publishing.
- **Record reference projects** and **Manage document types** are not implemented (L-2, L-4).
- **Manage users and companies** is partly implemented: the admin sees every company and user and can disable or enable a user; editing them is not possible (L-4).
- **Add a reviewer** is ours. In the guide the admin manages all users; here each buyer adds its own reviewers.

## One use case in detail: Evaluate an application

| | |
|---|---|
| **Actor** | Reviewer of the buyer company |
| **Precondition** | The application is submitted and the reviewer has started the review (IN_REVIEW) |
| **Main flow** | 1. The reviewer runs the evaluation. 2. The system checks every criterion against the supplier's current documents and experience, and stores each result with its reason. 3. The system stores a copy of the document data it used. 4. The reviewer opens the documents if needed, judges the manual criteria and writes a reason for each. 5. The reviewer asks for the decision. 6. The system applies the decision policy and notifies the supplier. |
| **Alternative: wrong automatic result** | In step 4 the reviewer overrides it with a reason. The automatic result stays visible. |
| **Alternative: missing document** | The reviewer asks for changes with a note. The supplier uploads the document and resubmits; the flow starts again. |
| **Error: a criterion still waits for the reviewer** | The system refuses the decision (409) and says how many criteria are waiting. |
| **Result** | QUALIFIED or NOT QUALIFIED, with a reason for every criterion |

The same flow as a sequence diagram: [`sequence-evaluate-and-decide.md`](sequence-evaluate-and-decide.md).
