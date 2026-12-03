# suite-rol-5e

> **⚠️ Work in progress — not usable yet.** This project is in early development: there is no
> release and no stable API, and the application has no product features yet (the scaffolding only
> serves a page that shows its name and version). Anything may change without notice.

An open-source suite of tools for game masters running tabletop role-playing campaigns compatible
with the fifth edition. It helps a GM create, connect and find what their campaign is made of —
characters, NPCs, locations, organisations, notes and images — and runs **locally on the GM's
computer, without an internet connection**.

## Status

| Milestone | Content | State |
|-----------|---------|-------|
| M0 — Scaffolding | Build, test tooling, scripts, CI | Built, under review; no product features yet |
| M1a — Connected world | Campaigns, NPCs, locations, organisations, notes, search, links, Markdown export | Planned |
| M1b-M1d | Session continuity and planning, maps, relationship graph | Planned |

Full roadmap (in Spanish): [`docs/discussion/roadmap.md`](docs/discussion/roadmap.md).

## How it is built

- **Stack:** React + TypeScript web app and a Kotlin/Ktor REST backend that runs on the GM's
  machine ([ADR-0001](docs/discussion/adr/0001-mvp-stack.md)); SQLite, one database per campaign
  ([ADR-0010](docs/discussion/adr/0010-sqlite-per-campaign-persistence.md)).
- **Architecture:** modular monolith with Clean Architecture per module, ports and adapters
  ([ADR-0002](docs/discussion/adr/0002-architecture-style.md)).
- **Method:** spec-driven and behaviour-driven development — user story → spec → plan → tasks →
  Gherkin scenarios → tests → code → review — with decisions recorded as ADRs.
- **AI-assisted:** development is carried out with AI coding agents (Claude Code) working on
  isolated branches, under the rules in [`CLAUDE.md`](CLAUDE.md); every spec and decision is
  approved by the human owner.

Product documentation (`docs/discussion/`: introduction, stories, ADRs) and Gherkin scenarios are
written in Spanish; code, specs and technical documents are in English
([ADR-0007](docs/discussion/adr/0007-language-policy.md)).

## Getting started

### Prerequisites

- Linux, or Windows with WSL2 working inside the Linux file system (not under `/mnt/c`).
- JDK 21 (for example Temurin via [SDKMAN](https://sdkman.io/)).
- Node.js as pinned in [`.nvmrc`](.nvmrc) (for example via [nvm](https://github.com/nvm-sh/nvm)).
- Optional: [gitleaks](https://github.com/gitleaks/gitleaks) (the pre-commit hook only warns without it).
- For end-to-end tests, the system libraries of Chromium, installed once:
  `cd web && sudo npx playwright install-deps chromium`.

### Set up

```bash
scripts/setup.sh
```

Checks the JDK and Node versions, downloads the Gradle wrapper, installs the web dependencies and
Playwright's Chromium, and enables the git hooks (`core.hooksPath`). It is safe to run again.

### Run in development

```bash
scripts/dev.sh
```

Builds the backend and starts it on <http://127.0.0.1:4815> together with the Vite dev server on
<http://127.0.0.1:5173>, which proxies `/api` to the backend (development data goes to
`build/dev-data`). Stop both with Ctrl+C.

### Run the built application

```bash
npm --prefix web run build          # the frontend is packaged only if web/dist exists
./gradlew :apps:api:installDist
apps/api/build/install/api/bin/api --port 4815 --data-dir /path/to/data
```

Both flags are optional. Defaults: host `127.0.0.1` (always local), port `4815`, and the data
folder `suite-rol-5e` under `$XDG_DATA_HOME` (default `~/.local/share`) on Linux,
`~/Library/Application Support` on macOS or `%APPDATA%` on Windows. Environment variables
`SUITE_ROL_5E_PORT` and `SUITE_ROL_5E_DATA_DIR` are the alternative to the flags (flags win). The
API answers `GET /api/system/info`; the OpenAPI contract is committed in
[`openapi/openapi.json`](openapi/openapi.json).

### Test

```bash
scripts/test.sh                # fast: unit, architecture, acceptance, lint, licences, SPDX, docs
scripts/test.sh acceptance     # Cucumber scenarios against the REST API
scripts/test.sh e2e            # production build + Playwright
scripts/test.sh mutation       # PIT and StrykerJS (report only)
scripts/test.sh apps/api       # one module (or `web`)
scripts/test.sh all            # everything above
```

Each step prints `PASS`, `FAIL` or `SKIP`; the exit code is 0 only if nothing failed. More about
the process and scripts: [`CLAUDE.md`](CLAUDE.md) and [`specs/`](specs/).

## Licence

Code: [GNU Affero General Public License v3.0 or later](LICENSE) (`AGPL-3.0-or-later`,
[ADR-0008](docs/discussion/adr/0008-code-license-agpl.md)). Contributions are accepted under the
same licence.

Game rules content shipped with the app will come only from the System Reference Document or other
openly licensed sources, with the required attribution
([ADR-0003](docs/discussion/adr/0003-content-licensing.md)).

## Legal notice

This is an unofficial fan project. It is not affiliated with, endorsed, sponsored or approved by
Wizards of the Coast. Dungeons & Dragons and D&D are trademarks of Wizards of the Coast LLC.
