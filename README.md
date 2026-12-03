# suite-rol-5e

> **⚠️ Work in progress — not usable yet.** This project is in early development: there is no
> release, no runnable application and no stable API. Anything may change without notice.

An open-source suite of tools for game masters running tabletop role-playing campaigns compatible
with the fifth edition. It helps a GM create, connect and find what their campaign is made of —
characters, NPCs, locations, organisations, notes and images — and runs **locally on the GM's
computer, without an internet connection**.

## Status

| Milestone | Content | State |
|-----------|---------|-------|
| M0 — Scaffolding | Build, test tooling, scripts, CI | In progress |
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

Not yet available. Setup, run and test instructions will be added when the scaffolding milestone
(`specs/001-scaffolding`) is complete.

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
