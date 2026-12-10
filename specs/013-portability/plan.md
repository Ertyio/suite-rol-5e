---
spec: "013"
status: approved         # draft | approved | superseded
---

# Plan — Spec 013 Portability

> The HOW. The spec is the WHAT. If writing this plan reveals a gap in the spec,
> fix the spec first.

## 1. Approach

Spec 013 adds the module `features/portability` (export and import of a whole campaign), the export/import contract of
`EntityDescriber` (ADR-0009 §4), a YAML reader/writer in `adapters/markdown`, a zip reader/writer in `adapters/files`,
the creation of an imported campaign in `core/campaign`, three routes and, in the web, the export button and the
import dialog. No schema change (NFR-002).

Writing this plan found three gaps in the spec; the owner answered them (G01-G03 in `decisions.md`) and the spec was
amended before this plan: classes get their own folder `clases/`, copies of deleted sources are kept, two images with
the same bytes are a warning.

**Key ideas:**

- **Who knows what.** `features/portability` owns the *layout* (folders, file names, `Campaña.md`, sections, paths,
  mentions as links, the `Vínculos` section, the index, `FORMATO.md` and `esquema.json`) and runs export, check and
  import. It knows no feature: every feature that owns entities, plus `links` and `knowledge`, implements one
  contract, `PortableContributor` (§2.1), that says which header keys and body sections it owns in the files of
  each type, exports its part of every entity, checks the parts read from a package and imports them. Each
  `EntityDescriber` exposes its feature's contributor (`EntityDescriber.porting`), which is the NFR-001 change of
  `core/entity-graph`; `links` and `knowledge` own no entity type, so `apps/api` registers their contributors beside
  the describers. Images are not entities: portability reads and writes them through its own port, `PackageImages`
  (§2.3), wired to `features/images`.
- **The format is generated from the contributors.** Every header key is declared once, by its owner, as a
  `PortableKey` (name, kind, required, allowed values, target types, help text in Spanish). Portability uses those
  declarations to check the shape of every header (types, required keys, allowed values, unknown keys), to resolve
  references, to build the `Vínculos` section, and to generate `esquema.json` and the key tables of `FORMATO.md`.
  Owners only check what the shape cannot say (name rules, repeated names, a location inside itself…). The key list
  of format v1 is §3; the owner reviews it with this plan (spec §8).
- **Values are already in the format's terms.** A contributor exports Spanish keys and Spanish values (`vivo`,
  `confía`); portability turns `EntityRef`s into package paths and mention tokens into relative links. On import,
  portability parses YAML, checks the shape, turns paths and ids into `EntityRef`s (FR-018) and links in texts into
  canonical tokens, then hands each contributor typed values.
- **Import is all or nothing.** Check (FR-016) is the first half of import: parse, shape, references, owners'
  checks, images; no database. Import runs the check, then, if there is no error: core/campaign prepares a new
  campaign folder (not yet in the list), the images are written, every contributor imports its parts in one
  `TransactionRunner` transaction, mentions and search documents are rebuilt, and only then the campaign is added to
  the list (FR-014, FR-015). Any failure deletes the folder (FR-017, NFR-003).
- **Ids, times and order.** Entities, information items, classes, images and every link and relation (G04) keep their
  ids; entities, classes, images and free relations keep their times (FR-014). Fixed
  links have no time in the format: a header list is written in the links' creation order and imported in that order
  (the creation times are the import time plus one millisecond per link), so a re-export gives the same lists
  (FR-022). Free relations keep `creado` and `modificado`.
- **Safety and memory.** The upload goes to a temporary file (1 GiB cap, FR-021); the zip is read entry by entry from
  that file and never extracted (NFR-003); images are read one at a time. Export builds the zip into a temporary file
  while holding the campaign, then streams it (NFR-004).
- **Determinism.** Entries in a fixed order, every entry with the same fixed time, header keys in declaration order,
  lists in stored order, the `Vínculos` section and the index sorted by path (FR-011).

**Tasks:**

1. **T01 Contract and contributors:** `core/entity-graph` contract; contributors of `npcs`, `player-characters`,
   `locations`, `organizations`, `information`, `character-classes`, `links`, `knowledge`; the import use cases of
   `features/images`; the repository writes they need; unit tests.
2. **T02 Scenarios** (test-writer), in parallel with T01: the `.feature` files of spec §6 and the Cucumber steps of
   the `@api` scenarios, all `@pending`.
3. **T03 Portability engine:** `features/portability` (layout, names, sections, references, mentions, `Vínculos`,
   index, check, export, import, format documents) with fake contributors; YAML in `adapters/markdown`; zip in
   `adapters/files`.
4. **T04 Campaign import, routes, wiring:** `core/campaign` import use cases, REST routes and DTOs, wiring in
   `apps/api`, the repository copy of the format documents with its drift test, the performance test, the contract
   and web client; enables the `@api` scenarios.
5. **T05 Web:** the export button, the import dialog with "Comprobar", the warnings dialog; Playwright specs of the
   `@ui` scenarios and the walkthrough.

Then the owner's manual test of every FR (NFR-009), then the review.

**New dependencies** (NFR-007; each task checks the licence on Maven Central, adds it to the catalog and names it in
its report; an incompatible or unknown licence stops the task):

| Library | Use | Ships with the app | Licence (to confirm) | Task |
|---------|-----|--------------------|----------------------|------|
| `org.snakeyaml:snakeyaml-engine` (latest 2.x/3.x) | Read the YAML headers with line numbers, safe loading (no custom types, alias limit) | yes (`adapters/markdown`) | Apache-2.0 | T03 |
| `io.github.optimumcode:json-schema-validator` (or another validator with a compatible licence) | Test only: every example of `FORMATO.md` validates against `esquema.json` | no (test) | MIT | T04 |

Zip reading and writing, SHA-256 and temporary files are the JDK's; JSON for `esquema.json` is
`kotlinx-serialization-json` (already a dependency).

## 2. Components and contracts

### 2.1 `core/entity-graph`: the portable contract (T01)

New file `Portable.kt` (the only `core/entity-graph` change besides `EntityDescriber`, NFR-001):

| Type | Contract |
|------|----------|
| `PortableKind` | `TEXT` (one line), `LONG_TEXT` (may span lines), `FLAG`, `MOMENT` (ISO 8601 UTC), `CHOICE` (one of `choices`), `REFERENCE` (an entity of the package), `IMAGE` (an image of the package), `TEXT_LIST`, `REFERENCE_LIST` (each item a reference, or an entry when `entry` is not empty), `ENTRY_LIST` (each item an entry) |
| `PortableKey` | `name: String` (Spanish, ASCII snake case), `kind`, `required: Boolean = false`, `choices: List<String> = []`, `targets: Set<EntityType> = []` (for references), `entry: List<PortableKey> = []` (the fields of each entry; for `REFERENCE_LIST` the first field is the reference and an item may be written as that reference alone), `reading: LinkReading? = null` (labels of the `Vínculos` section), `help: String` (Spanish, for `FORMATO.md` and the schema) |
| `LinkReading` | `fromSource: String`, `fromTarget: String` (e.g. `frecuenta` / `la frecuentan`) |
| `PortableSection` | `heading: String` (without `## `), `field: MentionField?` (the text whose mentions it holds; null for none), `help: String`; a contributor that owns `Lo que sabe` declares it with `copies = true` |
| `PortableValue` | sealed, each with `line: Int?` (its line in the file when read, else null): `Text(value)`, `Flag(value)`, `Moment(value: Instant)`, `Reference(ref: EntityRef)`, `Image(id: Uuid)`, `Items(values)`, `Entry(fields: Map<String, PortableValue>)` (ordered) |
| `PortableText` | `heading: String?` (null: the information item's text), `markdown: String` (stored form: mention tokens), `copies: List<PortableCopy> = []` |
| `PortableCopy` | `source: EntityRef?` (null when the source no longer exists, G02), `sourceId: Uuid`, `sourceName: String`, `markdown: String` (the copy's subsection) |
| `PortablePart` | `ref: EntityRef`, `header: Map<String, PortableValue>` (only the owner's keys, in its order), `texts: List<PortableText>` |
| `PortableProblem` | `ref: EntityRef`, `key: String?`, `line: Int?`, `message: String` (Spanish, without file and line: portability adds them), `warning: Boolean = false` |
| `PortableContributor` | `keys(type): List<PortableKey>`; `sections(type): List<PortableSection>`; `export(): List<PortablePart>` (its part of every entity of the open campaign that has something of it; parts of one ref from several contributors are merged by portability); `check(parts, packageRefs: Set<EntityRef>): List<PortableProblem>` (never writes; the shape, required keys, choices and references are already checked); `import(parts, now: Instant)` (writes into the open, new campaign inside the import transaction; ids and times from the parts; `now` for missing times); `nameOf(part): String?` (the name lists and mentions show, for the owner of the entity; null otherwise) |

`EntityDescriber` gains `val porting: PortableContributor` (no default). `id` and `tipo` are portability's keys, not a
contributor's.

### 2.2 Contributors (T01)

Each feature implements `PortableContributor` in `application/` (e.g. `NpcPorting`), returned by its describer. They
write through their repositories, never through the use cases (which generate ids, times and mention syncs): no
mention sync and no search indexing on import (portability does both at the end, §2.4). Keys and sections: §3.

| Contributor | Owns | Notes |
|-------------|------|-------|
| `npcs` | `pnj` keys and sections | portrait as `Image`; check: name and disambiguator rules of spec 004, repeated name+disambiguator in the package (FR-017) |
| `player-characters` | `pj` keys, `Descripción corta`, `Vínculos` (bonds) | `activo` written always |
| `locations` | `ubicacion` keys, `Descripción`, `Secreto (solo DM)` | `dentro_de`; check: a location inside itself or a cycle is an error; import inserts parents first |
| `organizations` | `organizacion` keys, `Descripción`, `Secreto (solo DM)` | |
| `information` | `informacion` keys and the text without heading | `nameOf` is the summary name (title, or the first words of the text) |
| `character-classes` | `clase` keys | class names unique ignoring case and accents |
| `links` | every link key of §3 (`frecuenta`, `conoce`, `miembro_de`, `opera_en`, `actitudes`, `sobre`, `clases`, `relaciones`) | Fixed links in creation order (§1); per-PC highlights as `destacada_por`; free relations with all their attributes; check: an entry's target type, a repeated link, the rules of spec 009 for labels and categories. Mentions are not its keys (they live in the texts) |
| `knowledge` | `Conocimiento común` of locations, organizations and classes; `conocimiento_comun_modificado`; the PC's `sabe` list and its `Lo que sabe` section | Copies of deleted sources with `origen_id` and no path (G02); out-of-date is computed on read (FR-020) |
| `images` (not a contributor) | — | New use cases `ExportedImages()` (metadata, id order) with a byte reader, and `ImportImage(id, name, uploadedAt, bytes)` (format by content, digest, file, row; same rules as upload) for the port of §2.3 |

If T01 finds that a `MENTION` link can be highlighted by a PC (spec 008 FR-025 allows any link with a PC end), it
stops and reports: the format has no place for it yet.

### 2.3 `features/portability` (T03, new module)

Imports only `core/*` and the stdlib (architecture rules). Domain (pure) and application:

| Part | Contents |
|------|----------|
| `domain/PackageLayout` | Folders per type in index order: `pjs` (PC), `pnjs` (NPC), `ubicaciones`, `organizaciones`, `informacion`, `clases`; `imagenes`; root files `Campaña.md`, `FORMATO.md`, `esquema.json`. `tipo` values `pj`, `pnj`, `ubicacion`, `organizacion`, `informacion`, `clase` |
| `domain/FileNames` | FR-004: name (information: title, or the first words of its text cut at a word to ≤ 60 characters); `\ / : * ? " < > \|` and control characters → `-`; leading/trailing dots and spaces removed; cut to 100; empty → `sin nombre`; collisions ignoring case: `<name> (<disambiguator>)`, then ` (2)`, ` (3)`… by id order (the first keeps the plain name); images `<name>.<ext>` with the same rules |
| `domain/PackagePaths` | Path from the root, relative path between two files (`../pnjs/Elira.md`), resolution of a reference written as root path, relative path or id (FR-018); paths compared exactly after `/` normalisation |
| `domain/MarkdownBody` | Writes and reads a file body: portrait line `![Retrato](…)` first (ignored on import), sections in declared order with `## <heading>`, the information text without heading, `## Lo que sabe` with `### [<name>](<path>)` (or `### <name>` for a deleted source) per copy, `## Vínculos (generado: se ignora al importar)` last (ignored on import). Escape (FR-006): a text line that is a format heading, optionally preceded by backslashes, gets one more leading `\`; import removes one. In `Lo que sabe`, every line of a copy starting with `### ` is escaped the same way |
| `domain/InlineLinks` | Export: each well-formed token `@[Name](entity:<uuid>)` → `[<current name>](<relative path>)`; a token whose entity is not exported → its name as plain text. Import: each inline link `[text](target)` whose target resolves to an entity file of the package, or is `entity:<uuid>` of the package, → the canonical token with that entity's name (`nameOf`); a link to the file itself → plain text; any other link stays (FR-018); a token or link to something absent → plain text plus a warning (FR-019). Destinations with spaces are written in `<…>` when needed so editors follow them |
| `domain/LinksSection` | The `Vínculos` lines from the exported references with a `reading`, `dentro_de` and mentions, both directions: `- <reading>: [<name>](<relative path>)`, sorted by reading then path; `menciona` / `la mencionan` for mentions |
| `domain/CampaignFile` | `Campaña.md`: header `formato`, `alcance`, `nombre`, `imagenes`; body `## Descripción` (campaign description) and `## Índice` (generated, ignored on import) with `### <folder label>` and the links sorted by name |
| `domain/FormatDocuments` | `esquema.json` (JSON Schema 2020-12, one `$defs` per `tipo` plus `Campaña.md`, from the declared keys) and `FORMATO.md` (Spanish prose of FR-012 + generated key tables + one example per type, produced by exporting a fixed sample campaign through the engine) |
| `domain/Issues` | `PackageIssue(path, line?, message)`; Spanish messages of FR-017/FR-019 for portability's own checks; sorted by path then line |
| Ports | `PackageArchives` (§2.4), `FrontMatter` (§2.5), `PackageImages` (`all(): List<PackageImage(id, name, extension, uploadedAt)>`, `bytes(id)`, `check(bytes): ImageCheck` (format or the FR-017 problem), `digest(bytes)`, `import(id, name, uploadedAt, bytes)`), `NewCampaigns` (wired to `core/campaign`, §2.6), `CampaignPorting` (runs a block on one campaign with its contributors, `PackageImages`, `TransactionRunner`, `MentionLinks.sync(ref, field, markdown)` and `CampaignIndex.rebuild()`), `PackageInput`/`PackageOutput` (`fun interface`s over byte arrays, so the module needs no I/O library) |
| Use cases | `ExportCampaignPackage(campaignId): ExportedPackage(fileName, size, writeTo(output), close())`; `CheckCampaignPackage(input): PackageReport(errors, warnings)`; `ImportCampaignPackage(input): ImportedCampaign(campaignId, name, warnings)` (throws `PackageRejected(errors)` and `PackageTooLarge`) |

Import, in order: receive (1 GiB) → entries (safety, NFR-003) → `Campaña.md` (missing → error; `formato` > 1 →
"Este fichero es de una versión más nueva de la aplicación" and nothing else is read) → every `.md` of the entity
folders: header (YAML errors with line), `tipo` must match the folder, `id` (missing → new UUIDv7, repeated → error) →
shape of every key against the declarations (required, kind, `choices` with the message of FR-017, unknown key →
warning) → references resolved (absent → warning, the value dropped) → texts (links → tokens) → owners' `check` →
images (format, size, duplicates by digest → warning and one image, G03) → files outside the layout → warnings. Any
error: `PackageRejected` with all errors. Else (import only): `NewCampaigns.prepare` → in `CampaignPorting`: images,
then contributors in the order classes, locations, organizations, NPCs, PCs, information, links, knowledge, inside
one transaction; then `MentionLinks.sync` for every text with a mention field, then `CampaignIndex.rebuild()` →
`NewCampaigns.publish`. Any exception after `prepare` → `NewCampaigns.discard` and rethrow.

### 2.4 `adapters/files`: the package archive (T03)

`ZipPackageArchives(tempFolder: Path) : PackageArchives`:

- `receive(input, limit)`: copies to a temporary file, stopping at `limit + 1` bytes (`PackageTooLarge`); returns a
  `ReceivedPackage` (`AutoCloseable`: closing deletes the file).
- `ReceivedPackage.entries()`: opens it with `java.util.zip.ZipFile`; not a zip or unreadable → `DamagedPackage`;
  more than 20 000 entries or more than 2 GiB declared uncompressed → `DamagedPackage`; each entry with its path and an
  `unsafe` flag for `..` segments, absolute paths, drive letters, backslashes and symbolic links (Unix mode in the
  central directory's external attributes). Nothing is ever extracted to disk.
- `text(path)` (UTF-8, at most 10 MiB per entry, BOM removed), `bytes(path, limit)` (stops at `limit + 1`).
- `newPackage(): PackageBuilder` — `text(path, content)`, `bytes(path, content)` in call order; every entry with the
  fixed time 1980-01-01T00:00:00 and no extra fields; `finish(): ExportedPackage` over a temporary file.
- Integration tests in a temporary folder: zip slip, absolute path, symlink entry, 20 001 entries, declared size over
  2 GiB, truncated file, non-zip, 1 GiB limit on a small limit, identical bytes for two builds with the same entries.

### 2.5 `adapters/markdown`: YAML front matter (T03)

`YamlFrontMatter : FrontMatter` over snakeyaml-engine:

- `read(text): FrontMatterResult` — splits `---` header and body (a file without header is an error "falta la
  cabecera"); parses with the engine's safe settings (no custom tags, `maxAliasesForCollections = 50`, no duplicate
  keys → error with line); returns a tree of `YamlNode` (scalar with its original text and whether it was quoted,
  list, map in order) with the 1-based line of every node in the file; a syntax error → its message in Spanish
  with its line.
- `write(header): String` — deterministic: block maps; lists of scalars in flow style `[a, b]`; lists of maps in block
  style; scalars plain when YAML would read them back as the same string, else double-quoted; `LONG_TEXT` with line
  breaks as a literal block `|`; booleans `true`/`false`; times ISO 8601 UTC with seconds (`2026-12-08T10:00:00Z`, or
  with milliseconds when not zero).
- Round-trip tests (write → read → same values) for names with `:`, `#`, quotes, leading spaces, `yes`/`no`/`null`,
  numbers, accents, emoji and multi-line texts.

### 2.6 `core/campaign` and REST (T04)

`core/campaign` (NFR-001, "what creating a campaign from a package needs"):

- `ImportedCampaignName.of(name, taken: (NameKey) -> Boolean)`: `<name>`, then `<name> (importada)`, `(importada 2)`…
  (FR-015); a name that becomes longer than 120 is cut before the suffix.
- `PrepareImportedCampaign(name, description): Campaign` (validates like `CreateCampaign`, picks the name, creates the
  folder and database, does **not** add it to the catalog), `PublishImportedCampaign(campaign)` (adds it; picks the
  name again if it was taken meanwhile), `DiscardImportedCampaign(id)` (deletes the folder).

Routes in a new `PortabilityRoutes.kt`:

| Route | Request | Answer |
|-------|---------|--------|
| `GET /api/campaigns/{campaignId}/export` | — | `200` `application/zip`, `Content-Disposition: attachment; filename="<ascii fallback>.zip"; filename*=UTF-8''<name>.zip`, the bytes streamed; `404` unknown campaign |
| `POST /api/campaigns/import/check` | `multipart/form-data`, one part `file` | `200` `PackageReportDto {importable, errors: [PackageIssueDto], warnings: [PackageIssueDto]}`; `413` over 1 GiB; `400` without a `file` part |
| `POST /api/campaigns/import` | the same | `201` `ImportedCampaignDto {campaign: CampaignDto, warnings: [PackageIssueDto]}`; `400` problem `package-rejected` with `errors: [PackageIssueDto]`; `413` problem `payload-too-large` with "El fichero supera el límite de 1 GB" |

- `PackageIssueDto {file: String, line: Int?, message: String}`.
- A `Content-Length` over 1 GiB is answered `413` before reading the body (FR-021).
- `CampaignGateway` gains `portability` (the three use cases). Regenerate `openapi/openapi.json` and
  `web/src/api/schema.d.ts`.

### 2.7 Composition root (T04)

- `settings.gradle.kts`: `:features:portability` (created by T03); `apps/api` and `adapters/rest` depend on it;
  `adapters/files` and `adapters/markdown` depend on it for its ports.
- `PortabilityWiring` in `apps/api`: `CampaignPorting` over `databases.withCampaign` with the campaign's describers'
  contributors plus those of `links` and `knowledge`; `MentionLinks` over `SyncMentions`; `CampaignIndex.rebuild()`
  reindexes every entity document and rebuilds the relation index; `PackageImages` over the images use cases;
  `NewCampaigns` over §2.6; temporary files under `<data folder>/tmp/` (emptied at start-up).
- A test that every registered describer's contributor owns at least `nombre`/`titulo`, and that every key name is
  unique per type across contributors.
- `format/v1/FORMATO.md` and `format/v1/esquema.json` in the repository, generated from the real contributors; a test
  fails when they drift and a Gradle task `formatUpdate` rewrites them (as `openApiCheck` / `openApiUpdate`).

### 2.8 Web (T05)

| Component | Contract |
|-----------|----------|
| `web/src/features/portability/ExportButton.tsx` | In the header of `CampaignShell.tsx`: "Exportar campaña"; fetches `/export`, busy (`loading`, disabled) until the file is received, then downloads it with the name of `Content-Disposition` (FR-001). An error shows the problem's message |
| `web/src/features/portability/ImportDialog.tsx` | Opened by "Importar campaña" next to "Nueva campaña" in `CampaignListPage.tsx`. Title "Importar campaña"; "Elegir fichero" (`FileButton`, `accept=".zip,application/zip"`) and a drop area "o arrastra un fichero aquí"; the chosen file's name; actions "Comprobar" and "Importar" (disabled without a file). While working: "Comprobando…" / "Importando…", actions disabled. Results in the dialog: "El fichero se puede importar" with the warnings; "El fichero no se puede importar" with the errors (check); "No se ha importado nada" with the errors (import); each issue as `<file>, línea <n>: <message>` (without line: `<file>: <message>`). Success: closes, navigates to the new campaign and passes the warnings |
| `web/src/features/portability/ImportWarningsDialog.tsx` | In the opened campaign, when there are warnings: "Campaña importada con avisos", the list, "Entendido" (FR-013) |
| `usePortability.ts` | `exportCampaign`, `checkPackage`, `importPackage` (plain `fetch` + `FormData`, as the image upload); import invalidates the campaign list |
| i18n | `es.json` keys for every text above |

The drop area reuses the pattern of `UploadArea` (spec 012) without changing it.

## 3. Data model: format v1

No migration (NFR-002). The format (spec FR-002-FR-012; the owner reviews this list, spec §8):

**Every entity file:** `id` (UUID, optional on import), `tipo` (required), then the owners' keys, `creado` and
`modificado` (times, optional on import: the import time). A key without value is not written; a flag `false` is not
written, except `activo`. Lists keep the stored order.

| `tipo` | Header keys (owner) | Body sections, in order |
|--------|---------------------|-------------------------|
| `pj` | `nombre`*, `distintivo`, `jugador`, `activo`, `roles` [texts], `retrato` (image) (PCs); `conoce` [locations], `miembro_de` [organizations], `clases` [classes], `relaciones` (links); `sabe` [entries `origen` (path) or `origen_id`, `nombre_origen`*, `copiado`*] (knowledge) | `## Descripción corta`, `## Vínculos` (bonds), `## Lo que sabe` |
| `pnj` | `nombre`*, `distintivo`, `roles`, `relacion_con_la_party` (`desconocido`, `aliado`, `acompañante`, `ex-acompañante`, `enemigo`), `estado_narrativo` (`vivo`, `herido`, `desaparecido`, `muerto`), `retrato` (NPCs); `frecuenta` [locations], `miembro_de`, `clases`, `actitudes` [entries `pj`*, `actitud`* (`confía`, `neutral`, `desconfía`, `hostil`), `nota`, `destacada_por`], `relaciones` (links) | `## Descripción`, `## Motivaciones`, `## Secreto (solo DM)` |
| `ubicacion` | `nombre`*, `distintivo`, `tipos` [texts], `dentro_de` (location) (locations); `relaciones` (links); `conocimiento_comun_modificado` (knowledge) | `## Descripción`, `## Conocimiento común`, `## Secreto (solo DM)` |
| `organizacion` | `nombre`*, `distintivo`, `tipos` (organizations); `opera_en` [locations], `relaciones` (links); `conocimiento_comun_modificado` (knowledge) | `## Descripción`, `## Conocimiento común`, `## Secreto (solo DM)` |
| `informacion` | `titulo`, `borrador`, `rumor` (information); `sobre` [PCs, NPCs, locations, organizations], `relaciones` (links) | the text, without heading (required) |
| `clase` | `nombre`* (classes); `relaciones` (links); `conocimiento_comun_modificado` (knowledge) | `## Conocimiento común` |

- **Reference lists** (`conoce`, `frecuenta`, `miembro_de`, `opera_en`, `clases`, `sobre`): each item an entry
  `{id, destino*, destacada_por: [PCs]}` (G04, 2026-12-09); `destacada_por` only when a PC highlighted it. Import
  also accepts a bare path. `actitudes` entries start with `id` too.
- **Link ids (G04):** every entry of a link list and of `relaciones` is written with the link's `id` first. On import
  `id` is optional (missing → a new UUIDv7); a link id repeated in the package is an error (FR-017).
- **`relaciones`** entries: `id`, `destino`*, `etiqueta`*, `etiqueta_inversa`, `categorias` [texts], `vigencia` (`vigente`,
  `pasada`, `futura`; `sin_indicar` is not written), `borrador`, `destacada`, `descripcion` (long text),
  `destacada_por`, `creado`, `modificado`. Written in the file of the relation's source.
- **`Vínculos` readings** (from source / from target): `conoce` / `la conocen`, `frecuenta` / `la frecuentan`,
  `miembro de` / `miembros`, `opera en` / `operan aquí`, `actitud hacia` / `actitud de`, `sobre` / `información`,
  `clase` / `la tienen`, `dentro de` / `contiene`, a relation's label / its inverse label (or the label),
  `menciona` / `la mencionan`.
- **`Campaña.md`**: `formato`* (`1`), `alcance` (`completa`, `parcial`), `nombre`*, `imagenes` [entries `id`,
  `nombre`*, `fichero`* (path), `subida` (time)]; body `## Descripción`, `## Índice` (generated).

## 4. Test strategy

As in plan 012 §4, with tag `@spec-013`:

- T02 writes every scenario of spec §6 (and the additions of §9) with tags `@spec-013 @FR-nnn @Tnn @pending` plus
  `@api` or `@ui`;
- `@api` scenarios are `@T04` (they need the routes); T04 removes their `@pending`. `@ui` scenarios are `@T05`;
- at `build-done` no `@pending` remains.

Packages in tests are built in the test code (a small builder over `java.util.zip` in the steps, and the engine's
export), never committed as binaries; images from bytes (valid 1×1 PNG/JPEG/WebP).

| Level | Additions in this spec |
|-------|------------------------|
| Unit (each contributor, T01) | export of a full entity (every key and section); import of the exported parts gives the same entity (ids, times, texts, order); owners' checks (name rules, repeated names, `dentro_de` cycle, repeated link, wrong target type, label rules); copies of a deleted source; images `ImportImage` (format, size, digest, file, row) |
| Unit (`features/portability`, T03) | `FileNames` (FR-004 cases: homonyms, disambiguator, `(2)`, characters, 100 cut, untitled 60, case-insensitive collisions); `PackagePaths` (root, relative, id, `..` inside the package); `MarkdownBody` (sections, escape and unescape, portrait line, `Lo que sabe`, `Vínculos` ignored); `InlineLinks` (both ways, absent target, self link, other links kept); shape checks (every kind, required, choices message, unknown key); check and import with fake contributors (all errors listed, nothing written on error, `discard` on failure, order of contributors); determinism (two exports, same bytes); `FormatDocuments` (schema covers every key) |
| Integration (`adapters/files`, `adapters/markdown`, T03) | §2.4 and §2.5 |
| `core/campaign` (T04) | `ImportedCampaignName` (FR-015 sequence, 120 cut); prepare/publish/discard |
| REST / `apps/api` (T04) | the three routes with `testApplication`: download headers, `Content-Disposition` with accents, 413 by `Content-Length` and by stream, 400 without part, 400 with the issue list, 201 with warnings; a failed import leaves no campaign folder and no temporary file (NFR-003); round trip of a campaign with every kind of data (FR-022); the format documents drift test; every example of `FORMATO.md` validates against `esquema.json` and imports (FR-012) |
| Performance (NFR-004, T04) | `PortabilityPerformanceTest` in `apps/api`: 1 000 entities and information items, 3 000 links and relations, 100 images of 1 MiB: export < 10 s, check < 10 s, import < 20 s; times printed; 3× on CI |
| Acceptance `@api`, E2E `@ui` | The scenarios of spec §6 and §9; every e2e test creates its own campaign; downloads with Playwright's `download` event; uploads with `setInputFiles` from a buffer built in the test |
| Architecture | NFR-001 keeps passing with the new module; `features/portability` imports no feature (existing Konsist rules) |

## 5. Risks and mitigations

| Risk | Mitigation |
|------|------------|
| T01 is wide (eight contributors) | Every contributor follows one pattern, shown by the first (`npcs`); the brief lists the keys of §3 per owner; contributors are independent files |
| The engine is built before the real contributors meet it | T03 tests with fake contributors that follow §2.1; T04's round-trip test with every real contributor (FR-022) and the examples test (FR-012) are the end-to-end checks before the web |
| YAML surprises (`no` read as false, numbers, dates) | The writer quotes any scalar YAML would not read back as the same string; the reader keeps every scalar's original text and portability interprets it by the key's kind; round-trip tests (§2.5) |
| A mention whose target was renamed by hand in the package | Import writes the canonical token with the target's name from its file (`nameOf`), as `SyncMentions` would |
| A large export blocks the campaign for other requests | The zip is built into a temporary file under the campaign lock (one user, spec 004 §8) and streamed after releasing it |
| The OpenAPI compiler extension does not describe a binary answer or multipart | As spec 012: document them with the `describe {}` API, or plain `fetch` in the web; the report says how they appear |
| Kotlin incremental compile drops OpenAPI metadata | Clean-build `adapters/rest` and `apps/api` before `openApiCheck` |
| Downloads in Playwright and in the dev proxy | The e2e waits on the `download` event and reads the file; the manual test covers a real browser |

## 6. Out of scope (technical)

- Partial export, merge, other formats (spec §3); a format version 2.
- Any change to the web's existing upload components beyond reusing their pattern.
- Extracting packages to disk; streaming YAML; background or resumable imports.
- No CI, `scripts/`, hooks or convention plugin changes; no new Konsist rule.

## 7. Task breakdown guidance

- **Order:** T01 and T02 in parallel; T03 after T01 (the contract); T04 after T02 and T03; T05 after T04 (the web
  client). T06 (link ids, G04, found at the T04 merge) after T04 and before T05.
- **Shared files:**
  - `core/entity-graph` only in T01; `core/campaign` only in T04;
  - `settings.gradle.kts`: T03 adds `:features:portability`; T04 adds the dependencies of `apps/api` and
    `adapters/rest`;
  - `gradle/libs.versions.toml`: T03 (snakeyaml-engine), T04 (the schema validator);
  - `adapters/files/` and `adapters/markdown/` in T03; the contract files only in T04;
  - `tests/acceptance/src/test/kotlin/` in T02; fixes to the steps after merge are the orchestrator's;
  - `web/src/` and `web/e2e/` in T05.
- **Briefs:** from `docs/templates/agent-brief.md`. T02's brief links `decisions.md`; the implementers' do not.
  T01's brief allows `EntityDescriber.kt` and a new `Portable.kt` in `core/entity-graph`; T04's allows
  `core/campaign/src/`.
- **The orchestrator does itself:** contract regeneration and merge conflicts; leftover `@pending`; status updates and
  fixes up to ~50 lines (regression test first); US-022 and US-023 to `done` and roadmap row 10 at the end.
- **After each merge:** always `scripts/test.sh`; after T01 and T03 their module levels; after T04
  `scripts/test.sh acceptance` and `scripts/test.sh e2e`; after T05 `scripts/test.sh web` and `scripts/test.sh e2e`;
  `acceptance` and `e2e` again before `build-done`.
- **Before the review:** the owner's manual test of every FR (NFR-009), from a script of steps per FR written by the
  orchestrator after T05 (with the package opened in a Markdown editor); its result is recorded in the spec.
- **Checkpoints:** `plan-approved` before T01; `build-done` after T05, the manual test and the `@pending` check;
  `review-passed`; `merged`.
- **Size:** 5 tasks, spec of size L.

## 8. Traceability (second reading, before launching any task)

> Filled by the orchestrator against the code and the spec §6 titles; checked again after T02 (its final titles
> replace these). Every sentence of every FR that states a behaviour gets a row.

Feature files: **EXP** = `tests/acceptance/features/portability/export.feature`; **IMP** =
`tests/acceptance/features/portability/import.feature`; **JN** = `tests/acceptance/features/journeys/portability.feature`.

| FR (sentence) | Scenario(s) | Task (`@Tnn`) | Scenario's file in that task's Allowed files | Fixed UI texts / §8 assumptions for the brief |
|---------------|-------------|---------------|----------------------------------------------|-----------------------------------------------|
| FR-001 button in the campaign header; downloads `<name>.zip` | `@ui` "Exportar campaña descarga un .zip"; walkthrough 1 | T05 | EXP, JN | "Exportar campaña" |
| FR-001 the whole campaign (every kind of data listed) | "La exportación trae toda la campaña" | T01, T03, T04 | EXP | §3 |
| FR-001 busy while being built | `@ui` "Exportar campaña descarga un .zip"; Vitest of `ExportButton` | T05 | EXP | busy = loading, disabled |
| FR-002 layout; empty folders left out | "La exportación trae toda la campaña"; "Una carpeta sin nada no se incluye" | T03, T04 | EXP | `clases/` (G01) |
| FR-003 `Campaña.md` header and body (description, index by type, sorted by name) | "Campaña.md lleva formato, alcance, imágenes e índice" | T03, T04 | EXP | `## Descripción`, `## Índice` (§9) |
| FR-004 names, disambiguator, `(2)`, characters, untitled information, images | "Ficheros con el nombre de la entidad"; "Dos homónimos llevan su distintivo"; "Caracteres no válidos se sustituyen"; "Información sin título" | T03, T04 | EXP | 60, 100, `sin nombre` (§9) |
| FR-005 header keys, Spanish values, empty left out | "Cabecera con claves en español" | T01, T03, T04 | EXP | §3 |
| FR-006 sections with labels, order, Markdown as stored; escape; portrait line | "Textos en secciones"; "Una línea igual a un encabezado se escapa"; "Cabecera con claves en español" (portrait line) | T01, T03, T04 | EXP | — |
| FR-007 each link once in its source, path, every attribute and its `id` (G04); `dentro_de`; classes by path | "Cada vínculo una vez, en el origen"; "Relaciones libres con todos sus datos" | T01, T03, T04, T06 | EXP | §3 |
| FR-007 `Vínculos` section, both directions and mentions | "La sección Vínculos en los dos sentidos" | T03, T04 | EXP | readings of §3 |
| FR-008 secret section | "El secreto en su sección" | T01, T04 | EXP | `## Secreto (solo DM)` |
| FR-009 mentions as relative links with current name | "Las menciones son enlaces relativos"; walkthrough 1 | T03, T04, T05 | EXP, JN | — |
| FR-010 blocks of locations, organizations, classes; PC copies with header list and `Lo que sabe`; out-of-date not written | "Bloques y copias de conocimiento común"; walkthrough 1 | T01, T03, T04 | EXP, JN | — |
| FR-010 copy of a deleted source kept (G02) | "La copia de un origen borrado se conserva" | T01, T03, T04 | IMP | `origen_id` |
| FR-011 two exports give the same files | "Exportar dos veces da lo mismo"; determinism unit test | T03, T04 | EXP | fixed entry time |
| FR-012 `FORMATO.md` and `esquema.json` in the package and the repository | "El paquete lleva FORMATO.md y esquema.json"; drift and examples tests | T03, T04 | EXP | `format/v1/` (§9) |
| FR-013 "Importar campaña" next to "Nueva campaña"; dialog with picker, drop area, "Comprobar", "Importar" | `@ui` "Comprobar sin importar"; `@ui` "Importar abre la campaña nueva"; walkthrough 2, 3 | T05 | IMP, JN | "Importar campaña", "Elegir fichero", "o arrastra un fichero aquí", "Comprobar", "Importar" |
| FR-013 success closes, opens the campaign; warnings dialog | `@ui` "Importar abre la campaña nueva"; `@ui` "Avisos tras importar"; walkthrough 2, 3 | T05 | IMP, JN | "Campaña importada con avisos", "Entendido" |
| FR-013 "Importando…" / "Comprobando…", actions disabled | `@ui` "Importar abre la campaña nueva"; Vitest | T05 | IMP | "Importando…", "Comprobando…" |
| FR-014 new campaign with every element, ids (links included, G04) and times kept; name from `Campaña.md` | "Importar crea una campaña nueva con los mismos ids" | T01, T03, T04, T06 | IMP | — |
| FR-014 search documents and mention links built | "Importar crea una campaña nueva con los mismos ids" (search and "Mencionada en" after import) | T03, T04 | IMP | — |
| FR-015 `(importada)`, `(importada 2)` | "Nombre ya usado: (importada), (importada 2)"; walkthrough 2 | T04 | IMP, JN | — |
| FR-016 "Comprobar" creates nothing; "se puede importar" with warnings or errors | "Comprobar no crea nada" (`@api`, §9); `@ui` "Comprobar sin importar"; walkthrough 3 | T04, T05 | IMP, JN | "El fichero se puede importar", "El fichero no se puede importar" (§9) |
| FR-017 all or nothing, every error with file, line, message | "Con errores no se crea nada y se listan todos"; walkthrough 3 | T03, T04, T05 | IMP, JN | "No se ha importado nada"; message of FR-017 |
| FR-017 each error case | "Un fichero que no es .zip"; "Sin Campaña.md"; "Versión más nueva"; "YAML no válido con su línea"; "Valor no admitido"; "Ids repetidos"; "Nombres repetidos"; "Imagen no válida"; "Ruta fuera del paquete" | T03, T04 | IMP | "Este fichero es de una versión más nueva de la aplicación" |
| FR-018 hand edits applied; file without id → new entity; missing file → absent | "Un texto editado a mano se aplica"; "Un fichero sin id crea una entidad"; "Un fichero borrado no se importa"; walkthrough 3 | T03, T04 | IMP, JN | — |
| FR-018 references by root path, relative path or id | "Referencias por ruta, ruta relativa o id" | T03, T04 | IMP | — |
| FR-018 a link to an entity file or `entity:<uuid>` becomes a mention; others stay | "Un enlace a otro fichero es una mención" | T03, T04 | IMP | — |
| FR-019 warnings (absent reference, unknown key, file outside layout, `alcance: parcial`, identical images); `Vínculos` and portrait line ignored silently | "Referencia a algo ausente: aviso"; "Clave desconocida: aviso"; "Fichero fuera de sitio: aviso"; "Alcance parcial se importa"; "Dos imágenes iguales: aviso, se importa una"; walkthrough 3 | T03, T04 | IMP, JN | message of walkthrough 3 |
| FR-020 out of date recomputed | "Desactualizado se recalcula al importar" | T01, T04 | IMP | — |
| FR-021 over 1 GB rejected before reading | "Más de 1 GB"; REST test | T04 | IMP | "El fichero supera el límite de 1 GB"; 1 GiB (§9) |
| FR-022 import + re-export gives the same files | "Importar y reexportar da lo mismo"; round-trip test in `apps/api` | T04 | IMP | — |
| NFR-001 module layout | architecture tests | T01, T03, T04 | — | — |
| NFR-003 package safety | adapter tests (§2.4, §2.5); REST test of no folder left | T03, T04 | — | 20 000 entries, 2 GiB |
| NFR-004 performance | `PortabilityPerformanceTest` | T04 | — | 10 s, 10 s, 20 s |
| NFR-005 problem details with the issue list; OpenAPI | REST tests; `openApiCheck` | T04 | — | `package-rejected` |
| NFR-006 keyboard only | `@ui` "Exportar e importar solo con el teclado" (§9) | T05 | IMP | — |
| NFR-007 dependencies | licence check; T03 and T04 reports | T03, T04 | — | §1 table |
| Walkthrough 1 | `@ui` "Copia de seguridad de La Costa Rota" | T05 | JN | — |
| Walkthrough 2, 3 | `@ui` "La restauro en otro ordenador"; `@ui` "La edito a mano y me equivoco" | T05 | JN | — |

## 9. Agent-introduced assumptions

> Amended on 2026-12-09 by the owner's answer G04 (link ids in the format, §3; task T06).
> Approved by the owner on 2026-12-08 as written, including the format v1 key list of §3 and the **New**
> assumptions below ("Apruebo el plan y las claves tal como están").

- Spec gaps G01-G03 found while planning; the owner answered them and the spec was amended (`decisions.md`).
- The contract of §2.1: contributors per feature plus `links` and `knowledge`; `EntityDescriber.porting` without
  default; `id` and `tipo` owned by portability.
- The format's documents are generated from the contributors' declarations; the examples of `FORMATO.md` come from a
  fixed sample campaign exported by the engine.
- Fixed links carry no time in the format; lists keep creation order and import recreates it (§1).
- Images through a port of portability wired to `features/images`; the digest and the format check stay in their
  owners.
- The zip is read from a temporary file and never extracted; entries carry the fixed time 1980-01-01T00:00:00.
- Temporary files under `<data folder>/tmp/`, emptied at start-up.
- The repository copies live in `format/v1/` (a root folder, as `openapi/`), kept by a drift test and `formatUpdate`.
- Routes: `GET /api/campaigns/{campaignId}/export`, `POST /api/campaigns/import/check`, `POST /api/campaigns/import`;
  problem slug `package-rejected` (400) and the existing `payload-too-large` (413).
- 1 GB is 1 GiB (1 073 741 824 bytes); 2 GB is 2 GiB (as 10 MB was 10 MiB in spec 012).
- New libraries of §1 (snakeyaml-engine; a JSON Schema validator for tests only).
- **New:** header keys are ASCII snake case (`relacion_con_la_party`, `categorias`); values keep accents (§3).
- **New:** the key list of §3, including `conoce` for a PC's known locations (the sheet says "Ubicaciones conocidas"),
  `sabe` for its copies, `conocimiento_comun_modificado`, `destacada` and `destacada_por`, and the readings of the
  `Vínculos` section.
- **New:** a reference list item is a path, or an entry with `destino` when it has highlights.
- **New:** a flag `false` is not written, except `activo`; `vigencia: sin_indicar` is not written.
- **New:** `Campaña.md` body: `## Descripción` and a generated `## Índice` (with `### PJs`, `### PNJs`…), ignored on
  import like the `Vínculos` section.
- **New:** `tipo` must match the folder (error); a file without header is an error ("falta la cabecera").
- **New:** an empty file name after cleaning is `sin nombre`; untitled information is cut at a word.
- **New:** in "Lo que sabe", a copy of a deleted source is headed by its name without a link.
- **New:** "Comprobar" with errors shows "El fichero no se puede importar" (spec FR-016 does not fix that heading);
  each issue reads `<file>, línea <n>: <message>`.
- **New:** the import dialog's picker button is "Elegir fichero"; the dialog's title is "Importar campaña".
- **New:** the export downloads through `fetch` (so the button can show it is busy) and takes the file name from
  `Content-Disposition`.
- **New:** scenarios not titled in spec §6: `@api` "Comprobar no crea nada"; `@ui` "Exportar e importar solo con el
  teclado".
