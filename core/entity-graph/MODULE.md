# core/entity-graph

## Responsibility

Types and ports shared by every feature that owns or links entities (ADR-0009, ADR-0010).
Nothing else: no logic beyond value types, no persistence, no REST.

## API

Package `io.github.ertyio.suiterol.core.entitygraph`:

- `EntityType` (`NPC`, `LOCATION`, `PC`, `ORGANIZATION`, `INFORMATION`, `CHARACTER_CLASS`, `WORLD_CONCEPT`, `ITEM`) and `EntityRef(type, id)`.
- `LinkKind` with `sourceTypes`, `targetTypes` and `admits(source, target)`: `FREQUENTS` ({NPC, PC} -> LOCATION),
  `MEMBER_OF` ({NPC, PC} -> ORGANIZATION), `OPERATES_IN` ({ORGANIZATION} -> LOCATION), `ATTITUDE_TOWARDS`
  ({NPC} -> PC), `HAS_CLASS` ({PC, NPC} -> CHARACTER_CLASS), `SPECIALIZES` ({CHARACTER_CLASS} -> CHARACTER_CLASS), `ABOUT` ({INFORMATION} -> {PC, NPC, LOCATION, ORGANIZATION, CHARACTER_CLASS, WORLD_CONCEPT, ITEM}), `HOLDS` ({NPC, PC} -> ITEM), `LOCATED_IN` ({ITEM} -> LOCATION), `MENTION` (any type -> any type: a
  long text mentions an entity, ADR-0009), `FREE_RELATION` (any type -> any type: a relation the game master
  writes with a label, spec 009). Nothing has a visibility (ADR-0015).
- `MentionField` (`DESCRIPTION`, `SECRET`, `BONDS`, `TEXT`, `COMMON_KNOWLEDGE`, each with its `stored` value): the long texts that can hold
  mentions; it identifies the text of a `MENTION` link.
- `EntitySummary` (with `inactive`, set only for inactive PCs, and `draft` and `rumor`, set only for information
  items, and `updatedAt`, null when the describer does not know it), `SearchField` (with `markdown`: the text is
  Markdown and is indexed as plain text), `SearchDocument`.
- `EntityDescriber` (port): `type`, `summary(id)`, `searchDocument(id)`.
- `EntityTypeDefinition` (port): what the owner of a type provides: `describer`, `texts` (`MentionTexts`: read and
  rewrite), `census` (`EntityCensus`: count and references), `knowledgeRole` (`SOURCE`, `HOLDER`, `NONE`) and
  `searchTraits` (`weakFields`, `namedBySummary`).
- `Classification` (optional on `EntityTypeDefinition.classification`, default null): the free labels the entities of
  a type are filtered by (spec 017): `kind` (`ClassificationKind.TYPE` or `ROLE`) and `labels()`, one `ClassLabel(id,
  label, createdAt)` per entity and label as written. It only classifies.
- `EntityTypeRegistry(definitions)`: `all` in registration order and `get(type)`; creating it fails, naming the type,
  unless every `EntityType` has exactly one definition. `requireOneOfEach(types)` is that check alone.
- `TransactionRunner` (port): `inTransaction(block)`; nested calls join the outer transaction.

## Out of scope

Implementations of the ports, link storage (`features/links`), search (`features/search`),
export/import members of `EntityDescriber` (spec 6), portraits (US-016).

## Allowed dependencies

Kotlin stdlib only (including `kotlin.uuid.Uuid`).
