---
spec: "001"
status: approved         # draft | approved | superseded
---

# Plan — Spec 001 Scaffolding (M0)

> The HOW. The spec is the WHAT. If writing this plan reveals a gap in the spec,
> fix the spec first.

## 1. Approach

Build the skeleton outside-in, as a contract first and fillers after:

1. **Prerequisites (owner, before T01):** tools installed inside WSL (§5, P1-P4).
2. **Foundation (T01):** Gradle wrapper, version catalog, `build-logic/` convention plugins, the
   SPDX check and the **final shape** of `scripts/test.sh` and `scripts/setup.sh`. Every level and
   step of `test.sh` is mapped to a fixed entry point (Gradle task or npm script, §2.3); a step whose
   entry point does not exist yet prints `SKIP (not set up)`. Later tasks only add entry points in
   their own files, so no two tasks edit the scripts.
3. **Backend slice (T02-T05):** configuration and server start in `apps/api`, routes and Problem
   Details in `adapters/rest`, OpenAPI generation, persistence readiness, acceptance tests.
4. **Frontend slice (T07-T08):** Vite app consuming generated API types; Ktor serving the build;
   Playwright.
5. **Quality gates (T06, T09, T10):** architecture rules, licence checks, mutation testing.
6. **Process tooling (T11-T13):** git hooks + gitleaks + `dev.sh`, Claude Code agents and hooks, CI.
7. **Docs (T14):** README, `CLAUDE.md`, feature template.

No `core/*` or `features/*` module is created (spec §3). Domain-module and core-module convention
plugins are created and proven with Gradle TestKit, so M1a spec 1 adds a module with one line.

## 2. Components and contracts

### 2.1 Repository layout after M0

```
settings.gradle.kts · build.gradle.kts · gradle.properties · gradle/libs.versions.toml · gradlew
build-logic/                       convention plugins (included build) + TestKit tests
apps/api/                          main, configuration, wiring, static web serving
adapters/rest/                     Ktor routes, Problem Details
adapters/persistence-sqlite/       SQLDelight, migrations, database opening
tests/acceptance/                  Gradle module: Cucumber-JVM; features/ stays here
tests/architecture/                Gradle module: Konsist rules + violating fixtures
openapi/openapi.json               committed contract (generated, drift-checked)
web/                               Vite + React app, e2e/ (Playwright)
scripts/                           setup.sh, test.sh, dev.sh, check-spdx.sh, check-docs.sh, …
.githooks/                         commit-msg, pre-commit
.claude/agents/, .claude/hooks/, .claude/settings.json
.github/workflows/                 ci.yml, nightly.yml
.github/pull_request_template.md   pull request description (ADR-0014)
```

`tests/core/`, `tests/specific/` and `tests/acceptance/steps/` are removed (spec §8): step
definitions live in `tests/acceptance/src/test/kotlin`.

### 2.2 Components

| Component | Layer / module | New / changed | Public interface |
|-----------|----------------|---------------|------------------|
| Convention plugins | `build-logic` | new | `suite.kotlin-base` (toolchain 21, JUnit 6, ktlint, detekt, Kover report), `suite.kotlin-domain` (base + mutation testing; Kotlin stdlib/kotlinx only), `suite.kotlin-core` (domain + BCV `.api` dump + `MODULE.md` presence check), `suite.kotlin-adapter`, `suite.ktor-app`, `suite.acceptance-tests`; added during the build: `suite.sqldelight` (adapters owning a database), `suite.licences` (dependency licence check, applied by `suite.kotlin-base`), `suite.mutation` (PIT, T10) |
| `AppConfig` resolution | `apps/api` | new | `resolveConfig(args, env, os): AppConfig` with `host = 127.0.0.1`, `port` (flag `--port` > `SUITE_ROL_5E_PORT` > 4815), `dataDir` (flag `--data-dir` > `SUITE_ROL_5E_DATA_DIR` > OS convention, TD-11), `webDir` (optional, for e2e) |
| Server lifecycle | `apps/api` | new | `startServer(config): RunningServer` (`port`, `stop()`), used by `main` and by acceptance tests; Ktor engine CIO |
| Build info | `apps/api` | new | generated resource `build-info.properties` (`name`, `version`) → `AppInfo(name, version)` |
| System routes | `adapters/rest` | new | `Route.systemRoutes(appInfo: () -> AppInfo)` → `GET /api/system/info` → `{ "name", "version" }` |
| Problem Details | `adapters/rest` | new | `Application.installProblemDetails()`: unknown `/api/**` → `404 application/problem+json` `{ type: "about:blank", title: "Not Found", status: 404 }` |
| Static web | `apps/api` | new | serves `webDir` or classpath `web/`; non-`/api` unknown paths → `index.html` |
| OpenAPI | `apps/api` + `adapters/rest` | new | Ktor OpenAPI plugin output compared with `openapi/openapi.json` by Gradle task `openApiCheck` (in `check`); `openApiUpdate` rewrites it |
| Database opening | `adapters/persistence-sqlite` | new | `SqliteDatabases.open(folder: Path, fileName: String, schema): SqlDriver` — creates file, applies pending SQLDelight migrations, records version (`PRAGMA user_version`) |
| Web app | `web/src/app` | new | router (code-based), `QueryClientProvider`, `MantineProvider`, i18n init |
| API client | `web/src/api` | new | `schema.d.ts` generated from `openapi/openapi.json` (`npm run api:generate`); `apiClient` (openapi-fetch) + `$api` (openapi-react-query) |
| Home page | `web/src/features/system` | new | shows name and version from `GET /api/system/info`; texts from `web/src/i18n/es.json` |

### 2.3 Script contract (`scripts/test.sh`)

Output: one line per step, `PASS|FAIL|SKIP <step> (<seconds>s)`, then `OK` or `FAILED: <steps>`;
exit 0 only if no step failed.

| Level | Steps → entry points |
|-------|----------------------|
| (none) = fast | `gradle-check` → `./gradlew check` (unit, Konsist, acceptance, ktlint, detekt, Kover report, licence report, `openApiCheck`) · `web-check` → `npm run check` (types, ESLint, Prettier check, Vitest, licence check) · `spdx` → `scripts/check-spdx.sh` · `docs` → `scripts/check-docs.sh` |
| `core` | `./gradlew` `check` of every project under `:core:*` (SKIP if none) |
| `<module path>` | `apps/api` → `./gradlew :apps:api:check`; `web` → `npm run check` |
| `acceptance` | `./gradlew :tests:acceptance:test` |
| `e2e` | `npm run build` → `./gradlew :apps:api:installDist` → `npm run e2e` |
| `mutation` | `./gradlew mutationTest` (aggregate) · `npm run mutation` |
| `all` | fast + `e2e` + `mutation` |

`scripts/setup.sh`: check `java -version` (major 21), `node --version` (major from `.nvmrc`), and
warn (not fail) if `gitleaks` is missing; `./gradlew --version` (downloads Gradle); `npm ci` in `web/`
if present; `npx playwright install chromium` if Playwright is configured; `git config
core.hooksPath .githooks` if `.githooks/` exists; ArcMutate key: none needed.

## 3. Data model

No product data. `adapters/persistence-sqlite` contains one SQLDelight database definition used only
to exercise migrations; if SQLDelight needs at least one statement, migration `1.sqm` creates the
technical table `schema_info(key TEXT PRIMARY KEY, value TEXT NOT NULL)`. The FTS5 check creates its
virtual table inside the test only.

## 4. Test strategy

| Level | Location | What it proves | Script |
|-------|----------|----------------|--------|
| Acceptance (API) | `tests/acceptance/features/system/system-info.feature` + `tests/acceptance/src/test/kotlin` | FR-005, FR-006 against the real server in-process (free port, temporary data dir) | `scripts/test.sh acceptance` |
| Unit | `<module>/src/test/kotlin` | FR-007, FR-008 (config resolution), routes with Ktor `testApplication` | `scripts/test.sh apps/api` |
| Integration | `adapters/persistence-sqlite/src/test/kotlin` | FR-013 in a temporary folder | `scripts/test.sh adapters/persistence-sqlite` |
| Architecture | `tests/architecture` | FR-014, each rule also run against a violating fixture | `scripts/test.sh` |
| Build logic | `build-logic/src/test/kotlin` (TestKit) | domain/core convention plugins work on a sample project; FR-011 drift check fails on a modified contract | `scripts/test.sh` |
| Web unit | `web/src/**/*.test.tsx` (Vitest + Testing Library) | home page renders name and version from a mocked API; FR-012 fixture fails type-checking (`web/src/api/contract.fixture.ts` with `@ts-expect-error`) | `scripts/test.sh web` |
| E2E | `web/e2e/system-info.spec.ts` | FR-009, FR-010 on the production build served by Ktor | `scripts/test.sh e2e` |
| Mutation | PIT (+ ArcMutate) on `apps/api` config resolution in M0, domain modules from M1a; Stryker on `web/src/**` logic | test strength (report only) | `scripts/test.sh mutation` |
| Coverage | Kover | report only; thresholds in M1a | part of `scripts/test.sh` |

## 5. Risks and mitigations

| Risk | Mitigation |
|------|------------|
| P1-P4 **prerequisites missing** in WSL: JDK 21 (SDKMAN, Temurin), Gradle (SDKMAN, only to create the wrapper), Node LTS (nvm; it prepends itself to `PATH`, so the Windows `npm` is shadowed), gitleaks; Playwright system libraries (`sudo npx playwright install-deps chromium`) | Owner installs them, or asks the orchestrator to; T01 does not start until `java`, `node` and `gradle` answer in WSL |
| P5-P6 **signing key** loaded in the WSL ssh-agent and **`gh`** authenticated (ADR-0014) | Owner sets them up with the orchestrator; every commit of M0 is signed; until then the session branch is re-signed before its pull request |
| Ktor official OpenAPI plugin still experimental or missing a feature | T03 tries it first; fallback `ktor-openapi-tools` (TD-10), reported as a deviation |
| ArcMutate licence not yet granted | Mutation level falls back to plain PIT tuned for Kotlin (TD-17); `ARCMUTATE_LICENCE` secret added when granted |
| New `.claude/agents/*` are not visible to the orchestrating session until merged into the main checkout | Until then, sub-agents are launched with the same brief and model through the generic agent; from the next session the defined agents are used |
| Konsist rules pass vacuously while no feature modules exist | Every rule is also run against a violating fixture that must fail (FR-014) |
| Cross-tool slowness in WSL (`/mnt/c`) | Everything lives in the Linux file system; no Windows tools in `PATH` before Linux ones |
| Public repository: a secret committed by mistake | gitleaks in pre-commit (T11) and CI (T13); GitHub push protection (owner) |
| Version drift between local and CI | Versions pinned (wrapper, catalog, lockfile, `.nvmrc`); CI calls the same scripts; third-party actions pinned by commit SHA |

## 6. Out of scope (technical)

- Any abstraction for features not yet specified (no generic repository base classes, no event bus).
- Packaging (`jpackage`), Docker images, Dev Container.
- Performance tuning beyond NFR-002/NFR-003.
- Coverage and mutation thresholds.

## 7. Task breakdown guidance

- T01 owns `scripts/test.sh`, `scripts/setup.sh`, `settings.gradle.kts`, the catalog and
  `build-logic/`. Later tasks that need a new module, plugin or library do **not** edit them: T01
  pre-registers every M0 module in `settings.gradle.kts` (empty `build.gradle.kts` placeholders) and
  every M0 library in the catalog. If a task still needs a catalog change, it reports it and the
  orchestrator applies it between tasks.
- Parallel groups (no shared files): {T02, T04, T06} after T01; {T03, T05} after T02; T07 after
  T03; {T08, T09, T11, T12} after T07; T10 after T09 (both edit the root build file); T13 after
  T08-T12; T14 last.
- After merging each task into the session branch the orchestrator runs `scripts/test.sh` (and the
  task's level) itself, never trusting the report alone.
- Checkpoints: `cp/001-scaffolding/plan-approved` before T01; `build-done` after T14;
  `review-passed` after the reviewer's verdict; `merged` on the merge commit after the owner merges
  the pull request (ADR-0014).

## 8. Agent-introduced assumptions

- Convention plugin ids `suite.*` and their split (§2.2).
- Kotlin package root `io.github.ertyio.suiterol` (from the GitHub owner and repository name);
  each module's package is its path with hyphens removed (`adapters/persistence-sqlite` →
  `…adapters.persistencesqlite`, `features/player-characters` → `…features.playercharacters`).
- Ktor engine **CIO** (pure Kotlin, no Netty `Unsafe` warnings, closer to KMP).
- Committed contract path `openapi/openapi.json`; Gradle tasks `openApiCheck`/`openApiUpdate`.
- `test.sh` output format and the `SKIP (not set up)` mechanism (§2.3); step names.
- Technical table `schema_info` if SQLDelight requires a statement (§3).
- In M0, mutation testing targets `apps/api` configuration resolution so the wiring is proven.
- Playwright runs Chromium only in M0.
- Third-party GitHub Actions pinned by commit SHA.
