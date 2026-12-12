# tests/acceptance — BDD scenarios

Adds to the root `CLAUDE.md`. Sub-agents working in a worktree do not load this file by themselves: their
brief tells them to read it (`docs/templates/agent-brief.md`).

- **Features:** `features/<area>/<name>.feature`, in Spanish Gherkin (`# language: es`). `features/journeys/` holds
  the walkthroughs that cross areas. Copy the tag header comment of an existing file.
- **Tags:**
  - `@spec-NNN` on the feature, plus `@FR-nnn` and `@Tnn` on each scenario.
  - `@api`: run by Cucumber against the REST API.
  - `@ui`: run by Playwright from `web/e2e`; Cucumber excludes it.
  - `@pending`: written but not implemented yet. The `@Tnn` task removes it when the scenario passes.
- **Steps:** Kotlin in `src/test/kotlin/.../acceptance/`, one `<Area>Steps.kt` per area, with Spanish annotations
  (`@Dado`, `@Cuando`, `@Entonces`). Search for an existing step before writing a new one: same wording, same step.
- **Isolation:** scenarios run in parallel on two threads. Each one has its own server, data folder and campaign
  (`ServerWorld.current`, per thread). Do not keep state in globals or in a companion object.
- **Run your scenarios:** `scripts/test.sh acceptance --tags '@Tnn'`.
- A failing scenario is never deleted, tagged `@pending` again or weakened: report it.
