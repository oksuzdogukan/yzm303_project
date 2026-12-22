# Documents

SRS, UML diagrams, design-pattern explanations, test report, AI-use log and industry visit notes go here.

| Document | Owner | Content |
|---|---|---|
| [requirements/srs.md](requirements/srs.md) | Berivan, written by Ali | Requirements (SRS): scope, actors, functional and non-functional requirements with their status, personal data, known limitations |
| [uml/use-cases.md](uml/use-cases.md) | Berivan, written by Ali | Use-case diagram (guide section 11.1), use cases by role, one use case in detail |
| [design/shared-contracts.md](design/shared-contracts.md) | everyone | Shared types, ports between modules, identity, errors, data rules (PR #7 / #11) |
| [design/design-patterns.md](design/design-patterns.md) | Ali (Factory Method), Yaman (Singleton), Tunahan (Abstract Factory) | The three GoF patterns: problem, roles, UML, code, SOLID, tests, cost; comparisons for the oral exam |
| [uml/assessment-state.md](uml/assessment-state.md) | Doğukan | State diagram of an assessment (guide Figure 5) |
| [uml/sequence-evaluate-and-decide.md](uml/sequence-evaluate-and-decide.md) | Doğukan | Sequence: evaluate, judge manual criteria, decide (guide Figure 6) |
| [uml/sequence-document-upload.md](uml/sequence-document-upload.md) | Doğukan (design), Tunahan (code) | Sequence: document upload and validation |
| [uml/sequence-expiry-check.md](uml/sequence-expiry-check.md) | Doğukan (design), Tunahan (code) | Sequence: daily expiry check, reminders, suspension |
| [testing/test-report.md](testing/test-report.md) | Doğukan (compiles), everyone (tests) | TC-01 … TC-20 catalog and generated results |
| [requirements/assumptions.md](requirements/assumptions.md) | Ali | Assumptions (A-x) of the rule engine and the auth / organization module, and their status |
| [requirements/desk-research.md](requirements/desk-research.md) | Ali | Findings (D-x) from published rules that check the assumptions, in place of the site visit |
| [ai-use-log.md](ai-use-log.md) | everyone | Where each member used an AI tool, what it produced and how it was checked |

Diagrams are written in [Mermaid](https://mermaid.js.org/); GitHub draws them in the file view. The use-case diagram is an SVG file, because Mermaid has no use-case notation. For slides, paste a block into <https://mermaid.live> and export PNG/SVG.
