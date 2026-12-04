# core/entity-graph

## Responsibility

Types and ports shared by every feature that owns or links entities (ADR-0009, ADR-0010).
Nothing else: no logic beyond value types, no persistence, no REST.

## API

Package `io.github.ertyio.suiterol.core.entitygraph`:

- `EntityType` (`NPC`, `LOCATION`) and `EntityRef(type, id)`.
- `LinkKind` (`FREQUENTS`: NPC -> LOCATION) with `sourceType` and `targetType`.
- `Visibility`: `GameMasterOnly` (default), `Party`, `Characters(refs)`.
- `EntitySummary`, `SearchField`, `SearchDocument`.
- `EntityDescriber` (port): `type`, `summary(id)`, `searchDocument(id)`.
- `TransactionRunner` (port): `inTransaction(block)`; nested calls join the outer transaction.

## Out of scope

Implementations of the ports, link storage (`features/links`), search (`features/search`),
export/import members of `EntityDescriber` (spec 6), portraits (US-016).

## Allowed dependencies

Kotlin stdlib only (including `kotlin.uuid.Uuid`).
