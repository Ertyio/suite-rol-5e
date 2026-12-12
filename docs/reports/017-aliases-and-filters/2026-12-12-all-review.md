---
spec: "017"
task: all
reviewer_model: claude-opus-5-5
branch_reviewed: spec/017-aliases-and-filters (cp/017-aliases-and-filters/plan-approved..cp/017-aliases-and-filters/build-done)
verdict: approved
date: 2026-12-12
---

# Review — Spec 017 / all

> Written by the reviewer agent (read-only); saved by the orchestrator unchanged.

## 1. Spec conformance

| Requirement | Covered by scenario | Implemented | Notes |
|---|---|---|---|
| FR-001-FR-003 | yes (A: Marcar…, Solo la descripción…, Un alias no puede contener…, Un alias en blanco…) | yes | `aliases` set on Descripción and Parte secreta of every sheet only; see F1, F2 |
| FR-004, FR-005 | yes (`@api` + `@ui` walkthrough 2) | yes | Only one single alias row ranks with the names; entities without alias rows keep the old `weak`/score/order (SqliteSearchIndexStore `Candidate`); a secret alias gives `matchedField="secret"` and a lock in SearchOverlay |
| FR-006-FR-008 | yes | yes | `@` keeps alias hits whose alias, after leading stop words, starts with the typed text; a name match wins; bold stays out |
| FR-009, FR-012, FR-013, FR-015 | yes (M) | yes | `?own` is parsed in MentionTokens, StoredMentions and mentionToken.ts; SyncMentions returns null (keep) for own text and MentionsRenamed skips it; old tokens still follow the name; unit tests cover save, rename and delete |
| FR-010, FR-011, FR-014 | yes (`@ui` walkthrough 1, Cancelar, texto vacío, clic) | yes | Amended FR-011 is followed: the action is in the toolbar, a click still opens the sheet, focus returns via node selection; see F5 |
| FR-016-FR-018 | yes (P) | yes | Export writes the shown text; import uses NameKey for links (v1 and v2); the check is silent; FORMATO v2 has one example of each |
| FR-019-FR-026 | yes (F, `@ui` walkthrough 3) | yes | Strict: only direct `HAS_CLASS` links; oldest spelling; NPC filters combine by "and"; flat location list with path; "Todos" or another type clears the values; see F3, F4 |
| FR-027-FR-029 | yes (R, walkthrough 4) | yes | RelationDialog opens over the sheet with `initialSourceId`; focus goes back to the button; "Gestionar en Relaciones" kept |
| NFR-001 | perf tests | yes | Alias, filtered and `@` queries plus FilterPerformanceTest at 500 ms (3× on CI) |
| NFR-002/003 | Vitest + `@ui` by role | yes | Toolbar named "Barra de <campo>"; labels set via `textContent`; HTML-in-alias test |
| NFR-004/005 | — | yes | `tests/architecture/` and `core/campaign` not in the diff; no dependency files changed |

- [x] Every owner answer in `decisions.md` is fulfilled (including the FR-011 amendment "Botón en la barra")
- [x] Each of the 4 walkthrough cases runs as `@ui`. Case 1 is split into three scenarios; T01 reported this

## 2. Test quality

- [x] Scenarios assert the behaviour (rename keeps own text, single-alias rule, strict role filter, focus)
- [x] Edge cases tested: blank span, words split over two aliases, literal `[x]{.alias}` escaped, folded values. Not tested: F1, F2
- [ ] Coverage thresholds: not run (the brief forbids running suites)
- [x] No weakened tests. e005104 (spec 013 import.feature, link with another text becomes own text), 18f275d (spec 011 "Añadir en Relaciones" becomes "Añadir relación" over the sheet) and 5756e18 (locators by textbox role) are the changes FR-017, FR-027/028 and the new named toolbar require, with changelog lines in specs 011 and 013. The removed DomainTest "current name in an existing token" now gives own text for a stale token name; that is consistent with FR-017, but a raw token is not a documented package syntax

## 3. Scope discipline

- [x] Task files within Allowed files. Changes to spec 011/013 scenarios and e2e files were made in orchestrator commits
- [x] Nothing from Out of scope: no alias field, no pinned views, no specializations in filters, no remembered filters
- [x] No new dependencies. ADR-0002 holds: `Classification` is optional in core; the four TYPE ones are in their features; ROLE ones are wired in `apps/api` `CharacterRoles.kt`; `ListFilters` sits in `adapters/rest` and is built from each wiring's `type`

## 4. Findings

| # | Severity | File:line | Finding | Suggested fix |
|---|---|---|---|---|
| F1 | minor | web/src/components/RichTextEditor.tsx:63; aliasMark.ts:19; features/search/…/domain/AliasMarks.kt:76 | "Alias" is allowed over a link. The web writes `[[t](url)]{.alias}` (balanced brackets), but the backend drops the span at the inner `[`. So it is not indexed as an alias, and MarkdownPlainText shows a literal `[`/`]{.alias}` in snippets and plain text | Disable "Alias" when the selection has a link mark (Vitest), or make both parsers accept the same content |
| F2 | minor | web/src/components/aliasMark.ts:78 | `renderMarkdown` always wraps in `[…]{.alias}`. An alias edited down to spaces would be saved as `[ ]{.alias}`, which the tokenizer reads back as literal text (FR-003 "no longer an alias"). Not verified, because I did not run Vitest | Emit the bare children when they are blank; add a round-trip test |
| F3 | minor | web/src/features/search/SearchOverlay.tsx:64 | `classified` is true for every type except RELATION, so ClassificationFilter requests `classification-values` for types without a classification (400, with React Query retries) | Show the control only for types that have a filter, e.g. a `classification` flag in the web entity-type registry |
| F4 | minor | openapi/openapi.json:399 (and 5 more); ClassificationFilter.tsx:94 | The repeatable `value` is typed as a single string, so the web casts `string[]` to `string` | Declare it as an array (form, explode) in the generated contract, or record the limitation |
| F5 | minor | web/src/components/MentionTextDialog.tsx:50,95 | "Guardar" works before the name has loaded; then a text equal to the name is saved as own text | Treat `name === null` as not savable |
| F6 | minor | docs/discussion/stories/US-038/039/040 (`in-spec`); roadmap.md:54; spec.md:4; tasks.md:3 | Spec §2 Docs: the stories are not `done`, roadmap row 14 is not "hecha", the spec is not `implemented`, and tasks.md is still `draft`/`todo` | Update them in the closing commit |

## 5. Cross-check with implementer report

- T02 and T03 assumptions match the diff: alias hit has `fragment = null`; alias rows never change score; flat `/locations?value=`; `InvalidQuery` gives 400.
- T04 says "Deviations: none". True for its own commits; the spec 011 and e2e locator changes are orchestrator commits.
- T05 lists the `valueParam` cast as an assumption. It is a contract gap (F4).

## Agent-introduced assumptions

- I graded F1-F6 as minor. They are edge cases outside the walkthrough paths.
- I took a raw `@[..](entity:..)` token inside a package to fall under FR-017's "link" rule.
- I did not run the suites, coverage or Vitest, per the brief. F2 is inferred from reading the code.
