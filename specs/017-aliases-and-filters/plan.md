---
spec: "017"
status: approved         # draft | approved | superseded (owner, 2026-12-12)
---

# Plan — Spec 017 Aliases, mentions with their own text, filters and "Añadir relación"

> The HOW. The spec is the WHAT. If writing this plan reveals a gap in the spec,
> fix the spec first.

## 1. Approach

Spec 017 adds no entity type and no table. It changes how two things are written inside the Markdown that every
sheet already stores (an alias mark and an own-text mention), teaches the search and `@` to read aliases, adds one
optional capability to `EntityTypeDefinition` (the free labels a type is classified by) for the filters, and adds a
button to the "Relaciones" group. Writing this plan found one gap: the sheets' fields are always editable, so FR-011
("activating a mention opens «Texto de la mención»") would have removed the navigation of spec 007 FR-003. The
owner decided (2026-12-12, "Botón en la barra"): a click keeps opening the sheet, and the dialog opens from a toolbar
action; FR-011, the walkthrough and the spec changelog were amended before this plan.

**Key ideas:**

- **The stored form is the package form** for aliases: a sheet's Markdown holds `[<alias>]{.alias}` itself (FR-016),
  so export and import pass it through unchanged, and v1 packages, which never contain it, stay as they are.
- **An own-text mention is the same token with a marker**: `@[<text>](entity:<uuid>?own)`. A token without `?own`
  follows the name, so every token written before this spec reads as name-following (FR-009) with no migration. The
  marker never leaves the app: the package writes a plain link with the shown text, and the import decides the kind
  by comparing that text with the folded name (FR-017).
- **Aliases are found by the search, not stored apart:** `IndexDocument` (`features/search`) takes each alias out of
  the Markdown of the fields `description` and `secret` and indexes it as one row of field `alias` or `secretAlias`
  (secret, as the field it comes from). No entity feature changes its search document; information items, blocks
  and relations have no such field, so they never have aliases (spec §3).
- **One classification per type, read by a generic filter:** `EntityTypeDefinition.classification` (new, default
  `null`) lists `(entity id, label, entity creation time)` of the free types or roles. `features/search` folds,
  counts and picks the oldest spelling (FR-019, FR-025), and answers "which ids have any of these values" for the
  lists and the search. NPC and PC roles join their text roles and their `HAS_CLASS` class names in `apps/api`
  wiring, the only place that sees `npcs`, `player-characters`, `links` and `character-classes` together.
- **"Añadir relación" reuses `RelationDialog`** with `initialSourceId` (it already exists for the section, spec 009
  FR-009), opened as a modal over the sheet.

**Tasks** (few and large):

1. **T01 Scenarios** (test-writer): the five `.feature` files of spec §6 and the Cucumber steps of every `@api`
   scenario, all `@pending`. Parallel with T02.
2. **T02 Backend aliases and own-text mentions:** tokens, save and rename cascades, deletion, alias indexing and
   ranking, `@`, the search DTO, plain text, format v2 (export, import, check, `FORMATO.md`, `esquema.json`),
   performance data.
3. **T03 Backend filters:** `Classification` in `core/entity-graph`, the six implementations, the values route, the
   `value` parameter of the six list routes and of the search, performance. After T02 (both change the search).
4. **T04 Web editor and "Añadir relación":** the "Alias" mark and action, own-text mentions and "Texto de la
   mención", the `@` line "· alias:", "Añadir relación"; Playwright for walkthroughs 1 and 4. After T02, parallel
   with T03.
5. **T05 Web filters and search:** the "Tipo"/"Rol" filters of the six lists, the flat locations list, the second
   search control, the "alias:" line of a result; Playwright for walkthroughs 2 and 3. After T03 and T04.

Then the orchestrator: docs (glossary terms of spec §7, spec 011 changelog line for FR-006/007, US-038/039/040
`done`, roadmap row 14), the manual test script (NFR-007), the review. **New dependencies:** none (NFR-005); a task
that thinks it needs one stops and reports.

## 2. Components and contracts

### 2.1 Stored syntax (T02 backend, T04 web; both sides round-trip tested)

| Thing | Stored Markdown | Rules |
|-------|-----------------|-------|
| Name-following mention | `@[Name](entity:<uuid>)` (unchanged) | The label is rewritten to the current name on save and on rename |
| Own-text mention | `@[Text](entity:<uuid>?own)` | Same escaping of `\`, `[`, `]` in the label; never rewritten by a save or a rename |
| Alias | `[<alias>]{.alias}` | Inside one paragraph; the content may hold bold (`[**x**]{.alias}`), never a mention; `]` and `\` in the content escaped with `\`. A span whose content is blank after trimming is not an alias (FR-003): the web writes it as its text, the backend ignores it |

The backend reads tokens through `MentionTokens` (`features/links/domain`) and its porting copy `StoredMentions`
(`features/portability/domain`); the web through `mentionToken.ts`. The alias syntax is read by
`features/search/domain/AliasMarks.kt` (new), `adapters/markdown/MarkdownPlainText` and the web extension.

### 2.2 `features/links` (T02)

| Part | Change |
|------|--------|
| `domain/MentionTokens.kt` | `MentionToken` gains `ownText: Boolean`; `render(name, id, ownText = false)`; `parse` reads the optional `?own` before `)` |
| `application/MentionUseCases.kt` | `SyncMentions` (line ~46, rewrites each label to the current name on save) leaves own-text tokens as they are; `MentionsRenamed` skips them (FR-012); `RemoveEntityLinks`/`toPlainText` keep the shown text (FR-013, already true: proven by a test) |

### 2.3 `features/search` (T02, T03)

| Part | Task | Change |
|------|------|--------|
| `domain/AliasMarks.kt` (new) | T02 | `aliases(markdown): List<String>`: each alias's Markdown content, trimmed, blanks dropped, in order. Pure |
| `domain/Words.kt` | T02 | `ALIAS_FIELD = "alias"`, `SECRET_ALIAS_FIELD = "secretAlias"`, `ALIAS_SOURCES = mapOf("description" to ALIAS_FIELD, "secret" to SECRET_ALIAS_FIELD)` |
| `IndexDocument` (`SearchUseCases.kt`) | T02 | For a Markdown field in `ALIAS_SOURCES`, one more field per alias: its plain text, `secret` as the source field |
| `SearchIndexStore.find` (port), `SqliteSearchIndexStore` | T02 | New parameter `aliasFields: Set<String>`. An entity whose every word matches one single alias row ranks with the name group (FR-004); its hit has `field` = that alias field and `parts` = that alias highlighted. When the name group also matches, the hit is by name |
| `EntityResult` | T02 | Gains `alias: String?` (the matched alias, plain). Public alias: `matchedField = null`; secret one: `matchedField = "secret"` (FR-005, the web's existing secret mark). The by-name partition includes alias hits |
| `SearchEntities(namesOnly = true)` (`@`) | T02 | Keeps name-group hits and alias hits whose alias starts with the typed text (FR-006); an entity found by name and by alias comes once, by name |
| `application/Classifications.kt` (new) | T03 | `FilterValues`: `(EntityType) -> ClassificationValues(kind, values: List<FilterValue(value, count)>)`, folded with `NameKey`, spelling of the oldest entity, count of distinct entities, alphabetical by folded key; `ClassifiedIds`: `(EntityType, Set<String>) -> Set<Uuid>`, any of the values, folded |
| `SearchEntities` | T03 | New parameter `only: Set<Uuid>?`: hits outside it are dropped before the limit (FR-024) |

### 2.4 `core/entity-graph` (T03; the only `core/**` change)

`EntityTypeDefinition` gains `val classification: Classification? get() = null`. New in the same package:
`interface Classification { val kind: ClassificationKind; fun labels(): List<ClassLabel> }`,
`enum class ClassificationKind { TYPE, ROLE }`,
`data class ClassLabel(val id: Uuid, val label: String, val createdAt: Instant)` (one row per entity and label as
written; repeats allowed). KDoc cites spec 017 FR-019-FR-026; API dump updated.

| Type | Provided by | Labels |
|------|-------------|--------|
| Location, organization, concept, item | its `…Type.kt` in its feature, `kind = TYPE` | its `types` |
| NPC, PC | `apps/api` `api/types/NpcWiring.kt`, `PcWiring.kt` (or their current names), `kind = ROLE` | text `roles` + the names of the classes of its `HAS_CLASS` links (FR-020); no specializations (FR-021) |
| Others | — | `null`: no filter |

### 2.5 `features/portability` (T02)

| Part | Change |
|------|--------|
| `StoredMentions.kt` | As `MentionTokens`: reads and renders `?own` |
| `InlineLinks.kt` export | The link text is the token's label, whatever its kind (FR-016) |
| `InlineLinks.kt` import | A link to an entity gives a name-following token when the `NameKey` of its text equals that of the entity's name, else an own-text token with the link text (FR-017); v1 and v2 |
| `FormatDocuments.kt`, `FormatSample.kt` | `FORMATO.md` v2 describes `[…]{.alias}` and the two kinds of mention, one example each (FR-018); `esquema.json` notes it where the Markdown bodies are described; the sample has one alias and one own-text mention; regenerate with `./gradlew formatUpdate` |
| Check ("Comprobar") | Reports nothing for alias spans nor for links with another text (FR-017) |

### 2.6 `adapters/markdown` (T02)

`MarkdownPlainText.convert` and `emphasis` read an alias span as its content: `[la **Hermandad**]{.alias}` gives
"la Hermandad" (and "Hermandad" as emphasis). Search snippets, "Mencionada en" and every plain text show no `{.alias}`.

### 2.7 `adapters/rest` routes

| Route (under `/api/campaigns/{campaignId}`) | Task | Change |
|-------|------|--------|
| `GET /search` | T02 | `SearchResultDto` gains `alias: String?` |
| `GET /search?type=<T>&value=…` | T03 | Repeatable `value`; valid only with exactly one entity `type` that has a classification, else `400 validation-failed` naming `value` |
| `GET /classification-values?type=<T>` | T03 | `ClassificationValuesDto(kind: "TYPE"\|"ROLE", values: [FilterValueDto(value, count)])`; `400` for a type without classification |
| `GET /locations`, `/organizations`, `/concepts`, `/items`, `/npcs`, `/player-characters` | T03 | Repeatable `value`: only the entities with any of them (folded); on `/npcs` combined with `partyStance`/`narrativeStatus` by "and" (FR-020). The locations route keeps its shape: the web builds the flat list (FR-022) |

`./gradlew openApiUpdate`, then `npm run api:generate` in `web/`, in each task that changes a route.

### 2.8 Web

| Part | Task | Contents |
|------|------|----------|
| `components/mentionToken.ts`, `mentionExtension.tsx` | T04 | Node attribute `ownText`; tokenizer and `renderMarkdown` of `?own`; the `@` command sets `ownText` and the alias as label when the item was found by alias (FR-010); click and Enter still open the sheet; an own-text mention's tooltip and accessible description name the entity (FR-014) |
| `components/aliasMark.ts` (new), `richTextExtensions.ts` | T04 | Tiptap mark `alias`: Markdown tokenizer before links, `renderMarkdown`, a span with dotted underline, tooltip and accessible description "Alias" (FR-002); present in every editor, so every text shows it |
| `components/RichTextEditor.tsx` | T04 | Prop `aliases?: boolean` shows the "Alias" control (FR-001, FR-003); the "Texto de la mención" control on every editor with mentions (FR-011) |
| `components/MentionTextDialog.tsx` (new) | T04 | The dialog of FR-011; focus back to the mention |
| `components/MentionList.tsx`, `mentionSearch.ts` | T04 | Item gains `alias?: string`; shown "<name> · alias: <alias>" with the distinguishing mark (FR-006, FR-008) |
| Sheets (NPC, location, organization, concept, item, class, PC), `SecretPart.tsx` | T04 | `aliases` on the "Descripción" and "Parte secreta" editors only (FR-001) |
| `components/FreeRelationsGroup.tsx` | T04 | Always "Añadir relación", opening `RelationDialog` with `initialSourceId`; keeps "Gestionar en Relaciones" (FR-027-FR-029) |
| `components/ClassificationFilter.tsx` (new) | T05 | Multi-select with search box, "<value> (<count>)", accessible name "Tipo"/"Rol" (FR-019, FR-020, NFR-002); "Nada con ese filtro." and "Quitar filtros" (FR-023) |
| The six list pages, `LocationTree.tsx` | T05 | Filter state not remembered; locations flat with their path while filtered (FR-022) |
| `features/search/SearchOverlay.tsx` | T05 | Second control after the type filter (FR-024); the "alias: <alias>" line, with the secret mark when `matchedField = "secret"` (FR-004, FR-005) |
| `i18n/es.json` | T04, T05 | T04 adds keys under `richText` and `groups`; T05 under a new `filters` key and `search` |

## 3. Data model

No migration, no new table, no new column. Existing texts have no alias span and no `?own` token, so nothing needs
reindexing. The index gets rows of field `alias`/`secretAlias` as entities are saved; an import reindexes everything
as today.

## 4. Test strategy

| Level | Location | What it proves | Script |
|-------|----------|----------------|--------|
| Acceptance (API) | `tests/acceptance/features/{aliases,filters,relations,portability}/` | FR-003-FR-010, FR-012, FR-013, FR-015-FR-017, FR-019-FR-021, FR-025, FR-026 through REST | `scripts/test.sh acceptance` |
| Unit | `features/links`, `features/search`, `features/portability`, `adapters/markdown`, `core/entity-graph`, the four type features | Token parse/render, cascades skipping own text, `AliasMarks`, ranking, folding and oldest spelling, import rule | `scripts/test.sh <module>` |
| Integration | `adapters/persistence-sqlite` | Alias rows ranked with names, the single-row rule, `only` | `scripts/test.sh adapters/persistence-sqlite` |
| Route | `adapters/rest` | `value` validation (`400`), DTO fields | `scripts/test.sh adapters/rest` |
| Architecture | `tests/architecture` | Konsist rules and exempt list unchanged (NFR-004) | `scripts/test.sh` |
| Performance | `apps/api` `SearchPerformanceTest` (one alias per entity), new `FilterPerformanceTest` | NFR-001 (500 ms; 3× on CI) | `scripts/test.sh apps/api` |
| Web unit | `web/src/**/*.test.ts(x)` | Round trip of both syntaxes, toolbar rules, the dialog, the filter control, texts, accessible names, NFR-003 | `scripts/test.sh web` |
| E2E | `web/e2e/aliases.spec.ts`, `filters.spec.ts` (new); `relations.spec.ts` | The `@ui` scenarios, walkthroughs 1-4 | `scripts/test.sh e2e <files>` |

Main levels: domain rules → unit + one `@api` scenario; UI texts and states → Vitest; `@ui` only for the walkthrough
and keyboard journeys. The e2e of spec 007 "Pulsar una mención abre su ficha" must still pass unchanged.

## 5. Risks and mitigations

| Risk | Mitigation |
|------|------------|
| The Tiptap serializer escapes `[`, `]` or `{` differently from what the tokenizers expect, so an alias does not survive a save | T04 starts with round-trip tests (`richTextRoundTrip.test.ts`) of every case of §2.1, including a literal `[x]{.alias}` typed as text (it must be escaped, never become an alias) |
| `SyncMentions` rewrites every label on save, which would erase own text | T02 writes that unit test first: save a text with an own-text token of an entity whose name differs |
| Commonmark splits `[`, `**…**`, `]{.alias}` into several nodes | `MarkdownPlainText` handles the span before rendering; tests with bold inside |
| The alias ranking changes the order of existing searches | Existing search tests and scenarios stay unchanged; an entity without alias rows ranks exactly as before |
| Two web tasks edit `es.json` | Keys under different sections (§2.8); the orchestrator resolves the merge |

## 6. Out of scope (technical)

- No reindex job, no migration, no alias table or cache.
- No change to the relation index, information items, common knowledge or attitude notes (spec §3).
- No generic list route: each list route only gains `value`.
- No refactor of `RolesInput.tsx` or `LocationTree.tsx` beyond what FR-022 needs.

## 7. Task breakdown guidance

- T01 ∥ T02. T03 after T02 (search use cases, store, route, performance test). T04 after T02 (generated client with
  `alias`), parallel with T03: T04 touches no route and no backend file. T05 after T03 and T04.
- T04 and T05 never edit the same component; `SearchOverlay.tsx` is T05's only.
- Persistence-adapter changes (T02, T03) run the whole `e2e`.

## 8. Traceability (second reading, before launching any task)

Scenario names are those of spec §6 as T01 wrote them (checked against its files, 2026-12-12; its report lists the extra scenarios). Feature
files: `aliases/aliases.feature` (A), `aliases/mentions-own-text.feature` (M), `filters/filters.feature` (F),
`relations/add-relation-from-sheet.feature` (R), `portability/aliases-portability.feature` (P). Each `@api` scenario
is tagged with its backend task, each `@ui` one with its web task, and its file is in that task's Allowed files.

| FR (sentence) | Main level (§4) | Scenario(s) | Task | File | Fixed UI texts / §8 assumptions for the brief |
|---------------|-----------------|-------------|------|------|-----------------------------------------------|
| FR-001 action, fields, many aliases | Vitest + `@ui` | "Marcar y desmarcar un alias" | T04 | A | "Alias"; only the fields of FR-001 |
| FR-002 look | Vitest | component test | T04 | — | dotted underline; tooltip and description "Alias"; bold kept |
| FR-003 disabled, trim, empty | Vitest + `@api` | "Un alias no puede contener una mención" | T04 (UI), T02 (blank span not indexed) | A | — |
| FR-004 ranked with names, one result, line | unit + `@api` | "Un alias es coincidencia por nombre" | T02 | A | "alias: <alias>" (shown by T05) |
| FR-005 secret mark | `@api` + `@ui` | "Un alias de la parte secreta se encuentra y se marca como secreto" (`@api`); "Un alias de la parte secreta sale como secreto" (`@ui`) | T05 (API: T02) | A | walkthrough 2 |
| FR-006 `@` by alias prefix, once | unit + `@api` + `@ui` | "Sugerir por el comienzo de un alias", "Una entidad hallada por nombre y por alias sale una vez, por el nombre" (`@api`); "Mencionar con un alias" (`@ui`) | T02 API, T04 UI | A | "<name> · alias: <alias>" |
| FR-007 bold is not an alias | `@api` | "La negrita no es un alias" | T02 | A | — |
| FR-008 same alias, both shown | `@api` | "Dos entidades con el mismo alias" | T02 | A | — |
| FR-009 two kinds; old tokens follow; same behaviour | unit + `@api` | "Renombrar cambia las menciones por nombre y no las de texto propio" | T02 | M | — |
| FR-010 picked by alias → own text | `@ui` | "Mencionar con un alias" | T04 | A | — |
| FR-011 toolbar action, dialog, rules, focus; a click opens the sheet | Vitest + `@ui` | "Dar texto propio a una mención y devolverla al nombre" | T04 | M | "Texto de la mención", "Guardar", "Mostrar el nombre", "Cancelar" |
| FR-012 rename | unit + `@api` | "Renombrar cambia…" | T02 | M | — |
| FR-013 delete | `@api` | "Borrar una entidad deja el texto que mostraba la mención" | T02 | M | — |
| FR-014 look and tooltip | Vitest | component test | T04 | — | the entity's name as tooltip |
| FR-015 unmarking keeps mentions | `@api` | "Renombrar cambia…" (a step unmarks the alias) | T02 | M | — |
| FR-016 export | unit + `@api` | "Exportar e importar alias y menciones" | T02 | P | `[<alias>]{.alias}` |
| FR-017 import rule, v1, check | unit + `@api` | "Importar un enlace con otro texto da una mención de texto propio" | T02 | P | — |
| FR-018 FORMATO, esquema | `formatCheck` | — | T02 | — | one example of each |
| FR-019 values, counts, any-of, search box | unit + `@api` + `@ui` | "Los tipos de organización y cuántas tienen", "Filtrar organizaciones por uno o varios tipos" (`@api`); "Filtrar organizaciones por tipo" (`@ui`) | T03 API, T05 UI | F | "Tipo", "<value> (<n>)" |
| FR-020 roles with classes; NPC "and" | `@api` | "Filtrar PNJs por rol sin especializaciones" | T03 | F | "Rol" |
| FR-021 strict | `@api` | same | T03 | F | — |
| FR-022 flat list with path | `@ui` | "Filtrar ubicaciones muestra la ruta" | T05 | F | "La Costa Rota › Puerto Gris" |
| FR-023 not remembered; empty state | Vitest + `@ui` | "Filtrar organizaciones por tipo" | T05 | F | "Nada con ese filtro.", "Quitar filtros" |
| FR-024 search control | route + `@ui` | "Buscar con tipo de entidad y rol" | T03 API, T05 UI | F | "Tipo"/"Rol"; "Todos" clears |
| FR-025 folding, spelling | unit + `@api` | "Los valores se comparan sin mayúsculas ni tildes" | T03 | F | oldest spelling |
| FR-026 only classifies | `@api` | the filter scenarios read the entities back | T03 | F | — |
| FR-027 button always there | Vitest + `@ui` | "Añadir relación desde la ficha" | T04 | R | "Añadir relación" |
| FR-028 dialog over the sheet, focus | `@ui` | same; "Cancelar no crea nada" | T04 | R | "Nueva relación", "Desde" |
| FR-029 manage stays | Vitest | component test | T04 | — | "Gestionar en Relaciones" |
| NFR-001 | performance | — | T02 (search), T03 (values) | — | 500 ms, 3× on CI |
| NFR-002, NFR-003 | Vitest; `@ui` by role | — | T04, T05 | — | — |
| NFR-004-NFR-007 | Konsist, licences, CI, manual script | — | all; orchestrator | — | — |

## Agent-introduced assumptions

- **Technical:** the own-text marker `?own` in the stored token (ADR-0018 leaves its form to the spec, the spec to
  the plan); it never appears in a package.
- **Technical:** aliases are stored in the app with the package syntax `[<alias>]{.alias}`.
- **Technical:** aliases are found through index rows `alias`/`secretAlias` built by `IndexDocument`; the
  classification is a new optional member of `EntityTypeDefinition`; the routes and parameters of §2.7.
- **New (detail of FR-004):** an alias ranks with the names only when every searched word is in one alias; words
  spread over two aliases, or over a name and an alias, match as ordinary text.
- **New:** the tooltip of a mention with its own text comes from the entity's current name, looked up by the web.
- **Technical (review F4, owner 2026-12-12: recorded, not fixed):** the generated OpenAPI describes the repeatable
  `value` query parameter as one string; the web sends an array through a cast (`valueParam`). It works; a later
  change of the contract generator can declare it as an array.
