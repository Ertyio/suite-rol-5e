# Spec 015 — Owner's decisions and DM walkthrough

> Companion of `spec.md`, for the owner's review, the orchestrator's traceability (plan §8) and the reviewer.
> Implementers do not need it: the FRs carry everything they build. English, with the owner's answers quoted in
> Spanish (ADR-0007).

## Owner's decisions → requirements

| Source and answer (quoted) | FR(s) |
|----------------------------|-------|
| `docs/initial-drafts/33-m1a-review/process-audit.md` §5, P7 (2026-12-11): "Estoy de acuerdo con las decisiones tomadas en process-audit.md" (P7: a spec of its own for a registry per entity type, before `objects`) | all; roadmap row 12 |
| Chat, 2026-12-11: "Sí, ADR nuevo y sin recorrido @ui" | ADR-0019; §6 (no `@ui` walkthrough) |
| Chat, 2026-12-11: "Sí a la 015, opción a" (spec 015; backend and web in this spec, with a registry per type in the web) | FR-009, FR-010, FR-011 |
| Chat, 2026-12-11: "Aceptado, sin historia" (ADR-0019 accepted; no user story) | FR-001-FR-008, FR-012; front matter `stories: []` |
| Chat, 2026-12-11: "Sí, apruebo el plan con las dos excepciones, lanza T01" (plan §9: two more exempt rules; 14 `.feature` steps renamed) | FR-004, FR-006 |
| Chat, 2026-12-11: "Sí, mídelo en caliente y lanza T02 y T03" (after T01 measured 4-12 ms on a cold start) | NFR-005 |
| Chat, 2026-12-12: "Apruebo F1 (con enmienda de FR-004; dime qué exige la regla a los ficheros de cableado)" (review F1: the rule accepted any single type in an owning feature) | FR-004, FR-005 |
| Chat, 2026-12-12: "F2: el about-link va como excepción \"extremos de cada vínculo tipado\" ampliada al web; solo la línea 93 pasa a campo del registro, enmendando FR-009." (line 93 of `MentionedInBlock.tsx`: the field of a mention from an information item is not shown) | FR-004, FR-009 |
| Chat, 2026-12-12: "F6: solo IndexedEntity; MentionItem se queda como está." (review F6) | FR-011 |
| Chat, 2026-12-12: "Sí, enmienda NFR-003 y borra la rama a mano" (after T06 found that the probe type changed the generated `format/v2/` description) | NFR-003 |
| Chat, 2026-12-11: "Sí, acepto el nuevo orden" (order of the types in the import error of `sabe.origen`, report T02) | NFR-001 |
| `process-audit.md` §5, P11: the generic "simple entity" kernel waits for the end-of-M1a review | §3 Out of scope |

## DM walkthrough

Not applicable. The owner decided on 2026-12-11 that this refactor-only spec has no `@ui` walkthrough ("sin
recorrido @ui"): nothing changes for the game master (NFR-001). The existing `@ui` scenarios and e2e tests are the
check that every screen behaves as before.
