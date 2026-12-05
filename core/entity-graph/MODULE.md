# core/entity-graph

## Responsibility

Types and ports shared by every feature that owns or links entities (ADR-0009, ADR-0010).
Nothing else: no logic beyond value types, no persistence, no REST.

## API

Package `io.github.ertyio.suiterol.core.entitygraph`:

- `EntityType` (`NPC`, `LOCATION`, `PC`, `ORGANIZATION`) and `EntityRef(type, id)`.
- `LinkKind` with `sourceTypes`, `targetType` and `admits(source, target)`: `FREQUENTS` ({NPC} -> LOCATION),
  `MEMBER_OF` ({NPC, PC} -> ORGANIZATION), `OPERATES_IN` ({ORGANIZATION} -> LOCATION), `ATTITUDE_TOWARDS`
  ({NPC} -> PC). Nothing has a visibility (ADR-0015).
- `EntitySummary` (with `inactive`, set only for inactive PCs), `SearchField`, `SearchDocument`.
- `EntityDescriber` (port): `type`, `summary(id)`, `searchDocument(id)`.
- `TransactionRunner` (port): `inTransaction(block)`; nested calls join the outer transaction.

## Out of scope

Implementations of the ports, link storage (`features/links`), search (`features/search`),
export/import members of `EntityDescriber` (spec 6), portraits (US-016).

## Allowed dependencies

Kotlin stdlib only (including `kotlin.uuid.Uuid`).
