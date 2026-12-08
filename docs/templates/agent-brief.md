# Sub-agent brief — <spec NNN> <TNN>

> Template for the message the orchestrator sends when it starts a sub-agent. Fill every `<…>` and delete this note.
> The agent definition in `.claude/agents/` already holds the standing rules; this brief adds only the task's own
> context. Keep it short: the task block is the brief.

## Task

<Paste the full task block from `tasks.md`, unchanged.>

From spec 011 on, link `specs/<NNN-slug>/decisions.md` only in a reviewer's brief or a test-writer's brief whose
task writes the DM walkthrough's `@ui` scenarios; an implementer's brief does not link it.

## Where to work

- Worktree: `<repo>-worktrees/task-<NNN-slug>-<nn-slug>`; work only there. Do not read or list files outside it,
  not even the main checkout (it holds personal files and secrets).
- Change only the files in "Allowed files", by any means: no `sed -i`, redirections, `tee`, `cp` or `mv` into other
  files either. Need another file (e.g. a `.feature` file to remove `@pending`)? Stop and report it.
- Log folder: `<scratchpad>/logs/<TNN>/`. Write each `scripts/test.sh` run to its own log there and check `$?`.
- `scripts/branch.sh` already ran `npm ci` in `web/` (unless it printed a warning); do not run it again.

## Verification

- Levels to run, in this order:
  - `scripts/test.sh <module path | web | acceptance>`;
  - `scripts/test.sh` (fast: lint, detekt, docs). Run it after any `ktlintFormat`;
  - `scripts/test.sh e2e`, if the task changes persistence or the UI.
- Run each level in the foreground and wait for it to end. Never poll with `pgrep -f` loops.
- Never run `./gradlew --stop`: other agents share the Gradle daemon.

## Report

- `scripts/new-doc.sh report <NNN-slug> <TNN>` (at most 60 lines), committed. Include:
  - exit codes;
  - the file of each `@<TNN>` scenario;
  - agent-introduced assumptions;
  - out-of-scope findings.
- A failure called "pre-existing" or "flaky" needs proof: rerun it on the base commit and say how.

## Notes for this task

<Only what this task needs beyond the task block: known pitfalls in the files it touches, decisions taken after the
task was written. Leave empty when there are none.>

## Details of the spec that touch this task

<From plan §8 (traceability): the spec's §8 assumptions and the UI texts the spec fixes that fall in this task's
scope, quoted, each with its FR. A web task adds one test per fixed text (including singular and plural forms and
each variant by entity type). Leave empty when there are none.>
