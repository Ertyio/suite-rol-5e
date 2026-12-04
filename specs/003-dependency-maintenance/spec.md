---
id: "003"
slug: dependency-maintenance
status: implemented      # draft | approved | in-progress | implemented | superseded
stories: []              # developer-facing maintenance: no user stories
adrs: [ADR-0002, ADR-0008, ADR-0012]
branch: spec/003-dependency-maintenance
owner_session: m1a
approved_by: owner (2026-12-04) # human approval is required before status: approved
---

# Spec 003 — Dependency maintenance at the start of M1a

## 1. Problem

On 2026-12-04 GitHub reported 50 open Dependabot alerts on `main` (1 critical, 25 high, 21 moderate, 3 low).
The orchestrator's triage (`docs/initial-drafts/21-m1a-start-questions.md`) found that **none reaches the app**:
the 31 Java alerts are libraries of Gradle plugins and of the ktlint tool, the 19 npm alerts are development
tools. They still add noise and some risk at build time. Owner decisions (doc 21, all as recommended): a small
maintenance spec before the first vertical slice (S01); force patched Java versions from the build (S02); try
npm overrides and keep only those that pass every check (S03); keep ESLint 9 / TypeScript 5.9 (S04, C04);
no CI change for future alerts, triage again at the start of each milestone (S06).

## 2. Scope

- Gradle: resolve patched versions of the alerted Java libraries on the plugin classpath of the build
  (`build-logic`) and on the ktlint tool configuration, without changing any plugin version.
- npm (`web/`): `overrides` for `tar`, `glob` and `minimatch`, each kept only if it passes every check (FR-005).
- A report listing, per alert group, what was fixed and what remains for the owner to dismiss on GitHub.

## 3. Out of scope

- Upgrading Gradle plugins (Ktor, Kover, ktlint, detekt) or any runtime library: not needed for these alerts.
- ESLint 10 / TypeScript 6+ (C04): still blocked by `eslint-plugin-jsx-a11y` and `openapi-typescript`
  (owner S04); re-check at the start of M1b.
- A CI gate on audits or Dependabot configuration (owner S06; ADR-0012 leaves Dependabot PRs out).
- F6 (campaign created by a newer app version): decided in doc 21 S05, specified in the first vertical slice.
- Dismissing alerts on GitHub: the owner does it.

## 4. Functional requirements

Alerted libraries and the minimum version that leaves every alert open on 2026-12-04 (first patched version):

| Library | Today | Brought by | Minimum |
|---------|-------|------------|---------|
| `org.freemarker:freemarker` | 2.3.32 | Kover Gradle plugin | 2.3.35 |
| `com.fasterxml.jackson.core:jackson-core`, `jackson-databind` | 2.21.1 | Ktor Gradle plugin (jib) | 2.21.7 |
| `com.google.guava:guava` | 32.1.2-jre | Ktor Gradle plugin (jib) | 33.7.2-jre |
| `org.codehaus.plexus:plexus-utils` | 4.0.2 | Ktor Gradle plugin (shadow) | 4.0.3 |
| `org.apache.logging.log4j:log4j-api`, `log4j-core` | 2.25.1 | Ktor Gradle plugin (shadow) | 2.25.5 |
| `ch.qos.logback:logback-core` | 1.3.16 | ktlint tool configuration | 1.5.34 |
| npm `tar` | 7.5.24 | `license-checker-rseidelsohn` (`@npmcli/*`, `node-gyp`) | 8.0.2 |
| npm `glob` | 13.0.7 | `@npmcli/*`, `cacache` | 14.0.6 |
| npm `minimatch` (top-level copy) | 10.2.6 | `glob`, `@npmcli/*`, StrykerJS | 11.0.8 |

| ID     | Requirement (EARS style) | Story |
|--------|--------------------------|-------|
| FR-001 | The `buildEnvironment` of every Gradle project shall resolve each Java library of the table at or above its minimum version, with the plugin versions of `gradle/libs.versions.toml` unchanged. | — |
| FR-002 | The `ktlint` configuration of every Kotlin module shall resolve `logback-core` (and `logback-classic`, if present) at or above 1.5.34. | — |
| FR-003 | Every forced version shall be declared once, in the version catalog or `build-logic`, with a comment that names the alerted library and says it can be removed when the plugin brings a patched version. | — |
| FR-004 | The `runtimeClasspath` of `apps/api` shall resolve exactly the same modules and versions as before this spec. | — |
| FR-005 | For each npm package of the table, `web/package.json` shall have an `overrides` entry at or above its minimum version only if, with that entry, `scripts/test.sh all`, `npm run licences` and `scripts/test.sh mutation` pass; otherwise the entry shall not be added and the report shall say which check failed. | — |
| FR-006 | The production npm tree (`npm ls --omit=dev --all`) shall be identical before and after this spec. | — |
| FR-007 | The spec's report shall list every alert open on 2026-12-04 as fixed (with the resolved version) or remaining (with the reason), so the owner can dismiss the remaining ones. | — |

## 5. Non-functional requirements

| ID      | Requirement (measurable) |
|---------|--------------------------|
| NFR-001 | No new dependency: only versions of libraries already in the build change (ADR-0008); their licences are the ones already allowed (Apache-2.0, EPL/LGPL for logback, BlueOak-1.0.0 dev-only). |
| NFR-002 | `scripts/test.sh all` and `scripts/test.sh mutation` pass, and CI is green on the full path. |
| NFR-003 | `./gradlew openApiCheck` passes: the generated OpenAPI is unchanged by the plugin classpath change. |

## 6. Acceptance

No user-visible behaviour: no `.feature` file. Verification:

| Requirement | Verification |
|-------------|--------------|
| FR-001, FR-002 | `./gradlew :<project>:buildEnvironment` and `dependencies --configuration ktlint`, one task per call, before and after; versions in the report |
| FR-003 | Review of the diff |
| FR-004 | `dependencies --configuration runtimeClasspath` of `apps/api` before and after: identical output |
| FR-005, FR-006 | `npm ls` of the three packages and `npm ls --omit=dev --all` before and after; check results in the report |
| FR-007 | Report table against the alert list (`gh api …/dependabot/alerts`) |
| NFR-001-NFR-003 | `scripts/test.sh all`, `scripts/test.sh mutation`, `npm run licences`, CI run of the branch |
| After the merge | Dependabot alerts on `main` re-checked; the fixed ones should close by themselves (see §8) |

## 7. Domain terms

None.

## 8. Agent-introduced assumptions

- The minimum versions in §4 are the first patched versions reported by GitHub for the alerts open on
  2026-12-04; the plan may choose a later patch of the same line (e.g. 2.21.9 for Jackson), never a new
  major line for Java libraries. For npm the minimum is the first patched major line (`tar` 8, `glob` 14,
  `minimatch` 11), as doc 21 described; not the newest major (`glob` 15).
- Forcing versions on the plugin classpath through `build-logic` dependency constraints covers every project,
  because the convention plugins are the only way plugins reach the projects (the root `buildEnvironment`
  has none of these libraries).
- Dependabot's alerts for Gradle point to `settings.gradle.kts`; whether they close by themselves after the
  merge depends on how GitHub reads the Gradle build. If they stay open, the report's evidence (FR-007) lets
  the owner dismiss them as fixed.
- Running `scripts/test.sh mutation` is part of FR-005 because StrykerJS uses `minimatch`.
- C04 re-check at the start of M1b (doc 21, S04).

## 9. Open questions

- None.

## 10. Changelog

- 2026-12-04 — created (draft) from the owner's answers to doc 21
- 2026-12-04 — approved by the owner, including the §8 assumptions
- 2026-12-04 — implemented: PR #6 merged into `main` as `287b517` (tag `cp/003-dependency-maintenance/merged`);
  CI run 47327600506 on `main` passed. After the Gradle dependency submission (run 47327599866), GitHub
  closed every alert by itself: 0 open, 31 Maven and 22 npm alerts in state `fixed`; nothing is left for the
  owner to dismiss (§8)
