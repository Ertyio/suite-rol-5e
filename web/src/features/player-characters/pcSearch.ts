// SPDX-License-Identifier: AGPL-3.0-or-later

/** The tabs of a PC's sheet, as they appear in the `tab` search parameter (spec 011 FR-013). */
export const PC_TABS = [
  "highlights",
  "sheet",
  "npcs",
  "relations",
  "organizations",
  "locations",
  "inventory",
  "information",
  "mentioned",
] as const;
export type PcTab = (typeof PC_TABS)[number];

export interface PcSearch {
  tab?: PcTab;
}

export function isPcTab(value: unknown): value is PcTab {
  return typeof value === "string" && (PC_TABS as readonly string[]).includes(value);
}

/** Keeps a known tab only: a hand-written value is ignored and the sheet opens on its default tab. */
export function parsePcSearch(raw: Record<string, unknown>): PcSearch {
  return isPcTab(raw.tab) ? { tab: raw.tab } : {};
}
