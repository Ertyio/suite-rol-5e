# Licence allowlists

Both checks fail the build when a dependency's licence is not allowed (ADR-0008; spec 001 §8).
SPDX ids are compared after folding `-only`, `-or-later` and a trailing `+` into the base id.

| Ecosystem | Allowlist | Check |
|-----------|-----------|-------|
| JVM (Gradle) | `config/licences/allowed.json` | `licenceCheck` Gradle task (part of `check`); rules in `build-logic/.../licences/LicenceRules.kt` |
| Web (npm) | `web/licences.config.json` | `npm --prefix web run licences` (part of `scripts/test.sh`) |

## The two lists

- **Runtime / production** (`runtime`, `dependencies`): what ships in the application. Permissive and weak or strong
  copyleft licences compatible with AGPL-3.0-or-later.
- **Build/test only** (`buildTestExtra`, `devDependencies`): added on top of the runtime list for tools that never
  ship (EPL, BlueOak, Python-2.0, CC-BY). A build/test dependency may use anything in either list.

Adding a licence to an allowlist is an owner decision: an agent reports the package and its licence instead.

## Exceptions

`exceptions` lets one named build/test dependency pass although its licence is not allowed:

- JVM: `{ "dependency": "<group>:<artifact>", "reason": "…" }`
- npm: `{ "package": "<name>", "licence": "<licence text as reported>", "reason": "…" }`

Exceptions never apply to runtime/production dependencies (owner decision C02). Each applied exception is printed
by the check, and needs the owner's approval and a reason.

## Several licences in one package or POM

- **Several `<license>` entries in a POM are read as a choice (OR)**: one allowed option is enough (Maven
  convention). An SPDX expression `A OR B` (npm) is read the same way.
- `A AND B` (npm) needs every part allowed.
- If a POM lists several licences that must **all** apply (rare, and not detectable from the POM), the check cannot
  tell: review the dependency by hand and, when one of them is not allowed, add an exception naming it, with the
  reason, or do not use the dependency.
- An empty, unrecognised or guessed licence name is "unknown" and fails.
