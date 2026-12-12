# adapters/persistence-sqlite — SQLite persistence

Adds to the root `CLAUDE.md` (ADR-0010). Sub-agents working in a worktree do not load this file by themselves: their
brief tells them to read it (`docs/templates/agent-brief.md`).

- The only module that knows SQLDelight or SQL. Each `Sqlite<Name>Repository` implements a port of its feature, in a
  package named after the feature; `apps/api` wires it.
- **Schema:** `src/main/sqldelight/migrations/<N>.sqm`; the schema is derived from them (`deriveSchemaFromMigrations`,
  `verifyMigrations`). A change is the next `<N+1>.sqm`, opened with a comment naming its spec and what it changes.
  Never edit a migration that is already in `main` (the guard hook blocks it).
- **Every new migration has a `Migration<N>Test`:** a database built with the earlier migrations keeps every row,
  and the new `user_version` is `<N>`. Follow the latest one as a model.
- **Queries:** one `.sq` file per table group, next to the others, with camelCase query names.
- **Search:** `SqliteSearchIndexStore` uses raw SQL, because SQLDelight does not model `MATCH`, `bm25` or `highlight`.
  `UNINDEXED` columns of `search_entry` are not indexed, so a `WHERE` on them without `MATCH` scans the whole table:
  batch lookups, never one query per hit.
- **Index database** (`index.db`): raw SQL in `IndexDatabase`; a change is a new version in its schema, never an
  edit of version 1.
- **Transactions:** repositories do not open them. The caller runs the write and its search document in one
  `TransactionRunner` call. One campaign database is open at a time, behind one lock.
- **Verification:** a change here runs the whole `scripts/test.sh e2e`, besides this module's level.
