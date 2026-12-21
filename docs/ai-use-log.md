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

## Doğukan (assessment workflow, search and compare; sequence and state diagrams, test report)

**Tool:** Claude Code (Anthropic), in the terminal, inside the project repository.
The AI could read the code and run the tests in Docker; it did not commit or push. Every commit and PR was made by Doğukan.

| Date | Work | What the AI did | What Doğukan did / how it was checked |
|---|---|---|---|
| 07/12/2026 | Project guide and repository skeleton | Drafted the guide (requirements, architecture, pattern choices, work split) and the backend/frontend skeleton | Decided on the monorepo and the five-person split |
| 11–13/12/2026 | Assessment workflow and search | Drafted `Assessment` (state transitions, override, snapshot), `AssessmentService`, audit log, REST API, `SupplierFilter` and compare, the screens, tests, state and sequence diagrams | Chose ports with placeholder implementations; English UI; ran the tests, opened the PRs |
| 13–14/12/2026 | Issue #12 (which criteria version a new application may use), dev demo data | Explained the options; implemented the `apply` check and the dev criteria seed | Agreed the rule with Yaman: only the latest published version; the dev profile never in production |
| 16–20/12/2026 | Strategy, Decorator, Facade | Showed where each would fit and what it would cost | Kept Facade and Strategy, then postponed Strategy because of finding D-8 |
| 17–21/12/2026 | Reviews of the team's PRs (#18, #27, #32–#46) | Read the diffs, merged them in a scratch copy and ran the whole suite, drafted review comments | Chose which comments to post and the merge order |
| 21/12/2026 | Version number shown as the version id (#42) | Found the cause and wrote the fix and tests | Reported by a teammate; ran the tests, opened the PR |
| 21/12/2026 | Test report, CI section, this log | Regenerated section 4 with the script; drafted section 5 and this section | Took the CI screenshot; read and checked the text |

**Decisions made by people, not by the AI:** the module design choices above (ports, the issue #12 rule, which patterns to add), what to post in reviews, and what to merge.

## Other members

Each member adds their own section in the same form.