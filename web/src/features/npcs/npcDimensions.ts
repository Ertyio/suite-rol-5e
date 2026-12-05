// SPDX-License-Identifier: AGPL-3.0-or-later

/** API values of the party stance, in the order of FR-007. */
export const PARTY_STANCES = ["UNKNOWN", "ALLY", "COMPANION", "FORMER_COMPANION", "ENEMY"] as const;
/** API values of the narrative status, in the order of FR-007. */
export const NARRATIVE_STATUSES = ["ALIVE", "WOUNDED", "MISSING", "DEAD"] as const;
/** API values of an attitude towards a PC, in the order of FR-010. */
export const ATTITUDES = ["TRUSTS", "NEUTRAL", "DISTRUSTS", "HOSTILE"] as const;

/** Stance values that have a translation (an unknown value coming from the API is not shown). */
export function isKnown(
  list: readonly string[],
  value: string | null | undefined,
): value is string {
  return value != null && list.includes(value);
}
