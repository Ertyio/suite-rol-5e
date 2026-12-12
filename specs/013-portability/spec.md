---
id: "013"
slug: portability
status: implemented      # draft | approved | in-progress | implemented | superseded
stories: [US-022, US-023]
adrs: [ADR-0002, ADR-0004, ADR-0007, ADR-0008, ADR-0009, ADR-0010, ADR-0015, ADR-0016]
branch: spec/013-portability
owner_session: m1a-012-3
approved_by: owner (2026-12-08) # human approval is required before status: approved
---

# Spec 013 — Portability: export a whole campaign to Markdown and import it back

## 1. Problem

The game master's data must be theirs (principle 17, "sin dependencia"): they want to take a whole campaign out of
the app as Markdown files that any editor reads, and to bring it back, to restore a backup, move it to another
computer or share it with another game master (US-022, US-023). The owner also wants the format written down as a
contract, so that an external AI (or a person) can translate an existing campaign into it and the app imports the
result (doc 46, Q1). Today nothing leaves the app: the data lives only in each campaign's SQLite database and image
folder (ADR-0010).

The owner's decisions behind this spec, with the FRs that fulfil them, and the DM walkthrough are in
[`decisions.md`](decisions.md).

## 2. Scope

- **Export:** the whole campaign as one `.zip`: one Markdown file per entity and information item, the images, a
  root file with the campaign and an index, and the format's description and schema.
- **Format v1:** folders, file names, a YAML header with Spanish keys, Markdown sections, mentions and links as
  relative links, secrets in their own section, common knowledge in the sheets; written down in the package
  (`FORMATO.md`) and as a machine-readable schema.
- **Import:** a `.zip` in format v1 becomes a new campaign, keeping ids; files and headers edited by hand are
  applied, files without id become new entities, references by path or id; all or nothing, with every error by file
  and line; "Comprobar" validates without importing.
- **Architecture:** a new module `features/portability` (`modules.md` §5) that only knows `EntityDescriber` and ports
  (ADR-0009 §4); each feature that owns entities exports and imports its own.
- **Docs:** US-022 and US-023 go to `done` when implemented; roadmap row 10.

### Principles check (introduction.md, Niveles de valor)

| Question | Answer |
|----------|--------|
| Does it force classifying anything during the session? | no — export and import happen outside play |
| Does it pass knowledge on through group membership or a relation? | no — common-knowledge copies are exported and imported as they are; nothing is copied to a PC on import |
| Does it rewrite anything already communicated to a character? | no — copies keep their text and date; "Desactualizado" is recomputed, not changed |
| Does it need AI to be useful? | no — the AI translation is done outside the app, by whoever wants it (doc 46) |
| Does it expose the game master's current sheets to a player? | no — the package is the game master's file; secrets are marked as such (FR-008) |
| Does it make anyone write the same thing twice? | no |

### API shape

Paths and payloads are fixed in the plan and the generated OpenAPI.

| Operation | Purpose | FR |
|-----------|---------|----|
| Export a campaign (under `/api/campaigns/{campaignId}`) | Answers the `.zip` as a download | FR-001-FR-012 |
| Check a package (multipart, one `.zip`) | Validates without creating anything; answers errors and warnings | FR-016 |
| Import a package (multipart, one `.zip`) | Creates the campaign, or nothing; answers the new campaign and the warnings, or every error | FR-013-FR-022 |

## 3. Out of scope

- Partial export, importing into an existing campaign (merge), reusing worlds across campaigns, groups of campaigns:
  *should*, decided in M3 (owner, 2026-12-08; roadmap §5). This spec only leaves the format ready (`alcance` in
  FR-003, ids kept in FR-014, warnings for absent references in FR-019).
- Importing loose Markdown files as information (US-024, roadmap row 12) and formats of other tools (World Anvil,
  Kanka, Obsidian…).
- A reference prompt for AI translation (doc 46, Q1: "no es necesario incluirlo"); any AI inside the app (M4).
- Other formats (PDF, Word, public JSON); scheduled or automatic export.
- Several campaigns open in browser tabs (end-of-M1a review, `owner-notes.md`).
- Data that does not exist yet (sessions, revelations, maps…): later specs extend the format with new versions.
- Exporting the search index, navigation history or any state of the web app: the index is rebuilt on import.

## 4. Functional requirements

**Rules carried over from specs 004-012:** validation answers `400`, an unknown id `404`; campaign isolation; names
unique by name and disambiguator within a type (specs 004, 005); mention tokens `@[Name](entity:<uuid>)` (ADR-0009);
image formats and the 10 MB limit (spec 012); every entity write updates its search document (CLAUDE.md).

### Export (US-022)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-001 | The campaign's header shall have a button "Exportar campaña". Pressing it downloads `<campaign name>.zip` (the name made safe as a file name, FR-004) with the whole campaign: campaign data, PCs (active and inactive), NPCs, locations, organizations, information items (drafts and rumours included), character classes, fixed links (frequents, member of, operates in, attitude with its note, about, class), free relations with every attribute the app stores, common-knowledge blocks and the PCs' copies, images (used or not) and portraits. While it is being built the button shows it is busy. | US-022-1 (P01-A) |
| FR-002 | The package shall have this layout; a folder with nothing to hold is left out: `Campaña.md`, `FORMATO.md` and `esquema.json` at the root; `pjs/`, `pnjs/`, `ubicaciones/`, `organizaciones/`, `informacion/`, `clases/` with one `.md` per entity, information item or character class; `imagenes/` with each image's original bytes and the extension of its format. | US-022-1 (P02-A, G01) |
| FR-003 | `Campaña.md` shall carry in its header the format version (`formato: 1`), the scope (`alcance: completa`), the campaign's name and the images' metadata (id, name, file, upload time); and in its body the campaign's description and an index: a heading per type in the order of FR-002 (classes included), and under each a link to every file of that folder, sorted by name, whose text is the entity's name followed by its disambiguator in parentheses when it has one (`Varo (el viejo)`), as the app shows it (owner, manual test F2). | US-022-5 (P02-A, G01) |
| FR-004 | Each file shall be named after its entity: `<name>.md`. When two files of the same folder would get the same name (ignoring case), each takes its disambiguator, `<name> (<disambiguator>).md`, and a name still repeated gets ` (2)`, ` (3)`… in id order. An information item uses its title, or else the first words of its text (at most 60 characters). Characters not allowed in Windows, macOS or Linux file names are replaced by `-`, leading and trailing dots and spaces are removed, and the name is cut to 100 characters. An image uses its name and the same rules. | US-022-2 (P03-A) |
| FR-005 | Each entity file shall start with a YAML header with Spanish keys: `id`, `tipo` (`pj`, `pnj`, `ubicacion`, `organizacion`, `informacion`, `clase`), the entity's structured fields (`nombre`, `distintivo`, roles, types, `dentro_de`, `jugador`, `activo`, relation with the party, narrative status, `titulo`, `borrador`, `rumor`, `retrato`…), `creado` and `modificado` (ISO 8601, UTC), and the links and relations of FR-007. Enumerated values are written as the Spanish labels of the interface, lowercase, with `_` for spaces. The exact keys and values of every type are those of `FORMATO.md` and `esquema.json` (FR-012). A field without value is left out. | US-022-2 (P04-A) |
| FR-006 | After the header, each free text of the entity shall be a section with a level-2 heading with its interface label (`## Descripción`, `## Motivaciones`…; an information item's text has no heading), in the order of the sheet, with its Markdown as stored. A line of a text that equals a heading of the format is written with a leading `\`, so that it is not read as a heading; the `\` is removed on import. With a portrait, the body starts with `![Retrato](<relative path of the image>)` so that editors show it. | US-022-2, -5 |
| FR-007 | Each link and each relation shall be written once, in the header of its source entity (for a free relation, the entity it was created from), with its target as the target file's path from the package root (`pnjs/Elira.md`) and every attribute the app stores (label and inverse label, categories, validity, draft, description, highlight, attitude and note) and its `id` (owner's answer G04): every item of a link list is an entry with `id` and its target. On import an entry without `id`, or a bare path, gets a new id. The parent location goes in `dentro_de` of the child; a PC's or an NPC's classes go in its header as paths to the class files, like any other link. Each file shall end with a section `## Vínculos (generado: se ignora al importar)` that lists, as relative links, every link and relation of the entity in both directions and the files that mention it, one per line as `- <reading>: <link>`; the link's text is the entity's name with its disambiguator, as in the index. A free relation without inverse label reads in its target's file as the app shows it, `- <link to the source> → <label>` (`- [Elira](Elira.md) → hermana de`), not as if the target held the label (owner, manual test F1). | US-022-3 (P05-A) |
| FR-008 | A secret part (the NPC's, the location's and the organization's secret) shall be its own section, `## Secreto (solo DM)`, after the other texts. | US-022-4 |
| FR-009 | A mention token `@[Name](entity:<uuid>)` shall be written as a relative Markdown link from the file that holds it to the mentioned entity's file, with the entity's current name as text: `[Elira](../pnjs/Elira.md)`. | US-022-3 |
| FR-010 | A location's, an organization's or a class's common-knowledge block shall be a section `## Conocimiento común` of its file. Each PC with copies shall have a header list of them (source path, source name at copy time, copy time) and a section `## Lo que sabe` with one subsection per copy, headed by a relative link to the source, holding the copied text. A copy whose source no longer exists in the campaign is written with the source's id and its name at copy time, without a path, and a subsection headed by that name; import keeps it as it is, without a warning. Whether a copy is out of date is not written. | US-022-6 (P06-A, G01, G02) |
| FR-011 | Exporting the same campaign twice without changes in between shall give packages with the same files and the same contents (entries in a fixed order, no export time inside). | US-023-2 |
| FR-012 | `FORMATO.md` (in Spanish) shall describe format v1 completely: layout, file names, every key of every type with its values and whether it is required, sections, references by path or id, mentions, common knowledge, what import accepts, ignores and rejects, and one full example per type. `esquema.json` shall be a JSON Schema of the headers of every type. Both are the same in every export of a given app version, and also live in the repository. | Doc 46, Q1 |

### Import (US-023)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-013 | The campaign list shall have a button "Importar campaña" next to "Nueva campaña". It opens a dialog to choose a `.zip` (a button, and an area to drop it) with two actions, "Comprobar" (FR-016) and "Importar". On a successful import the dialog closes and the new campaign opens; if there were warnings (FR-019), a dialog "Campaña importada con avisos" lists them and closes with "Entendido". While the server works, the dialog shows "Importando…" (or "Comprobando…") and its actions are disabled. | US-023-1 (P01-A) |
| FR-014 | Import shall always create a new campaign, with every entity, information item, class, link, relation, block, copy and image of the package, keeping the ids, the creation and modification times and the images' bytes; the campaign's name is that of `Campaña.md`. Nothing is merged into an existing campaign. Search documents and mention links are built for every imported text. | US-023-1 (doc 46: ids kept) |
| FR-015 | When a campaign with that name already exists, the new one shall be named `<name> (importada)`, then `<name> (importada 2)`, `(importada 3)`…, without touching the existing one. | US-023-3 |
| FR-016 | "Comprobar" shall run every check of import without creating anything, and show either "El fichero se puede importar" with its warnings, or "El fichero no se puede importar" with the list of errors of FR-017 and, after them under the heading "Avisos", the warnings found. The list of errors is named "Errores" and the list of warnings "Avisos", so that a warning is never read as an error (owner, manual test F4). | Doc 46, Q1 |
| FR-017 | Import shall be all or nothing: with any error, no campaign, file or image is left, and the dialog shows "No se ha importado nada" with every error found, each with the path of the file in the package, the line when there is one, and what is wrong in Spanish (e.g. "pnjs/Elira.md, línea 6: «estado_narrativo» no admite «perdida». Valores: vivo, herido, desaparecido, muerto"). Errors: not a `.zip` or damaged; no `Campaña.md`; a format version newer than the app's ("Este fichero es de una versión más nueva de la aplicación"); a header that is not valid YAML; a missing required key or a value not allowed; two files with the same id; two entities of a type with the same name and disambiguator; an image that is not PNG, JPEG or WebP or exceeds 10 MB; an entry path that leaves the package. | US-023-4, -5 (P09-A) |
| FR-018 | Import shall apply everything the package holds, edited by hand or not: texts, header fields, links and relations as written. A file without `id` becomes a new entity with a new id; an entity whose file is missing does not exist in the new campaign. A reference (link, relation, `dentro_de`, `retrato`, common-knowledge source) may be a path from the package root, a path relative to the file, or an id. A Markdown link in a text whose target is an entity file of the package, or an `entity:<uuid>` of the package, becomes a mention of that entity; any other link stays as written. | US-023-5 (P07-A, doc 46) |
| FR-019 | These shall be warnings, not errors, each with file and line: a reference to something that is not in the package (the link or relation is not created; a mention becomes plain text with its written name; a missing portrait or class is left out); two images with the same bytes (imported once; references to either use it); an unknown header key (ignored); a file outside the layout of FR-002, or not `.md` in an entity folder (ignored); `alcance: parcial` (imported as a campaign all the same). The section `## Vínculos (generado…)` and the portrait line of FR-006 are ignored without a warning. | P07-A, doc 46, G03 |
| FR-020 | Whether a PC's copy is out of date shall be recomputed after import with the rule of spec 008, from the imported block and copy. | P06-A |
| FR-021 | A package larger than 1 GB shall be rejected before it is read ("El fichero supera el límite de 1 GB"). | P10-A |
| FR-022 | Importing a package exported by the app and exporting the new campaign shall give the same files and contents as the original package, except the campaign's name when FR-015 changed it. | US-023-2 |

## 5. Non-functional requirements

| ID | Requirement (measurable) |
|----|--------------------------|
| NFR-001 | Module layout of ADR-0002/0009/0010 and `modules.md` §5: `features/portability` orchestrates export and import and only knows `EntityDescriber` (extended with export and import of each feature's entities, ADR-0009 §4) and ports wired in `apps/api`; it imports no other feature. Only `adapters/persistence-sqlite` knows SQL and only `adapters/files` touches files. Changes in `core/**` are limited to the `EntityDescriber` contract and what creating a campaign from a package needs in `core/campaign`, each named in the plan. Architecture tests keep passing. |
| NFR-002 | No schema change is expected; if the plan needs one, it is a new migration and `1.sqm`-`9.sqm` stay unchanged. |
| NFR-003 | Safety of reading a package: no entry is written outside a temporary folder (`..`, absolute paths and symbolic links are errors, FR-017); more than 20 000 entries or 2 GB uncompressed is rejected as damaged; YAML is read as plain data (no custom types; aliases limited); nothing of the package is executed. A failed import leaves no campaign folder and no temporary files. |
| NFR-004 | Performance (limits apply locally; on CI the test allows 3×): exporting a campaign of 1 000 entities and information items, 3 000 links and relations and 100 images of 1 MB takes under 10 s; importing that package, under 20 s; "Comprobar" on it, under 10 s. The server never holds the whole package in memory at once. |
| NFR-005 | Errors are Problem Details (RFC 9457); import and check errors carry the list of FR-017 as structured data (file, line, message). OpenAPI is regenerated from code, the web client is generated from it, and the drift checks pass. |
| NFR-006 | Everything is usable with the keyboard only: both buttons, the file picker and the drop area's button, the actions, and the lists and dialogs of errors and warnings. |
| NFR-007 | Works offline (ADR-0004). Every new dependency (e.g. a YAML or JSON Schema library), its licence and whether it ships with the app are named in the plan and the task reports, and pass the licence check (ADR-0008). |
| NFR-008 | `scripts/test.sh all` and `scripts/test.sh e2e` pass locally and in CI. |
| NFR-009 | Before the review, the owner runs a manual test that covers every FR in the web app and with the package opened in a Markdown editor, from a script of steps per FR written by the orchestrator; its result is recorded in this spec. **Result (2026-12-10):** the owner chose to have the script run by the Playwright MCP agent (every step of A1-A10 and B11-B18 passes) and to test with the real Valdris campaign translated to the format in English (local only, 489 entities): "Comprobar" importable with 0 errors and 0 warnings, import under 2 s, re-export with every body identical. Findings F1-F4 fixed, F5 and F6 noted for the end-of-M1a review. The owner accepts the test; the owner's own test with the Spanish package comes later, outside this spec. |

## 6. Acceptance

Executable scenarios (source of truth for "done"), Spanish Gherkin, tag `@spec-013`, with the rule of spec 004: every
criterion as `@api`; `@ui` only for what exists only in the interface, plus the walkthrough's cases.

- `tests/acceptance/features/portability/export.feature` (new)
- `tests/acceptance/features/portability/import.feature` (new)
- `tests/acceptance/features/journeys/` (`@ui`, the three cases of the DM walkthrough)

| Requirement | Scenario(s) (titles may be refined when the `.feature` files are written) |
|-------------|------------------------------------------------------------------------------|
| Walkthrough 1-3 (`decisions.md`) | `@ui` "Copia de seguridad de La Costa Rota"; `@ui` "La restauro en otro ordenador"; `@ui` "La edito a mano y me equivoco" |
| FR-001, FR-002 | "La exportación trae toda la campaña"; "Una carpeta sin nada no se incluye"; `@ui` "Exportar campaña descarga un .zip" |
| FR-003 | "Campaña.md lleva formato, alcance, imágenes e índice" |
| FR-004 | "Ficheros con el nombre de la entidad"; "Dos homónimos llevan su distintivo"; "Caracteres no válidos se sustituyen"; "Información sin título" |
| FR-005, FR-006, FR-008 | "Cabecera con claves en español"; "Textos en secciones"; "El secreto en su sección"; "Una línea igual a un encabezado se escapa" |
| FR-007, FR-009 | "Cada vínculo una vez, en el origen"; "Relaciones libres con todos sus datos"; "La sección Vínculos en los dos sentidos"; "Las menciones son enlaces relativos" |
| FR-010, FR-020 | "Bloques y copias de conocimiento común"; "La copia de un origen borrado se conserva"; "Desactualizado se recalcula al importar" |
| FR-011, FR-022 | "Exportar dos veces da lo mismo"; "Importar y reexportar da lo mismo" |
| FR-012 | "El paquete lleva FORMATO.md y esquema.json"; unit test: every example of `FORMATO.md` validates against `esquema.json` and imports |
| FR-013, FR-016 | `@ui` "Comprobar sin importar"; `@ui` "Importar abre la campaña nueva"; `@ui` "Avisos tras importar" |
| FR-014, FR-015 | "Importar crea una campaña nueva con los mismos ids"; "Nombre ya usado: (importada), (importada 2)" |
| FR-017, FR-021 | "Un fichero que no es .zip"; "Sin Campaña.md"; "Versión más nueva"; "YAML no válido con su línea"; "Valor no admitido"; "Ids repetidos"; "Nombres repetidos"; "Imagen no válida"; "Ruta fuera del paquete"; "Más de 1 GB"; "Con errores no se crea nada y se listan todos" |
| FR-018 | "Un texto editado a mano se aplica"; "Un fichero sin id crea una entidad"; "Un fichero borrado no se importa"; "Referencias por ruta, ruta relativa o id"; "Un enlace a otro fichero es una mención" |
| FR-019 | "Referencia a algo ausente: aviso"; "Dos imágenes iguales: aviso, se importa una"; "Clave desconocida: aviso"; "Fichero fuera de sitio: aviso"; "Alcance parcial se importa" |
| NFR-001, NFR-002, NFR-005 | Architecture tests, unit tests, OpenAPI drift check |
| NFR-003 | Adapter tests (zip slip, too many entries, uncompressed size, YAML aliases); a failed import leaves no folder |
| NFR-004 | Automated performance test |
| NFR-006 | `@ui` scenarios driven by keyboard where they apply + review checklist |
| NFR-007, NFR-008 | Licence check, plan and task reports, CI run of the branch |
| NFR-009 | The owner's manual test, recorded before `review-passed` |

## 7. Domain terms

- **New term, added to the glossary on approval (done):** "Paquete de campaña" (`CampaignPackage`) — fichero `.zip` en el
  formato de exportación (versión 1): la campaña completa en Markdown con sus imágenes; se importa como campaña nueva.

## 8. Agent-introduced assumptions

> Items marked **New** were introduced while writing this spec and need the owner's confirmation.

- From docs 45 and 46 (the ★ recommendations the owner picked): the texts "Exportar campaña" and "Importar campaña";
  the folder names; `Campaña.md` with index; names `Elira.md` / `Elira (la herrera).md`; first words for
  information without title; Spanish keys; links once in the source's header plus a read-only section; common
  knowledge in the sheets; "Desactualizado" recomputed; 1 GB; "Comprobar"; `alcance`; references by path.
- **New:** `FORMATO.md` and `esquema.json` inside every package and in the repository; the exact list of keys and
  values is written in `FORMATO.md` during the build, and the owner reviews it with the plan (FR-005, FR-012).
- **New:** enumerated values are the interface's Spanish labels in lowercase with `_` for spaces (`confía`,
  `ex-acompañante`) (FR-005).
- **New:** references are written as paths from the package root; import also accepts relative paths and ids
  (FR-007, FR-018). Renaming a file by hand without updating the references to it gives warnings, not errors.
- **New:** a free relation is written in the file of the entity it was created from (its source) (FR-007).
- ~~**New:** classes are referred to by name; a class not listed in `Campaña.md` is a warning (FR-007, FR-019).~~
  Replaced by the owner's answer G01 (2026-12-08): classes have their own folder `clases/` and are referred to by path.
- **New:** the escape with `\` of a text line equal to a format heading (FR-006).
- **New:** the portrait line `![Retrato](…)` at the start of the body, ignored on import (FR-006, FR-019).
- **New:** 60 characters for the first words of an untitled information item; 100 for file names; ` (2)` in id
  order (FR-004).
- **New:** a missing `creado`/`modificado` on import takes the import time (FR-014).
- **New:** two entities of a type with the same name and disambiguator are an error, since the app does not allow
  them (FR-017).
- **New:** after a successful import, the warnings are shown in a dialog in the opened campaign (FR-013).
- **New:** safety limits of 20 000 entries and 2 GB uncompressed (NFR-003); the performance figures of NFR-004.
- **New:** the export is built on the server and downloaded; no progress percentage, only a busy state (FR-001).
- **New:** glossary term "Paquete de campaña" (§7).
- A copy whose source was deleted keeps the source's id and name but not its type; after import it is stored with the
  type organization, which nothing reads while the source does not exist (T01; owner, 2026-12-09: "Dejarlo así") (FR-010).
- **New:** a link id repeated in the package is an error, like a repeated entity id; a link id equal to an entity id
  is not checked (FR-007, FR-017).
- The texts of the manual-test fixes F1, F2 and F4 (the arrow `→` after the link, the disambiguator in parentheses,
  the heading "Avisos" and the list names "Errores"/"Avisos") are the agent's, following what the app shows; the
  owner decided to fix them, not their wording (FR-003, FR-007, FR-016).
- **New:** a YAML syntax error is described with a Spanish phrase of the kind of problem ("falta cerrar un «[»",
  "faltan las comillas de cierre"…) and never carries the parser's English text; an unknown kind reads "estructura
  incorrecta" (FR-017; manual test F3).

## 9. Open questions

- [x] None left. The owner reviewed the DM walkthrough (`decisions.md`) and confirmed the **New** assumptions of §8
  as written (2026-12-08).

## 10. Changelog

- 2026-12-08 — created (draft) from US-022, US-023, doc 45 (P01-P10) and doc 46 (Q1-Q3, ids kept)
- 2026-12-08 — the owner reviewed the DM walkthrough and confirmed the **New** assumptions of §8; no change
- 2026-12-09 — G04 (found at T04 merge: FR-014 keeps link ids, the format had none): every link and relation entry
  carries its `id` (FR-007); walkthrough case 1 and the scenarios of FR-007 and FR-014 follow
- 2026-12-09 — review (changes requested): findings 4, 6 and 7 fixed; the owner keeps the deleted source's type out of
  the format (§8); the manual test (NFR-009) moves to a new session
- 2026-12-09 — manual test, Playwright MCP agent pass (NFR-009): the owner decided to fix F1 (a free relation without
  inverse label read backwards in its target's `Vínculos`), F2 (homonyms without disambiguator in the index and
  `Vínculos`), F3 (English parser text in YAML errors) and F4 (warnings shown like errors in "Comprobar"): FR-003,
  FR-007, FR-016 and §8 changed; F5 and F6 go to the end-of-M1a review
- 2026-12-10 — owner's manual test (NFR-009) accepted on the Playwright MCP agent pass and the English Valdris package;
  the Spanish package test is left for later, outside this spec
- 2026-12-10 — review resolved (`docs/reports/013-portability/2026-12-09-all-review.md` §6): findings 1, 4, 6 and 7
  closed, 2 and 5 accepted, 3 decided by the owner; F5 and F6 noted for the end-of-M1a review; status implemented
- 2026-12-08 — approved by the owner; glossary entry "Paquete de campaña" added (§7)
- 2026-12-08 — gaps found while planning, answered by the owner (G01-G03 in `decisions.md`): classes get their own
  folder `clases/` with their common-knowledge block (FR-002, FR-003, FR-005, FR-007, FR-010); copies of deleted
  sources are kept (FR-010); two images with the same bytes are a warning (FR-019)
- 2026-12-12 — spec 017 FR-017 (ADR-0018): a link whose text differs from the entity's name, ignoring case and
  accents, now imports as a mention with that own text; the scenario "Un enlace a otro fichero es una mención" expects
  it (FR-018 unchanged)
