# CLAUDE.md

Project: open-source, multi-platform suite of Dungeon Master tools for D&D 5e.
MVP: web app (React + TS) with a Kotlin/Ktor REST backend running on the DM's machine
(ADR-0001); native desktop + Android/iOS come after the MVP. Product context:
`docs/discussion/introduction.md` — read it before any spec or implementation work.
Decisions: `docs/discussion/adr/` — accepted ADRs are binding. Never edit an accepted ADR
except as an owner-approved amendment that does not change its decision (inline mark, row in
`## Enmiendas`, own commit `docs(adr): amend ADR-NNNN …`); a changed decision needs a new ADR (ADR-0011).

## Methodology (SDD + BDD)

Flow per feature: story → spec → plan → tasks → feature files → tests → code → review.

- No code without a spec in `status: approved` (approved by the human, never by an agent).
- Behaviour changes start by changing the spec and the `.feature`, then the code.
- `Out of scope` sections are binding. Note anything outside scope in your report; do not act on it.
- Never delete, skip or weaken a test to make a suite pass. Report it instead.
- Performance tests: the spec's limits apply locally; on CI (`CI=true`) the test allows 3× those limits (owner).
- Every spec (from 011 on) has a `decisions.md` next to `spec.md` with "Owner's decisions → requirements" (each owner
  answer quoted, with its FRs; clashes between answers go to "Open questions", never resolved silently; an
  agent-written option text is not a decision about the mechanism) and a "DM walkthrough" (2-4 cases from the owner's
  examples, screen by screen, each a `@ui` scenario). The owner reviews the walkthrough before the FRs.
  `check-docs.sh` enforces both sections. Briefs link `decisions.md` for the reviewer and for the test-writer of
  walkthrough scenarios, not for implementers.
- Every story, ADR, spec, report and question document you write lists the details you
  introduced without the owner deciding them, under "Supuestos introducidos por el agente" /
  "Agent-introduced assumptions". Never present an invented value as decided.

## Languages (ADR-0007)

- English: code, comments, identifiers, commits, file/folder names, `specs/**`, `docs/reports/**`, this file.
- Spanish: `docs/discussion/**` (introduction, glossary, stories, ADRs).
- `.feature` files: Spanish Gherkin (`# language: es`); step definitions in English code.
- Map Spanish terms to code names with `docs/discussion/glossary.md`.

## Git (ADR-0006, ADR-0012, ADR-0013, ADR-0014)

- Main branch: `main`. Session branches: `spec/<NNN-slug>` or `phase/<slug>`.
  Sub-agent branches: `task/<NNN-slug|slug>/<nn-slug>`. Each lives in its own worktree
  under `<repo>-worktrees/`. Create/remove them only with `scripts/branch.sh`.
- Checkpoint tags `cp/<scope>/<checkpoint>` only with `scripts/tag.sh`.
- Conventional Commits in English, footer `Refs: spec-NNN TNN`.
- Remote `origin` on GitHub, **public** (ADR-0012, ADR-0013). Only the orchestrating session pushes: session
  branches and tags; never `main`. Sub-agents never push; `task/*` stays local and is merged into
  its session branch locally.
- A session branch reaches `main` only through a pull request (ADR-0014): the orchestrator opens it
  as a draft with `scripts/branch.sh pr`, fills the template and marks it ready at the end. Only the
  owner merges (merge commit). Agents never merge or approve pull requests.
- Commits and tags are SSH-signed. Never disable signing (`--no-gpg-sign`, `commit.gpgsign=false`);
  if signing fails (key not loaded), stop and tell the owner. Force-push only your own session
  branch, with `--force-with-lease`, and say so; never `main`.
- Everything pushed is public and permanent. Never commit keys, tokens, licence keys, personal data
  or paths of the owner's machine; CI secrets live in GitHub Actions secrets. If the gitleaks hook
  fails, remove the secret and tell the owner; never bypass it with `--no-verify`.
- CI workflows never use `pull_request_target` nor expose secrets to forks.

## Architecture (ADR-0002)

- Modular monolith: `core/*`, `features/*`, `adapters/*`, `apps/api`, `web/`.
- One port per external dependency; interchangeable algorithms/providers as Strategy.
- A feature never imports another feature: declare a port, wire it in the composition root.
- No domain events, no gRPC: synchronous REST/JSON only.
- Closed `core` list: `campaign`, `entity-graph` (ADR-0009), `rules`, `ai-ports`, `feature-registry`;
  the last three are created only when a feature needs them. Code module map: `docs/discussion/modules.md` §5.
- `core/**` is off-limits unless your task explicitly allows it. Need something shared?
  Keep it in your feature and report it. Never create `common`, `shared`, `utils`, `helpers`, `misc`.

## Entities, links and persistence (ADR-0009, ADR-0010, ADR-0015)

- Links between entities of different features live only in `features/links`
  (exceptions: location hierarchy in `locations`; character knowledge in `features/knowledge`).
  Mentions are always `@[Name](entity:<uuid>)`.
- Nothing has a visibility: what a character knows is only revelations and common knowledge
  in `features/knowledge`, never a group or an attribute (ADR-0015).
- Every feature that owns entities provides its `EntityTypeDefinition` (ADR-0019) and registers it with one line
  in `apps/api` (`ENTITY_TYPES`, plus its wiring file in `api/types`) and one in the web registry
  (`web/src/entityTypes/index.ts`). No code names or branches on an `EntityType` value outside the places of
  spec 015 FR-004; the closed exempt list lives next to the Konsist rule `entity-type-named-outside`.
- Writes spanning several features run inside `TransactionRunner`. Ids are UUIDv7 from the domain.
- REST: `/api/campaigns/{campaignId}/<resource>`, errors as Problem Details (RFC 9457),
  OpenAPI generated from code.
- One SQLite database per campaign. Only `adapters/persistence-sqlite` knows SQLDelight/SQL;
  schema changes are new migrations, never edits. Every entity write updates its search
  document in the same transaction.

## Licensing (ADR-0008, ADR-0003)

- Code is `AGPL-3.0-or-later`. Every new source file starts with the comment
  `SPDX-License-Identifier: AGPL-3.0-or-later`. Never modify `LICENSE`.
- Before adding a dependency, check its licence and name it in your report. Runtime dependencies
  (shipped with the app) must be AGPL-3.0-compatible; build/test-only tools need a licence that
  allows that use (ADR-0008 amendment). Incompatible or unknown licence: do not add it, report it.
- Never copy third-party code, rules text or assets without a compatible, recorded licence.

## Sessions and sub-agents

- The orchestrator owns the result: verify sub-agent work with the scripts, not by trusting reports.
- Before launching any task, the orchestrator fills plan §8 (traceability: every FR sentence → scenario → task →
  Allowed files) against the code; an empty cell is a gap to fix first.
- Verification by layers (owner, 2026-12-11, process audit): a task runs the levels of the modules it changes, the
  fast level, its own scenarios (`scripts/test.sh acceptance --tags '@Tnn'`) and the e2e files it changes
  (`scripts/test.sh e2e <files>`; a persistence change runs the whole `e2e`). The orchestrator runs the full suite
  (fast + `acceptance` + `e2e`, + `web` if the web changed) once per batch of merged tasks, not after each merge, and
  nothing after a fast-forward to a commit the task already verified; again before `build-done`. CI runs everything
  on every push. `mutation` only with `all`.
- Tests: one behaviour, one main level (plan template §4). Do not add a test that repeats what another level
  already asserts.
- An intermittent test failure is fixed at once (a small task, before the next feature task), not deferred.
- A small change that only affects the interface (e.g. from the owner's manual test): the orchestrator asks the owner
  whether to note it for the end-of-M1a review (`docs/initial-drafts/33-m1a-review/owner-notes.md`) or fix it now.
- Push the session branch only at checkpoints (plan approved, a batch of tasks integrated, `build-done`, fixes from
  the PR review), not after each merge. After every push, watch CI on that commit with one background Monitor, never
  with polling turns; a PR is marked ready only with CI green on its last commit.
- Reading: the orchestrator reads test logs, diffs and long documents in parts (`tail`, `grep`, offset), never
  whole; a long mechanical digest goes to a low-cost sub-agent. A task's "Read first" names files and sections,
  never "all" of a folder; `plan.md` stays under ~25,000 characters (detail that only one task needs goes in its
  task block).
- A sub-agent receives one task block from `tasks.md` plus the files it links, and works only in its worktree.
  The orchestrator writes the brief from `docs/templates/agent-brief.md`.
- In a task worktree the hook blocks edits outside the task's "Allowed files" (backtick spans of `tasks.md` on
  `spec/<scope>`; `*`, `**`, `{a,b}`, trailing `/` = folder) and outside its report: report, do not edit.
  It also parses Bash writes (redirections, `tee`, `sed -i`, `perl -i`, `cp`, `mv`) as a best effort.
- Sub-agents finish with a report (`scripts/new-doc.sh report <spec> <task>`, ≤ 60 lines).
- Reviews use `docs/templates/review.md` over a tag range; the reviewer is read-only.

## Handoffs (session continuation)

- Live in `docs/handoffs/` of the **main checkout** (gitignored, shared by all worktrees):
  `<main-repo>/docs/handoffs/YYYY-MM-DD-<scope>.md`. Create with `scripts/new-doc.sh handoff <scope>`.
- Starting a session: read the newest `status: open` handoff for your scope, then mark it `consumed`.
- Ending a session (or near the context limit): write a handoff. One scope per handoff;
  parallel sessions use different scopes and never edit each other's handoffs.
- The orchestrator also writes a handoff at each checkpoint tag and continues in a new session (process audit:
  carrying a long context is the largest token cost).
- Note: `docs/didactic/` and `docs/initial-drafts/` also exist only in the main checkout.

## Scripts (use them; never ad-hoc equivalents)

- `scripts/new-doc.sh` — story / adr / spec / report / review / handoff from templates
- `scripts/branch.sh` — session/task branches + worktrees; `pr <spec>` pushes the session branch and opens a draft PR (ADR-0014)
- `scripts/tag.sh` — checkpoint tags
- `scripts/check-docs.sh` — documentation rules · `scripts/check-spdx.sh` — SPDX headers
- `scripts/ci-changes.sh [--base <ref>] [--branch <name>] [<commit>]` — prints `docs-only` or `full` for CI (ADR-0012); `scripts/tests/ci-changes.test.sh` tests it
- `scripts/setup.sh` — verifies JDK 21 / Node (`.nvmrc`), `npm ci`, Playwright Chromium, sets `core.hooksPath=.githooks`; run once per clone
- `scripts/dev.sh` — backend (:4815) + Vite (:5173), Ctrl+C or SIGTERM stops both
- `scripts/test.sh [level]` — prints `PASS|FAIL|SKIP <step>`, exit 0 only if none failed. Levels: none (fast: `check` without the acceptance tests, web check, licences, Claude hook tests, CI script tests, SPDX, docs), `core`, `<module path>`/`web`, `acceptance [--tags <expr>]`, `e2e [<files>]`, `mutation`, `all`. Redirect its output to a log and check `$?`; do not pipe it. It runs `npm ci` in `web/` itself (step `web-deps`) when `web/node_modules` is missing or older than `web/package-lock.json`; that step fails if Node is not the `.nvmrc` major.
- Git hooks (`.githooks/`): commit-msg (Conventional Commits), pre-commit (gitleaks, SPDX, format, docs). Never bypass them.
- `.claude/agents/` (implementer, researcher, reviewer, test-writer) and `.claude/hooks/` (guard: LICENSE, accepted ADRs, existing migrations; format on edit).
- CI: `.github/workflows/ci.yml` (every push, calls these scripts), `nightly.yml` (mutation, report only).
- Licences: `config/licences` (Gradle) and `web/licences.config.json` (npm) list allowed licences; an unknown one fails the build.
- OpenAPI: `openapi/openapi.json` is generated and drift-checked (`./gradlew openApiCheck`); regenerate with `./gradlew openApiUpdate`, then `npm run api:generate` in `web/`.
- Never run `./gradlew --stop` while other builds may be running (shared daemon).

## Layout

- `docs/discussion/` product docs · `specs/` SDD · `docs/reports/` agent reports · `docs/templates/`
- `build-logic/` convention plugins · `apps/api/` · `adapters/{rest,persistence-sqlite}/` · `web/` (Vite + React, `e2e/` Playwright)
- `tests/acceptance/` Gradle module: features in `features/`, Cucumber steps in `src/test/kotlin` · `tests/architecture/` Konsist rules
- `tools/campaign-packages/` test campaign "La Costa Rota" (unpacked), its packer and the campaign generator; never a production dependency
- `openapi/` committed API contract · `config/` build config · `.githooks/` · `.claude/` · `.github/`
- `docs/didactic/` and `docs/initial-drafts/` are personal and gitignored: do not rely on them.
- Folder rules: `CLAUDE.md` in `web/`, `tests/acceptance/`, `adapters/persistence-sqlite/` and `docs/discussion/`.
  They load only for files of the checkout the session started in: the agent brief tells sub-agents to read them.
