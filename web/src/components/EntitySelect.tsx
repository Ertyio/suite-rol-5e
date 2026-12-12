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
import { useQueries } from "@tanstack/react-query";
import { useEffect, useMemo, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { entityTypes } from "../entityTypes";
import { registeredTypes } from "../entityTypes/orders";
import { kindShowsBadges, kindTypes, type EntityKind } from "../entityTypes/selectorKinds";
import type { EntityType } from "../entityTypes/types";
import { useCreateEntity, type CreatableKind } from "./CreateEntityContext";
import { InactiveMark } from "./InactiveMark";

/** Name with its disambiguator next to it (FR-014): `Puerto Gris (de la costa norte)`. */
export function refLabel(ref: { name: string; disambiguator?: string | null }): string {
  return ref.disambiguator ? `${ref.name} (${ref.disambiguator})` : ref.name;
}

/** Path of references as text: `Reino de Marea › Puerto Gris` (FR-016). */
export function pathLabel(path: { name: string; disambiguator?: string | null }[]): string {
  return path.map(refLabel).join(" › ");
}

/** What an `EntitySelect` offers: one entity type (by its API name) or a group of types (`member`, `entity`, `any`).
 * In `entity` and `any` each option shows its type badge. */
export type { EntityKind } from "../entityTypes/selectorKinds";

/** Types a selector can create from the typed text (FR-027). */
export type { CreatableKind } from "./CreateEntityContext";

const CREATE_PREFIX = "__create:";

/** "No hay … que coincidan": a group's own text, or the one of the single type offered. */
function nothingFoundKey(kind: EntityKind): string {
  return kind === "member" || kind === "entity" || kind === "any"
    ? `entitySelect.nothingFound.${kind}`
    : (entityTypes[kind].labels.nothingFound ?? "entitySelect.nothingFound.entity");
}

interface Option extends ComboboxItem {
  inactive?: boolean;
  /** Why the option cannot be chosen (spec 014 FR-017); its presence disables it. */
  reason?: string;
  /** API type (`NPC`...), shown as a badge in the `entity` selector. */
  type?: EntityType;
}

/** The data of each type's list, in registration order (a stable `combine` keeps the array while nothing changes). */
function listData(results: { data: unknown }[]): unknown[] {
  return results.map((result) => result.data);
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
  /**
   * Offers "Crear <tipo> «texto»" only while no entity of the list matches the typed text, so choosing an existing one
   * is never mistaken for creating another (spec 016 FR-015: "Añadir al inventario" and "Añadir…" of the objects).
   */
  createOnlyWithoutMatch?: boolean;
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
  createOnlyWithoutMatch = false,
  typeBadges = false,
  disabledReasons,
}: Props) {
  const { t } = useTranslation();
  const [search, setSearch] = useState("");
  const [creating, setCreating] = useState<{ kind: CreatableKind; name: string } | null>(null);
  const [refused, setRefused] = useState<string | null>(null);
  const renderCreate = useCreateEntity();
  const types = useMemo(() => kindTypes(kind), [kind]);
  // One query per registered type, with the keys of the types' own pages; only those of the kind are enabled.
  const lists = useQueries({
    queries: registeredTypes().map((type) => ({
      ...entityTypes[type].list(campaignId).query,
      enabled: types.includes(type),
    })),
    combine: listData,
  });
  const input = useRef<HTMLInputElement>(null);
  useEffect(() => {
    if (focusOnMount) input.current?.focus();
  }, [focusOnMount]);

  const excludedKey = excludeIds.join(",");
  const options = useMemo(() => {
    const excluded = new Set(excludedKey ? excludedKey.split(",") : []);
    const badges = kindShowsBadges(kind, typeBadges);
    const registered = registeredTypes();
    const all = types.flatMap((type) => {
      const data = lists[registered.indexOf(type)];
      return (data === undefined ? [] : entityTypes[type].list(campaignId).rows(data)).map(
        (row): Option => ({
          value: row.id,
          label: row.label,
          ...(row.inactive ? { inactive: true } : {}),
          ...(badges ? { type } : {}),
        }),
      );
    });
    return all
      .filter((option) => !excluded.has(option.value))
      .map((option) => {
        const reason = disabledReasons?.[option.value];
        return reason ? { ...option, disabled: true, reason } : option;
      });
  }, [disabledReasons, kind, types, typeBadges, excludedKey, campaignId, lists]);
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

  const badgeTypes = useMemo(
    () =>
      new Map(
        options.flatMap((option) => (option.type ? [[option.value, option.type] as const] : [])),
      ),
    [options],
  );

  const typed = search.trim();
  // Without a provider of the creation dialogs, nothing is offered for creation.
  const createKey = renderCreate
    ? creatable.filter((type) => entityTypes[type].createDialog).join(",")
    : "";
  // Create entries only with typed text, after the matching entities (FR-027).
  const matchesTyped =
    createOnlyWithoutMatch &&
    options.some((option) => option.label.toLowerCase().includes(typed.toLowerCase()));
  const data = useMemo(() => {
    if (typed === "" || createKey === "" || matchesTyped) return options;
    return [
      ...options,
      ...(createKey.split(",") as CreatableKind[]).map((type): Option => ({
        value: `${CREATE_PREFIX}${type}`,
        label: t(entityTypes[type].labels.create ?? "", { name: typed }),
      })),
    ];
  }, [options, typed, createKey, matchesTyped, t]);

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
        nothingFoundMessage={t(nothingFoundKey(kind))}
        renderOption={({ option }) => (
          <Group gap="xs" wrap="nowrap">
            <span>{option.label}</span>
            {inactive.has(option.value) && <InactiveMark />}
            {reasons.get(option.value) && (
              <Text span size="xs" c="dimmed" data-testid="option-reason">
                {reasons.get(option.value)?.reason}
              </Text>
            )}
            {badgeTypes.get(option.value) && (
              <Badge size="xs" variant="light">
                {t(entityTypes[badgeTypes.get(option.value)!].labels.name)}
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
