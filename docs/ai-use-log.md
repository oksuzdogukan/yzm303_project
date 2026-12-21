# AI use log

Each team member lists where an AI tool helped with their part of the project, what the tool produced,
and how the member checked it. Code that an AI tool wrote is still the member's responsibility: they must
be able to explain every line (guide §18).

## Berivan (auth, organization, frontend skeleton, CI)

**Tool and model:** Claude Opus 5.5 (Anthropic), in the claude.ai chat, effort setting "Orta" (medium), with
file uploads. The model name is the one shown in the claude.ai model selector on 21/12/2026; the sessions
of 14/12 and 21/12/2026 were in the same chat.
The AI could not run Maven or reach the repository; every backend test was run by Berivan on her machine.

### What was done with the AI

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
| 21/12/2026 | Review changes asked by Ali in PR #46 | Moved findings D-9 … D-12 and assumptions A-18 … A-22 into the team documents; added a README troubleshooting row | Pushed the fix, asked Ali to review again; Ali approved and merged |
| 14/12 and 21/12/2026 | Messages to the team (WhatsApp, PR descriptions) | Drafted them | Read them and sent them |
| 21/12/2026 | This log | Drafted it from the chat | Read and checked it; filled in the first row and the model name |

### Important prompts

The prompts were written in Turkish. Screenshots of each prompt and the start of the answer are in
[`ai-screenshots/berivan/`](ai-screenshots/berivan/).

| # | Date | Prompt (original) | Meaning | Screenshot |
|---|---|---|---|---|
| 1 | 14/12/2026 | "ben brvn şimdi ben başlamıştım zaten bana yardım edeceksin yaptığım yere kadar yanlışım var mı yok mu sonra devam edicez beraber" (with the project guide PDF and later a zip of the code) | Check my work so far for mistakes, then we continue together | `01-review.png` |
| 2 | 14/12/2026 | "nası istersen hadi devam edelim" | Go on with the next task (first admin and adding reviewers) | `02-admin-reviewers.png` |
| 3 | 21/12/2026 | The team's message about desk research, then "kaldığımız yerden devam edelim benim görevlerimden" | Continue with my tasks: desk research for my module | `03-desk-research.png` |
| 4 | 21/12/2026 | "15 çıkart" / "demiş ali" | Raise the password minimum to 15, as Ali decided | `04-password-15.png` |
| 5 | 21/12/2026 | "tamam gerekli olan tüm eksikleri ve küçük şeyleri tamamlayalım" | Complete all missing items and small fixes | `05-missing-items.png` |

### How the AI helped

- It reviewed my code against the project guide and the team's shared contracts and found problems I had not
  seen, for example that the JWT had no organization id that the other modules need.
- It explained Git step by step (merging `main`, getting out of Vim, opening a pull request).
- It wrote code for the features listed in the table above: integration with the shared contracts, CI, the
  first admin, reviewers, the login pages, the admin page and the password rule.
- It found sources for the desk research (KVKK, Trade Registry, NIST) faster than I would have.

### Limitations we met

- **Code it could not run.** The AI could not compile the Java code or run the tests, so everything it wrote was
  unverified until I ran `mvnw test`. Once a CI run failed after 14 seconds; the cause was a Maven download
  error on GitHub, not the code, and a re-run passed.
- **Out-of-date context.** On 21/12 the AI planned to write the experience calculation, but it was already on
  `main` (`SupplierExperience`). It was working from an older copy of the code; it noticed only after I sent the
  current code.
- **Unchecked and duplicated findings.** The first desk-research draft repeated a teammate's finding (D-6),
  used numbers that clashed with the team file, and quoted article 37 from a secondary website. I checked the
  article on mevzuat.gov.tr, and the findings were renumbered. Ali's review then showed that the findings were
  referenced in the PR but missing from the team documents.
- **Hallucination risk.** Every quote and source was opened and compared with the original before use. The
  KVKK information notice is the AI's wording and was not checked by a lawyer.
- **Security.** The AI wrote security code (JWT handling, password rules, access checks). We did not rely on it
  being right: `JwtSecurityTest`, `RegisterRequestTest`, `AdminServiceTest` and the controller tests check the
  error cases (expired or forged token, short password, wrong role), and a teammate reviewed each PR.
- **Over-dependence.** Relying on AI-written code carries the risk of code the author cannot explain. To address
  it, I am going through every class of my module before the presentation, as the course requires.

## Other members

Each member adds their own section in the same form.
