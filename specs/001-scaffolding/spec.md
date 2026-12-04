---
id: "001"
slug: scaffolding
status: implemented      # draft | approved | in-progress | implemented | superseded
stories: []              # M0 has no user stories: it is developer-facing scaffolding
adrs: [ADR-0001, ADR-0002, ADR-0004, ADR-0006, ADR-0007, ADR-0008, ADR-0009, ADR-0010, ADR-0012, ADR-0013, ADR-0014]
branch: spec/001-scaffolding
owner_session: m0-scaffolding
approved_by: owner (2026-12-03) # human approval is required before status: approved
---

# Spec 001 — Scaffolding (M0)

## 1. Problem

There is no build, no runnable app and no test tooling, so the SDD/BDD flow (story → spec → … →
code → review) cannot run, and sub-agents have nothing to verify their work with. M0
(`docs/discussion/roadmap.md` §2) must deliver the technical skeleton: backend and frontend builds,
test and quality tooling, scripts, agent definitions, hooks and CI. It must **prepare** the first
M1a spec (`campaigns-npcs-locations`, roadmap › Plan de specs de M1a) **without implementing it**.
No product functionality.

## 2. Scope

### 2.1 Technical decisions applied

Taken by the owner in the M0 session (2026-12-03); recorded here because the question document is
not versioned. ADRs win over this table if they ever disagree.

| ID | Decision |
|----|----------|
| TD-01 | M0 is this formal spec; it rehearses the full flow (approval, tasks, sub-agents, reports, review, `cp/` tags). |
| TD-02 | Walking skeleton: `GET /api/system/info` + Problem Details for unknown API routes + home page showing name and version; persistence adapter ready for the first slice, with no product tables or modules. |
| TD-03 | One process: Ktor also serves the built frontend; Vite dev server proxies `/api` in development. Binds to `127.0.0.1` only; default port fixed and configurable. Packaging (jpackage) is out of scope. |
| TD-04 | Tools installed inside WSL: JDK (Temurin) via SDKMAN, Node via a Linux version manager pinned in `.nvmrc`; Gradle toolchains with the foojay resolver. `scripts/setup.sh` checks versions, it does not install system software. |
| TD-05 | JDK 21 LTS, `jvmTarget` 21. Node: active LTS at implementation time. Gradle, Kotlin, Ktor, SQLDelight: latest stable. Moving to JDK 25 later is a small task. |
| TD-06 | Gradle Kotlin DSL, version catalog `gradle/libs.versions.toml`, convention plugins in an included build `build-logic/`. |
| TD-07 | One Gradle module per feature; Clean layers (`domain`, `application`) as packages, enforced by Konsist. To be reviewed after M1a spec 1 using its review reports. |
| TD-08 | Domain/application modules use `kotlin("jvm")`; Konsist restricts them to the Kotlin stdlib and `kotlinx.*` (listed exceptions only) so they can move to `commonMain` later. |
| TD-09 | Manual dependency injection in `apps/api` (constructors + one wiring file per feature). No DI library. |
| TD-10 | OpenAPI generated from code with the official Ktor OpenAPI plugin; fallback `ktor-openapi-tools` (smiley4) if the official one blocks us. `openapi.json` is committed and a test fails on drift. |
| TD-11 | App data folder: OS convention (Linux `$XDG_DATA_HOME/suite-rol-5e`, default `~/.local/share/suite-rol-5e`; Windows `%APPDATA%\suite-rol-5e`; macOS `~/Library/Application Support/suite-rol-5e`), overridable by flag and environment variable. `suite-rol-5e` is a provisional name. |
| TD-12 | Frontend: TanStack Router (code-based routes) + TanStack Query; no global store. |
| TD-13 | UI components: Mantine with CSS Modules (decision delegated by the owner to the agent). |
| TD-14 | i18n with react-i18next; every visible string goes through it; initial and only catalog: Spanish. |
| TD-15 | TS client: openapi-typescript + openapi-fetch + openapi-react-query (types only). |
| TD-16 | `tests/acceptance` becomes a Gradle module: Cucumber-JVM (Spanish Gherkin) against the real backend in-process on a free port with a temporary data folder. UI journeys: Playwright in TypeScript under `web/`, each test citing the scenario it covers. No `playwright-bdd`. |
| TD-17 | Mutation testing in report mode, not blocking: PIT + **ArcMutate** Kotlin plugin on Kotlin domain/application (open-source licence, key as a CI secret and a gitignored local file); without a key (forks, before the licence arrives) plain PIT tuned for Kotlin runs instead. StrykerJS on `web/` logic (not components). Thresholds come with M1a. |
| TD-18 | Kotlin: ktlint + detekt. Web: ESLint (typescript-eslint, react-hooks, TanStack Query/Router, Testing Library, Playwright, Vitest, jsx-a11y plugins) + Prettier; TypeScript `strict`. Automatic dependency licence check; SPDX header check; Kover in report mode. |
| TD-19 | `scripts/setup.sh`, `scripts/test.sh` with levels, `scripts/dev.sh`. |
| TD-20 | Remote and CI per ADR-0012; public repository and secret scanning per ADR-0013. CI uses `concurrency` with `cancel-in-progress` per branch. |
| TD-21 | Sub-agents: `test-writer`, `implementer`, `researcher` on Sonnet; `reviewer` on Opus, read-only. |
| TD-22 | Claude Code hooks (versioned `.claude/settings.json`) and versioned git hooks (`.githooks/`). |
| TD-23 | Signed commits and tags (SSH) and integration into `main` only through pull requests with merge commits, per ADR-0014; a pull request template and a `scripts/branch.sh pr` subcommand. |

### 2.2 Capabilities

- **Environment:** `scripts/setup.sh` verifies JDK and Node, installs dependencies, activates the
  git hooks; idempotent. Pinned versions: Gradle wrapper, version catalog, `package-lock.json`,
  `.nvmrc`.
- **Backend build:** Gradle multi-module skeleton with convention plugins for: pure Kotlin
  domain modules (TD-07, TD-08), adapters, the Ktor app, `core` modules (Binary Compatibility
  Validator `.api` dumps and a `MODULE.md` check, ADR-0002) and the acceptance test module. Initial
  modules: `apps/api`, `adapters/rest`, `adapters/persistence-sqlite`, `tests/acceptance`.
- **Walking skeleton (API):** `GET /api/system/info`; Problem Details (RFC 9457) for unknown API
  routes; bind address, port and data folder resolution (TD-03, TD-11); structured logging.
- **OpenAPI:** generated from code, committed, drift-tested (TD-10).
- **Persistence readiness:** `adapters/persistence-sqlite` with SQLDelight, numbered migrations per
  database, opening a database in a given folder and applying pending migrations, and an FTS5 check
  with `unicode61 remove_diacritics 2` (ADR-0010). No product tables.
- **Frontend:** Vite + React + TypeScript (`strict`), TanStack Router and Query, Mantine,
  react-i18next (`es`), generated API types; a home page showing the app name and version from the
  API; production build served by Ktor; dev proxy.
- **Tests and quality:** JUnit 6 + kotlin-test, Cucumber-JVM (es), Konsist architecture rules,
  Kover (report), PIT and StrykerJS (report), Vitest + Testing Library, Playwright, ktlint, detekt,
  ESLint, Prettier, SPDX check, dependency licence check.
- **Scripts:** `setup.sh`, `test.sh` (levels in FR-004), `dev.sh`.
- **Git hooks:** `commit-msg` and `pre-commit` (FR-016).
- **Claude Code:** `.claude/agents/` definitions (TD-21) and `.claude/settings.json` hooks (FR-017).
- **CI:** GitHub Actions workflows per ADR-0012 (FR-018).
- **Pull requests:** `.github/pull_request_template.md` and `scripts/branch.sh pr` (FR-021, ADR-0014).
- **Docs:** `CLAUDE.md` Scripts and Layout sections updated to the real commands and layout;
  feature-file template tags aligned with the new test layout; a presentable `README.md` (what the
  project is, status, how to set up, run and test, licence) for the public repository (ADR-0013).

## 3. Out of scope

- Any product functionality: campaigns, entities, links, search (M1a spec 1 onwards).
- `core/campaign`, `core/entity-graph` and every `features/*` module: created by M1a spec 1
  (`campaigns-npcs-locations`). M0 only makes adding them a one-line convention-plugin module.
- Coverage and mutation **thresholds** (M1a).
- `playwright-bdd` / running `.feature` files through the UI (reconsider in M1c).
- Dev Container (roadmap §5), packaging and installers (jpackage), LAN access (M2).
- The rich-text editor and `@` mentions (`notes-and-mentions` spec).
- English UI catalog; database encryption.
- Requesting the ArcMutate licence and changing the repository visibility (owner actions,
  ADR-0013); branch protection; Dependabot/Renovate (ADR-0012); `CONTRIBUTING.md`.
- Moving to JDK 25 (TD-05).

## 4. Functional requirements

| ID | Requirement (EARS) | Source |
|----|--------------------|--------|
| FR-001 | When the developer runs `scripts/setup.sh` on a machine with the required JDK and Node, the system shall install the backend and frontend dependencies, activate the versioned git hooks and exit 0; running it again shall change nothing. | TD-04, TD-19 |
| FR-002 | If the JDK or Node is missing or has the wrong major version, `scripts/setup.sh` shall exit non-zero and name the tool, the version found and the version expected. | TD-04 |
| FR-003 | When the developer runs `scripts/test.sh` without arguments, the system shall run unit, architecture and acceptance (REST) tests, linters, the SPDX check, the dependency licence check and the OpenAPI drift check, print one summary line per step, and exit 0 only if every step passes. | TD-19 |
| FR-004 | `scripts/test.sh` shall accept the levels `core`, `<module path>`, `acceptance`, `e2e`, `mutation` and `all`, each running only the steps of that level. | TD-19 |
| FR-005 | When a client sends `GET /api/system/info`, the API shall respond `200` with JSON `{ "name": <app name>, "version": <build version> }`. | TD-02 |
| FR-006 | When a client requests a path under `/api` that does not exist, the API shall respond `404` with `Content-Type: application/problem+json` and a body containing at least `type`, `title` and `status`. | TD-02, ADR-0009 |
| FR-007 | When the server starts without overrides, it shall listen only on `127.0.0.1` at the default port; when a port is given by flag or environment variable, it shall use that port. | TD-03 |
| FR-008 | When the server starts, it shall resolve the data folder from the flag, then the environment variable, then the OS convention, and create it if missing. | TD-11 |
| FR-009 | When a browser opens the server root in production mode, the server shall serve the frontend; any non-`/api` path shall return the frontend entry page so client-side routes work. | TD-03 |
| FR-010 | When the home page loads, the frontend shall show the app name and version obtained from `GET /api/system/info`, with every visible text taken from the Spanish i18n catalog. | TD-02, TD-14 |
| FR-011 | When the generated OpenAPI document differs from the committed `openapi.json`, the fast test level shall fail and name the file to update. | TD-10 |
| FR-012 | When the frontend calls an endpoint or uses a field not present in the committed OpenAPI document, the frontend type check shall fail. | TD-15 |
| FR-013 | When the persistence adapter opens a database in a folder, it shall create the file if missing, apply pending migrations in order, record the schema version, and expose an FTS5 table with `unicode61 remove_diacritics 2` (verified by a test in which `elira` matches `Élira`). | TD-02, ADR-0010 |
| FR-014 | The architecture tests shall fail when: a feature imports another feature; a feature's `domain` imports its `application`; `domain`/`application` code imports anything outside the Kotlin stdlib, `kotlinx.*` and the listed exceptions; any module other than `adapters/persistence-sqlite` imports SQLDelight or SQL drivers; any module or package uses a forbidden name (`common`, `shared`, `utils`, `helpers`, `misc`). Each rule is proven by a test fixture that violates it. | ADR-0002, TD-07, TD-08 |
| FR-015 | If a dependency has a licence outside the allowlist or an unknown licence, the licence check shall fail and name the dependency and its licence. | TD-18, ADR-0008 |
| FR-016 | When a commit message subject is not a Conventional Commit, the `commit-msg` hook shall reject it; when the `Refs:` footer is missing, it shall warn. The `pre-commit` hook shall run `scripts/check-docs.sh`, gitleaks, the SPDX check and the format check on staged files, and reject the commit if gitleaks finds a secret. | TD-22, ADR-0006, ADR-0013 |
| FR-017 | When an agent tries to edit `LICENSE`, an ADR with `status: accepted` or a published migration, the Claude Code hook shall block the edit; when an agent edits a file inside a task worktree (branch `task/<scope>/<nn-slug>`), the hook shall block the edit unless the file matches the task's "Allowed files" in `specs/<scope>/tasks.md` of the session branch or is the task's report; after an allowed edit of a source file, it shall format that file. | TD-22, ADR-0008, ADR-0010, ADR-0011 |
| FR-018 | When a branch is pushed, CI shall scan the new commits with gitleaks and run `scripts/setup.sh`, `scripts/test.sh` and `scripts/test.sh e2e`, cancelling an older run of the same branch; nightly and on demand it shall run `scripts/test.sh mutation` without blocking. No workflow uses `pull_request_target`; steps needing secrets are skipped for forks. | ADR-0012, ADR-0013 |
| FR-019 | The repository shall define the sub-agents `test-writer`, `implementer`, `reviewer` and `researcher` with the models of TD-21 and tool restrictions: `reviewer` read-only; `test-writer` limited to test sources and step definitions; `implementer` limited to its task's allowed files. The path limits are enforced for the edit tools by the hook of FR-017; shell commands are covered by the instructions and by the orchestrator's verification. | TD-21 |
| FR-020 | When the developer runs `scripts/dev.sh`, the system shall start the backend and the Vite dev server with `/api` proxied, and stop both on Ctrl+C. | TD-19 |
| FR-021 | When the orchestrator runs `scripts/branch.sh pr <session>`, the system shall push the session branch and open a draft pull request to `main` filled from the repository template (spec, tag range, reports, review); if one is already open, it shall print its URL instead. | TD-23, ADR-0014 |

## 5. Non-functional requirements

| ID | Requirement (measurable) |
|----|--------------------------|
| NFR-001 | After `setup.sh`, building, running and testing (except `setup.sh` itself and CI provisioning) need no network access (ADR-0004). |
| NFR-002 | `scripts/test.sh` (fast level) finishes in ≤ 5 minutes on the owner's machine with a warm build cache. |
| NFR-003 | The server answers `GET /api/system/info` within 5 seconds of process start. |
| NFR-004 | Every source file created starts with `SPDX-License-Identifier: AGPL-3.0-or-later` (ADR-0008). |
| NFR-005 | Every third-party dependency and its licence is listed in the implementation reports; all are AGPL-3.0-compatible under the allowlist (open question 1). |
| NFR-006 | Every tool and library version is pinned (wrapper, catalog, lockfile, `.nvmrc`); a clean clone reproduces the same build. |

## 6. Acceptance

Executable scenarios (source of truth for "done"):

- `tests/acceptance/features/system/system-info.feature` — tags `@spec-001`; scenarios tagged `@api`
  run in Cucumber-JVM, scenarios tagged `@ui` run in Playwright (Cucumber excludes `@ui`)
- `web/e2e/system-info.spec.ts` (Playwright) — cites the scenario it covers

Requirements without a behaviour visible through the app are verified by automated checks or by the
review checklist, as listed.

| Requirement | Verification |
|-------------|--------------|
| FR-005 | Scenario "Consultar la información del sistema" |
| FR-006 | Scenario "Una ruta desconocida de la API responde con un problema" |
| FR-007, FR-008 | Unit tests of configuration resolution in `apps/api` |
| FR-009, FR-010 | Scenario `@ui` "La página de inicio muestra el nombre y la versión", run by Playwright on the production build; `react/jsx-no-literals` and a unit test of the page title (FR-010 i18n) |
| FR-011 | Drift test (fails on a deliberately modified copy in its own test) |
| FR-012 | Type-check test fixture that uses a non-existent field (expected to fail compilation) |
| FR-013 | Integration tests of `adapters/persistence-sqlite` in a temporary folder |
| FR-014 | Konsist tests with violating fixtures |
| FR-015 | Licence check run against a fixture with a disallowed licence |
| FR-001-FR-004, FR-016, FR-020 | CI run on the branch + review checklist (clean clone, run twice, wrong-version simulation) |
| FR-017, FR-019 | Hook tests (`.claude/hooks/*.test.mjs`) for every blocked path and the task-scope rule; review checklist: inspect agent files |
| FR-018 | Green CI run on `spec/001-scaffolding` for the push workflow; the nightly workflow dispatched by hand on `main` right after the merge (GitHub only dispatches workflows on the default branch) |
| FR-021 | The spec 001 pull request itself is opened with `scripts/branch.sh pr`; running it again prints the same URL |

## 7. Domain terms

None. M0 introduces no domain concepts.

## 8. Agent-introduced assumptions

> The owner confirms or strikes them before `approved`. **All confirmed by the owner on 2026-12-03.**

- **Mantine** (TD-13) was chosen by the agent on the owner's delegation.
- Endpoint path `GET /api/system/info` and its body `{ name, version }`; `name` = `suite-rol-5e`,
  `version` = Gradle project version, starting at `0.1.0-SNAPSHOT`.
- Problem Details for unknown routes uses `type: "about:blank"` and `title: "Not Found"`.
- Default port **4815**; flags `--port` and `--data-dir`; environment variables `SUITE_ROL_5E_PORT`
  and `SUITE_ROL_5E_DATA_DIR`.
- Logging with SLF4J + Logback (Logback used under its LGPL-2.1 option).
- `test.sh` levels and their names (FR-004); `dev.sh` exists.
- Convention plugin names are left to the plan.
- Licence allowlist (runtime): MIT, Apache-2.0, BSD-2-Clause, BSD-3-Clause, ISC, 0BSD, CC0-1.0,
  Unlicense, MPL-2.0, LGPL-2.1/3.0, GPL-3.0, AGPL-3.0; anything else needs the owner. Build- and
  test-only tools (ADR-0008 amendment) additionally allow EPL-1.0 and EPL-2.0, and (owner decision C01,
  2026-12-03) BlueOak-1.0.0, Python-2.0, CC-BY-3.0 and CC-BY-4.0. Per-dependency exceptions apply to
  build/test dependencies only.
- NFR-002 (≤ 5 min) and NFR-003 (≤ 5 s) limits.
- `tests/core/` and `tests/specific/` (created before the stack was chosen) are removed: unit tests
  live in each module's `src/test`; the feature-template tags `@core`/`@specific` are replaced by the
  test level that runs the scenario (`@api` for Cucumber-JVM). See open question 2.
- Hooks block the paths listed in FR-017 only (amended on 2026-12-03, owner decision R05: FR-017 also blocks
  edits outside the task's allowed files in a task worktree).

Added later; confirmed by the owner on 2026-12-03:

- gitleaks (MIT) in the `pre-commit` hook and in CI (FR-016, FR-018); `setup.sh` warns if it is not
  installed locally.
- The ArcMutate key lives in a gitignored local file and in a GitHub Actions secret; the build picks
  ArcMutate when the key is present and plain PIT otherwise.
- `README.md` contents listed in §2.2 (Docs).

Added after the review; confirmed by the owner on 2026-12-03 (decisions R01-R08):

- A POM that declares several licences is read as a choice (OR): the dependency passes if one of them is
  allowed (e.g. Logback, EPL-1.0 or LGPL-2.1). A dependency whose licences must all apply gets an
  exception with its reason in `config/licences/`.
- ArcMutate (proprietary, free licence for open-source projects, used only by the nightly CI and locally,
  never distributed) is covered by the ADR-0008 amendment for build/test tools. Its licence is registered
  for the root package `io.github.ertyio`, which covers `io.github.ertyio.suiterol` (plan §8).
- The `<title>` of the page is set from the i18n catalog at startup; ESLint `react/jsx-no-literals`
  (`eslint-plugin-react`, MIT, development only) rejects literal text in JSX.

## 9. Open questions

- [x] **1. Licences of test- and build-only tools.** Resolved 2026-12-03: AGPL compatibility applies
      to runtime dependencies; build/test-only tools need a licence allowing that use (ADR-0008
      amendment). The licence check uses two allowlists (FR-015).
- [x] **2. Test folders.** Resolved 2026-12-03: `tests/core/` and `tests/specific/` are removed and the
      feature-template tags `@core`/`@specific` replaced, as in §8.
- [x] **3. ArcMutate.** Resolved 2026-12-03: use ArcMutate; the repository goes public (ADR-0013) so
      the open-source licence can be requested. Plain PIT tuned for Kotlin is the fallback (TD-17).
- [x] **4. CI minutes.** Resolved 2026-12-03: `cancel-in-progress` per branch; while the repository
      is private, the orchestrator reports minutes used at each handoff and, above 70% of the monthly
      quota, e2e moves to a manual trigger before review. Once public (ADR-0013) the quota does not
      apply to standard runners.

## 10. Changelog

- 2026-12-03 — created (draft)
- 2026-12-03 — owner confirmed §8; open questions 1-2 resolved; 3-4 proposals added
- 2026-12-03 — open questions 3-4 resolved: ArcMutate, public repository (ADR-0013), gitleaks, README
- 2026-12-03 — approved by the owner
- 2026-12-03 — amended with the owner's approval (question G08): TD-23, FR-021, pull request template, signing and `gh` prerequisites (ADR-0014)
- 2026-12-03 — T13 also fixes `scripts/tag.sh list` output for signed tags (owner request)
- 2026-12-03 — JUnit 6 instead of JUnit 5, required by Cucumber-JVM 8 (owner decision on the T01 report; ADR-0001 amended)
- 2026-12-03 — owner decisions C01-C05 on the T07-T09 reports: build/test licence allowlist extended (§8);
  the Gradle licence check is the `suite.licences` convention plugin reading POMs (the jk1
  dependency-license-report plugin breaks the configuration cache) and covers the modules' runtime and test
  classpaths, not the build-logic or tool classpaths; ESLint 9 and TypeScript 5.9 stay pinned until their
  plugins support the next major (review at the start of M1a); `npm audit` findings are triaged in the review
- 2026-12-03 — review (`docs/reports/001-scaffolding/2026-12-03-all-review.md`): changes requested; T15 fixes the
  findings that need no owner decision (F1-F5, F7, F12-F14, F16 via C06)
- 2026-12-03 — owner decisions R01-R08 on the review (T16): R01 a database newer than the app and the migration
  path test (F6) move to the first spec of M1a; R02 page title from i18n and `react/jsx-no-literals`; R03 the
  Playwright scenario is a `@ui` scenario of `system-info.feature` (§6), Cucumber excludes `@ui`; R04 the
  nightly workflow is dispatched on `main` right after the merge (§6, FR-018); R05 FR-017 and FR-019 amended:
  the hook enforces the task's allowed files; R06 several POM licences are read as OR (§8); R07
  `scripts/install-browser-deps.sh` replaces the direct `node`/`npx` calls in CI and the README (ADR-0012);
  R08 ArcMutate covered by the ADR-0008 amendment, root package `io.github.ertyio` (§8). The nightly workflow
  hands the `ARCMUTATE_LICENCE` secret to ArcMutate through the gitignored key file
- 2026-12-04 — re-check approved (`docs/reports/001-scaffolding/2026-12-04-all-review.md`); PR #2 merged into `main`
  (`11235a1`, tag `cp/001-scaffolding/merged`); nightly workflow dispatched on `main`: green with plain PIT
  (run 47237999902, no ArcMutate secret yet). Status: implemented
