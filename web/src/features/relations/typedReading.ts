// SPDX-License-Identifier: AGPL-3.0-or-later
import type { TFunction } from "i18next";
import type { Reading } from "./relationText";
import { isTypedKind, type TypedLink } from "./typedKinds";

/** The reading of a typed link in one direction, from the table of spec 010 section 4 (in `es.json`). */
function readingOf(t: TFunction, link: TypedLink, part: "source" | "target"): string {
  return isTypedKind(link.kind) ? t(`relations.typed.${link.kind}.${part}`) : link.kind;
}

/**
 * How a typed link reads (spec 010 FR-003): neutral, "Elira — miembro de → Gremio", or, when the list is filtered
 * by one of its ends, "miembro de: Gremio" / "tiene como miembro: Elira". A typed link always has both readings, so
 * the form "Elira → hermana de" of a free relation without an inverse never applies.
 */
export function typedReading(t: TFunction, link: TypedLink, fromId: string | undefined): Reading {
  if (fromId && link.source.id === fromId)
    return { form: "source", label: readingOf(t, link, "source"), other: link.target };
  if (fromId && link.target.id === fromId)
    return { form: "targetInverse", label: readingOf(t, link, "target"), other: link.source };
  return {
    form: "neutral",
    source: link.source,
    label: readingOf(t, link, "source"),
    target: link.target,
  };
}

/** The attitude value as the NPC sheet names it (spec 008), or null when the link has none. */
export function attitudeName(t: TFunction, link: TypedLink): string | null {
  return link.attitude
    ? t(`npcs.attitudes.values.${link.attitude}`, { defaultValue: link.attitude })
    : null;
}

/**
 * The text of a typed chip: the name of its kind ("miembro de"), or its reading from `fromId` when that is one of
 * its ends ("tiene como miembro"); an attitude adds its value ("actitud hacia · Confía", spec 010 FR-002).
 */
export function chipText(t: TFunction, link: TypedLink, fromId?: string): string {
  let name = isTypedKind(link.kind) ? t(`relations.typed.${link.kind}.chip`) : link.kind;
  if (isTypedKind(link.kind) && fromId === link.source.id)
    name = t(`relations.typed.${link.kind}.source`);
  else if (isTypedKind(link.kind) && fromId === link.target.id)
    name = t(`relations.typed.${link.kind}.target`);
  const value = attitudeName(t, link);
  return value ? t("relations.typed.chipWithValue", { name, value }) : name;
}
