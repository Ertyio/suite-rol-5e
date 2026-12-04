---
spec: "003"
status: in-progress      # draft | approved | in-progress | done
---

# Tasks — Spec 003 Dependency maintenance at the start of M1a

> Each task is a self-contained brief: a sub-agent receives ONLY this block plus
> the files it links. It must be executable without the orchestrator's context.

## T01 — Force patched Java libraries on the build classpaths

- **Branch / worktree:** `task/003-dependency-maintenance/01-gradle-constraints` (create with `scripts/branch.sh task 003-dependency-maintenance 01-gradle-constraints`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** —
- **Read first:** spec 003 §4, §5, §8; plan 003 §2 (target table and Gradle rows), §4, §5; `gradle/libs.versions.toml`; `build-logic/build.gradle.kts`; `build-logic/src/main/kotlin/suite.kotlin-base.gradle.kts`
- **Scope:**
  - Version catalog section `# Security constraints (spec 003)` with the `*-patched` versions and `constraint-*` libraries of plan §2, each commented (FR-003)
  - Constraints in `build-logic/build.gradle.kts` (freemarker, jackson-core, jackson-databind, guava, plexus-utils, log4j-api, log4j-core) and on the `ktlint` configuration in `suite.kotlin-base.gradle.kts` (logback-core, logback-classic)
  - Before/after evidence of plan §4 (one Gradle task per call), in the report
- **Out of scope:**
  - Do not modify files outside "Allowed files". No plugin, tool or runtime library version change.
  - Do not read, list or open anything outside your worktree (secrets live in the main checkout).
- **Allowed files:**
  - `gradle/libs.versions.toml`, `build-logic/build.gradle.kts`, `build-logic/src/main/kotlin/suite.kotlin-base.gradle.kts`
  - only if the plan §5 fallback is needed: `build.gradle.kts`, `settings.gradle.kts`
- **Done when:**
  - [ ] `buildEnvironment` of the root and of `:adapters:persistence-sqlite`, `:adapters:rest`, `:apps:api`, `:tests:acceptance`, `:tests:architecture` shows every Java library of plan §2 at its target version
  - [ ] `:adapters:rest:dependencies --configuration ktlint` shows logback 1.5.38
  - [ ] `:apps:api:dependencies --configuration runtimeClasspath` is identical before and after (diff in the report)
  - [ ] Removing the freemarker constraint brings back 2.3.32 in `buildEnvironment` (restored afterwards)
  - [ ] `./gradlew koverHtmlReport` succeeds; `scripts/test.sh all` exits 0 (log redirected, `$?` checked)
  - [ ] Report written with `scripts/new-doc.sh report 003-dependency-maintenance T01`
- **Status:** in-progress   <!-- todo | in-progress | review | done | blocked -->

## T02 — npm overrides for tar, glob and minimatch

- **Branch / worktree:** `task/003-dependency-maintenance/02-npm-overrides` (create with `scripts/branch.sh task 003-dependency-maintenance 02-npm-overrides`)
- **Agent / model tier:** implementer · Sonnet
- **Depends on:** —
- **Read first:** spec 003 §4 (FR-005, FR-006), §5, §8; plan 003 §2 (npm rows), §4, §5; `web/package.json`; `web/licences.config.json`
- **Scope:**
  - `"overrides"` in `web/package.json` with the three selector entries of plan §2; `npm install` in `web/` to update the lock
  - For each entry, the checks of FR-005; an entry that fails any of them is removed and the failing check reported
  - Before/after evidence of plan §4 in the report, and the lock diff limited to the three packages and their own dependencies
- **Out of scope:**
  - Do not modify files outside "Allowed files". No change to any direct dependency version, ESLint or TypeScript (C04).
  - Do not read, list or open anything outside your worktree (secrets live in the main checkout).
  - Node comes from nvm: run `source ~/.bashrc >/dev/null 2>&1` before `npm`; never use the Windows `npm` in `/mnt/c`.
- **Allowed files:**
  - `web/package.json`, `web/package-lock.json`
- **Done when:**
  - [ ] `npm ls tar glob minimatch --all` shows no copy inside an alert range (`tar` < 8.0.2, `glob` 13.0.5-14.0.5, `minimatch` 7.0.0-11.0.7) for every override kept
  - [ ] `npm ls --omit=dev --all` is identical before and after (diff in the report)
  - [ ] `npm run licences` exits 0; `scripts/test.sh all` and `scripts/test.sh mutation` exit 0 (logs redirected, `$?` checked)
  - [ ] Report written with `scripts/new-doc.sh report 003-dependency-maintenance T02`, listing each override as kept or dropped (with the failing check)
- **Status:** in-progress

## T03 — Alert status report (orchestrator)

- **Branch / worktree:** the session branch `spec/003-dependency-maintenance`
- **Agent / model tier:** orchestrator
- **Depends on:** T01 and T02 merged into the session branch
- **Read first:** spec 003 FR-007; T01 and T02 reports; the open alerts (`gh api repos/<owner>/<repo>/dependabot/alerts?state=open`)
- **Scope:** one row per alert open on 2026-12-04 (number, package, severity): fixed (resolved version, task) or remaining (reason)
- **Allowed files:**
  - `docs/reports/003-dependency-maintenance/*-T03-report.md`
- **Done when:**
  - [ ] All 50 alerts listed; `scripts/check-docs.sh` exits 0
- **Status:** todo
