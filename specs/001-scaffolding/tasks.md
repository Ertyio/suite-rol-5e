---
spec: "001"
status: in-progress      # draft | approved | in-progress | done
---

# Tasks — Spec 001 Scaffolding (M0)

> Each task is a self-contained brief: a sub-agent receives ONLY this block plus
> the files it links. It must be executable without the orchestrator's context.

Rules for every task (part of each brief):

- Work only in your worktree. Every new source file starts with `SPDX-License-Identifier: AGPL-3.0-or-later`
  in the language's comment syntax (ADR-0008).
- Name every third-party library or tool you use and its licence in your report. Runtime
  dependencies must be AGPL-3.0-compatible; build/test-only tools need a licence allowing that use.
- Do not edit `gradle/libs.versions.toml`, `settings.gradle.kts`, `scripts/test.sh` or
  `scripts/setup.sh` unless the task owns them; if you need a change there, report it.
- Use the newest stable version of each tool; record the versions in your report.
- Never commit secrets or paths of the owner's machine. Commits: Conventional Commits, footer
  `Refs: spec-001 TNN`.
- Finish with `scripts/new-doc.sh report 001-scaffolding TNN` (≤ 60 lines), including "Agent-introduced assumptions".

Prerequisites (owner, before T01): plan §5 P1-P6 — `java -version` (21), `gradle --version`,
`node --version` (active LTS), `gitleaks version` and `gh auth status` answer inside WSL, and a
test commit is signed (ADR-0014). Never disable commit signing; if it fails, stop and report.

## T01 — Create the build foundation and the script contract

- **Branch / worktree:** `task/001-scaffolding/01-foundation`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** prerequisites
- **Read first:** spec §2-§5, plan §2.1-§2.3 and §7
- **Scope:**
  - Gradle wrapper (latest stable), `settings.gradle.kts` including `build-logic` and **every M0
    module** (`apps/api`, `adapters/rest`, `adapters/persistence-sqlite`, `tests/acceptance`,
    `tests/architecture`) with minimal `build.gradle.kts` applying their convention plugin;
    `gradle.properties` (`version=0.1.0-SNAPSHOT`, caching, parallel).
  - `gradle/libs.versions.toml` with **every** library and plugin named in spec TD-05…TD-18 for the
    backend (Kotlin, Ktor + OpenAPI plugin, kotlinx.serialization, Logback, SQLDelight + sqlite
    driver, JUnit 5, kotlin-test, Cucumber-JVM, Konsist, Kover, detekt, ktlint, BCV, PIT +
    ArcMutate plugin, dependency-license-report, foojay resolver).
  - `build-logic/` with the convention plugins of plan §2.2 (`suite.kotlin-base`, `suite.kotlin-domain`,
    `suite.kotlin-core`, `suite.kotlin-adapter`, `suite.ktor-app`, `suite.acceptance-tests`); JDK
    toolchain 21.
  - `scripts/check-spdx.sh` (all tracked and new `*.kt`, `*.kts`, `*.ts`, `*.tsx`, `*.js`, `*.mjs`,
    `*.sh`, `*.sq`, `*.sqm`, `*.css`, excluding generated and vendored files).
  - `scripts/test.sh` with every level and step of plan §2.3, output format and exit codes; SKIP
    markers: `web/package.json` (web steps), `web/playwright.config.ts` (e2e),
    `web/stryker.config.json` (web mutation), `web/licences.config.json` (web licences), Gradle task
    existence (Gradle steps).
  - `scripts/setup.sh` per plan §2.3 (FR-001, FR-002).
  - `.nvmrc` with the current Node active LTS major; `.gitignore` additions (build outputs, `.gradle/`,
    `node_modules/`, `web/dist/`, ArcMutate local key file).
  - Remove `tests/core/`, `tests/specific/`, `tests/acceptance/steps/`.
- **Out of scope:** application code, tests other than a placeholder per module, web project, hooks, CI.
- **Allowed files:** root Gradle files, `gradle/**`, `gradlew*`, `build-logic/**`, `*/build.gradle.kts`
  of the M0 modules, `scripts/test.sh`, `scripts/setup.sh`, `scripts/check-spdx.sh`, `.nvmrc`,
  `.gitignore`, `tests/core/**`, `tests/specific/**`, `tests/acceptance/steps/**`
- **Done when:**
  - [ ] `scripts/setup.sh` exits 0, and a second run changes nothing (`git status` clean)
  - [ ] `scripts/setup.sh` with a wrong Java on `PATH` exits non-zero naming found and expected versions
  - [ ] `scripts/test.sh` exits 0 printing PASS/SKIP lines in the plan §2.3 format
  - [ ] Report written
- **Status:** done   <!-- todo | in-progress | review | done | blocked -->

## T02 — Backend walking skeleton

- **Branch / worktree:** `task/001-scaffolding/02-backend-skeleton`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01
- **Read first:** spec FR-005-FR-008, NFR-003, §8; plan §2.2 (`AppConfig`, server lifecycle, build
  info, system routes, Problem Details)
- **Scope:** `resolveConfig`, `startServer`/`RunningServer` (CIO, `127.0.0.1`), data folder creation,
  generated `build-info.properties`, `AppInfo`, `main`; `systemRoutes`, `installProblemDetails`;
  Logback configuration; unit tests (config precedence, OS conventions, routes with `testApplication`).
- **Out of scope:** OpenAPI, static web serving, persistence, acceptance tests.
- **Allowed files:** `apps/api/**`, `adapters/rest/**`
- **Done when:**
  - [ ] `scripts/test.sh apps/api` and `scripts/test.sh adapters/rest` exit 0
  - [ ] `scripts/test.sh` exits 0
  - [ ] Report written
- **Status:** done

## T03 — Generate OpenAPI from code and check drift

- **Branch / worktree:** `task/001-scaffolding/03-openapi`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T02
- **Read first:** spec FR-011, TD-10; plan §2.2 (OpenAPI); Ktor docs "OpenAPI specification generation"
- **Scope:** official Ktor OpenAPI plugin (fallback `ktor-openapi-tools` if it cannot describe
  FR-005/FR-006 responses — report it as a deviation); KDoc on the routes; `openapi/openapi.json`;
  Gradle tasks `openApiCheck` (wired into `check`, failure message names the file and
  `openApiUpdate`) and `openApiUpdate`; a test proving `openApiCheck` fails on a modified contract.
- **Out of scope:** TypeScript generation (T07).
- **Allowed files:** `apps/api/**`, `adapters/rest/**`, `openapi/**`, `build-logic/src/main/kotlin/suite.ktor-app.gradle.kts`
- **Done when:**
  - [ ] `scripts/test.sh` exits 0; editing `openapi/openapi.json` by hand makes it fail with the FR-011 message
  - [ ] Report written
- **Status:** done

## T04 — Persistence adapter readiness

- **Branch / worktree:** `task/001-scaffolding/04-persistence`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01
- **Read first:** spec FR-013, ADR-0010; plan §2.2 (database opening), §3
- **Scope:** SQLDelight plugin and driver; one database definition with migration `1.sqm`
  (technical `schema_info` only if required); `SqliteDatabases.open(folder, fileName, schema)`;
  integration tests in a temporary folder: file created, migrations applied once, version recorded,
  FTS5 `unicode61 remove_diacritics 2` matches `elira` against `Élira` and `ELIRA`.
- **Out of scope:** product tables, `TransactionRunner`, connection lifecycle per campaign (M1a).
- **Allowed files:** `adapters/persistence-sqlite/**`
- **Done when:**
  - [ ] `scripts/test.sh adapters/persistence-sqlite` exits 0
  - [ ] `scripts/test.sh` exits 0
  - [ ] Report written
- **Status:** done

## T05 — Acceptance tests for the system information

- **Branch / worktree:** `task/001-scaffolding/05-acceptance`
- **Agent / model tier:** test-writer · Sonnet
- **Depends on:** T02
- **Read first:** `tests/acceptance/features/system/system-info.feature`, spec FR-005/FR-006, plan §4
- **Scope:** Cucumber-JVM (JUnit Platform engine, Spanish Gherkin) in `tests/acceptance`; steps in
  English code using `startServer` on a free port with a temporary data folder and a Ktor client;
  server stopped after each scenario.
- **Out of scope:** changing the `.feature` file (report needed changes instead); production code.
- **Allowed files:** `tests/acceptance/src/**`, `tests/acceptance/build.gradle.kts`
- **Done when:**
  - [ ] `scripts/test.sh acceptance` exits 0 with both scenarios passing
  - [ ] Removing the route or the Problem Details handler makes the matching scenario fail (checked, then reverted)
  - [ ] Report written
- **Status:** done

## T06 — Architecture rules and convention-plugin tests

- **Branch / worktree:** `task/001-scaffolding/06-architecture`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T01
- **Read first:** spec FR-014, TD-07, TD-08, ADR-0002; plan §2.2 (convention plugins), §4
- **Scope:** Konsist rules as functions over a scope, applied to the production scope and to violating
  fixtures under `tests/architecture/src/fixtures/` (one per rule, each must fail); allowed-import
  list for `domain`/`application`; Gradle TestKit tests proving `suite.kotlin-domain` and
  `suite.kotlin-core` work on a sample project (core: missing `MODULE.md` and an API change without
  `.api` dump update both fail).
- **Out of scope:** creating real `core`/`features` modules.
- **Allowed files:** `tests/architecture/**`, `build-logic/src/test/**`
- **Done when:**
  - [ ] `scripts/test.sh` exits 0
  - [ ] Each fixture's rule fails when run on the fixture (asserted by the tests themselves)
  - [ ] Report written
- **Status:** done

## T07 — Frontend skeleton

- **Branch / worktree:** `task/001-scaffolding/07-web`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T03
- **Read first:** spec FR-010, FR-012, TD-12-TD-15, TD-18; plan §2.2 (web rows), §2.3, §4
- **Scope:** Vite + React + TypeScript `strict`; TanStack Router (code-based) and Query; Mantine
  (CSS Modules); react-i18next with `src/i18n/es.json`; `npm run api:generate` from
  `../openapi/openapi.json`; home page in `src/features/system`; Vitest + Testing Library tests;
  `contract.fixture.ts` for FR-012; ESLint flat config (typescript-eslint, react-hooks, TanStack
  Query and Router, Testing Library, Vitest, Playwright, jsx-a11y) + Prettier; Vite proxy `/api` →
  `127.0.0.1:4815`. `package.json` declares **all** M0 web dev dependencies (incl. Playwright,
  StrykerJS, licence checker) and the scripts `check`, `build`, `e2e`, `mutation`, `licences`
  (names fixed by `scripts/test.sh`, see the T01 report; `check` must not include `licences`).
- **Out of scope:** Playwright config and tests (T08), Stryker config (T10), licence config (T09).
- **Allowed files:** `web/**` except `web/e2e/**`, `web/playwright.config.ts`, `web/stryker.config.json`, `web/licences.config.json`
- **Done when:**
  - [ ] `scripts/test.sh web` and `scripts/test.sh` exit 0
  - [ ] Report written
- **Status:** done

## T08 — Serve the frontend from Ktor and add the end-to-end test

- **Branch / worktree:** `task/001-scaffolding/08-e2e`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T07
- **Read first:** spec FR-009, FR-010, TD-03; plan §2.2 (static web), §2.3 (`e2e`)
- **Scope:** static serving from `webDir` or classpath `web/` with `index.html` fallback for
  non-`/api` paths; `apps/api` packages `web/dist` when present; `web/playwright.config.ts` starting
  the installed app on a free port with a temporary data folder; `web/e2e/system-info.spec.ts`
  (Chromium) citing the scenario it covers.
- **Allowed files:** `apps/api/**`, `web/e2e/**`, `web/playwright.config.ts`
- **Done when:**
  - [ ] `scripts/test.sh e2e` exits 0; `scripts/test.sh` exits 0
  - [ ] Report written
- **Status:** done

## T09 — Dependency licence checks

- **Branch / worktree:** `task/001-scaffolding/09-licences`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T07
- **Read first:** spec FR-015, §8 (allowlists), ADR-0008 (with its amendment)
- **Scope:** Gradle dependency-license-report with a runtime allowlist and a build/test allowlist,
  wired into `check`; `web/licences.config.json` with the same split (`dependencies` = runtime,
  `devDependencies` = build/test); fixtures proving a disallowed and an unknown licence fail with
  the dependency and licence named.
- **Allowed files:** `build.gradle.kts` (root), `config/licences/**`, `web/licences.config.json`, `web/scripts/licences.*`
- **Done when:**
  - [ ] `scripts/test.sh` exits 0; the fixtures fail as specified
  - [ ] Report lists every dependency with a licence outside MIT/Apache-2.0/BSD
- **Status:** done

## T10 — Mutation testing in report mode

- **Branch / worktree:** `task/001-scaffolding/10-mutation`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T09
- **Read first:** spec TD-17, plan §4 (Mutation). Background: PIT mutates bytecode, and the Kotlin
  compiler generates members (null checks, data-class methods) that produce useless mutants.
- **Scope:** `suite.mutation` plugin (PIT; ArcMutate plugin when the key from `ARCMUTATE_LICENCE` or
  the gitignored local key file is present; otherwise `excludedMethods` for `equals`, `hashCode`,
  `toString`, `copy`, `component*` and `avoidCallsTo` `kotlin.jvm.internal`); applied by
  `suite.kotlin-domain` and to `apps/api` configuration resolution; aggregate `mutationTest`;
  `web/stryker.config.json` on `web/src/**` logic (not components). The build uses JUnit 6 (T01
  report): check that the PIT JUnit plugin supports it; report if not.
- **Allowed files:** `build-logic/src/main/kotlin/suite.mutation.gradle.kts`, `build-logic/src/main/kotlin/suite.kotlin-domain.gradle.kts`, `build.gradle.kts` (root), `apps/api/build.gradle.kts`, `web/stryker.config.json`
- **Done when:**
  - [ ] `scripts/test.sh mutation` exits 0 and prints where the reports are
  - [ ] Report written
- **Status:** done

## T11 — Git hooks, gitleaks and the dev script

- **Branch / worktree:** `task/001-scaffolding/11-git-hooks-dev`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T07
- **Read first:** spec FR-016, FR-020, ADR-0006, ADR-0013
- **Scope:** `.githooks/commit-msg` (Conventional Commits subject required; warn if no `Refs:`
  footer); `.githooks/pre-commit` (`scripts/check-docs.sh`, gitleaks on staged changes, SPDX and
  format check on staged files; clear message when gitleaks is missing); `.gitleaks.toml` only if
  defaults need tuning; `scripts/dev.sh` (backend + Vite, both stopped on Ctrl+C).
- **Allowed files:** `.githooks/**`, `.gitleaks.toml`, `scripts/dev.sh`
- **Done when:**
  - [ ] A bad commit message is rejected; a staged fake token (e.g. a generated `ghp_…` string) is rejected
  - [ ] `scripts/dev.sh` serves the home page through Vite with the API proxied
  - [ ] `scripts/test.sh` exits 0; report written
- **Status:** done

## T12 — Claude Code sub-agents and hooks

- **Branch / worktree:** `task/001-scaffolding/12-claude-config`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T07
- **Read first:** spec FR-017, FR-019, TD-21, TD-22; `CLAUDE.md`; Claude Code docs on sub-agents and hooks
- **Scope:** `.claude/agents/{test-writer,implementer,reviewer,researcher}.md` (models and tool
  restrictions of TD-21/FR-019; each tells the agent to follow `CLAUDE.md` and finish with a report);
  `.claude/settings.json` hooks: PreToolUse guard blocking `LICENSE`, ADRs with `status: accepted`
  and migrations already in `main`; PostToolUse formatter (Prettier for web files, ktlint for Kotlin;
  ≤ 10 s per edit, otherwise report); hook scripts in Node under `.claude/hooks/`.
- **Allowed files:** `.claude/agents/**`, `.claude/hooks/**`, `.claude/settings.json`
- **Done when:**
  - [ ] Each blocked edit is refused when attempted through the hook script with a sample payload
  - [ ] `scripts/test.sh` exits 0; report written
- **Status:** done

## T13 — Continuous integration and pull request tooling

- **Branch / worktree:** `task/001-scaffolding/13-ci`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T08, T09, T10, T11, T12
- **Read first:** spec FR-018, FR-021, ADR-0012, ADR-0013, ADR-0014, plan §5 (version drift)
- **Scope:** `.github/workflows/ci.yml` (push on all branches, `concurrency` cancel-in-progress per
  branch, gitleaks on new commits, `setup.sh`, `test.sh`, `test.sh e2e`, Gradle and Playwright
  caches); `.github/workflows/nightly.yml` (schedule + `workflow_dispatch`, `test.sh mutation`,
  ArcMutate step only when the secret exists); no `pull_request_target`; third-party actions pinned
  by commit SHA; minimal `permissions`. `.github/pull_request_template.md` (spec, tag range, reports,
  review, checklist) and `scripts/branch.sh pr <session>` (FR-021, ADR-0014). Fix `scripts/tag.sh list`,
  which prints the SSH signature block of signed tags as part of the subject (use the tag's
  `contents:subject`). Fix `scripts/branch.sh remove` for task branches: it must check that a
  `task/<scope>/*` branch is merged into its session branch, not into `main`.
- **Allowed files:** `.github/workflows/**`, `.github/pull_request_template.md`, `scripts/branch.sh`, `scripts/tag.sh`
- **Done when:**
  - [ ] The orchestrator pushes the session branch and both workflows finish green
  - [ ] `scripts/branch.sh pr 001-scaffolding` opens the draft pull request; a second run prints its URL
  - [ ] `scripts/tag.sh list 001-scaffolding` prints one line per tag without signature text
  - [ ] `scripts/branch.sh remove` deletes a merged task branch and refuses an unmerged one
  - [ ] Report written
- **Status:** done

## T14 — Documentation

- **Branch / worktree:** `task/001-scaffolding/14-docs`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T13
- **Read first:** spec §2.2 (Docs), ADR-0013; `CLAUDE.md`; `docs/templates/feature.feature`, `plan.md`
- **Scope:** extend the existing `README.md` (keep the work-in-progress and legal notices; update
  status; add prerequisites and setup/run/test commands); `CLAUDE.md` Scripts and Layout sections with the real commands and
  layout; feature template tags (`@api` instead of `@core`/`@specific`); plan template test-strategy
  rows aligned with the new layout.
- **Allowed files:** `README.md`, `CLAUDE.md`, `docs/templates/feature.feature`, `docs/templates/plan.md`
- **Done when:**
  - [ ] `scripts/check-docs.sh` and `scripts/test.sh` exit 0
  - [ ] Every command in the README was run once and works
  - [ ] Report written
- **Status:** done

## T15 — Review fixes (no product decisions)

- **Branch / worktree:** `task/001-scaffolding/15-review-fixes`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** review `docs/reports/001-scaffolding/2026-12-03-all-review.md` (added by the orchestrator after the review)
- **Read first:** the review (findings F1-F5, F7, F12-F14, F16); spec FR-013, FR-014, FR-016, NFR-001, NFR-006; owner decision C06 (`npm audit fix` without `--force`)
- **Scope:** F1 architecture tests re-run when production sources or fixtures change; F2 acceptance tests re-run when
  `features/` changes; F3 `setup.sh` resolves every Gradle dependency, POM and toolchain so `test.sh` works with
  `--offline`; F4 cap Gradle workers and test/TestKit heaps; F5 acceptance version step compares with
  `gradle.properties`; F7 SPDX headers for HTML/properties/YAML/ignore files and the wrapper `distributionSha256Sum`;
  F12 pre-commit checks the staged copy with Prettier and runs ktlint per touched module; F13 PIT skipped for a
  module without main sources; F14 licence fixtures print their outcome after checking it; C06 `npm audit fix`.
- **Out of scope:** F6, F8-F11, F14 (OR semantics), F15 and ArcMutate: pending owner decisions.
- **Allowed files:** `tests/architecture/build.gradle.kts`, `tests/acceptance/src/**`, `build-logic/**`, `scripts/setup.sh`,
  `scripts/check-spdx.sh`, `gradle.properties`, `gradle/wrapper/gradle-wrapper.properties`, `.githooks/pre-commit`,
  `web/scripts/licences.mjs`, `web/package-lock.json`, and the SPDX header line only in files flagged by the extended check
- **Done when:**
  - [ ] Each of F1, F2 reproduced first, then fixed: the injected fault fails `scripts/test.sh` (and is removed)
  - [ ] `scripts/test.sh all` exits 0; `scripts/test.sh` passes with Gradle `--offline` after `setup.sh`
  - [ ] Report written
- **Status:** done


## T16 — Owner decisions on the review (R02, R03, R05-R07, ArcMutate key in CI)

- **Branch / worktree:** `task/001-scaffolding/16-review-decisions`
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** T15; spec amendment of 2026-12-03 (changelog entry "owner decisions R01-R08")
- **Read first:** spec FR-010, FR-017, FR-018, FR-019, §6 and §8 (as amended); `system-info.feature` (new `@ui`
  scenario); the review findings F8, F9, F11, F14, F15; ADR-0012 §3; `.claude/hooks/guard.mjs` and its tests
- **Scope:**
  - R02 (F8): the page `<title>` comes from the i18n catalog (`document.title` set at startup; no literal title text
    in `web/index.html`), with a unit test; add `eslint-plugin-react` (MIT, dev only) and enable
    `react/jsx-no-literals` for `web/src/**` (tests excluded); fix any literal it finds.
  - R03 (F9): `web/e2e/system-info.spec.ts` cites the `@ui` scenario "La página de inicio muestra el nombre y la
    versión" of `tests/acceptance/features/system/system-info.feature` (the scenario already exists).
  - R05 (F11): a new rule in `.claude/hooks/guard.mjs` (FR-017 as amended). When the edited file's git work tree is
    on a branch `task/<scope>/<nn>-<slug>` with `<scope>` = `NNN-slug`: read `specs/<scope>/tasks.md` from the ref
    `spec/<scope>` (never the work tree copy, which the agent could edit); take the block `## T<nn> — …`; the
    patterns are the backtick spans of its "Allowed files" item (up to the next top-level `- **` item), relative to
    the repository root, with `*` (within a segment), `**` (any depth) and `{a,b}`; a trailing `/` means the whole
    folder. Also allowed: the task's report `docs/reports/<scope>/*-T<nn>-report.md`. Not allowed: anything else,
    with a message naming the task and its patterns. Blocked as well, with a clear message: a task branch whose
    tasks file, task block or "Allowed files" cannot be found, and task branches of a phase scope. Any other
    branch (main checkout, session branches, detached HEAD) and files outside a git work tree stay unrestricted.
    Tests in `guard.test.mjs` with a temporary repository (session branch + task worktree). Document the pattern
    syntax in `docs/templates/tasks.md`, one line in `CLAUDE.md` (Sessions and sub-agents) and one line in the
    `implementer` and `test-writer` agent files.
  - R06 (F14): `config/licences/README.md` explains both allowlists, exceptions, and that several licences in one
    POM are read as a choice (OR), with the exception route when all must apply.
  - R07 (F15): `scripts/install-browser-deps.sh` (prints the pinned Playwright version for the CI cache key, and
    installs Chromium's system libraries with `sudo`); `ci.yml` and `README.md` use it instead of `node`/`npx`.
  - ArcMutate key: when `ARCMUTATE_LICENCE` is non-empty and no key file exists at the repository root, the
    `mutation` level of `scripts/test.sh` writes it to `arcmutate-licence.txt` (mode 600, never printed) before
    running; update the comments in `nightly.yml` and `suite.mutation.gradle.kts` accordingly.
- **Out of scope:** F6 (moved to M1a); the OR semantics in code (only documented); `npm audit` advisories (C06,
  M1a); ESLint/TypeScript major versions (C04, M1a); new licences in the allowlists (report them instead).
- **Allowed files:**
  - `web/index.html`, `web/src/**`, `web/eslint.config.{js,mjs,ts}`, `web/package.json`, `web/package-lock.json`
  - `web/e2e/system-info.spec.ts`
  - `.claude/hooks/guard.mjs`, `.claude/hooks/guard.test.mjs`, `.claude/agents/{implementer,test-writer}.md`,
    `CLAUDE.md`, `docs/templates/tasks.md`
  - `config/licences/README.md`
  - `scripts/install-browser-deps.sh`, `.github/workflows/{ci,nightly}.yml`, `README.md`
  - `scripts/test.sh`, `build-logic/src/main/kotlin/suite.mutation.gradle.kts`
- **Done when:**
  - [ ] An injected literal text in a component makes `scripts/test.sh web` fail (removed afterwards)
  - [ ] Hook tests cover: allowed pattern, `**` and `{a,b}`, the task report, a blocked path, a tasks file edited
        only in the work tree (ignored), missing task block, phase task branch, session branch and main unrestricted
  - [ ] A dummy `ARCMUTATE_LICENCE` with no key file creates `arcmutate-licence.txt` with mode 600 and does not
        print it (file removed afterwards; never read or touch a real key file)
  - [ ] `scripts/test.sh all` exits 0; `scripts/check-docs.sh` exits 0
  - [ ] Report written
- **Status:** in-progress
