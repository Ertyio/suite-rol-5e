// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Loader, Select, Stack, Text, Title } from "@mantine/core";
import { useNavigate, useParams, useSearch } from "@tanstack/react-router";
import { useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { EntitySelect } from "../../components/EntitySelect";
import { DeleteRelationDialog } from "./DeleteRelationDialog";
import { DeleteTypedDialog } from "./DeleteTypedDialog";
import { RelationDialog } from "./RelationDialog";
import { RelationRow } from "./RelationRow";
import { TypedIcon } from "./TypedChip";
import type { Reading, Relation } from "./relationText";
import {
  RELATION_CLASSES,
  VALIDITIES,
  type RelationClass,
  type RelationsSearch,
  type Validity,
} from "./search";
import { isTypedKind, TYPED_KINDS, type SectionRow } from "./typedKinds";

const NEW_DIALOG: { relationId?: string; typedEnds?: { sourceId: string; targetId: string } } = {};

/**
 * The "Relaciones" section (spec 009 FR-006 to FR-014, spec 010 FR-001 to FR-008): the free relations of the campaign
 * and the typed links of the sheets, in rows, filtered by entity (one or a pair), class, category and validity.
 * The filters live in the URL, so going back keeps them.
 */
export function RelationsPage() {
  const { t } = useTranslation();
  const { campaignId = "" } = useParams({ strict: false });
  const search = useSearch({ strict: false }) as RelationsSearch;
  const navigate = useNavigate();
  const [dialogState, setDialog] = useState<{
    relationId?: string;
    typedEnds?: { sourceId: string; targetId: string };
  } | null>(null);
  // "Añadir en Relaciones" of a sheet arrives with `new=true`: the dialog opens until it is closed (spec 011 FR-006).
  const dialog = dialogState ?? (search.new ? NEW_DIALOG : null);
  const [removing, setRemoving] = useState<Relation | null>(null);
  const [removingTyped, setRemovingTyped] = useState<{ row: SectionRow; reading: Reading } | null>(
    null,
  );

  // The dialogs are mounted only while open, so Mantine cannot return the focus: the button that opened one gets it
  // back when the last one closes (spec 010 NFR-005).
  const opener = useRef<HTMLElement | null>(null);
  const wasOpen = useRef(false);
  const anyDialog = dialog ?? removing ?? removingTyped;
  useEffect(() => {
    if (anyDialog) {
      wasOpen.current = true;
    } else if (wasOpen.current) {
      wasOpen.current = false;
      if (opener.current?.isConnected) opener.current.focus();
    }
  }, [anyDialog]);
  function remember<T>(open: (value: T) => void): (value: T) => void {
    return (value) => {
      if (document.activeElement instanceof HTMLElement) opener.current = document.activeElement;
      open(value);
    };
  }

  const { data, isPending, isError } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/relations",
    {
      params: {
        path: { campaignId },
        query: {
          ...(search.entity ? { entityId: search.entity } : {}),
          ...(search.entity && search.other ? { otherEntityId: search.other } : {}),
          ...(search.category ? { category: search.category } : {}),
          ...(search.typedKind ? { typedKind: search.typedKind } : {}),
          ...(search.kind ? { kind: search.kind.toUpperCase() } : {}),
          ...(search.validity ? { validity: search.validity } : {}),
        },
      },
    },
  );
  const rows = data ?? [];
  const categories = $api.useQuery("get", "/api/campaigns/{campaignId}/relation-categories", {
    params: { path: { campaignId } },
  });
  const filtered = Boolean(
    search.entity || search.category || search.typedKind || search.kind || search.validity,
  );

  function setFilters(next: RelationsSearch) {
    const clean: RelationsSearch = {};
    if (next.entity) clean.entity = next.entity;
    if (next.entity && next.other) clean.other = next.other;
    if (next.category) clean.category = next.category;
    if (next.typedKind) clean.typedKind = next.typedKind;
    if (next.kind) clean.kind = next.kind;
    if (next.validity) clean.validity = next.validity;
    void navigate({
      to: "/campaigns/$campaignId/relations",
      params: { campaignId },
      search: clean,
      replace: true,
    });
  }

  // The seven typed kinds go first, with their icon and no group heading, then the free categories (spec 010 FR-004).
  // With "Clase" = "De ficha" only the kinds are offered, with "Libres" only the free categories. The values carry
  // their origin, so a free category can never be taken for a kind.
  const freeCategories = [...(categories.data ?? [])];
  if (search.category && !freeCategories.includes(search.category))
    freeCategories.push(search.category);
  const categoryOptions = [
    ...(search.kind === "free"
      ? []
      : TYPED_KINDS.map((kind) => ({
          value: `typed:${kind}`,
          label: t(`relations.typed.${kind}.chip`),
        }))),
    ...(search.kind === "typed"
      ? []
      : freeCategories.map((category) => ({ value: `category:${category}`, label: category }))),
  ];
  const categoryValue = search.typedKind
    ? `typed:${search.typedKind}`
    : search.category
      ? `category:${search.category}`
      : null;

  function chooseCategory(value: string | null) {
    const base = { ...search, category: undefined, typedKind: undefined };
    if (value?.startsWith("typed:")) {
      const kind = value.slice("typed:".length);
      setFilters({ ...base, typedKind: isTypedKind(kind) ? kind : undefined });
    } else setFilters({ ...base, category: value?.slice("category:".length) });
  }

  /** Changing "Clase" drops a category or kind that the new class does not offer. */
  function chooseClass(kind: string | null) {
    const next = kind === "free" || kind === "typed" ? (kind as RelationClass) : undefined;
    setFilters({
      ...search,
      kind: next,
      category: next === "typed" ? undefined : search.category,
      typedKind: next === "free" ? undefined : search.typedKind,
    });
  }

  return (
    <Stack gap="md" data-testid="section-relations">
      <Group justify="space-between">
        <Title order={2} size="h3">
          {t("relations.title")}
        </Title>
        <Button onClick={() => remember(setDialog)({})}>{t("relations.create.open")}</Button>
      </Group>
      <Group align="flex-end" role="group" aria-label={t("relations.filters.label")}>
        <EntitySelect
          campaignId={campaignId}
          kind="any"
          label={t("relations.filters.entity")}
          value={search.entity ?? null}
          onChange={(entity) =>
            setFilters({ ...search, entity: entity ?? undefined, other: undefined })
          }
          excludeIds={search.other ? [search.other] : []}
          clearable
        />
        {search.entity && (
          <EntitySelect
            campaignId={campaignId}
            kind="any"
            label={t("relations.filters.other")}
            value={search.other ?? null}
            onChange={(other) => setFilters({ ...search, other: other ?? undefined })}
            excludeIds={[search.entity]}
            clearable
          />
        )}
        <Select
          label={t("relations.kindFilter.label")}
          data={[
            { value: "all", label: t("relations.kindFilter.all") },
            ...RELATION_CLASSES.map((value) => ({
              value,
              label: t(`relations.kindFilter.${value}`),
            })),
          ]}
          value={search.kind ?? "all"}
          onChange={chooseClass}
          allowDeselect={false}
        />
        <Select
          label={t("relations.filters.category")}
          data={categoryOptions}
          renderOption={({ option }) => (
            <Group gap="xs" wrap="nowrap">
              {option.value.startsWith("typed:") && (
                <TypedIcon kind={option.value.slice("typed:".length)} />
              )}
              <span>{option.label}</span>
            </Group>
          )}
          value={categoryValue}
          onChange={chooseCategory}
          searchable
          clearable
        />
        <Select
          label={t("relations.filters.validity")}
          data={VALIDITIES.map((value) => ({ value, label: t(`relations.validity.${value}`) }))}
          value={search.validity ?? null}
          onChange={(validity) =>
            setFilters({ ...search, validity: (validity as Validity | null) ?? undefined })
          }
          clearable
        />
        {filtered && (
          <Button variant="default" onClick={() => setFilters({})}>
            {t("relations.filters.clear")}
          </Button>
        )}
      </Group>
      {isPending && (
        <Group role="status">
          <Loader size="sm" />
          <Text>{t("relations.list.loading")}</Text>
        </Group>
      )}
      {isError && <Alert color="red">{t("relations.list.error")}</Alert>}
      {data && rows.length === 0 && (
        <Text data-testid="relations-empty">
          {t(filtered ? "relations.list.noMatch" : "relations.list.empty")}
        </Text>
      )}
      {data && rows.length > 0 && (
        <Stack
          component="ul"
          gap="xs"
          style={{ listStyle: "none", margin: 0, padding: 0 }}
          aria-label={t("relations.list.label")}
          data-testid="relations-list"
        >
          {rows.map((row) => (
            <RelationRow
              key={row.relation?.id ?? row.typed[0]?.key ?? `${row.source.id}-${row.target.id}`}
              campaignId={campaignId}
              row={row}
              fromId={search.entity}
              onEdit={({ relation, row: target }) =>
                remember(setDialog)(
                  relation
                    ? { relationId: relation.id }
                    : { typedEnds: { sourceId: target.source.id, targetId: target.target.id } },
                )
              }
              onRemove={({ relation, row: target, reading }) =>
                relation
                  ? remember(setRemoving)(relation)
                  : remember(setRemovingTyped)({ row: target, reading })
              }
            />
          ))}
        </Stack>
      )}
      {dialog && (
        <RelationDialog
          campaignId={campaignId}
          relationId={dialog.relationId}
          typedEnds={dialog.typedEnds}
          initialSourceId={search.entity}
          onClose={() => {
            setDialog(null);
            // `new` goes away with a replace navigation, so going back never opens the dialog again.
            if (search.new) setFilters({ ...search, new: undefined });
          }}
        />
      )}
      {removingTyped && (
        <DeleteTypedDialog
          campaignId={campaignId}
          links={removingTyped.row.typed}
          reading={removingTyped.reading}
          onClose={() => setRemovingTyped(null)}
        />
      )}
      {removing && (
        <DeleteRelationDialog
          campaignId={campaignId}
          relation={removing}
          fromId={search.entity}
          onClose={() => setRemoving(null)}
        />
      )}
    </Stack>
  );
}
