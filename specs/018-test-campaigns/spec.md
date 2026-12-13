---
id: "018"
slug: test-campaigns
status: implemented      # draft | approved | in-progress | implemented | superseded
stories: []              # test tooling and format documentation, no user story (roadmap row 15)
adrs: [ADR-0003, ADR-0008, ADR-0017, ADR-0018]
branch: spec/018-test-campaigns
owner_session: spec 018 session 2026-12-13
approved_by: owner (2026-12-13) # human approval is required before status: approved
---

# Spec 018 — Test campaigns

## 1. Problem

Every test so far seeds a handful of entities, so nobody has seen the application with a campaign of real size: a
search with dozens of results, a list of 100 NPCs, a town that everybody visits. The owner wants to judge there
whether search, filters and navigation hold up, in the end-of-M1a review. That needs a campaign with the size and the
coherence of a real one, original and publishable. Two more pieces of the M1a closing go with it: the package format
documented well enough for an external AI to translate a campaign, and a generator of campaigns of thousands of
entities to measure scale.

The owner's decisions behind this spec, with the FRs that fulfil them, and the DM walkthrough are in
[`decisions.md`](decisions.md).

## 2. Scope

- **The test campaign "La Costa Rota":** the world of Elira, extended to 425 entities, in the repository as an unpacked
  package in format v2, and a command that packs it into a `.zip` that the application imports.
- **The AI contract:** `FORMATO.md` of version 2 gains a guide to choose the entity type and a minimal package without
  ids. This closes format version 2.
- **The generator:** a development tool that writes synthetic campaigns of a chosen size from a seed.

### Principles check (introduction.md, Niveles de valor)

| Question | Answer |
|----------|--------|
| Does it force classifying anything during the session? | no |
| Does it pass knowledge on through group membership or a relation? | no |
| Does it rewrite anything already communicated to a character? | no |
| Does it need AI to be useful? | no — the guide helps an external AI; the application has none |
| Does it expose the game master's current sheets to a player? | no |
| Does it make anyone write the same thing twice? | no |

## 3. Out of scope

- Any change to search, filters, lists or sheets. What the campaign reveals is noted for the end-of-M1a review.
- Judging saturation, and automated checks of it (owner, E03): the end-of-M1a review.
- The sample campaign for the game master (US-003, spec `m1a-should`), and whether it is this one or a part of it.
- A reference prompt for an AI (owner, doc 46 Q1), AI inside the application, a translator or a classifier.
- A screen or an endpoint to generate campaigns.
- "Tiene pistas sobre" (after M1a, doc 51 Q4) and "Tiene" from an organization (doc 51): free relations here.
- Images and portraits in the test campaign.
- Content of Valdris, Azgaarnoth or any third party.
- New keys, sections or rules of the format, and `format/v1/`.

## 4. Functional requirements

### The test campaign

| ID | Requirement | Story |
|----|-------------|-------|
| FR-001 | The repository shall hold the campaign "La Costa Rota" as an unpacked package in format v2: one Markdown file per entity, in Spanish, with references by path and no ids, so that a person can read it and edit it. | — |
| FR-002 | It shall hold 100 NPCs, 60 locations, 20 organizations, 100 information items, 45 concepts, 55 objects, 40 classes or trades and 5 PCs. | — |
| FR-003 | The locations shall be 4 regions; 6 towns and cities; 6 places next to them; 22 places inside them; and 22 dungeons or adventure sites. Every location except the regions shall be inside another one. | — |
| FR-004 | Its typed links and free relations shall have no target number. Each shall follow from the texts of its entities, and every entity shall have at least one link, relation or mention. The final counts shall be written in the README of FR-008. | — |
| FR-005 | NPC roles shall mix common roles, shared by 8 or more NPCs, with roles used once. The role "divinidad" shall mark the gods of the pantheon, 6 NPCs. NPCs may be concentrated in a few locations. | — |
| FR-006 | The content shall cover life inland as much as the sea: at least half of the plot threads and of the organizations shall not depend on the coast, and the developed NPCs shall have an origin, which need not be where they live. | — |
| FR-007 | The campaign shall contain the 14 cases of the table below, and each shall behave as the table says. | — |
| FR-008 | One documented command shall pack the campaign into a `.zip`, written inside the build folder. The README next to the campaign shall explain the command, the licence, the counts and where each case is. | — |
| FR-009 | The packed campaign shall pass "Comprobar" with no error and no warning, and import whole. | — |

Cases of FR-007 (doc 49 §7.3, with the names of this world):

| # | Case | In the campaign | Expected |
|---|------|-----------------|----------|
| 1 | Region and nation with one name | Veyra (location), Veyra (organization) | Two separate entities, both found by "Veyra" |
| 2 | Religion and tradition | Orden del Segundo Faro (organization), La Vigilia de las Mareas (concept) | The tradition has no members |
| 3 | God and cult | Sehren, role "divinidad", free relation to the Orden | The role filter returns the 6 gods and nobody else |
| 4 | Material and its pieces | Vidrialba (concept); Lingotes de vidrialba (object): Corvin Ledrán has 2.5 kg, Almacén Ledrán holds 120 kg | Both quantities kept as written, never added |
| 5 | Disputed relic | Aguja del Alba: Yvaine has it; two NPCs hold clues and at least two organizations claim it, as free relations; a rumour places it elsewhere | The rumour changes no relation |
| 6 | Combined trade | Forjador de linternas, specialization of Herrero and of Grabador | The common knowledge of the parents is not copied to it |
| 7 | Place that moves | Santuario de Ennuvar, inside La Costa Rota | Changing its parent keeps every link and mention |
| 8 | Alias and bold | Compañía Cartográfica de Puerto Gris, aliases "la Compañía" and "los Tintados"; "Casa Ledrán" in bold in the same text | The aliases find the Compañía; the bold is not an alias |
| 9 | Same name | Maren (herrera) and Maren (barquera), NPCs; Maren, islet | Three results; a mention leads to its own entity |
| 10 | Information about every type | At least one item about each of the 7 types, and one about several | The item creates no relation between them |
| 11 | Outdated common knowledge | Taleth has a copy of Lengua de las Mareas older than its block | The copy shows as outdated and keeps its text |
| 12 | Complex free relations | Hierarchy between organizations, "obispo de", alliance, hostility, past, future, draft | Each attribute is kept |
| 13 | Cycle of trades | Adding Herrero as specialization of Forjador de linternas | Rejected; nothing is lost |
| 14 | No assumed place | Yvaine has the Aguja and frequents several locations | The Aguja shows no location |

### The AI contract

| ID | Requirement | Story |
|----|-------------|-------|
| FR-010 | `FORMATO.md` of version 2 shall have a section that tells how to choose the type of each piece of a campaign: when something is a concept, an information item or an object; when a person, a god or a group is an NPC or an organization; and when a connection is a typed link, a free relation or a mention. It shall say what to do in doubt, and that nothing is to be invented to fill an optional field. | — |
| FR-011 | `FORMATO.md` shall have a minimal complete package written without ids or dates: `Campaña.md` and a few entities that refer to each other by path, with a mention, an alias, a secret and a quantity. The package shall import with no error and no warning. | — |
| FR-012 | The help of `sabe.origen` shall name concepts among the sources of common knowledge, as the format already admits. | — |

### The generator

| ID | Requirement | Story |
|----|-------------|-------|
| FR-013 | One documented command shall generate a campaign package from a seed and a size profile: `small` (about 80 entities), `medium` (about 800) or `large` (about 8 000). The number of entities of each type shall be adjustable. | — |
| FR-014 | The same seed and parameters shall give the same package, with the same ids, at any moment and on any machine; another seed shall give another distribution. | — |
| FR-015 | Every generated package shall pass "Comprobar" with no error and no warning. It shall contain every entity type, typed link kind and free-relation attribute, nested locations, specializations, mentions with and without own text, aliases, secrets, quantities with decimals, drafts, rumours, blocks of common knowledge and copies of them. | — |
| FR-016 | The generator shall only write a package inside the build folder or at a path given by the user, shall refuse to overwrite an existing file there unless told to, and shall never open the campaigns of the application. | — |

## 5. Non-functional requirements

| ID | Requirement (measurable) |
|----|--------------------------|
| NFR-001 | The test campaign and the generator are not part of the distributed application: no production module depends on them. |
| NFR-002 | Both work offline and without AI. All content is original and in Spanish; its licence is stated in the README (ADR-0008). |
| NFR-003 | A generated `small` package keeps the same entities, links and texts after import → export → import. |
| NFR-004 | The automated tests use the `small` and `medium` profiles; `large` runs only by hand. This spec sets no new time limit. |

## 6. Acceptance

Executable scenarios (source of truth for "done"), tag `@spec-018`:

- `tests/acceptance/features/portability/test-campaign.feature` (new)
- `tests/acceptance/features/portability/generated-campaigns.feature` (new)

| Requirement | Scenario(s) or check |
|-------------|----------------------|
| FR-001, FR-002, FR-003 | Automated check of the files: no ids, count per type, location tree |
| FR-004 | Automated check that no entity is isolated; coherence: owner's review of the content |
| FR-005 | Automated check of shared and single roles; "Los dioses se encuentran por su rol" |
| FR-006 | Owner's review of the content |
| FR-007 | One scenario per case (14), "Caso N: …"; `@ui` "De la Aguja del Alba a su mundo"; `@ui` "Alias, negrita y homónimos" |
| FR-008, FR-009 | "La campaña de pruebas se importa sin errores ni avisos" |
| FR-010 | Owner's review of the text; the existing drift check of `format/v2/` |
| FR-011 | Automated test that extracts the example from `FORMATO.md` and imports it |
| FR-012 | The existing drift check of `format/v2/` |
| FR-013, FR-015 | "Una campaña generada se importa sin errores ni avisos" (`small`, `medium`) |
| FR-014, FR-016 | Automated tests of the generator |
| NFR-001 | Architecture test of module dependencies |
| NFR-003 | "Una campaña generada se conserva al exportarla e importarla" |

## 7. Domain terms

None new in the product. "Campaña de pruebas" and "campaña generada" are project terms.

## 8. Agent-introduced assumptions

- **New:** the files carry no ids (FR-001), so the campaign also tests what an AI would write. Each import creates new
  ids.
- **New:** the pantheon has 6 gods; a common role is one shared by 8 or more NPCs; "at least half" inland (FR-005, FR-006).
- **New:** every entity has at least one connection (FR-004); every location except the regions has a parent (FR-003).
- **New:** no images in the campaign, to keep the repository light.
- **New:** the profile sizes (80, 800, 8 000), where the packages are written and the refusal to overwrite (FR-013, FR-016).
- The names and plot threads of doc 57 §4 and §7 are the agent's, except those the owner gave.
- The minimal example and the guide live inside `FORMATO.md`, so every exported package carries them.
- The round trip is checked on a generated package, not on the test campaign: the owner chose option B of E03.
- Case 8 keeps the aliases in the description; the two clues of case 5 are free relations until the typed relation exists.

## 9. Open questions

- None.

## 10. Changelog

- 2026-12-13 — created
- 2026-12-13 — DM walkthrough 1: the item "La luz que no responde" is in the block "Información" of the Doctrina, not in
  "Mencionada en": a linked item moves there (spec 007 FR-007). Agent's correction, confirmed by the owner
- 2026-12-13 — approved by the owner ("Apruebo la spec tal como está")
- 2026-12-13 — implemented (T01-T05) and merged in PR #29; review findings closed. F7 (a), the title "El embargo empieza
  con la luna nueva" against an embargo already under way: the owner keeps it, because game masters' real campaigns hold
  contradictions like that one
