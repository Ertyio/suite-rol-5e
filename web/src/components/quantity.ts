// SPDX-License-Identifier: AGPL-3.0-or-later

/** The longest unit the API accepts (spec 016 FR-009). */
export const UNIT_LIMIT = 20;

/** The API's text of a quantity as the interface writes it: the point becomes a comma, digit by digit (FR-009). */
export function formatQuantity(quantity: string | null | undefined): string {
  return quantity ? quantity.replace(".", ",") : "";
}

export type ParsedQuantity = { ok: true; value: string | null } | { ok: false };

// Up to 12 digits, and up to 6 after one comma; a point or any other separator is not a number here.
const QUANTITY = /^[0-9]{1,12}(,[0-9]{1,6})?$/;

/**
 * Reads what the game master typed: blank is no quantity, "2,5" becomes the API's "2.5" with every digit kept, and
 * anything that is not a positive number with a comma for decimals is an error (spec 016 FR-009).
 */
export function parseQuantity(text: string): ParsedQuantity {
  const typed = text.trim();
  if (typed === "") return { ok: true, value: null };
  if (!QUANTITY.test(typed) || !/[1-9]/.test(typed)) return { ok: false };
  return { ok: true, value: typed.replace(",", ".") };
}

export type ParsedUnit = { ok: true; value: string | null } | { ok: false };

/** The unit is free text, trimmed, of 1 to 20 characters; blank is no unit. */
export function parseUnit(text: string): ParsedUnit {
  const typed = text.trim();
  if (typed === "") return { ok: true, value: null };
  return typed.length > UNIT_LIMIT ? { ok: false } : { ok: true, value: typed };
}

/** "2,5 kg", "3", "un saco", or "" with neither (spec 016 FR-010). */
export function quantityText(
  quantity: string | null | undefined,
  unit: string | null | undefined,
): string {
  return [formatQuantity(quantity), unit?.trim() ?? ""].filter((part) => part !== "").join(" ");
}

/** What follows a name wherever a "Tiene" or "Está en" is shown: " · 2,5 kg", " · 3", " · un saco" or "". */
export function relationSuffix(
  quantity: string | null | undefined,
  unit: string | null | undefined,
): string {
  const text = quantityText(quantity, unit);
  return text === "" ? "" : ` · ${text}`;
}
