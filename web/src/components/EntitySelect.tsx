// SPDX-License-Identifier: AGPL-3.0-or-later
import {
  Badge,
  defaultOptionsFilter,
  Group,
  Select,
  Text,
  VisuallyHidden,
  type ComboboxItem,
  type ComboboxParsedItem,
} from "@mantine/core";
import { useEffect, useMemo, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../api/client";
import type { components } from "../api/schema";
import { useCreateEntity, type CreatableKind } from "./CreateEntityContext";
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

/** What an `EntitySelect` offers: one kind of entity, NPCs and PCs together (organization members), any of the
 * six entities of the world (`entity`: PCs, NPCs, locations, organizations, classes or trades and world concepts,
 * spec 014 FR-013) or those plus information items (`any`, spec 009 FR-011). In `entity` and `any` each option
 * shows its type badge. `class` offers only classes and trades (spec 014 FR-016). */
export type EntityKind =
  "location" | "npc" | "pc" | "organization" | "member" | "class" | "entity" | "any";

/** Types a selector can create from the typed text (FR-027). */
export type { CreatableKind } from "./CreateEntityContext";

const CREATE_PREFIX = "__create:";

interface Option extends ComboboxItem {
  inactive?: boolean;
  /** Why the option cannot be chosen (spec 014 FR-017); its presence disables it. */
  reason?: string;
  /** API type (`NPC`...), shown as a badge in the `entity` selector. */
  type?: string;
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
  /** The selector cannot be changed (the ends of a relation being edited). */
  disabled?: boolean;
  /**
   * Types offered as "Crear <tipo> «texto»" for the typed text (FR-027). Choosing one opens that type's creation
   * dialog; once saved, `onChange` is called with the new entity, as if it had been chosen from the list.
   */
  creatable?: CreatableKind[];
  /** Shows the type badge ("PNJ", "PJ") in the `member` selector, as `entity` and `any` do (spec 011 FR-011). */
  typeBadges?: boolean;
  /**
   * Entities shown disabled, by id, with the reason they cannot be chosen (spec 014 FR-017). The reason is shown in
   * the option and announced in a status region while the typed text matches it; the arrow keys skip the option.
   */
  disabledReasons?: Record<string, string>;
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
  disabled = false,
  creatable = [],
  typeBadges = false,
  disabledReasons,
}: Props) {
  const { t } = useTranslation();
  const [search, setSearch] = useState("");
  const [creating, setCreating] = useState<{ kind: CreatableKind; name: string } | null>(null);
  const [refused, setRefused] = useState<string | null>(null);
  const renderCreate = useCreateEntity();
  const path = { path: { campaignId } };
  const world = kind === "entity" || kind === "any";
  const locations = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/locations",
    { params: path },
    { enabled: kind === "location" || world },
  );
  const npcs = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/npcs",
    { params: path },
    { enabled: kind === "npc" || kind === "member" || world },
  );
  const pcs = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/player-characters",
    { params: path },
    { enabled: kind === "pc" || kind === "member" || world },
  );
  const organizations = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/organizations",
    { params: path },
    { enabled: kind === "organization" || world },
  );
  const information = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/information",
    { params: path },
    { enabled: kind === "any" },
  );
  const classes = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/character-classes",
    { params: path },
    { enabled: world || kind === "class" },
  );
  const concepts = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/concepts",
    { params: path },
    { enabled: world },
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
    const typed = (list: Option[], type: string) => list.map((option) => ({ ...option, type }));
    let all: Option[] = [];
    if (world) {
      all = [
        ...typed(pcOptions(pcs.data ?? []), "PC"),
        ...typed(plain(npcs.data ?? []), "NPC"),
        ...typed(locationOptions(locations.data ?? [], []), "LOCATION"),
        ...typed(plain(organizations.data ?? []), "ORGANIZATION"),
      ];
      if (kind === "any")
        all.push(
          ...typed(
            (information.data ?? []).map((item): Option => ({
              value: item.id,
              label: item.displayName,
            })),
            "INFORMATION",
          ),
        );
      all.push(
        ...typed(plain(classes.data ?? []), "CHARACTER_CLASS"),
        ...typed(plain(concepts.data ?? []), "WORLD_CONCEPT"),
      );
    } else if (kind === "location") all = locationOptions(locations.data ?? [], []);
    else if (kind === "npc") all = plain(npcs.data ?? []);
    else if (kind === "pc") all = pcOptions(pcs.data ?? []);
    else if (kind === "organization") all = plain(organizations.data ?? []);
    else if (kind === "class") all = plain(classes.data ?? []);
    else if (typeBadges)
      all = [...typed(plain(npcs.data ?? []), "NPC"), ...typed(pcOptions(pcs.data ?? []), "PC")];
    else all = [...plain(npcs.data ?? []), ...pcOptions(pcs.data ?? [])];
    return all
      .filter((option) => !excluded.has(option.value))
      .map((option) => {
        const reason = disabledReasons?.[option.value];
        return reason ? { ...option, disabled: true, reason } : option;
      });
  }, [
    disabledReasons,
    kind,
    world,
    typeBadges,
    excludedKey,
    locations.data,
    npcs.data,
    pcs.data,
    organizations.data,
    information.data,
    classes.data,
    concepts.data,
  ]);
  const inactive = useMemo(
    () => new Set(options.filter((option) => option.inactive).map((option) => option.value)),
    [options],
  );

  const reasons = useMemo(
    () =>
      new Map(
        options.flatMap((option) => (option.reason ? [[option.value, option] as const] : [])),
      ),
    [options],
  );

  const types = useMemo(
    () =>
      new Map(
        options.flatMap((option) => (option.type ? [[option.value, option.type] as const] : [])),
      ),
    [options],
  );

  const typed = search.trim();
  // Without a provider of the creation dialogs, nothing is offered for creation.
  const createKey = renderCreate ? creatable.join(",") : "";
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

  // The disabled options the typed text still matches: their reasons are announced, as the arrow keys skip them.
  const announced = useMemo(() => {
    const text = typed.toLowerCase();
    return text === ""
      ? []
      : [...reasons.values()].filter((option) => option.label.toLowerCase().includes(text));
  }, [reasons, typed]);

  // An existing entity chosen in the duplicate-name flow obeys the same limits as the options of the list.
  function done(id: string) {
    setCreating(null);
    const reason = disabledReasons?.[id];
    if (excludeIds.includes(id) || reason) {
      setRefused(reason ?? t("entitySelect.unavailable"));
      return;
    }
    setRefused(null);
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
          setRefused(null);
          if (next?.startsWith(CREATE_PREFIX)) {
            setCreating({ kind: next.slice(CREATE_PREFIX.length) as CreatableKind, name: typed });
            setSearch("");
            return;
          }
          onChange(next);
        }}
        searchable
        clearable={clearable && !disabled}
        disabled={disabled}
        clearButtonProps={{ "aria-label": t("entitySelect.clear") }}
        placeholder={placeholder}
        nothingFoundMessage={t(`entitySelect.nothingFound.${kind}`)}
        renderOption={({ option }) => (
          <Group gap="xs" wrap="nowrap">
            <span>{option.label}</span>
            {inactive.has(option.value) && <InactiveMark />}
            {reasons.get(option.value) && (
              <Text span size="xs" c="dimmed" data-testid="option-reason">
                {reasons.get(option.value)?.reason}
              </Text>
            )}
            {types.get(option.value) && (
              <Badge size="xs" variant="light">
                {t(`entitySelect.types.${types.get(option.value)}`)}
              </Badge>
            )}
          </Group>
        )}
        error={error ?? refused}
        ref={input}
      />
      <VisuallyHidden role="status" aria-live="polite" data-testid="option-reasons">
        {announced.map((option) => `${option.label}: ${option.reason}`).join(". ")}
      </VisuallyHidden>
      {creating &&
        renderCreate?.({
          kind: creating.kind,
          campaignId,
          name: creating.name,
          onCreated: done,
          onClose: () => setCreating(null),
        })}
    </>
  );
}
