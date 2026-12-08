---
spec: "012"
status: approved         # draft | approved | superseded
---

# Plan — Spec 012 Campaign images

> The HOW. The spec is the WHAT. If writing this plan reveals a gap in the spec,
> fix the spec first.

## 1. Approach

Spec 012 adds the first stored files of the app. The backend gains two modules (`features/images`,
`adapters/files`), one migration and the portrait of NPCs and PCs; the web gains a portrait component, the portrait
dialog, the enlarged view and the "Imágenes" section.

**Key ideas:**

- **The portrait is a column of the NPC and of the PC** (the open choice of spec §8, decided here within NFR-001).
  `npcs` and `player-characters` each own the portrait of their entities: `portrait_image_id` on `npc` and
  `player_character`. Why this and not a table in `features/images`:
  - every read of an NPC or a PC already goes through its feature, so lists, sheets and the summaries of the
    describers (every group row, through `EntitySummary`) carry the portrait without a new join across features;
  - deleting an NPC or a PC takes its portrait use with the row (FR-014) with no new port;
  - `features/images` reads "used by" and clears portraits through one port, `PortraitUses`, wired in `apps/api` to
    both repositories (FR-011, FR-013).
- **`EntitySummary` carries the portrait** (`portraitImageId: Uuid? = null`), the only `core/**` change (NFR-001).
  `NpcDescriber` and `PcDescriber` fill it; every other describer leaves it null. Every REST DTO built from a
  summary or from an NPC or PC reference gains an optional `portraitImageId` (§2.4), so each group of spec 011 that
  lists NPCs or PCs gets it without new reads (FR-005, FR-010).
- **Files: one port, one adapter.** `features/images` declares `ImageFiles` (write, read, delete and the content
  digest); `adapters/files` implements it over `<campaign folder>/images/<imageId>.<ext>` (ADR-0010). The folder is
  `CampaignDatabases.folderOf(campaignId)`, so deleting a campaign already deletes its images (FR-015). The
  uploaded file name is only used for the image's name, never as a path (NFR-003).
- **Format by content.** `ImageFormat.detect(bytes)` reads the magic bytes: PNG `89 50 4E 47 0D 0A 1A 0A`, JPEG
  `FF D8 FF`, WebP `RIFF????WEBP`. Anything else is `415` (FR-002, NFR-003). The limit is 10 MiB
  (10 485 760 bytes); the REST layer stops reading after limit + 1 bytes, so a large upload never fills memory.
- **Identical files once.** The content digest is SHA-256 (`java.security.MessageDigest`, in `adapters/files`
  because application code may not import `java.*`). The `content_hash` column is unique; an upload whose digest
  exists answers that image with `existing: true` and stores nothing (FR-003).
- **Write order.** Upload: size, format, digest, look-up; then write the file (temp file + atomic move), then
  insert the row in a transaction; if the insert fails, the file is deleted. Delete (FR-013): in one
  `TransactionRunner` transaction clear the portraits of every NPC and PC that use the image and delete the row;
  after the commit delete the file (a file left after a failed delete is harmless; it is never served without its
  row).
- **No thumbnails** (spec §8): lists and grids load the original with `loading="lazy"`; the content route answers
  `Cache-Control: private, max-age=31536000, immutable` and an `ETag` (the digest), since an image id never changes
  its bytes (NFR-004).
- **Web without new dependencies.** The drop area is a plain element with the native drag events and Mantine's
  `FileButton`; `@mantine/dropzone` is not added. The upload sends `FormData` through `openapi-fetch` with a body
  serializer (or plain `fetch` if the generated types do not describe multipart; §5).

**Tasks:**

1. **T01 Backend:** migration, `features/images`, `adapters/files`, portraits in `npcs` and `player-characters`,
   `EntitySummary`, routes and DTOs, wiring, the performance test (NFR-004), the regenerated contract and web
   client.
2. **T02 Scenarios** (test-writer), in parallel with T01: the `.feature` files of spec §6 and the Cucumber steps of
   the `@api` scenarios, all `@pending`.
3. **T03 Web — portraits:** the portrait on sheets, lists and group rows; the portrait dialog with upload, grid
   and filter; the enlarged view; the Playwright specs of its `@ui` scenarios and of walkthrough case 1.
4. **T04 Web — the "Imágenes" section:** navigation entry and route, gallery grid with "Usada por", multiple
   upload, rename, delete with confirmation; the Playwright specs of its `@ui` scenarios and of walkthrough cases 2,
   3 and 4.

Then the owner's manual test of every FR (NFR-009), then the review.

**New dependencies:** none. Ktor's multipart support is part of `ktor-server-core` (already a dependency); SHA-256
and the file system are the JDK's. A task that thinks it needs one stops and reports it (NFR-007).

## 2. Components and contracts

### 2.1 `features/images` (T01, new module)

| Part | Contents |
|------|----------|
| `domain/Image` | `Image(id: Uuid, name: String, format: ImageFormat, sizeBytes: Long, contentHash: String, uploadedAt: Instant)` |
| `domain/ImageFormat` | `PNG`, `JPEG`, `WEBP`, each with `mediaType` and `extension` (`png`, `jpg`, `webp`); `detect(bytes): ImageFormat?` by magic bytes |
| `domain/ImageName` | `fromFileName(fileName: String?)`: keeps what follows the last `/` or `\`, drops the last `.ext`, trims, cuts to `TextRules.NAME_MAX` (120); empty → "Imagen" (FR-004). Rename uses the spec 004 name rules (1-120, trimmed) |
| `MAX_IMAGE_BYTES` | `10 * 1024 * 1024` |
| Ports | `ImageRepository` (`insert`, `find(id)`, `findByHash(hash)`, `all()` newest first, `rename(id, name)`, `delete(id)`); `ImageFiles` (`digest(bytes): String`, `write(id, format, bytes)`, `read(id, format): ByteArray`, `delete(id, format)`); `PortraitUses` (`all(): List<PortraitUse(imageId, user: EntitySummary)>`, `ofImage(imageId): List<EntitySummary>`, `clear(imageId)`) |
| Use cases (`ImageUseCases`) | `UploadImage(fileName, bytes): UploadedImage(image, existing)` (throws `ImageTooLarge`, `UnsupportedImageFormat`); `ListImages(): List<GalleryImage(image, usedBy: List<EntitySummary>)>` newest first, `usedBy` by name ignoring case and accents (`NameKey`); `ImageContent(id): Pair<Image, ByteArray>`; `RenameImage(id, name): Image`; `DeleteImage(id)` (§1 write order); `ImageExists(id): Boolean` (for the portrait ports). Unknown id → `ImageNotFound` |

`features/images` imports only `core/*` and the stdlib (architecture rules). It owns no entity, implements no
`EntityDescriber` and writes no search document (FR-016).

### 2.2 `adapters/files` (T01, new module)

`CampaignImageFiles(folder: Path) : ImageFiles` — files at `<folder>/images/<id>.<extension>`; the `images` folder
is created on the first write; `write` goes to a temp file in the same folder and moves it atomically; `delete` of a
missing file is a no-op; `digest` is SHA-256 in lower-case hex. The id comes from the domain (a `Uuid`), never from a
request string. Integration tests in a temporary folder (write/read/delete, atomic write, missing file, the path
never leaves `<folder>/images/`).

### 2.3 Portraits in `npcs` and `player-characters` (T01)

| Part | Contents |
|------|----------|
| Domain | `Npc.portraitImageId: Uuid?`, `NpcRef.portraitImageId`; the same on `PlayerCharacter` and its reference |
| Repository | `setPortrait(id, imageId: Uuid?)`, `withPortrait(): List<…>` (rows with a portrait), `clearPortrait(imageId)`; the general update does not touch the portrait |
| Port | `PortraitImages` (`fun interface`, `exists(imageId): Boolean`), wired to `ImageExists` in `apps/api` |
| Use cases | `SetNpcPortrait(npcId, imageId)` / `RemoveNpcPortrait(npcId)` and the PC equivalents; unknown entity or image → not found (404, FR-015). Setting a portrait does not change `updatedAt` and does not reindex search (§9) |
| Describers | `NpcDescriber.summary` and `PcDescriber.summary` set `portraitImageId` |

Deleting an NPC or a PC (spec 007) is unchanged: the column goes with the row (FR-014).

### 2.4 REST (T01)

Routes in a new `ImageRoutes.kt` (and the portrait routes beside the NPC and PC routes), under
`/api/campaigns/{campaignId}`:

| Route | Request | Answer |
|-------|---------|--------|
| `POST /images` | `multipart/form-data`, one part `file` | `201` new / `200` existing, `UploadedImageDto {image: ImageDto, existing: Boolean}`; `413` over 10 MiB; `415` not PNG/JPEG/WebP; `400` without a `file` part |
| `GET /images` | — | `[ImageDto]`, newest first |
| `GET /images/{imageId}/content` | — | the bytes; `Content-Type` of the stored format, `X-Content-Type-Options: nosniff`, `Cache-Control: private, max-age=31536000, immutable`, `ETag`; `If-None-Match` with the same tag → `304` |
| `PATCH /images/{imageId}` | `{name}` | `ImageDto`; `400` (`validation-failed`) for an empty or too long name |
| `DELETE /images/{imageId}` | — | `204` |
| `PUT /npcs/{npcId}/portrait`, `PUT /player-characters/{pcId}/portrait` | `{imageId}` | `204`; `400` for a missing or malformed id; `404` unknown entity or image |
| `DELETE /npcs/{npcId}/portrait`, `DELETE /player-characters/{pcId}/portrait` | — | `204` (also when it had none); `404` unknown entity |

- `ImageDto {id, name, format: "PNG"|"JPEG"|"WEBP", sizeBytes, uploadedAt, usedBy: [ImageUserDto {id, type: "NPC"|"PC", name, disambiguator}]}`.
- New problem slugs `unsupported-media-type` (415) and `payload-too-large` (413) beside those of plan 004 §2.6
  (NFR-005). Unknown image id → `not-found`.
- **`portraitImageId: String?`** (optional, null when none) is added to every DTO that may hold an NPC or a PC:
  `NpcRefDto`, `NpcDto`, `PlayerCharacterRefDto`, `PlayerCharacterDto`, `PcRefDto`, `EntityRefDto`, `MemberDto`,
  `RelationEndDto`, `AboutEntityDto`, `ClassHolderDto`, the mention-source DTO, and any other DTO T01 finds that
  lists NPCs or PCs in a sheet group (listed in its report). Search results and the entity selector are not changed
  (spec §3).
- `CampaignServices` gains `images: ImageUseCases`; the NPC and PC use-case holders gain the portrait use cases.
- Regenerate `openapi/openapi.json` and `web/src/api/schema.d.ts`.

### 2.5 Composition root (T01)

- `settings.gradle.kts`: `:features:images`, `:adapters:files`; `apps/api` and `adapters/rest` depend on
  `:features:images`; `apps/api` on `:adapters:files`.
- `CampaignWiring` builds `CampaignImageFiles(databases.folderOf(campaignId))`, the image use cases with
  `PortraitUses` over the NPC and PC repositories (names through the describers, so `EntitySummary` is the shape),
  and `PortraitImages` over `ImageExists`.
- The persistence adapter gains `images/SqliteImageRepository` and `image.sq`; `npc.sq` and
  `playerCharacter.sq` gain the portrait statements.

### 2.6 Web — portraits (T03)

| Component | Contract |
|-----------|----------|
| `web/src/components/Portrait.tsx` (replaces `PortraitSlot`) | Props `campaignId`, `imageId?: string \| null`, `size`, `name`. With an image: `<img src=…/images/{id}/content loading="lazy" decoding="async" alt="">` in a square box, `object-fit: cover` (FR-005); without: the dashed empty slot of spec 005. `imageUrl(campaignId, id)` builds the URL |
| `web/src/components/SheetPortrait.tsx` | 96 px at the top of the NPC and PC sheets, next to the name. Empty: a button "Poner retrato de <name>" that opens `PortraitDialog`; with a portrait: a button "Ver retrato de <name>" that opens `ImageViewer` with "Cambiar" (FR-005-FR-007, NFR-006) |
| `web/src/components/PortraitDialog.tsx` | Title "Retrato de <name>". Current portrait and "Quitar retrato" when it has one (FR-008); `UploadArea` (single file); "Imágenes de la campaña" with `ImageGrid` and "Filtrar por nombre". Picking or uploading calls `PUT …/portrait`, invalidates the world queries and closes; an upload error shows in the dialog, which stays open (FR-002); an existing file shows "Esta imagen ya estaba en la campaña" under the sheet's portrait once the dialog closes, and goes on (FR-003); `@mantine/notifications` is not added |
| `web/src/components/ImageViewer.tsx` | Modal over the page: the image as large as the window allows without exceeding its own size, the name, a close button "Cerrar", optional "Cambiar"; Esc, the close button or a click outside the image close it (FR-007) |
| `web/src/components/ImageGrid.tsx` | The grid of images (newest first, as the API returns them) with name; each image a button (Tab and Enter, NFR-006); `filterImages(images, text)` keeps names that contain the text ignoring case and accents (NFD, as `search`) |
| `web/src/components/UploadArea.tsx` | "Subir imagen" (`FileButton`, `accept="image/png,image/jpeg,image/webp"`) and the drop area "o arrastra un fichero aquí"; prop `multiple` (T04 uses it); each file is uploaded on its own; the messages of FR-002 by status `415` / `413` |
| `web/src/components/useImages.ts` | Query `GET /images`; mutations upload (`FormData`), set and remove portrait (NPC or PC), rename, delete; every write invalidates the images query and the world queries (`useInvalidateWorld`) so every place of FR-005 updates without reload (FR-010) |
| Places of the portrait | NPC and PC sheets (96); NPC list and PC list (28, before each name); every row of a sheet group whose item is an NPC or a PC (20): the groups of spec 011 §4 (location: "PNJs que la frecuentan", "PJs que la conocen"; organization: "Miembros"; class: "PJs y PNJs que la tienen"; NPC: "Actitud hacia los PJs"; PC tabs and "Destacadas": NPC rows; "Relaciones", "Sobre", "Mencionada en": rows whose item is an NPC or a PC) |
| i18n | `es.json` keys for every text of spec §4 FR-002-FR-008 and the accessible names of NFR-006 |

The shared pieces live in `web/src/components/` because the NPC and PC sheets (T03) and the section (T04) both use
them, as `SheetGroup` and `EntitySelect` do.

### 2.7 Web — the "Imágenes" section (T04)

| Component | Contract |
|-----------|----------|
| Route | `/campaigns/$campaignId/images` in `router.tsx`; "Imágenes" in `CampaignShell.tsx` after "Relaciones" (FR-011) |
| `web/src/features/images/ImagesPage.tsx` | `UploadArea multiple`, "Filtrar por nombre", the grid: thumbnail (a button that opens `ImageViewer` without "Cambiar"), name, "Usada por: " + links to the sheets (comma-separated) or "Sin usar"; empty: "Aún no hay imágenes en la campaña" under "Subir imagen". A failed file of a multiple upload shows its message with the file's name and does not stop the others |
| Menu | A menu button per image ("Acciones de <name>") with "Renombrar" and "Eliminar" (FR-012) |
| Rename | In place: a text field with the current name; Enter or blur saves (`PATCH`), Esc cancels; an empty name shows the spec 004 required-name message and keeps editing |
| Delete | Confirmation "¿Eliminar la imagen «<name>»?"; in use, also "Es el retrato de: <names>. Se quedarán sin retrato."; buttons "Eliminar" and "Cancelar" (FR-013) |

## 3. Data model

Migration `9.sqm` (NFR-002; `1.sqm`-`8.sqm` unchanged):

```sql
CREATE TABLE image (
    id TEXT NOT NULL PRIMARY KEY,
    name TEXT NOT NULL,
    format TEXT NOT NULL,          -- PNG | JPEG | WEBP
    size_bytes INTEGER NOT NULL,
    content_hash TEXT NOT NULL UNIQUE,
    uploaded_at INTEGER NOT NULL   -- as created_at of the other tables
);
CREATE INDEX image_uploaded_at ON image(uploaded_at);
ALTER TABLE npc ADD COLUMN portrait_image_id TEXT;
ALTER TABLE player_character ADD COLUMN portrait_image_id TEXT;
CREATE INDEX npc_portrait_image_id ON npc(portrait_image_id);
CREATE INDEX player_character_portrait_image_id ON player_character(portrait_image_id);
```

No foreign key from the portrait columns to `image`: integrity across features is kept by the use cases through
`PortraitUses` (ADR-0002), as other cross-feature references are. The file lives at
`<campaign folder>/images/<id>.<ext>`.

## 4. Test strategy

As in plan 011 §4, with tag `@spec-012`:

- T02 writes every scenario of spec §6 (and the additions of §8) with tags `@spec-012 @FR-nnn @Tnn @pending` plus
  `@api` or `@ui`;
- an implementation task removes `@pending` only from its own scenarios, once they pass. T01's scenarios are
  enabled by the orchestrator after T01 and T02 are both merged;
- at `build-done` no `@pending` remains.

Test files (images, PDFs, a file over 10 MiB) are built in the test code from bytes (a valid 1×1 PNG, JPEG and WebP,
a `%PDF` header), never committed as binaries.

| Level | Additions in this spec |
|-------|------------------------|
| Unit (`features/images`) | `ImageFormat.detect` (three formats, short input, a `.png` name with PDF bytes); `ImageName` (extension, path separators, 120 cut, empty → "Imagen"); `UploadImage` (too large, unsupported, existing hash, file deleted when the insert fails); `ListImages` order and `usedBy` order; `RenameImage` rules; `DeleteImage` clears portraits and deletes the file only after the commit, nothing changes when a port fails |
| Unit (`npcs`, `player-characters`) | set, change, remove portrait; unknown entity or image; describer summary carries it; delete unchanged |
| Integration (`adapters/files`, `adapters/persistence-sqlite`) | files of §2.2; `image.sq` queries; migration 9 on a database at version 8 keeps the NPCs and PCs |
| REST / `apps/api` | every route of §2.4 with `testApplication`: 201/200, 413 at limit + 1 and 200 at the limit, 415 with a `.png` name, 400 without a part, served headers and 304, a `../` file name stored as name only (NFR-003), 404 across campaigns; deleting a campaign removes its `images` folder (FR-015) |
| Performance (NFR-004) | `ImagesPerformanceTest` in `apps/api`: upload of 10 MiB < 2 s; `GET /images` with 200 images each used by up to 5 entities < 300 ms; `GET /npcs` with 200 NPCs with portraits < 300 ms; medians printed; 3× on CI |
| Web unit (Vitest) | `Portrait` (image vs empty slot, size, `loading="lazy"`); `SheetPortrait` names; `PortraitDialog` (pick, upload, error stays, existing message, "Quitar retrato" only with a portrait); `ImageViewer` (Esc, outside click, "Cambiar" optional); `filterImages` (case, accents); `UploadArea` (messages per status, multiple); `ImagesPage` (used by / unused, empty text, menu, rename Enter/Esc/blur, delete texts); one test per fixed text of spec §4 |
| Acceptance `@api`, E2E `@ui` | The scenarios of spec §6 and §8; every e2e test creates its own campaign |
| Architecture | NFR-001 keeps passing with the two new modules (the existing Konsist rules scan every `src/main` of `features` and `adapters`) |

Persistence changes: T01 also runs `scripts/test.sh e2e` (plan template rule).

## 5. Risks and mitigations

| Risk | Mitigation |
|------|------------|
| The Ktor OpenAPI compiler extension does not describe a multipart body or a binary answer | T01 documents them with the KDoc tags the extension reads, or with the `describe {}` API of `ktor-server-routing-openapi` (already a dependency), and reports what it used. The web may send the upload with plain `fetch` + `FormData` if the generated types lack the body |
| A large upload fills memory or the CIO server cuts it | REST reads at most limit + 1 bytes from the part's channel; the route test sends 10 MiB and 10 MiB + 1 |
| A file written but its row not inserted (or the reverse) | Write order of §1: file first, row in a transaction, file deleted on failure; delete removes the row first and the file after commit |
| 200 lazy images in a list each take the campaign lock | The content read is one row look-up and one file read; the e2e and the manual test check the lists; if slow, the plan adds thumbnails (spec §8) |
| Many group components render NPC or PC rows (spec 011) and one is missed | T03's brief lists the groups of §2.6; its report lists every component changed; the `@ui` scenario "El retrato en la ficha, el listado y los grupos" checks a location, an organization and a free relation |
| Dragging files in Playwright | Use a `DataTransfer` built in the page (`page.evaluateHandle`) and dispatch `drop`; the button path is covered by the other scenarios |
| Kotlin incremental compile drops OpenAPI metadata | Already fixed (`adapters/rest` compiles non-incrementally); clean-build `adapters/rest` and `apps/api` before `openApiCheck` |

## 6. Out of scope (technical)

- Thumbnails, image dimensions or any image decoding; any image library.
- Portraits in search results, the entity selector, the "Relaciones" section's own rows and the create forms
  (spec §3).
- Garbage collection of orphan files left by a failed delete.
- No CI, `scripts/`, hooks or convention plugin changes; no new Konsist rule (the existing ones cover the modules).

## 7. Task breakdown guidance

- **Order:** T01 and T02 in parallel; T03 after T01 (the web client) and T02 (the scenarios); T04 after T03 (it
  reuses `UploadArea`, `ImageGrid`, `ImageViewer` and `useImages`).
- **Shared files:**
  - the contract files only in T01;
  - `tests/acceptance/src/test/kotlin/` in T02; fixes to the steps after merge are the orchestrator's;
  - `web/src/` and `web/e2e/` in T03, then T04;
  - the `.feature` files are written by T02 and later only lose `@pending` or get step fixes.
- **Briefs:** from `docs/templates/agent-brief.md`. The test-writer's brief links `decisions.md` (it writes the
  walkthrough's `@ui` scenarios); the implementers' briefs do not. T01's brief explicitly allows
  `EntitySummary.kt` in `core/**`.
- **The orchestrator does itself:** contract regeneration and merge conflicts; enabling T01's scenarios after T01 and
  T02; leftover `@pending`; status updates and fixes up to ~50 lines (regression test first); US-016 to `done` at
  the end.
- **After each merge:** always `scripts/test.sh`; after T01, `scripts/test.sh acceptance` and `scripts/test.sh e2e`;
  after T03 and T04, `scripts/test.sh web` and `scripts/test.sh e2e`; `acceptance` and `e2e` again before
  `build-done`.
- **Before the review:** the owner's manual test of every FR (NFR-009), from a script of steps per FR written by the
  orchestrator after T04; its result is recorded in the spec.
- **Checkpoints:** `plan-approved` before T01; `build-done` after T04, the manual test and the `@pending` check;
  `review-passed`; `merged`.
- **Size:** 4 tasks, spec of size M.

## 8. Traceability (second reading, before launching any task)

> Filled by the orchestrator against the code and the spec §6 titles; checked again after T02 (its final titles
> replace these). Every sentence of every FR that states a behaviour gets a row.

Feature files: **IMG** = `tests/acceptance/features/images/images.feature`; **POR** =
`tests/acceptance/features/images/portraits.feature`; **JN** =
`tests/acceptance/features/journeys/campaign-images.feature`.

| FR (sentence) | Scenario(s) | Task (`@Tnn`) | Scenario's file in that task's Allowed files | Fixed UI texts / §8 assumptions for the brief |
|---------------|-------------|---------------|----------------------------------------------|-----------------------------------------------|
| FR-001 PNG, JPEG or WebP stored as an image of the campaign | "Subir una imagen PNG, JPEG o WebP" | T01 | IMG | — |
| FR-001 format told by content, not name | "Un fichero que no es imagen se rechaza aunque se llame .png" | T01 | IMG | magic bytes (§1) |
| FR-001 file in the campaign folder under a system name; metadata in the database | REST and adapter tests (NFR-003); "Subir una imagen PNG, JPEG o WebP" (name, format, size in the answer) | T01 | IMG | `<folder>/images/<id>.<ext>` |
| FR-002 not an image → 415 and the message | "Un fichero que no es imagen se rechaza aunque se llame .png"; `@ui` "El error de formato se muestra en el diálogo"; walkthrough 3 | T01, T03, T04 | IMG, JN | "Formato no admitido: usa PNG, JPEG o WebP" |
| FR-002 over 10 MB → 413 and the message | "Una imagen de más de 10 MB se rechaza"; Vitest of `UploadArea` | T01, T03 | IMG | "La imagen supera el límite de 10 MB"; 10 MiB (§9) |
| FR-002 a rejected upload leaves no file and no image | "Un fichero que no es imagen…", "Una imagen de más de 10 MB…" (gallery unchanged); unit test of `UploadImage` (no file written) | T01 | IMG | — |
| FR-003 same content → no new image, the existing one with its name | "Subir dos veces el mismo fichero no lo duplica" | T01 | IMG | SHA-256 (spec §8) |
| FR-003 the web says it and goes on (in the dialog it becomes the portrait) | `@ui` "Esta imagen ya estaba en la campaña"; walkthrough 3 | T03, T04 | IMG, JN | "Esta imagen ya estaba en la campaña" |
| FR-004 name = file name without extension, trimmed, cut to 120; empty → "Imagen"; names may repeat | "El nombre sale del fichero"; "Un fichero sin nombre útil se llama Imagen" | T01 | IMG | "Imagen" |
| FR-005 sheet 96 px next to the name; lists 28 px; group rows 20 px; centred crop | "La ficha y el listado traen el retrato"; "Los grupos de las fichas traen el retrato de PNJs y PJs"; `@ui` "El retrato en la ficha, el listado y los grupos"; walkthrough 1 | T01, T03 | POR, JN | sizes (spec §8); groups of plan §2.6 |
| FR-005 without portrait, the empty slot, NPCs included | `@ui` "Sin retrato se ve el hueco, también en PNJs"; walkthrough 1 | T03 | POR, JN | — |
| FR-006 empty slot opens "Retrato de <name>" with upload, drop area, grid newest first with names, filter | `@ui` "Elegir un retrato de las imágenes de la campaña"; `@ui` "Filtrar por nombre ignora mayúsculas y tildes"; walkthroughs 1, 2 | T03, T04 | POR, JN | "Retrato de Elira", "Subir imagen", "o arrastra un fichero aquí", "Imágenes de la campaña", "Filtrar por nombre" |
| FR-006 picking or uploading makes it the portrait and closes | "Poner un retrato a un PNJ y a un PJ" (`@api`, new §8); `@ui` "Elegir un retrato…"; walkthrough 1 | T01, T03 | POR, JN | — |
| FR-006 an upload error stays in the open dialog | `@ui` "El error de formato se muestra en el diálogo" | T03 | IMG | — |
| FR-007 clicking the portrait opens it enlarged, with name and "Cambiar"; Esc, close button, click outside close | `@ui` "Ver el retrato en grande y cerrarlo con Esc"; walkthrough 1 | T03 | POR, JN | "Cambiar", "Cerrar" (§9) |
| FR-007 "Cambiar" opens the dialog of FR-008 | walkthrough 2 | T04 | JN | — |
| FR-008 with a portrait: current portrait and "Quitar retrato"; another image replaces it | `@ui` "Con retrato, el diálogo ofrece Quitar retrato"; "Cambiar el retrato por otra imagen" (`@api`, new §8); walkthrough 2 | T01, T03, T04 | POR, JN | "Quitar retrato" |
| FR-009 removing one entity's portrait only; the image stays | "Quitar el retrato de uno no lo quita del otro"; walkthrough 2 | T01, T04 | POR, JN | — |
| FR-010 any number of users, one portrait per entity | "Quitar el retrato de uno no lo quita del otro"; "La galería dice quién usa cada imagen" | T01 | POR, IMG | — |
| FR-010 every place updates without reload | walkthrough 1 (sheet → list → location, in-app navigation); walkthrough 2 | T03, T04 | JN | — |
| FR-011 "Imágenes" after "Relaciones", own URL | `@ui` "Una galería vacía"; walkthrough 2 | T04 | IMG, JN | "Imágenes" |
| FR-011 upload several at once, each on its own | `@ui` "Subir varias imágenes a la vez desde la galería" (one dropped, one PDF among them) | T04 | IMG | multiple, failure does not stop the others (spec §8) |
| FR-011 grid newest first: thumbnail, name, "Usada por:" links or "Sin usar" | "La galería dice quién usa cada imagen"; walkthroughs 2, 4 | T01, T04 | IMG, JN | "Usada por:", "Sin usar"; names by alphabetical order (§9) |
| FR-011 clicking a thumbnail opens the enlarged view without "Cambiar" | `@ui` "Ver una imagen de la galería en grande" (new §8) | T04 | IMG | — |
| FR-011 empty gallery text | `@ui` "Una galería vacía" | T04 | IMG | "Aún no hay imágenes en la campaña" |
| FR-012 menu "Renombrar", "Eliminar"; rename 1-120, trimmed | "Renombrar una imagen"; "Un nombre vacío no se acepta" | T01 | IMG | "Renombrar", "Eliminar" |
| FR-012 in place: Enter or leaving saves, Esc cancels | `@ui` "Renombrar en el sitio: Enter guarda y Esc cancela" (new §8) | T04 | IMG | — |
| FR-013 confirmation texts (unused, in use) | `@ui` "El diálogo nombra a quien la usa"; walkthrough 4 | T04 | IMG, JN | "¿Eliminar la imagen «boceto-taberna»?", "Es el retrato de: Elira, Kael. Se quedarán sin retrato." |
| FR-013 one transaction: delete, clear every portrait, delete the file | "Eliminar una imagen sin usar"; "Eliminar una imagen en uso deja sin retrato a quien la usaba"; unit test of `DeleteImage` | T01 | IMG | — |
| FR-014 deleting an NPC or PC keeps the image; the delete dialog does not mention it | "Borrar un PNJ no borra su retrato de la galería"; existing deletion e2e unchanged | T01 | POR | — |
| FR-015 another campaign's image → 404 (portrait and read) | "Una imagen de otra campaña no se puede usar"; "Una imagen no se lee por otra campaña" | T01 | POR, IMG | — |
| FR-015 deleting a campaign deletes its images | `apps/api` test (§4) | T01 | — | — |
| FR-016 not an entity: no mentions, selector, relations, search, document | "Una imagen no aparece en la búsqueda ni en el selector de entidades" | T01 | IMG | — |
| NFR-003 safety of stored files | REST and adapter tests (§4) | T01 | — | `../`, `.png` with PDF bytes, headers |
| NFR-004 performance | `ImagesPerformanceTest`; `loading="lazy"` by Vitest | T01, T03 | — | 2 s, 300 ms, 300 ms |
| NFR-006 keyboard only | `@ui` "Poner y ver un retrato solo con el teclado" (T03, new §8); `@ui` "Gestionar la galería solo con el teclado" (T04, new §8) | T03, T04 | POR, IMG | "Poner retrato de <name>", "Ver retrato de <name>", "Acciones de <name>" (§9) |
| Walkthrough 1 | `@ui` "Elira recibe su retrato" | T03 | JN | — |
| Walkthroughs 2, 3, 4 | `@ui` "Varo comparte el retrato de Elira y luego lo pierde"; "El mismo fichero dos veces, y un PDF"; "Limpio la galería" | T04 | JN | — |

## 9. Agent-introduced assumptions

- The portrait is a column `portrait_image_id` of `npc` and `player_character`, owned by each feature; images reads
  and clears it through `PortraitUses` (the choice spec §8 left to the plan).
- `EntitySummary.portraitImageId` is the only `core/**` change; every DTO that may hold an NPC or a PC gains an
  optional `portraitImageId`.
- The 10 MB limit is 10 MiB (10 485 760 bytes).
- Upload answers `201` for a new image and `200` for an existing one, both with `{image, existing}`; set and remove
  portrait answer `204`; removing a portrait the entity does not have is not an error.
- Setting or removing a portrait does not change the entity's `updatedAt` (which orders "Mencionada en") and does
  not reindex search.
- Files are `<campaign folder>/images/<id>.<ext>`, written through a temp file and an atomic move; a file left by a
  failed delete is not cleaned up.
- The content route lets the browser cache an image for a year (`immutable`), since an id never changes its bytes.
- No foreign key from the portrait columns to `image`.
- No new Konsist rule; the existing rules cover the new modules.
- **New:** the names after "Usada por:" and in "Es el retrato de:" are in alphabetical order ignoring case and
  accents, NPCs and PCs mixed.
- **New:** the enlarged view's close button is "Cerrar"; the delete confirmation's buttons are "Eliminar" and
  "Cancelar"; each image's menu button is named "Acciones de <name>".
- **New:** "Esta imagen ya estaba en la campaña" shows under the sheet's portrait after the dialog closes (from the
  dialog) or under "Subir imagen" (from the gallery), until the next action.
- **New:** a failed file of a multiple upload in the gallery shows its message together with the file's name.
- **New:** renaming to an empty name shows the required-name message of spec 004 and keeps the field open.
- **New:** scenarios not titled in spec §6: `@api` "Poner un retrato a un PNJ y a un PJ", "Cambiar el retrato por otra
  imagen"; `@ui` "Ver una imagen de la galería en grande", "Renombrar en el sitio: Enter guarda y Esc cancela",
  "Poner y ver un retrato solo con el teclado", "Gestionar la galería solo con el teclado".
- **New:** two web tasks instead of one (portraits, then the section), since T04 reuses T03's components.
- The owner approved the plan and tasks, with the **New** items above as written, on 2026-12-08.
