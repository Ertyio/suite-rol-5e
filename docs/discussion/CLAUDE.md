# docs/discussion/ — product documentation

Adds to the root `CLAUDE.md`. In Spanish (ADR-0007), with English kebab-case file names. These documents bind;
`docs/initial-drafts/` does not.

| Document | Role |
|----------|------|
| `introduction.md` | Context for every session. At most 300 lines (`check-docs.sh`); target under 200 |
| `AUDIENCE.md` | Who the product is for; reference for specs and audits |
| `modules.md` | Source for stories and specs: a spec does not go beyond it without changing it first |
| `roadmap.md` | Milestones and spec order |
| `glossary.md` | Spanish term → code name; add a term when you introduce it |
| `stories/` | `US-NNN-slug.md`, from `scripts/new-doc.sh story` |
| `adr/` | `NNNN-slug.md`, from `scripts/new-doc.sh adr` |

- Product decisions are the owner's. Cite each one with its date ("decisión del propietario, AAAA-MM-DD") and list
  what you add yourself under "Supuestos introducidos por el agente".
- Stories and ADRs need a `## Fuera de alcance` section (`check-docs.sh`). The frontmatter of a story follows
  `docs/templates/story.md`: persona, moment, value level.
- An accepted ADR is not edited (the guard hook blocks it). Amendments follow ADR-0011: a row in `## Enmiendas` and
  its own commit. A changed decision needs a new ADR.
- When an ADR is accepted, its "Qué cambia para los agentes" goes into the root `CLAUDE.md`.
