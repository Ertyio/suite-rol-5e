// SPDX-License-Identifier: AGPL-3.0-or-later

/** Lower case without accents, as the search compares names. */
function fold(text: string): string {
  return text
    .normalize("NFD")
    .replace(/\p{Diacritic}/gu, "")
    .toLowerCase();
}

/** Keeps the images whose name contains `text`, ignoring case and accents (FR-006). The order is kept. */
export function filterImages<T extends { name: string }>(images: readonly T[], text: string): T[] {
  const wanted = fold(text.trim());
  if (wanted === "") return [...images];
  return images.filter((image) => fold(image.name).includes(wanted));
}
