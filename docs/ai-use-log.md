# AI use log

Each team member lists where an AI tool helped with their part of the project, what the tool produced,
and how the member checked it. Code that an AI tool wrote is still the member's responsibility: they must
be able to explain every line (guide §18).

## Berivan (auth, organization, frontend skeleton, CI)

**Tool:** Claude (Anthropic), in the claude.ai chat, with file uploads.
The AI could not run Maven or reach the repository; every backend test was run by Berivan on her machine.

| Date | Work | What the AI did | What Berivan did / how it was checked |
|---|---|---|---|
| before 14/12/2026 | First auth module: `AuthController`, `AuthService`, `JwtService`, `JwtAuthenticationFilter`, `SecurityConfig`, `User`, `Organization`, `V2__organization.sql`, project skeleton | Claude: help with the parts I did not know (explanations, examples, fixing errors) | Written by Berivan with AI help; Berivan put it together and tested it |
| 14/12/2026 | Code review of the auth module | Reviewed the code against the project guide and listed problems (broken `HealthControllerTest`, missing CI, default JWT secret, missing `orgId` claim) | Read the review, decided what to fix |
| 14/12/2026 | Git: merging `main` into `berivan-1` | Explained the commands step by step | Ran the commands |
| 14/12/2026 | Integration with the shared contracts (`CurrentUserProvider`) | Wrote `JwtCurrentUserProvider`, changes to `JwtService`, `JwtAuthenticationFilter`, `SecurityConfig`, `MeController`; added `@AutoConfigureMockMvc(addFilters = false)` to four controller tests; wrote `JwtSecurityTest` | Ran `mvnw test` locally (204 passing), opened PR #22 |
| 14/12/2026 | CI | Wrote `.github/workflows/ci.yml` | Pushed it, checked that the checks were green on GitHub |
| 14/12/2026 | First admin and reviewers | Wrote `AdminBootstrap`, `OrganizationUserService`, `OrganizationUserController`, `Emails` (Turkish dotless-ı fix), `EmailAlreadyUsedException` and their tests | Ran the tests (214 passing) |
| 14/12/2026 | Frontend login | Wrote `LoginPage`, `RegisterPage`, `TeamPage`, `api/auth.ts`, `api/organization.ts`, logout and 401 handling | Tried the whole flow with `docker compose up`: admin, buyer, reviewer login |
| 21/12/2026 | Desk research for the auth / organization module (D-9 … D-12) | Searched for sources and drafted the findings | Checked article 37 against the official text on mevzuat.gov.tr; sent the file to the team |
| 21/12/2026 | Password minimum 15 (D-12) | Wrote `Passwords`, the DTO and admin checks, `RegisterRequestTest`, test updates | Team decision (Ali); ran the tests (314 passing), opened PR #46 |
| 21/12/2026 | KVKK information notice (D-11) | Wrote `PrivacyNotice` and the SRS §7 wording | Reviewed the text; it is a course-project notice, not checked by a lawyer |
| 21/12/2026 | Admin page, CI action versions, startup log | Wrote `AdminService`, `AdminController`, `AdminPage`, their tests, the CI version bump and the `UserDetailsService` bean | Ran `mvnw test` locally (324 passing) |
| 14/12 and 21/12/2026 | Messages to the team (WhatsApp, PR descriptions) | Drafted them | Read them and sent them |
| 21/12/2026 | This log | Drafted it from the chat | Read and checked it; filled in the first row |

**Decisions made by people, not by the AI:** the module split and the design patterns (project guide and team),
the password minimum of 15 (Ali), keeping the new screens in the same style as the rest of the application
(Berivan), and what to merge (reviewers).

## Ali (rule engine, decision policy, design-patterns document)

**Tool:** Claude Code (Anthropic) in VS Code, model Claude Opus 5.5. Used selectively as a coding and drafting assistant on Ali's local machine for boilerplate generation, initial test stubs, PR description drafts, and repetitive checks. Architecture, team communication, code reviews, demo script, and all Git operations (`alidumn`) were handled directly by Ali.

| Date | Work | What the AI assisted with | What Ali did / how it was checked | 
| ----- | ----- | ----- | ----- | 
| 12/12/2026 | Shared rule-engine types (#1) | Suggested boilerplate and initial unit test stubs from Ali's design | Designed the shared types and proposed them to the team; enforced the rule that `evaluation` depends only on the JDK and `shared`; finalized after Yaman and Doğukan's review | 
| 13/12/2026 | Factory Method: creators, evaluators, TC-01..TC-06 (#9, #10, #17) | Generated initial evaluator stubs and basic test cases | Defined the Factory Method architecture, reason-text format, and date format; completed and adjusted the logic, then applied Yaman's review feedback | 
| 14/12–17/12/2026 | Decision policy, Spring bean, golden test (#20, #27, #28) | Assisted with running test suites; flagged a status code mismatch (400 vs 409) in the decide flow | Selected the decision rule, wrote and verified the golden test against the guide's table (§3.2), implemented the 409 fix, and merged after Doğukan's comment | 
| 18/12/2026 | Design-patterns section, desk research (#32, #33) | Cross-checked class names against the codebase and quotes against sources | Set the document structure, wrote the section, and decided to replace the site visit with transparent desk research; coordinated reviews with Yaman and Tunahan | 
| 19/12–21/12/2026 | Missing integration work: profile, supplier directory, criteria screens, document access, DIP port (#34–#36, #39, #41) | Assisted with repetitive UI wiring and browser checks on the Docker stack | Identified the integration gaps during end-to-end checks; implemented the DIP port and document-access rules; addressed Yaman's and Doğukan's review comments | 
| 20/12/2026 | SRS, use cases, README (#38) | Verified README steps on a clean clone and helped format markdown tables | Wrote the content, explicitly documented remaining gaps as known limitations, and synced with Berivan | 
| 21/12/2026 | `JWT_SECRET` in Compose, test report (#44, #45) | Regenerated the test report output | Prioritized pre-delivery fixes, updated the Compose config, wrote the TC-14/TC-18 checks, and merged after Doğukan's review | 
| 14/12–21/12/2026 | Reviews and checks on `main` | Not used (manual review by Ali; test suites run locally) | Reviewed diffs on merged branches (Tunahan's PRs, Yaman's #40), wrote all review comments, and handled merges on GitHub | 
| 12/12–21/12/2026 | Messages to the team, PR descriptions, demo script | Drafted PR descriptions (not used for team messages or demo script) | Reviewed/edited PR descriptions; wrote and sent all team messages and the demo script | 

**Mistakes the AI made that were caught:** a test stub read a value from Hibernate's cache instead of the database (caught and fixed before opening the PR); a bash command was suggested for PowerShell (corrected after execution failed).

**Key decisions owned by Ali and the team:** architecture and scope, dependency rules, replacing the site visit with desk research, taking on the missing integration work, bug fixes, team communication, and final merge approvals.

### Important prompts

The prompts were written in Turkish in Claude Code (VS Code). The conversation was too long to capture in the
editor, so each image is rendered from the Claude Code session log: the prompt exactly as typed and the start of
the answer. The images are in [`ai-screenshots/ali/`](ai-screenshots/ali/).

| # | Date | Prompt (original) | Meaning | Screenshot |
|---|---|---|---|---|
| 1 | 12/12/2026 | "şimdilik push etmeyelim … şirketle görüşüp gereksinimleri alıp revize yapabilir miyiz" | Do not push yet; can we revise after the company interview? | `01-plan-for-change.png` |
| 2 | 13/12/2026 | "önceki prda şöyle bir sıkıntı var hataları falan türkçe yazmışsın proje tamamıyle ingilizce olacak …" | The last PR has Turkish error messages; the project must be fully in English | `02-english-only.png` |
| 3 | 13/12/2026 | "deep copyde yaptıklarını kontrol et sonra pushliyim" | Check the deep-copy work, then I push (#10) | `03-check-before-push.png` |
| 4 | 17/12/2026 | "yaptıklarını tekrar kontrol et" | Check the golden test again (#28) | `04-recheck-golden-test.png` |
| 5 | 18/12/2026 | "saha ziyareti olmayacak ek puandı zaten araştırmaya dayalı yapmayı düşünüyoruz" | There will be no site visit; we will base it on research (#33) | `05-desk-research.png` |
| 6 | 18/12/2026 | "tunahanın prlarını merge ediyim mi" | Should I merge Tunahan's PRs? | `06-review-tunahan.png` |
| 7 | 20/12/2026 | "36. prda cengiz review yapmış kontrol et" | Yaman reviewed #36; check his comments | `07-review-yaman.png` |
| 8 | 20/12/2026 | "push yaptım, SRS'teki L-1'i düzelt" | Pushed; fix limitation L-1 in the SRS | `08-fix-srs.png` |
| 9 | 20/12/2026 | "evet, demo senaryosuna başla" | Start the demo script | `09-demo.png` |
| 10 | 21/12/2026 | "yaptıklarını kontrol et" | Check the DIP fix (#41) | `10-check-dip.png` |
| 11 | 21/12/2026 | "onay geldi mergeledim testide biz yapalım" | Approved and merged; we will do the tests too (#45) | `11-test-report.png` |
| 12 | 21/12/2026 | "doğukan son pra comment eklemiş bir bak" | Doğukan commented on the last PR; look at it | `12-review-dogukan.png` |
| 13 | 21/12/2026 | "berivan rına reviewr olarak beni eklemiş kontrol et" | Berivan added me as reviewer of her PR; check it | `13-review-berivan.png` |

## Other members

Each member adds their own section in the same form.