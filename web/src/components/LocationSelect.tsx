// SPDX-License-Identifier: AGPL-3.0-or-later
import { Select } from "@mantine/core";
import { useEffect, useMemo, useRef } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../api/client";
import type { components } from "../api/schema";

type Node = components["schemas"]["LocationNodeDto"];

/** Name with its disambiguator next to it (FR-014): `Puerto Gris (de la costa norte)`. */
export function refLabel(ref: { name: string; disambiguator?: string | null }): string {
  return ref.disambiguator ? `${ref.name} (${ref.disambiguator})` : ref.name;
}

/** Path of references as text: `Reino de Marea › Puerto Gris` (FR-016). */
export function pathLabel(path: { name: string; disambiguator?: string | null }[]): string {
  return path.map(refLabel).join(" › ");
}

/** Every location of the tree as an option labelled with its full path, in tree order. */
function toOptions(nodes: Node[], parents: string[], excluded: Set<string>) {
  const options: { value: string; label: string }[] = [];
  for (const node of nodes) {
    const path = [...parents, refLabel(node)];
    if (!excluded.has(node.id)) options.push({ value: node.id, label: path.join(" › ") });
    options.push(...toOptions(node.children, path, excluded));
  }
  return options;
}

interface Props {
  campaignId: string;
  label: string;
  value: string | null;
  /** Called with the chosen location, or `null` when the selection is cleared (only if `clearable`). */
  onChange: (locationId: string | null) => void;
  /** Locations that cannot be chosen (for instance the location being edited). */
  excludeIds?: string[];
  clearable?: boolean;
  placeholder?: string;
  error?: string;
  focusOnMount?: boolean;
}

/** Searchable selector of the existing locations of a campaign; each option shows its path. */
export function LocationSelect({
  campaignId,
  label,
  value,
  onChange,
  excludeIds = [],
  clearable = false,
  placeholder,
  error,
  focusOnMount,
}: Props) {
  const { t } = useTranslation();
  const { data } = $api.useQuery("get", "/api/campaigns/{campaignId}/locations", {
    params: { path: { campaignId } },
  });
  const input = useRef<HTMLInputElement>(null);
  useEffect(() => {
    if (focusOnMount) input.current?.focus();
  }, [focusOnMount]);
  const excludedKey = excludeIds.join(",");
  const options = useMemo(
    () => toOptions(data ?? [], [], new Set(excludedKey ? excludedKey.split(",") : [])),
    [data, excludedKey],
  );
  return (
    <Select
      label={label}
      data={options}
      value={value}
      onChange={(next) => onChange(next)}
      searchable
      clearable={clearable}
      clearButtonProps={{ "aria-label": t("locations.select.clear") }}
      placeholder={placeholder}
      nothingFoundMessage={t("locations.select.nothingFound")}
      error={error}
      ref={input}
    />
  );
}
