// SPDX-License-Identifier: AGPL-3.0-or-later

/** Name with its disambiguator next to it (FR-014): `Elira (del puerto)`. */
export function npcLabel(npc: { name: string; disambiguator?: string | null }): string {
  return npc.disambiguator ? `${npc.name} (${npc.disambiguator})` : npc.name;
}
