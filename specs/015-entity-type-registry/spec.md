---
id: "015"
slug: entity-type-registry
status: approved         # draft | approved | in-progress | implemented | superseded
stories: []              # refactor-only, no user story (owner, 2026-12-11)
adrs: [ADR-0019, ADR-0009, ADR-0002]
branch: spec/015-entity-type-registry
owner_session: process-after-audit session 2026-12-11
approved_by: owner (2026-12-11) # human approval is required before status: approved
---

# Spec 015 — Entity type registry

## 1. Problem

Adding an entity type costs far more than the type itself. Spec 014 (`WORLD_CONCEPT`) touched about 17 main files
of the type's own code and about 43 elsewhere: `apps/api`, `adapters/rest`, `knowledge`, `links`, `portability`,
`core` and 14 web files. Some forgotten branches fail silently: the web opens a location sheet for an unknown type,
and the knowledge export returns nothing through its `else`. ADR-0019 decides the remedy: each type contributes one
definition, registered with one line in the backend and one in the web, and nobody else branches on the type. The
inventory of every site is `docs/initial-drafts/54-entity-type-registry-inventory.md` (main checkout only); doc 15
§6 has the audit.

This spec changes no behaviour. Its value is for the next type (`objects`, spec 016) and every one after it.

The owner's decisions behind this spec, with the FRs that fulfil them, are in [`decisions.md`](decisions.md).

## 2. Scope

- One entity type definition per entity type, provided by the feature that owns the type, holding everything other
  modules need from that type.
- A backend registry built in `apps/api` with one line per type, checked at startup.
- The per-type wiring of `Composition.kt` moved to one file per type.
- Every consumer (`apps/api`, `adapters/rest`, `knowledge`, `portability`, `search`) reads per-type data from the
  registry instead of branching on `EntityType`.
- A web registry with one entry per type that the generic views use, typed so that a missing entry does not
  compile.
- An architecture rule against new per-type branches outside the allowed places.
- The rules for agents (`CLAUDE.md`) and the steps to add a type (`modules.md`) updated.

### Principles check (introduction.md, Niveles de valor)

| Question | Answer |
|----------|--------|
| Does it force classifying anything during the session? | no |
| Does it pass knowledge on through group membership or a relation? | no |
| Does it rewrite anything already communicated to a character? | no |
| Does it need AI to be useful? | no |
| Does it expose the game master's current sheets to a player? | no |
| Does it make anyone write the same thing twice? | no |

## 3. Out of scope

- Any change a game master can see: texts, order of lists, colours, routes, behaviour (NFR-001).
- The database schema and migrations; the export format (`format/v2`, NFR-002).
- The generic "simple entity" kernel (P11, end-of-M1a review) and spec 016 `objects`.
- Which link kinds exist and which entity types each admits: `LinkKind`, and the link-kind rules of `features/links`
  (`TypedRelation`, `LinksPortingKeys`). They are rules of a link kind, not wiring of an entity type (FR-004).
- Enabling or disabling features at runtime (`core/feature-registry`); loading types as plugins.
- Test code that names types: the acceptance steps (`Kind`, `Labels`), unit, web and e2e tests. They are the safety
  net of this refactor and change only where they reach an internal that moved (NFR-001).
- Search, sorting or display improvements noted for the end-of-M1a review.

## 4. Functional requirements

Entity-owning features: `npcs`, `locations`, `player-characters`, `organizations`, `information`,
`character-classes`, `concepts`.

| ID     | Requirement | Story |
|--------|-------------|-------|
| FR-001 | Each entity-owning feature shall provide one entity type definition for its `EntityType`, built from small interfaces declared in `core/entity-graph`. The definition shall hold: its `EntityDescriber` (summary, search document, porting); reading and rewriting each of its texts that admit mentions; the count of its entities in a campaign; the references of all its entities (for reindexing after an import); its folder, its name and its sample entity in the export package; whether it can be the source of a common-knowledge block; and the per-type search and file-naming rules that today live in `search` (information text is weak) and `portability` (an information file is named after its text). | — |
| FR-002 | The composition root (`apps/api`) shall build one backend registry from the definitions, with one line per type. When the application starts and an `EntityType` value has no definition or more than one, it shall refuse to start with a message naming the type. | — |
| FR-003 | The use cases of each entity type shall be wired in one file per type in `apps/api`; `Composition.kt` shall only call those files and shall hold no per-type block, list or map (counts, describers, porting owners, reindexing references, mention-text read and rewrite). | — |
| FR-004 | Outside `EntityType` itself, the code of each owning feature (which names only its own type), the two registries, the per-type wiring files (each naming only the type it wires) and the exempt rules, no production code shall name an `EntityType` value or branch on it. The exempt rules are a closed list, kept next to the architecture rule: link-kind admission (`LinkKind`, `TypedRelation`, `LinksPortingKeys`, link checks); the location hierarchy; rules that only a PC satisfies (knowledge copies, highlights, class holders, inactive PCs); rules that only a PC or an NPC satisfies (character class, roles, portraits); default or fallback values of `links` mention and free-relation lookups; the ends of each typed link, in `links` (the references its use cases build, and NPCs before PCs among the members) and in the web (the information end of the about link: its text in the deletion dialog and the bind button of «Mencionado en»); and the type stored for the copy of a deleted source in `knowledge`. Adding to the list needs the owner's approval. | — |
| FR-005 | An architecture test (`tests/architecture`, with a failing fixture like the other rules) shall fail when a production file outside the places allowed by FR-004 names an `EntityType` value. | — |
| FR-006 | The REST adapter shall send an entity type as the name of its `EntityType` value without a per-type mapping, and the campaign contents response shall be a count per type name instead of one field per type. The OpenAPI contract shall declare the entity type as an enumeration, so that the generated web types list every type. | — |
| FR-007 | `knowledge` shall take the types that can be the source of a common-knowledge block from the registry, and its porting shall have no silent `else`: every type either has block keys, has copy keys (PC, FR-004) or declares that it has none. | — |
| FR-008 | `portability` shall take every type's folder, name, sample entity and file-naming rule from the registry; `PackageFolder` and the per-type branches of the format documents shall go. | — |
| FR-009 | The web shall have one entity type registry, `Record<EntityType, …>` over the generated API type, with one entry per type contributed by the type's feature folder and listed in one index file. Each entry holds: the route of the type's sheet and how to open it for an id; the label keys (singular, filter); the badge colour; the creation dialog, when the type has one; how to list the type's entities for the entity index; and whether a mention from the type shows the field it comes from in «Mencionado en». | — |
| FR-010 | The generic web views (open an entity, «Mencionado en», mention list, relation links, information sheet links, search filters, badges and result navigation, entity index, entity selector, creation dialogs) shall read the web registry and keep no per-type `switch`, `else if` chain or map; a type without an entry shall be a TypeScript compile error, never a default route. Per-type rules in FR-004's exempt list may stay where they are. | — |
| FR-011 | The web shall spell an entity type only as its API name (`NPC`, `WORLD_CONCEPT`…); route paths, i18n keys and selector kinds shall be derived from the registry entry. Selector groups that are not types (`member`, `entity`, `any`) stay as groups defined over the registry. | — |
| FR-012 | `CLAUDE.md` (Entities section) shall say that a feature that owns entities provides its type definition and registers it with one line in `apps/api` and one in the web registry, and that no code branches on `EntityType` outside the places of FR-004. `docs/discussion/modules.md` shall list the steps to add an entity type. | — |

## 5. Non-functional requirements

| ID      | Requirement (measurable) |
|---------|--------------------------|
| NFR-001 | No behaviour change. Every existing level (fast, `web`, `acceptance`, `e2e`) passes. No scenario, `.feature` file or test assertion is deleted, skipped or weakened; a test changes only where it reaches an internal that moved, and every such change is listed in the task report. |
| NFR-002 | The export format does not change: `format/v2/FORMATO.md` and `format/v2/esquema.json` pass the existing drift check without being regenerated, and an export of the same campaign is identical before and after. |
| NFR-003 | After the spec, adding an entity type needs, outside the type's own feature module, its persistence, its REST routes and its web pages: one `EntityType` entry, one backend registry line plus its wiring file, one web registry line, its migration, the regenerated OpenAPI and the regenerated description of the package format (`format/v2/`). Verified with a throwaway probe type in a task worktree that is never merged. |
| NFR-004 | No new dependency. |
| NFR-005 | The startup check of FR-002 adds no measurable time to the backend start (below 10 ms, measured warm: not the first call in the JVM). |

## 6. Acceptance

No user-visible behaviour: no new `.feature` file and no `@ui` walkthrough (owner, 2026-12-11). Verification:

| Requirement | Verification |
|-------------|--------------|
| FR-001, FR-003, FR-007, FR-008 | Unit tests of the registry and of each consumer against the registry; the existing `apps/api` tests that assert one describer per type now assert one definition per type |
| FR-002, NFR-005 | Unit test: building the registry with a missing and with a duplicated type fails with the type's name; startup time measured in the test |
| FR-004, FR-005 | Architecture test with its failing fixture; reviewer checks the exempt list |
| FR-006 | REST tests of search results and campaign contents; `openApiCheck` with the regenerated contract; web tests of the campaign deletion dialog |
| FR-009-FR-011 | Web type check (`tsc`) and unit tests of the registry; existing web and e2e suites unchanged |
| FR-012 | Review checklist |
| NFR-001 | `scripts/test.sh`, `web`, `acceptance`, `e2e` on every merge and before `build-done`; reports list every test that changed |
| NFR-002 | `formatCheck` (drift check) and an export of the test campaign compared byte by byte with `main` |
| NFR-003 | Probe-type task: report of the files it had to touch, compared with the list |
| NFR-004 | Review of the build and `package.json` diffs |

## 7. Domain terms

- **Definición de tipo de entidad** (`EntityTypeDefinition`): lo que una funcionalidad dueña de un tipo de entidad
  aporta para que el resto de la aplicación sepa usar ese tipo (ADR-0019).
- **Registro de tipos de entidad** (`EntityTypeRegistry`, web `entityTypes`): la lista con una definición por tipo
  que monta el composition root, o el índice del web.

Both go to `docs/discussion/glossary.md` ("Mesa, reglas e infraestructura").

## 8. Agent-introduced assumptions

- The content of the definition (FR-001) and the exempt list (FR-004) come from the inventory; the names
  `EntityTypeDefinition` and `EntityTypeRegistry`, and the split into small interfaces, are mine.
- Startup refusal as the check of FR-002, and the 10 ms of NFR-005.
- The REST change of FR-006: campaign contents become a count per type name, and the OpenAPI declares the type as an
  enumeration. It changes the API contract, not what the DM sees (decided by the agent as a technical detail).
- Test code is out of scope (§3), so the acceptance `Kind` still lists types by hand; spec 016 will touch it.
- The probe type of NFR-003 as the way to measure the success criterion.
- The search weak-text rule and the information file name move into the definitions (FR-001) instead of staying as
  exempt rules.

## 9. Open questions

- None.

## 10. Changelog

- 2026-12-11 — created from ADR-0019 and the inventory (doc 54)
- 2026-12-11 — approved by the owner
- 2026-12-11 — FR-004: two exempt rules added (ends of typed links; copy of a deleted source), approved by the owner with
  the plan; the 14 `.feature` steps that name a field of `contents` take the new names of FR-006
- 2026-12-11 — NFR-001: the import error of a `sabe.origen` of the wrong type lists the allowed types in registration
  order (class, location, organization, concept) instead of organization, location, class, concept (owner, report T02)
- 2026-12-11 — NFR-005: the 10 ms are measured warm (owner; cold it took 4-12 ms, report T01)
- 2026-12-12 — FR-004: the owning feature's code names only its own type, each wiring file only the type it wires (was
  "the definitions", review F1); the ends of each typed link also cover the web's information end of the about link
  (review F2). FR-009: the entry says whether a mention shows its field (review F2). Owner, after the review
- 2026-12-12 — NFR-003: the regenerated description of the package format joins the regenerated OpenAPI (owner, report
  T06: the probe type changed `format/v2/FORMATO.md` and `esquema.json`)
