// SPDX-License-Identifier: AGPL-3.0-or-later
import {
  defaultOptionsFilter,
  Group,
  Select,
  type ComboboxItem,
  type ComboboxParsedItem,
} from "@mantine/core";
import { useEffect, useMemo, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../api/client";
import type { components } from "../api/schema";
import { LocationCreateModal } from "../features/locations/LocationCreateModal";
import { NpcCreateModal } from "../features/npcs/NpcCreateModal";
import { OrgCreateModal } from "../features/organizations/OrgCreateModal";
import { PcCreateModal } from "../features/player-characters/PcCreateModal";
import { InactiveMark } from "./InactiveMark";

type Node = components["schemas"]["LocationNodeDto"];

/** Name with its disambiguator next to it (FR-014): `Puerto Gris (de la costa norte)`. */
export function refLabel(ref: { name: string; disambiguator?: string | null }): string {
  return ref.disambiguator ? `${ref.name} (${ref.disambiguator})` : ref.name;
}

/** Path of references as text: `Reino de Marea › Puerto Gris` (FR-016). */
export function pathLabel(path: { name: string; disambiguator?: string | null }[]): string {
  return path.map(refLabel).join(" › ");
}

/** What an `EntitySelect` offers: one kind of entity, or NPCs and PCs together (organization members). */
export type EntityKind = "location" | "npc" | "pc" | "organization" | "member";

/** Types a selector can create from the typed text (FR-027). */
export type CreatableKind = "npc" | "pc" | "organization" | "location";

const CREATE_PREFIX = "__create:";

interface Option extends ComboboxItem {
  inactive?: boolean;
}

/** Every location of the tree as an option labelled with its full path, in tree order. */
function locationOptions(nodes: Node[], parents: string[]): Option[] {
  const options: Option[] = [];
  for (const node of nodes) {
    const path = [...parents, refLabel(node)];
    options.push({ value: node.id, label: path.join(" › ") });
    options.push(...locationOptions(node.children, path));
  }
  return options;
}

interface Props {
  campaignId: string;
  kind: EntityKind;
  label: string;
  value?: string | null;
  /** Called with the chosen entity, or `null` when the selection is cleared (only if `clearable`). */
  onChange: (id: string | null) => void;
  /** Entities that cannot be chosen (the one being edited, the ones already linked). */
  excludeIds?: string[];
  clearable?: boolean;
  placeholder?: string;
  error?: string;
  focusOnMount?: boolean;
  /**
   * Types offered as "Crear <tipo> «texto»" for the typed text (FR-027). Choosing one opens that type's creation
   * dialog; once saved, `onChange` is called with the new entity, as if it had been chosen from the list.
   */
  creatable?: CreatableKind[];
}

/**
 * Searchable selector of the existing entities of a campaign (spec 004 FR-016, spec 005 FR-016): it omits the
 * excluded ones, and PCs are listed with the active ones first and the inactive ones marked "Inactivo" (FR-005).
 * Locations show their path. Only the query of the requested kind is enabled.
 */
export function EntitySelect({
  campaignId,
  kind,
  label,
  value = null,
  onChange,
  excludeIds = [],
  clearable = false,
  placeholder,
  error,
  focusOnMount,
  creatable = [],
}: Props) {
  const { t } = useTranslation();
  const [search, setSearch] = useState("");
  const [creating, setCreating] = useState<{ kind: CreatableKind; name: string } | null>(null);
  const path = { path: { campaignId } };
  const locations = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/locations",
    { params: path },
    { enabled: kind === "location" },
  );
  const npcs = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/npcs",
    { params: path },
    { enabled: kind === "npc" || kind === "member" },
  );
  const pcs = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/player-characters",
    { params: path },
    { enabled: kind === "pc" || kind === "member" },
  );
  const organizations = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/organizations",
    { params: path },
    { enabled: kind === "organization" },
  );
  const input = useRef<HTMLInputElement>(null);
  useEffect(() => {
    if (focusOnMount) input.current?.focus();
  }, [focusOnMount]);

  const excludedKey = excludeIds.join(",");
  const options = useMemo(() => {
    const excluded = new Set(excludedKey ? excludedKey.split(",") : []);
    const plain = (list: { id: string; name: string; disambiguator?: string | null }[]) =>
      list.map((entity): Option => ({ value: entity.id, label: refLabel(entity) }));
    const pcOptions = (list: components["schemas"]["PlayerCharacterRefDto"][]) => [
      ...list
        .filter((pc) => pc.active)
        .map((pc): Option => ({ value: pc.id, label: refLabel(pc) })),
      ...list
        .filter((pc) => !pc.active)
        .map((pc): Option => ({ value: pc.id, label: refLabel(pc), inactive: true })),
    ];
    let all: Option[] = [];
    if (kind === "location") all = locationOptions(locations.data ?? [], []);
    else if (kind === "npc") all = plain(npcs.data ?? []);
    else if (kind === "pc") all = pcOptions(pcs.data ?? []);
    else if (kind === "organization") all = plain(organizations.data ?? []);
    else all = [...plain(npcs.data ?? []), ...pcOptions(pcs.data ?? [])];
    return all.filter((option) => !excluded.has(option.value));
  }, [kind, excludedKey, locations.data, npcs.data, pcs.data, organizations.data]);
  const inactive = useMemo(
    () => new Set(options.filter((option) => option.inactive).map((option) => option.value)),
    [options],
  );

  const typed = search.trim();
  const createKey = creatable.join(",");
  // Create entries only with typed text, after the matching entities (FR-027).
  const data = useMemo(() => {
    if (typed === "" || createKey === "") return options;
    return [
      ...options,
      ...createKey.split(",").map((kind): Option => ({
        value: `${CREATE_PREFIX}${kind}`,
        label: t(`entitySelect.create.${kind}`, { name: typed }),
      })),
    ];
  }, [options, typed, createKey, t]);

  function done(id: string) {
    setCreating(null);
    onChange(id);
  }

  return (
    <>
      <Select
        label={label}
        data={data}
        value={value}
        searchValue={search}
        onSearchChange={setSearch}
        filter={(params): ComboboxParsedItem[] => {
          const isCreate = (item: ComboboxParsedItem) =>
            "value" in item && item.value.startsWith(CREATE_PREFIX);
          // The create entries always stay, after the entities that match the typed text.
          return [
            ...(defaultOptionsFilter({
              ...params,
              options: params.options.filter((o) => !isCreate(o)),
            }) as ComboboxParsedItem[]),
            ...params.options.filter(isCreate),
          ];
        }}
        onChange={(next) => {
          if (next?.startsWith(CREATE_PREFIX)) {
            setCreating({ kind: next.slice(CREATE_PREFIX.length) as CreatableKind, name: typed });
            setSearch("");
            return;
          }
          onChange(next);
        }}
        searchable
        clearable={clearable}
        clearButtonProps={{ "aria-label": t("entitySelect.clear") }}
        placeholder={placeholder}
        nothingFoundMessage={t(`entitySelect.nothingFound.${kind}`)}
        renderOption={({ option }) => (
          <Group gap="xs" wrap="nowrap">
            <span>{option.label}</span>
            {inactive.has(option.value) && <InactiveMark />}
          </Group>
        )}
        error={error}
        ref={input}
      />
      {creating?.kind === "npc" && (
        <NpcCreateModal
          campaignId={campaignId}
          initialName={creating.name}
          onClose={() => setCreating(null)}
          onOpenNpc={done}
        />
      )}
      {creating?.kind === "pc" && (
        <PcCreateModal
          campaignId={campaignId}
          initialName={creating.name}
          onClose={() => setCreating(null)}
          onOpenPc={(id) => done(id)}
        />
      )}
      {creating?.kind === "organization" && (
        <OrgCreateModal
          campaignId={campaignId}
          initialName={creating.name}
          onClose={() => setCreating(null)}
          onOpenOrganization={done}
        />
      )}
      {creating?.kind === "location" && (
        <LocationCreateModal
          campaignId={campaignId}
          initialName={creating.name}
          onClose={() => setCreating(null)}
          onOpenLocation={done}
        />
      )}
    </>
  );
}
