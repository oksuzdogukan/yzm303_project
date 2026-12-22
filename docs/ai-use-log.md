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
| 5 | 17/12/2026 | "evet commit et, pushla ve PR aç" | Yes, commit, push and open the PRs | `15-ports-prs.png` |
| 6 | 17/12/2026 | "27 nerde" | Where is PR #27? (its status) | `21-where-is-27.png` |
| 7 | 18/12/2026 | "evet #30'daki çakışmayı çöz" | Yes, resolve the conflict in #30 | `04-conflict-30.png` |
| 8 | After PR #23 | "PR #23'teki doküman modülümün kodunu yapıştırıyorum. Test ve hata açısından tekrar incele, olası sorunları kısaca listele." | Review my document module again for tests and errors; list possible problems briefly | `pr23-review.png` |
| 9 | After PR #24 | "Bu, PR #24'teki bildirim modülüm. Hangi durumları test etmeliyim, eksik test var mı?" | Which cases should I test in my notification module, and are tests missing? | `pr24-tests.png` |
| 10 | After PR #25, #26 | "Dokümanlar ve bildirimler sayfalarımın kodu bu. Gözden kaçmış olası sorunları kontrol et." | Check my documents and notifications pages for problems I missed | `pages-review.png` |
| 11 | After PR #31 | "PR #31'deki günlük süre dolumu kontrolünü ve testlerini incele. Sınır durumlar doğru ele alınmış mı?" | Review the daily expiry check and its tests; are the edge cases handled correctly? | `pr31-expiry.png` |
| 12 | 21/12/2026 | "Dalımı main ile birleştirirken çakışma çıkarsa adım adım nasıl çözerim?" | How do I resolve a conflict step by step when merging my branch with `main`? | `merge-conflicts.png` |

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

### Important prompts

The prompts were written in Turkish in Claude Code. The conversations were too long to capture in the terminal,
so each image is rendered from the Claude Code session log: the prompt exactly as typed and the start of
the answer. The images are in [`ai-screenshots/dogukan/`](ai-screenshots/dogukan/); they were made with
[`render_prompts.py`](ai-screenshots/render_prompts.py).

| # | Date | Prompt (original) | Meaning | Screenshot |
|---|---|---|---|---|
| 1 | 07/12/2026 | "şöyle bi şey var biz daha gördüğümüz konular şunlar: … bunları gördük biz sadece ve hoca bu projeyi verdi" (with the course topic list) | These are the topics we have covered so far; fit the guide to them | `01-course-patterns.png` |
| 2 | 07/12/2026 | "bu 5 kişil paylaşımı eşit bir şekilde yapmamız gerekiyor. en azından 4 kişinin işleri eşit yükte olması lazım" | The five-person split must be fair; at least four members need an equal load | `02-equal-split.png` |
| 3 | 13/12/2026 | "ui da hala türkçe olan yerler var. tüm app ingilizce olmalı" (with a screenshot) | There is still Turkish in the UI; the whole app must be English | `03-english-ui.png` |
| 4 | 13/12/2026 | "yaman bi issue açmış beni de ilgilendiriyo sanırım bi bakalım ona" | Yaman opened an issue that concerns me; let us look at it (#12) | `04-issue-12.png` |
| 5 | 14/12/2026 | "pr 18 e bakar mısın bi reiview istemiş yaman benden" | Yaman asked me to review #18; look at it | `05-review-pr18.png` |
| 6 | 17/12/2026 | "şimdi biz facade decorator ve strategy design patternleride işledik projede değişiklik yapmamız gerekir mi" | We covered Facade, Decorator and Strategy; should the project change? | `06-patterns.png` |
| 7 | 17/12/2026 | "ali duman pr 27 de benim incelememi istemiş bi bakar mısın" | Ali asked for my review on #27; look at it | `07-review-pr27.png` |
| 8 | 18/12/2026 | "şuanda açık olan prları hangi sırayla merge etmem lazım" | In what order should I merge the open PRs? | `08-merge-order.png` |

## Yaman Cengiz (criteria management, Singleton, class diagrams)

**Tool:** ChatGPT (OpenAI), primarily in the web project conversation. The assistant helped plan,
draft and revise source code and tests, interpret errors, and prepare documentation from the
project guide, shared contracts, source archives and terminal outputs. Yaman reviewed decisions,
applied changes, ran the application and tests on Windows, and handled Git and GitHub operations.
The historical Stage 7–11 design notes record ChatGPT (GPT-6.2) for the 13/12/2026 work; the exact model/version for other historical sessions was not independently verified. Where
the ChatGPT export supplies a model identifier it is recorded in the
[evidence index](ai-screenshots/yaman/evidence-index.md). Do not infer a historical version from the
currently selected model.

### What was done with the AI

| Date | Work | What the AI did | What Yaman did / how it was checked |
|---|---|---|---|
| 11–13/12/2026 | Project planning, shared interfaces and initial class diagrams | Explained the project guide, proposed a staged roadmap, drafted UML and described the criteria module's responsibilities and boundaries | Reviewed the module split, discussed shared contracts with the team, checked the existing repository and committed the diagrams |
| 13/12/2026 | Criteria schema and domain (V4 migration, criteria set, version, requirement) | Drafted the migration, domain types, repositories, service and tests; helped design JSONB rule parameters, order and copy-as-draft behavior | Reviewed the choices, created commits, and ran the backend locally against PostgreSQL |
| 13–14/12/2026 | Issue #12 / version eligibility | Helped formulate an English issue and reason about archival and historical version access | Agreed with Doğukan that the latest published version of an active set is the only version open to a new application, while existing assessments retain access; assessment-side PR #14 and documentation PR #15 recorded the agreement |
| 13–14/12/2026 | Criteria lifecycle, RuleCatalog and integration (PR #18) | Drafted Java classes, validation, tests, JDK-only Singleton and implementation of assessment ports; helped interpret compilation and dev-profile errors and adjust integration | Applied and reviewed the files; ran Maven and supplied exception traces; committed and pushed corrections; Ali and Doğukan reviewed the PR and reported 198 passing tests |
| During PR #18 review | Buyer criteria REST API and developer demo | Helped revise the service/controller, parameter validation, placeholder wiring and documentation in response to teammate review | Applied review feedback and coordinated the demo-data integration; Ali later implemented the buyer criteria UI in PR #36 |
| 20–21/12/2026 | Singleton tests (PR #40 and cleanup) | Helped prepare the TC-07/08/09 tests and 100-thread synchronization; advised checking enum coverage and creator reuse | Ran the test suite, committed and pushed the changes; reviewed the actual final Java test with test labels and repeated-lookup identity check |
| 21/12/2026 | Criteria lifecycle and authorization/validation exercise (Stage 16.4–16.6) | Provided test scenarios, API/PowerShell test script, expected status codes, and interpretation | Ran the buyer/supplier authorization and invalid-input cases: 21 API checks passed, 0 failed, 0 skipped |
| 21/12/2026 | Assessment integration (Stage 16.7) | Helped design two criteria versions and the demonstration, interpreted the result and SQL outputs, identified the distinction between version ID and version number | Used the application as buyer, supplier and reviewer; uploaded demo evidence; queried PostgreSQL. Assessment on v1 was QUALIFIED; assessment on v2 was NOT_QUALIFIED; old result and document snapshots remained stored. Doğukan fixed the label display (#42) |
| 21/12/2026 | Final regression and cleanup (Stage 16.8) | Helped interpret Maven, frontend build and lint output, and suggested a creator-identity assertion | Ran 307 backend tests (0 failures/errors/skips), frontend production build, lint (0 warnings/errors), and pushed commit b4b5fdc |
| 21–22/12/2026 | Final documentation and AI-use evidence (Stage 17) | Drafted a personal contribution/oral-exam guide, this log, and the evidence renderer; compared the repo archive with the earlier documentation | Supplied the current main archive (08573e5); review of the resulting documentation remains required before submission |

The 307 tests are Yaman's earlier recorded local regression, not the final team report total.
The repository's generated report records 326 passing test runs on commit 2d4fc36, including TC-07,
TC-08, TC-09, TC-14 and TC-18. The final archive confirms the test code and report; the AI did not
independently execute the final suite for this log.

### Important prompts

The following are excerpts from actual messages in the LocalReady ChatGPT conversation.
The English and Turkish wording, including typos, is preserved. Approximate dates reflect the
development stages; exact times and model identifiers should come from the exported messages.
The PNGs are **renderings, not captures of the live ChatGPT interface**. The initial cards other than #9 contain the original user prompt and a separately labeled, documented project
outcome because the matching historical assistant replies were not available. Card #9
includes a verbatim excerpt of the visible assistant response. The
[evidence index](ai-screenshots/yaman/evidence-index.md) records the status of each image. The
[renderer](ai-screenshots/render_chatgpt_prompts.py) can replace the initial cards with actual
prompt/reply excerpts from a local ChatGPT export, without uploading the full export. Review the
generated images for accuracy and private information. If the course requires actual screenshots
rather than renderings, capture the original chat messages separately.

| # | Date | Prompt (original excerpt) | Purpose | Evidence |
|---|---|---|---|---|
| 1 | 13/12/2026 (approx.) | "chat, i don't know my friend exact classes. so their databases too. is it a problem for producing my own database, classes, uml diagrams etc. of course we will fallow the contracts" | Clarify independent design and common contracts | [01-shared-contracts.png](ai-screenshots/yaman/01-shared-contracts.png) |
| 2 | 13/12/2026 (approx.) | "give me it as an issue (is it right thing to do this way?). message should be in english." | Coordinate cross-module criteria eligibility (#12) | [02-eligibility-issue.png](ai-screenshots/yaman/02-eligibility-issue.png) |
| 3 | 14/12/2026 (approx.) | "chat if i tell you which files has changed and which files create problem message in vs code, will this help you?" | Diagnose integration failures | [03-integration-debug.png](ai-screenshots/yaman/03-integration-debug.png) |
| 4 | 14/12/2026 (approx.) | "for commit we should look at the github. i have commit somthing before you. we should remove wronf commit if there any" | Inspect history before deciding how to fix PR #18 | [04-git-review.png](ai-screenshots/yaman/04-git-review.png) |
| 5 | 20–21/12/2026 | "also ali send me this message from whatsapp. the message: Yaman: RuleCatalog testlerinin (TC-07, 08, 09) etiketleri ve 100 thread'li test. kanka bunlari halletsene bugun" | Add required Singleton test coverage | [05-singleton-tests.png](ai-screenshots/yaman/05-singleton-tests.png) |
| 6 | 21/12/2026 | "Next: Stage 16.6 — Authorization and Validation Testing. my teammates have merged some PRs" | Execute authorization and input/business-rule checks | [06-api-validation.png](ai-screenshots/yaman/06-api-validation.png) |
| 7 | 21/12/2026 | "Next: Stage 16.7 — Assessment Integration" | Verify real assessment and historical version behavior | [07-assessment-integration.png](ai-screenshots/yaman/07-assessment-integration.png) |
| 8 | 21/12/2026 | "Stage 16.8 — Final Test Results and Fixes." | Regression test and cleanup | [08-final-tests.png](ai-screenshots/yaman/08-final-tests.png) |
| 9 | 21/12/2026 | "ok chat now you we can start Stage 17 — Final Documentation and Presentation" | Prepare contribution documentation and oral defense | [09-final-documentation.png](ai-screenshots/yaman/09-final-documentation.png) |
| 10 | 13/12/2026 | "ok stage 8" | Generate criteria persistence design and migration | [10-criteria-schema.png](ai-screenshots/yaman/10-criteria-schema.png) |
| 11 | 13/12/2026 | "ok, now stage 10" | Implement version lifecycle and immutability | [11-version-lifecycle.png](ai-screenshots/yaman/11-version-lifecycle.png) |
| 12 | 13/12/2026 | "ok, stage 11" | Implement RuleCatalog and integration ports | [12-rule-catalog.png](ai-screenshots/yaman/12-rule-catalog.png) |

### How the AI helped

- It organized the project into manageable stages and helped write substantial portions of the
  criteria domain, persistence, versioning, REST API, RuleCatalog and tests.
- It explained the interface contracts and helped formulate the version-eligibility discussion.
- It interpreted Spring application-context errors, test results, Git diffs and PR reviews.
- It suggested tests for Singleton concurrency and criteria immutability, and prepared a script for
  HTTP authorization, validation and business-rule tests.
- It helped interpret live application and PostgreSQL results to verify that published criteria
  versions and historical assessment snapshots remained stable.
- It helped draft design documentation, procedural guides and oral-exam material.

### Limitations we met

- **Out-of-date repository context.** The assistant did not continuously have access to the live
  repository. Some earlier frontend instructions did not match the actual UI; Yaman supplied
  screenshots, terminal output and current source archives to correct them.
- **Generated code may fail.** During PR #18, the dev-profile Spring test initially failed because
  no CriteriaVersionProvider bean was available. The root cause was identified from Surefire's
  exception chain; integration wiring was corrected and teammates reviewed the result.
- **Incomplete requirements or overconfidence.** The assistant initially suggested administrator
  credentials that were not valid for the local configuration. Yaman inspected application.yml and
  the bootstrap behavior instead of assuming a seeded administrator existed.
- **Verification boundary.** Suggested commands and AI-written tests were not treated as evidence
  of execution until Yaman ran them or the team supplied test/CI results. The application and
  database checks are local demo evidence, not a production security certification.
- **Privacy and security.** Passwords, tokens, confidential data, and the full account export
  should not be committed. The selected excerpts are reviewed before publishing.
- **Over-dependence and accountability.** AI assistance was substantial, not just formatting;
  Yaman remains responsible for understanding the source and explaining the design and tests.
  The course instructions require disclosure and verification, and Yaman reported instructor
  permission for AI use; the scope of that permission should be confirmed against the written
  instructions rather than assumed.
