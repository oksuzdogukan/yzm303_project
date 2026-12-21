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

## Tunahan Aydın (documents, notifications)

**Tool and model:** Claude (Anthropic), in the claude.ai chat and in Claude Code. Model: Claude Opus 5.5.
Claude Code worked directly in my local copy of the repository: it could read the code, run commands and tests,
and commit, push and open pull requests when I told it to.

### What was done with the AI

| Date | Work | What the AI did | What Tunahan did / how it was checked |
|---|---|---|---|
| 15/12/2026 | Project analysis | Cloned the repository, read the design documents and shared contracts, and listed the work for my modules with a suggested order | Chose the tasks to work on |
| 15/12/2026 | Development environment setup | Listed what was missing, installed JDK 21, set `JAVA_HOME` and `PATH`, ran `npm install`, started Docker Desktop and ran the backend tests | Asked for the setup; the backend tests passed on my machine (198) |
| 15/12/2026 | Documents module (PR #23) | Wrote part of the code. Helped with testing, debugging and looking into possible problems. | Directed the implementation and reviewed the changes |
| 15/12/2026 | Notifications module (PR #24) | Wrote part of the code. Helped with testing and debugging. | Directed the development of the module and reviewed the results |
| 15/12/2026 | Documents and notifications pages (PR #25, #26) | Wrote part of the code. Helped check for possible problems and with the development workflow. | Directed the implementation and reviewed the changes |
| 17/12/2026 | `RecipientDirectory` and `SupplierFactsProvider` (PR #29, #30) | Wrote part of the code. Committed and pushed both branches, opened the two PRs and wrote their descriptions. | Made the implementation decisions, reviewed the changes and told it to commit, push and open the PRs; local tests passed (236 and 258) |
| 17–18/12/2026 | Branch synchronization and conflicts | Planned the merges, found the conflict between PR #30 and PR #27, merged the branches, resolved `NotIntegratedYet.java` and `shared-contracts.md`, ran the tests, committed, pushed and updated the PR #30 description | Approved the plan before it was carried out and reviewed the result; all 260 backend tests passed |
| 17/12/2026 | Daily expiry check (PR #31) | Wrote part of the code. Helped with running the tests and debugging. | Reviewed the implementation and the test results |
| After the PRs | Review of my modules (PR #23, #24, #31 and the two pages) | Read the code and tests and listed possible problems and missing tests; it changed nothing in these reviews | Asked for the reviews. |
| 21/12/2026 | Git: resolving merge conflicts | Explained the steps for merging `main` and resolving conflicts | Asked for the explanation |
| 21/12/2026 | Documentation status markers (PR #48) | Gave minor support with reviewing and editing the documentation | Reviewed and approved the changes |
| 21/12/2026 | This log | Drafted it in English from my notes and screenshots | Provided the notes and screenshots. |

### Important prompts

The prompts were written in Turkish. Screenshots are in [`ai-screenshots/tunahan/`](ai-screenshots/tunahan/).
Those with a "Rendered from the Claude Code session log" header are renderings of the session log, not captures
of the live screen.

| # | Date | Prompt (original) | Meaning | Screenshot |
|---|---|---|---|---|
| 1 | 15/12/2026 | "bu projeyi buraya çek https://github.com/oksuzdogukan/yzm303_project" | Clone this project here | `11-clone.png` |
| 2 | 15/12/2026 | "projeyi ayrıntılı bir şekilde incele ve neler yapmam gerekiyor onları söyle" | Examine the project in detail and tell me what I need to do | `12-analyze.png` |
| 3 | 15/12/2026 | "şimdi kısaca neler lazım neler indirmem falan gerekiyor" | Briefly, what do I need to download? | `17-what-to-install.png` |
| 4 | 15/12/2026 | "sen kurmam gerekenleri kurar mısın" | Can you install what I need? | `13-install-tools.png` |
| 5 | 17/12/2026 | "benim yapmam gereken işleri listele ve başla" | List the work I have to do and start | `09-merge-main.png` |
| 6 | 17/12/2026 | "evet commit et, pushla ve PR aç" | Yes, commit, push and open the PRs | `15-ports-prs.png` |
| 7 | 17/12/2026 | "27 nerde" | Where is PR #27? (its status) | `21-where-is-27.png` |
| 8 | 18/12/2026 | "evet #30'daki çakışmayı çöz" | Yes, resolve the conflict in #30 | `04-conflict-30.png` |
| 9 | After PR #23 | "PR #23'teki doküman modülümün kodunu yapıştırıyorum. Test ve hata açısından tekrar incele, olası sorunları kısaca listele." | Review my document module again for tests and errors; list possible problems briefly | `pr23-review.png` |
| 10 | After PR #24 | "Bu, PR #24'teki bildirim modülüm. Hangi durumları test etmeliyim, eksik test var mı?" | Which cases should I test in my notification module, and are tests missing? | `pr24-tests.png` |
| 11 | After PR #25, #26 | "Dokümanlar ve bildirimler sayfalarımın kodu bu. Gözden kaçmış olası sorunları kontrol et." | Check my documents and notifications pages for problems I missed | `pages-review.png` |
| 12 | After PR #31 | "PR #31'deki günlük süre dolumu kontrolünü ve testlerini incele. Sınır durumlar doğru ele alınmış mı?" | Review the daily expiry check and its tests; are the edge cases handled correctly? | `pr31-expiry.png` |
| 13 | 21/12/2026 | "Dalımı main ile birleştirirken çakışma çıkarsa adım adım nasıl çözerim?" | How do I resolve a conflict step by step when merging my branch with `main`? | `merge-conflicts.png` |

### How the AI helped

- It turned the design documents and shared contracts into a list of tasks for my two modules.
- It set up the development environment and ran the backend tests on my machine.
- It carried out Git and GitHub work: merges, conflict resolution, commits, pushes and pull requests.
- It noticed that PR #30 would conflict with `main` before GitHub showed it, because the PR was based on
  `feature/document` and not on `main`.
- Its reviews pointed out gaps, for example that a future issue date is accepted, that `decided()` had no
  test, and that the 30-day reminder threshold was not tested.

### Limitations we met

- **Missing input.** In two review prompts (documents module and pages) I meant to include the code, but it did
  not reach the AI. It said so and reviewed the version on `main` instead.
- **Reviews by reading only.** The expiry check review did not run the tests. The possible download problem in
  Firefox and Safari was a suspicion that the AI had not tried in a browser.
- **Direct access to the repository.** The AI could commit and push, so a wrong conflict resolution could have
  reached the team's branches. The full backend test suite was run before the PR #30 resolution was pushed.
- **Over-dependence.** Relying on AI help carries the risk of code the author cannot explain. I am responsible for
  all the code in my modules and must be able to explain it (guide §18).

## Other members

Each member adds their own section in the same form.
