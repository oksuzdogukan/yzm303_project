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

## Tunahan Aydın (documents, notifications)

**Tool:** Claude (Anthropic), in the claude.ai chat and in Claude Code.

The AI was used for:

- **Testing:** support with running the tests and checking the results.
- **Debugging:** support with finding errors and evaluating possible fixes.
- **Git/GitHub:** limited support with commits, pushes, pulls and PRs.
- **Documentation:** help with some small documentation edits.

| Date | Work | What the AI did | What Tunahan did / how it was checked |
|---|---|---|---|
| 15/12/2026 | Development environment setup | Gave occasional support with the development tools and the repository workflow | Managed the project setup and chose the tasks to work on |
| 15/12/2026 | Documents module (PR #23) | Helped with testing, debugging and looking into possible problems | Directed the implementation and reviewed the changes |
| 15/12/2026 | Notifications module (PR #24) | Gave occasional testing and debugging support | Directed the development of the module and reviewed the results |
| 15/12/2026 | Documents and notifications pages (PR #25, #26) | Helped check for possible problems and with the development workflow | Directed the implementation and reviewed the changes |
| 16–17/12/2026 | Branch synchronization | Supported the Git merges and conflict resolution | Reviewed and approved the resulting changes |
| 17/12/2026 | `RecipientDirectory` and `SupplierFactsProvider` (PR #29, #30) | Helped with the Git workflow and checking for possible problems | Made the implementation decisions and reviewed the changes |
| 17/12/2026 | Daily expiry check (PR #31) | Helped with running the tests and debugging | Reviewed the implementation and the test results |
| 21/12/2026 | Documentation status markers (PR #48) | Gave minor support with reviewing and editing the documentation | Reviewed and approved the changes |
| 21/12/2026 | This log | Translated the member's notes into English and put them in this form | Provided the content; reviewed the final draft |

## Other members

Each member adds their own section in the same form.