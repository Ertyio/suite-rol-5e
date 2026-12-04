---
id: "002"
slug: ci-docs-fast-path
status: implemented      # draft | approved | in-progress | implemented | superseded
stories: []              # developer-facing CI change: no user stories
adrs: [ADR-0006, ADR-0011, ADR-0012, ADR-0014]
branch: spec/002-ci-docs-fast-path
owner_session: ci-docs-fast-path
approved_by: owner (2026-12-04) # human approval is required before status: approved
---

# Spec 002 — CI fast path for documentation-only branches

## 1. Problem

Every push runs the full `build` job (setup, fast tests, e2e: 5-7 minutes), and `build` is a required check of
the `MainBlock` ruleset. A pull request that only changes documentation (PR #3: `spec.md` and a review) waits the
same time as a code change. Skipping the workflow with `paths-ignore` is not possible: a required check that never
reports blocks the pull request forever. Owner decisions: `docs/initial-drafts/20-ci-docs-fast-path-questions.md`
(P01-P03 and P05 as recommended; P04: amendment of ADR-0012, no new ADR).

## 2. Scope

- `scripts/ci-changes.sh`: decides, for the pushed commit, whether the whole branch changes documentation only.
- `.github/workflows/ci.yml`: the `build` job always runs and reports; on a documentation-only branch it runs
  only the documentation checks.
- An automated test of `scripts/ci-changes.sh`, run by `scripts/test.sh`.
- Amendment of ADR-0012 (text in §8), in its own commit, before the implementation.
- Docs: `README.md` (CI section, if it describes the CI steps) and `CLAUDE.md` (Scripts list).

## 3. Out of scope

- The `secrets` job (gitleaks) and the `nightly` workflow: unchanged, they always run as today.
- Other partial paths (e.g. web-only changes skip Gradle): not now.
- Ruleset `MainBlock` settings (merge methods, approvals): owner's repository configuration.
- Making the guard hook cover Bash edits (review 2026-12-04, N1).

## 4. Functional requirements

Documentation paths (owner decision P02): `docs/**`, `specs/**`, `*.md` at the repository root, and
`.github/pull_request_template.md`.

| ID     | Requirement (EARS style) | Story |
|--------|--------------------------|-------|
| FR-001 | When `scripts/ci-changes.sh` runs on a commit of a branch other than the default branch, it shall compare the commit with its merge base with the default branch and print `docs-only` if every changed path (both sides of renames, deletions included) matches the documentation paths, and `full` otherwise. | — |
| FR-002 | If the commit is on the default branch, there are no changed paths, or the merge base cannot be determined, `scripts/ci-changes.sh` shall print `full`. | — |
| FR-003 | `scripts/ci-changes.sh` shall print to stderr the base it compared with and, for `full`, up to 10 of the paths that are not documentation; it shall exit 0 when it prints a decision and non-zero only on wrong usage. | — |
| FR-004 | When the CI decision is `docs-only`, the `build` job shall run `scripts/check-docs.sh` and `scripts/check-spdx.sh` and skip setup, `scripts/test.sh` and `scripts/test.sh e2e`; its result is the result of those two checks. | — |
| FR-005 | When the CI decision is `full`, the `build` job shall run exactly the steps it runs today. | — |
| FR-006 | The required check names (`secrets`, `build`) shall not change, and the `build` check shall always report a result (never skipped). | — |

## 5. Non-functional requirements

| ID      | Requirement (measurable) |
|---------|--------------------------|
| NFR-001 | A `docs-only` `build` job finishes in at most 2 minutes on GitHub-hosted runners. |
| NFR-002 | No new dependency or third-party action; the workflow keeps calling only repository scripts (ADR-0012). |
| NFR-003 | Fail safe: any error or doubt in the decision leads to `full`. |

## 6. Acceptance

No user-visible behaviour: no `.feature` file. Verification:

| Requirement | Verification |
|-------------|--------------|
| FR-001-FR-003 | Automated test of `scripts/ci-changes.sh` on a temporary repository (docs-only, code, mixed, rename from code into `docs/`, deletion of a code file, root `.md`, `.md` in a subfolder, default branch, empty diff, missing base), run by `scripts/test.sh` |
| FR-004, FR-006, NFR-001 | A documentation-only branch pushed after the implementation: `build` green with only the two checks, in ≤ 2 minutes; the pull request is mergeable |
| FR-005 | The CI run of this spec's own branch (it changes code): full pipeline, green |
| NFR-002 | Review checklist: diff of `ci.yml` |

## 7. Domain terms

None.

## 8. Agent-introduced assumptions

- The decision compares with the merge base of the default branch, never with the previous push (stated in doc 20,
  not asked: comparing with the previous push lets code reach `main` untested after a cancelled run).
- On the default branch, with an empty diff, or when the base is missing: `full` (FR-002, NFR-003).
- Root `*.md` means files directly at the root only (`README.md`, `CLAUDE.md`); `.md` files in other folders are
  not documentation for this purpose (owner decision P02 lists them explicitly).
- Script name `scripts/ci-changes.sh`, its output words `docs-only`/`full`, the 10-path limit in the log, the
  2-minute limit of NFR-001.
- Proposed amendment of ADR-0012 (needs the owner's approval of the text, applied in its own commit
  `docs(adr): amend ADR-0012 …`), point 3, first bullet, appended:
  "(enmienda 2026-12-04: si toda la rama, comparada con su base común con `main`, solo cambia documentación
  —`docs/**`, `specs/**`, los `.md` de la raíz y `.github/pull_request_template.md`—, el job `build` ejecuta
  solo `scripts/check-docs.sh` y `scripts/check-spdx.sh`; en `main`, o ante cualquier duda, se ejecuta todo.)"
  and a row in `## Enmiendas`: 2026-12-04 · Decisión, punto 3: camino rápido para ramas solo de documentación ·
  ahorra ~6 minutos por PR de documentación sin dejar código sin verificar · `docs/initial-drafts/20` (P04 B),
  spec 002. The guard hook blocks edit tools on accepted ADRs, so the orchestrator applies the approved text with
  a script and says so in the commit.

## 9. Open questions

- None.

## 10. Changelog

- 2026-12-04 — created (draft) from the owner's answers to doc 20
- 2026-12-04 — approved by the owner, including the ADR-0012 amendment text of §8
- 2026-12-04 — implemented: PR #4 merged into `main` as `b4daf15` (tag `cp/002-ci-docs-fast-path/merged`);
  the full path (FR-005) was proven by CI run 47242640840; the docs-only path (FR-004, NFR-001) is proven
  by the closing PR, which changes only this file
- 2026-12-04 — docs-only path verified: CI run 47319926554 on `be76d16` (PR #5) decided `docs-only`; `build`
  ran only the documentation checks and took 4 s (NFR-001: ≤ 2 min) and PR #5 was mergeable (FR-004)
