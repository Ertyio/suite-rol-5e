---
id: "012"
slug: campaign-images
status: implemented      # draft | approved | in-progress | implemented | superseded
stories: [US-016]
adrs: [ADR-0002, ADR-0004, ADR-0007, ADR-0008, ADR-0009, ADR-0010]
branch: spec/012-campaign-images
owner_session: m1a-012
approved_by: owner (2026-12-08) # human approval is required before status: approved
---

# Spec 012 — Campaign images: portraits for NPCs and PCs, reused from the campaign's gallery

## 1. Problem

The game master wants to recognise their characters at a glance: put a portrait on an NPC or a PC, see it on the
sheet and wherever the character is listed, and reuse an image already uploaded instead of uploading it again
(US-016). Today the PC's sheet and list show an empty portrait slot (spec 005), NPCs have none, and the app stores
no files: there is no way to upload, keep or reuse an image.

The owner's decisions behind this spec, with the FRs that fulfil them, and the DM walkthrough are in
[`decisions.md`](decisions.md).

## 2. Scope

- **Images of the campaign:** upload PNG, JPEG or WebP up to 10 MB, kept as files in the campaign's folder
  (ADR-0010), with a name; identical files are not stored twice.
- **Portraits of NPCs and PCs:** set, change and remove from the sheet; shown on the sheet, in the lists of NPCs and
  PCs and in the rows of sheet groups that list NPCs or PCs; an enlarged view.
- **The "Imágenes" section:** the campaign's gallery, with who uses each image, upload, rename, filter and delete.
- **Architecture:** new modules `features/images` and `adapters/files` (`modules.md` §5); a new migration.
- **Docs:** US-016 goes to `done` when implemented; glossary entry "Retrato" (§7); roadmap row 9 resized to M.

### Principles check (introduction.md, Niveles de valor)

| Question | Answer |
|----------|--------|
| Does it force classifying anything during the session? | no — a portrait is optional and set when the game master wants |
| Does it pass knowledge on through group membership or a relation? | no — an image is not a link and gives no character any knowledge |
| Does it rewrite anything already communicated to a character? | no |
| Does it need AI to be useful? | no |
| Does it expose the game master's current sheets to a player? | no — only the game master uses the app in M1; the enlarged view is not a presentation mode (F25, M1c) |
| Does it make anyone write the same thing twice? | no — an image is uploaded once and reused (FR-003, FR-006) |

### API shape

Paths follow ADR-0009 §7. Payload details are fixed in the plan and the generated OpenAPI.

| Method and path (under `/api/campaigns/{campaignId}`) | Purpose | FR |
|-------------------------------------------------------|---------|----|
| `POST /images` (multipart, one file) | Upload; answers the new image, or the existing one when the file is identical | FR-001-FR-004 |
| `GET /images` | The gallery: every image with its name, format, size and the NPCs and PCs that use it | FR-011 |
| `GET /images/{imageId}/content` | The image's bytes, with its media type | FR-005 |
| `PATCH /images/{imageId}` | Rename | FR-012 |
| `DELETE /images/{imageId}` | Delete, removing it as portrait from every entity that uses it | FR-013 |
| `PUT`/`DELETE /npcs/{npcId}/portrait` · `PUT`/`DELETE /player-characters/{pcId}/portrait` | Set (body: the image id) or remove a portrait | FR-006, FR-008, FR-009 |
| Existing reads of NPCs, PCs, their lists and the sheets' groups | Carry the portrait's image id (or none) of each NPC and PC | FR-005, FR-010 |

## 3. Out of scope

- A library of images shared between campaigns (`roadmap.md` §5); editing, cropping or generating images.
- Images on locations, organizations, information items or classes; maps (M1c, F20); presentation mode (F25, M1c);
  combinatorial portraits (M3).
- Images as world entities: no mentions, no relations, no "Mencionada en", no global search (I06-A, FR-016).
- Portraits in search results and in the entity selector (I02-A).
- Choosing a portrait in the create forms of NPCs and PCs (I03-A).
- Showing portraits to players (M2).
- Export and import of images (`portability`, roadmap row 10).
- Moving or reorganising sheets and sections (end-of-M1a review).

## 4. Functional requirements

**Rules carried over from specs 004-011:** validation answers `400`, an unknown id `404`; campaign isolation; name
lengths and trimming of spec 004; the delete dialogs of spec 007 for NPCs and PCs; the sheets' groups and their
order (spec 011).

### Images (US-016-1, -6)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-001 | When the game master uploads a file from the portrait dialog (FR-006) or the "Imágenes" section (FR-011), the system shall store it as an image of the campaign if it is a PNG, JPEG or WebP image. The format is told by the file's content, not by its name or extension. The file is kept in the campaign's folder (ADR-0010) under a name the system chooses; its metadata (name, format, size, upload time) goes in the campaign's database. | US-016-1 |
| FR-002 | When the file is not a PNG, JPEG or WebP image, the system shall reject it (`415`) and the web shall say "Formato no admitido: usa PNG, JPEG o WebP". When it is larger than 10 MB, the system shall reject it (`413`) and the web shall say "La imagen supera el límite de 10 MB". A rejected upload leaves no file and no image. | US-016-6 (I01-A) |
| FR-003 | When the uploaded file has exactly the same content as an image already in the campaign, the system shall not store it again and shall answer that image, with its name unchanged. The web shall say "Esta imagen ya estaba en la campaña" and go on as if it had been uploaded (in the portrait dialog, it becomes the portrait). | US-016-2 (I08-A) |
| FR-004 | A new image's name shall be the file's name without its extension, trimmed and cut to 120 characters; if nothing is left, "Imagen". Two images may have the same name. | I05-A |

### Portraits (US-016-1, -2, -3)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-005 | The sheets of NPCs and PCs shall show the portrait at the top, next to the name, as a 96 px square; the lists of NPCs and of PCs, as a 28 px square before each name; and every row of a sheet's group whose item is an NPC or a PC, as a 20 px square before its name. An image that is not square is shown centred and cropped to the square, never stretched. Without a portrait, the empty slot of spec 005 is shown in the same places, NPCs included. | US-016-1 (I02-A) |
| FR-006 | When the game master clicks the empty slot on a sheet, the dialog "Retrato de <name>" shall open with "Subir imagen" (a button, and an area where a file can be dropped: "o arrastra un fichero aquí") and "Imágenes de la campaña": a grid of every image of the campaign, newest first, each with its name, and a field "Filtrar por nombre" that keeps the images whose name contains the text, ignoring case and accents. Picking an image or uploading one makes it the portrait and closes the dialog. An upload error (FR-002) is shown in the dialog, which stays open. | US-016-1, -2 (I03-A) |
| FR-007 | When the game master clicks a portrait on a sheet, it shall open enlarged over the page, as large as the window allows without exceeding its own size, with the entity's name and the button "Cambiar". "Cambiar" opens the dialog of FR-008; Esc, the close button or a click outside the image closes the view. | I09-A |
| FR-008 | When the entity has a portrait, the dialog of FR-006 shall also show the current portrait and the button "Quitar retrato"; picking or uploading another image replaces it. | US-016-2, -3 (I03-A) |
| FR-009 | When the game master presses "Quitar retrato", the system shall remove that entity's portrait only; the image stays in the campaign, and any other NPC or PC that uses it keeps it. | US-016-3 |
| FR-010 | An image may be the portrait of any number of NPCs and PCs; each NPC and PC has at most one portrait. Every place of FR-005 shows the current portrait after a change, without reloading the page. | US-016-2 |

### The "Imágenes" section (US-016-4, -5)

| ID | Requirement | Story |
|----|-------------|-------|
| FR-011 | The campaign navigation shall have a section "Imágenes", after "Relaciones", with its own URL. It shows "Subir imagen" (button and drop area, several files at once, each uploaded and checked on its own, FR-001-FR-003), the field "Filtrar por nombre" of FR-006, and a grid of every image of the campaign, newest first. Each image shows its thumbnail, its name and either "Usada por:" followed by the names of the NPCs and PCs whose portrait it is, each a link to its sheet, or "Sin usar". Clicking a thumbnail opens it enlarged as in FR-007, without "Cambiar". With no images, the section says "Aún no hay imágenes en la campaña" under "Subir imagen". | US-016-4 (I04-A) |
| FR-012 | Each image of the section shall have a menu with "Renombrar" and "Eliminar". "Renombrar" edits the name in place (1-120 characters, trimmed); Enter or leaving the field saves, Esc cancels. | I05-A |
| FR-013 | When the game master presses "Eliminar", the app shall ask for confirmation. For an image without use the dialog says "¿Eliminar la imagen «<name>»?". For an image in use it also lists the NPCs and PCs that use it ("Es el retrato de: Elira, Kael. Se quedarán sin retrato."). On confirming, the system shall in one transaction delete the image and remove it as portrait from every entity that used it, and delete its file. | US-016-5 (I07-A) |

### Lifecycle and boundaries

| ID | Requirement | Story |
|----|-------------|-------|
| FR-014 | When an NPC or a PC is deleted (spec 007), its portrait use goes with it; the image stays in the campaign (it may become "Sin usar"). The delete dialog of spec 007 does not mention the portrait. | **New** |
| FR-015 | An image belongs to one campaign: using an image of another campaign as a portrait, or reading it through another campaign's path, answers `404`. Deleting a campaign deletes its images (ADR-0010). | US-016 (scope) |
| FR-016 | An image shall not be an entity: it is not offered by mentions, the entity selector, free relations or search, and it has no search document. | I06-A |

## 5. Non-functional requirements

| ID | Requirement (measurable) |
|----|--------------------------|
| NFR-001 | Module layout of ADR-0002/0009/0010 and `modules.md` §5: `features/images` owns the images; only `adapters/files` touches the image files and only `adapters/persistence-sqlite` knows SQL; no feature imports another, cross-feature reads and writes go through ports wired in `apps/api`, and FR-013 runs inside `TransactionRunner`. In `core/**`, only `EntitySummary` may change, and only to carry the portrait (ADR-0009 §4 already lists it). Architecture tests keep passing. |
| NFR-002 | Schema changes are one new migration (`9.sqm`); `1.sqm`-`8.sqm` are unchanged. |
| NFR-003 | Safety of stored files: the uploaded file name is never used as a path; files are served only by image id, with the stored media type and `X-Content-Type-Options: nosniff`. A file whose content is not one of the three formats is never stored, whatever its extension. |
| NFR-004 | Performance (limits apply locally; on CI the test allows 3×): uploading a 10 MB image answers in under 2 s; the gallery read with 200 images, each used by up to 5 entities, in under 300 ms; the NPC list with 200 NPCs with portraits, in under 300 ms (the bytes are not part of these reads). The web loads list and grid images lazily and lets the browser cache them. |
| NFR-005 | Errors are Problem Details (RFC 9457) with the problem types of spec 004 plus "unsupported media type" and "payload too large". OpenAPI is regenerated from code, the web client is generated from it, and the drift checks pass. |
| NFR-006 | Everything is usable with the keyboard only: the portrait slot and the portrait are buttons with accessible names ("Poner retrato de <name>", "Ver retrato de <name>"), the drop area has its button, the grid's images can be reached and picked with Tab and Enter, the enlarged view closes with Esc, and the gallery's menu, rename and delete work without a mouse. |
| NFR-007 | Works offline (ADR-0004). Every new dependency, its licence and whether it ships with the app are named in the plan and the task reports, and pass the licence check (ADR-0008). |
| NFR-008 | `scripts/test.sh all` and `scripts/test.sh e2e` pass locally and in CI. |
| NFR-009 | Before the review, the owner runs a manual test that covers every FR of this spec in the web app, from a script of steps per FR written by the orchestrator; its result is recorded in this spec. **Result (2026-12-08):** every step the owner ran passes; the owner accepts the test. The steps not run are left to the Playwright MCP agent of the end-of-M1a review (the owner did test a real drag from the Windows file explorer). |

## 6. Acceptance

Executable scenarios (source of truth for "done"), Spanish Gherkin, tag `@spec-012`. `@api` scenarios run in
Cucumber-JVM and `@ui` scenarios in Playwright, with the rule of spec 004: every criterion as `@api`; `@ui` only for
what exists only in the interface, plus the walkthrough's cases.

- `tests/acceptance/features/images/images.feature` (new: upload, validation, duplicates, gallery, rename, delete)
- `tests/acceptance/features/images/portraits.feature` (new: set, change, remove, share, lifecycle)
- `tests/acceptance/features/journeys/` (`@ui`, the four cases of the DM walkthrough)

| Requirement | Scenario(s) (titles may be refined when the `.feature` files are written) |
|-------------|------------------------------------------------------------------------------|
| Walkthrough 1-4 (`decisions.md`) | `@ui` "Elira recibe su retrato"; `@ui` "Varo comparte el retrato de Elira y luego lo pierde"; `@ui` "El mismo fichero dos veces, y un PDF"; `@ui` "Limpio la galería" |
| FR-001, FR-004 | "Subir una imagen PNG, JPEG o WebP"; "El nombre sale del fichero"; "Un fichero sin nombre útil se llama Imagen" |
| FR-002 | "Un fichero que no es imagen se rechaza aunque se llame .png"; "Una imagen de más de 10 MB se rechaza"; `@ui` "El error de formato se muestra en el diálogo" |
| FR-003 | "Subir dos veces el mismo fichero no lo duplica"; `@ui` "Esta imagen ya estaba en la campaña" |
| FR-005, FR-010 | "La ficha y el listado traen el retrato"; "Los grupos de las fichas traen el retrato de PNJs y PJs"; `@ui` "El retrato en la ficha, el listado y los grupos"; `@ui` "Sin retrato se ve el hueco, también en PNJs" |
| FR-006, FR-008 | `@ui` "Elegir un retrato de las imágenes de la campaña"; `@ui` "Filtrar por nombre ignora mayúsculas y tildes"; `@ui` "Con retrato, el diálogo ofrece Quitar retrato" |
| FR-007 | `@ui` "Ver el retrato en grande y cerrarlo con Esc" |
| FR-009 | "Quitar el retrato de uno no lo quita del otro" |
| FR-011 | "La galería dice quién usa cada imagen"; `@ui` "Subir varias imágenes a la vez desde la galería"; `@ui` "Una galería vacía" |
| FR-012 | "Renombrar una imagen"; "Un nombre vacío no se acepta" |
| FR-013 | "Eliminar una imagen sin usar"; "Eliminar una imagen en uso deja sin retrato a quien la usaba"; `@ui` "El diálogo nombra a quien la usa" |
| FR-014 | "Borrar un PNJ no borra su retrato de la galería" |
| FR-015 | "Una imagen de otra campaña no se puede usar"; "Una imagen no se lee por otra campaña" |
| FR-016 | "Una imagen no aparece en la búsqueda ni en el selector de entidades" |
| NFR-001, NFR-002, NFR-005 | Architecture tests, unit tests, OpenAPI drift check |
| NFR-003 | Adapter and REST tests (name with `../`, wrong extension, served headers) |
| NFR-004 | Automated performance test |
| NFR-006 | `@ui` scenarios driven by keyboard where they apply + review checklist |
| NFR-007, NFR-008 | Licence check, plan and task reports, CI run of the branch |
| NFR-009 | The owner's manual test, recorded before `review-passed` |

## 7. Domain terms

- "Imagen de campaña" (glossary) already exists.
- **New term, added to the glossary on approval (done):** "Retrato" (`Portrait`) — imagen de campaña que identifica a un PNJ
  o PJ en su ficha, en los listados y en los grupos; varias entidades pueden compartirla.

## 8. Agent-introduced assumptions

> Items marked **New** were introduced while writing this spec and need the owner's confirmation.

- From doc 43 (the ★ recommendations the owner picked): the texts "Subir imagen", "Imágenes de la campaña",
  "Quitar retrato", "Cambiar", "Usada por", "Sin usar", "Esta imagen ya estaba en la campaña"; the name from the file
  name; filtering by name.
- **New:** sizes 96 px (sheet; the PC's slot is 64 px today), 28 px (lists, as the PC list today) and 20 px (group
  rows); square, centred crop for display only (FR-005).
- **New:** the portrait counts as a row of a group whenever the item is an NPC or a PC, in every group: "PNJs que la
  frecuentan", "PJs que la conocen", "Miembros", attitudes, "Sobre", "Relaciones", "Mencionada en"… (FR-005).
- **New:** the format is told by content (magic bytes); a wrong extension does not matter (FR-001, NFR-003). Status
  codes `415` and `413` for the two rejections, instead of the usual `400` (FR-002).
- **New:** "identical" means the same bytes (a content hash); the same picture saved again in another format or size
  is a different image (FR-003).
- **New:** an empty name after cutting the extension becomes "Imagen"; names may repeat (FR-004).
- **New:** the dialog's grid and the gallery are newest first; the filter ignores case and accents, as search does
  (FR-006, FR-011).
- **New:** the enlarged view closes with Esc, its close button or a click outside; from the gallery it has no
  "Cambiar" (FR-007, FR-011).
- **New:** the gallery uploads several files at once, each on its own; a failure does not stop the others (FR-011).
- **New:** the place of "Imágenes": last in the campaign navigation, after "Relaciones" (FR-011).
- **New:** deleting an unused image also asks for confirmation, as every delete in the app (FR-013).
- **New:** deleting an NPC or a PC keeps the image in the gallery, and the delete dialog does not mention it (FR-014).
- **New:** where a portrait is recorded (a column of the NPC and the PC, or a table of `features/images`) is left
  to the plan, within NFR-001.
- **New:** no thumbnails are generated; the browser scales the original, loaded lazily (NFR-004). If the
  performance test or the manual test shows lists are slow, the plan adds thumbnails.
- **New:** the roadmap's size S for this spec becomes M: two new modules, a migration, a dialog, an enlarged view and
  a section.

## 9. Open questions

- [x] None left. The owner reviewed the DM walkthrough (`decisions.md`) and confirmed the **New** assumptions of §8
  as written (2026-12-08).

## 10. Changelog

- 2026-12-08 — created (draft) from US-016 and the owner's answers to doc 43 (I01-A … I09-A)
- 2026-12-08 — the owner reviewed the DM walkthrough and confirmed the **New** assumptions of §8; no change
- 2026-12-08 — approved by the owner; glossary entry "Retrato" added, roadmap row 9 resized to M (§7, §8)
- 2026-12-08 — plan and tasks approved by the owner; the portrait is a column of the NPC and the PC (plan §1, the
  open choice of §8)
- 2026-12-08 — owner's manual test (NFR-009): passes; the steps not run go to the end-of-M1a review
- 2026-12-08 — review approved (`docs/reports/012-campaign-images/2026-12-08-all-review.md`); F1, F2, F5-F7 fixed, F3
  and F4 noted for the end-of-M1a review (owner); status implemented
