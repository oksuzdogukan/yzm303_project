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

**Tool:** Claude Code (Anthropic) in VS Code, model Claude Opus 5.5. It worked on Ali's machine: it read the
repository, wrote code, tests and documents, and ran the tests and Docker. It could not push, open, approve or
merge pull requests; Ali did that from the account `alidumn`.

| Date | Work | What the AI did | What Ali did / how it was checked |
|---|---|---|---|
| 12/12/2026 | Shared rule-engine types (#1) | Drafted the types and their tests from Ali's design | Proposed the shared types to the team; decided that `evaluation` depends only on the JDK and `shared`; Yaman and Doğukan reviewed |
| 13/12/2026 | Factory Method: creators, evaluators, TC-01..TC-06 (#9, #10, #17) | Drafted the code and the tests from Ali's design | Set the design, the reason-text format and the date format; checked the result and asked for changes; applied Yaman's review |
| 14/12–17/12/2026 | Decision policy, Spring bean, golden test (#20, #27, #28) | Drafted `StrictDecisionPolicy` and the tests; while running them, found a bug in the decide flow (400 instead of 409) and proposed the fix | Chose the decision rule; decided that the golden test must reproduce the guide's table (§3.2); merged after Doğukan's comment |
| 18/12/2026 | Design-patterns section, desk research (#32, #33) | Drafted the texts; checked class names against the code and quotations against the downloaded sources | Set the structure; decided to replace the site visit with published sources and say so openly; asked Yaman and Tunahan to review their parts |
| 19/12–21/12/2026 | Missing integration work: profile, supplier directory, criteria screens, document access, DIP port (#34–#36, #39, #41) | Drafted the code and tests; checked the screens in a browser on the Docker stack | After an end-to-end check showed the gaps, decided to close them ourselves; approved the document-access rule; applied Yaman's and Doğukan's review points |
| 20/12/2026 | SRS, use cases, README (#38) | Drafted them from the code and the guide; ran the README steps on a clean clone | Decided that the gaps are listed openly as known limitations; checked the result; told Berivan |
| 21/12/2026 | `JWT_SECRET` in Compose, test report (#44, #45) | Drafted the change and the TC-14 and TC-18 tests; regenerated the report | Chose what to fix before delivery; checked the result; Doğukan reviewed |
| 14/12–21/12/2026 | Reviews and checks on `main` | Ran the full test suite on merged branches (Tunahan's PRs, Yaman's #40); drafted review texts | Reviewed the PRs and merged them on GitHub |
| 12/12–21/12/2026 | Messages to the team, PR descriptions, demo script | Drafted them | Decided what to say; sent them |

**Mistakes the AI made that were caught:** a first desk-research draft said more than the sources did (fixed after
re-checking every quotation); a test read a value from Hibernate's cache instead of the database (fixed before the
PR); a bash command was given for PowerShell (corrected after it failed).

**Decisions made by people, not by the AI:** scope and design choices, replacing the site visit with desk research,
doing the missing integration work ourselves, and what to merge (reviewers).

## Other members

Each member adds their own section in the same form.