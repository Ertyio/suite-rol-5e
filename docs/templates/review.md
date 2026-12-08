---
spec: "000"
task: T00                # or "all" for a spec-level review
reviewer_model: <model id>
branch_reviewed: <branch>
verdict: changes-requested   # approved | changes-requested | rejected
date: YYYY-MM-DD
---

# Review — Spec 000 / T00

> The reviewer sees: spec, `decisions.md` (from spec 011), plan, tasks, feature files and the diff. It does NOT
> see the implementer's report until after writing sections 1-3.

## 1. Spec conformance

| Requirement | Covered by scenario | Implemented | Notes |
|-------------|---------------------|-------------|-------|
| FR-001      | yes / no            | yes / no    |       |

- [ ] Every owner answer in `decisions.md` is fulfilled by its FRs and the code, as the owner meant it
- [ ] Every case of the DM walkthrough runs as a `@ui` scenario

## 2. Test quality

- [ ] Every scenario fails if the behaviour is removed (no tautological asserts)
- [ ] Edge cases from the spec are tested
- [ ] Coverage thresholds met (`scripts/test.sh coverage`)
- [ ] No test was weakened, skipped or deleted to make the suite pass

## 3. Scope discipline

- [ ] Only "Allowed files" were modified
- [ ] Nothing from "Out of scope" was implemented
- [ ] No new dependencies without an ADR

## 4. Findings

| # | Severity (blocker/major/minor) | File:line | Finding | Suggested fix |
|---|--------------------------------|-----------|---------|---------------|

## 5. Cross-check with implementer report

<Discrepancies between what the report claims and what the diff/tests show.>
