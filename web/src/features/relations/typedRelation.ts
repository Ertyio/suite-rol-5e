// SPDX-License-Identifier: AGPL-3.0-or-later
import { textKey } from "./relationText";

/** The typed links of the sheets that a free relation label can name (spec 009 FR-017). */
export type TypedRelationKind = "member" | "frequents" | "knows" | "operates";

interface TypedRelationRule {
  kind: TypedRelationKind;
  /** The label, as the game master writes it (compared ignoring case and accents). */
  name: string;
  sources: string[];
  target: string;
}

/** Only in the direction the typed link has; "dentro de" is left out on purpose (spec 009 §8). */
const RULES: TypedRelationRule[] = [
  { kind: "member", name: "miembro de", sources: ["NPC", "PC"], target: "ORGANIZATION" },
  { kind: "frequents", name: "frecuenta", sources: ["NPC"], target: "LOCATION" },
  { kind: "knows", name: "conoce", sources: ["PC"], target: "LOCATION" },
  { kind: "operates", name: "opera en", sources: ["ORGANIZATION"], target: "LOCATION" },
];

/** The typed link that `label` names between those types of entity, or null when there is none. */
export function typedRelationFor(
  label: string,
  sourceType: string,
  targetType: string,
): TypedRelationKind | null {
  const key = textKey(label);
  const rule = RULES.find(
    (candidate) =>
      candidate.name === key &&
      candidate.sources.includes(sourceType) &&
      candidate.target === targetType,
  );
  return rule?.kind ?? null;
}
