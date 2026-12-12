# web/ — the DM's web app

Adds to the root `CLAUDE.md`. Sub-agents working in a worktree do not load this file by themselves: their
brief tells them to read it (`docs/templates/agent-brief.md`).

- **Stack:** React, TypeScript, Mantine, TanStack Router and Query. API calls go through the `openapi-fetch` client
  typed by `src/api/schema.d.ts`, which is generated: never edit it. After `./gradlew openApiUpdate`, run
  `npm run api:generate`.
- **Layout:**
  - `src/app/`: shell, router, providers.
  - `src/features/<feature>/`: pages, sheets, dialogs and hooks of one feature.
  - `src/components/`: pieces used by several features.
  - `src/entityTypes/`: the entity type registry (ADR-0019).
- **Entity types:** each feature folder gives its entry in `entityType.tsx`, and generic views ask `entityTypes`.
  Do not add a `switch` or a map over the type elsewhere. A type without an entry must fail to compile.
- **Text:** every visible text lives in `src/i18n/es.json` and is read with `t(...)`. Lint rejects literals in
  `.tsx` outside tests. Visible texts follow the spec and the glossary.
- **Unit tests:** Vitest and Testing Library, next to the file (`X.test.tsx`). Query by role and accessible name,
  as a user would.
- **E2E:** Playwright in `e2e/`, on the production build. Each file implements `@ui` scenarios and its header comment
  names them and their `.feature`. Each test creates its own campaign through the API, with a unique name.
- **Node:** only the version in `.nvmrc`, through nvm. Never the Windows `npm` under `/mnt/c`.
- **Commands:**
  - `scripts/test.sh web`: typecheck, lint, format, unit tests.
  - `scripts/test.sh e2e <files>`: Playwright, with the given files.
- **Dependencies:** a new one must pass `web/licences.config.json`, and you name its licence in your report.
