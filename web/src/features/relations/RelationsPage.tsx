// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Loader, Select, Stack, Text, Title } from "@mantine/core";
import { useNavigate, useParams, useSearch } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { EntitySelect } from "../../components/EntitySelect";
import { DeleteRelationDialog } from "./DeleteRelationDialog";
import { RelationDialog } from "./RelationDialog";
import { RelationRow } from "./RelationRow";
import type { Relation } from "./relationText";
import { VALIDITIES, type RelationsSearch, type Validity } from "./search";

/**
 * The "Relaciones" section (spec 009 FR-006 to FR-014): every free relation of the campaign, filtered by entity
 * (one or a pair), category and validity. The filters live in the URL, so going back keeps them.
 */
export function RelationsPage() {
  const { t } = useTranslation();
  const { campaignId = "" } = useParams({ strict: false });
  const search = useSearch({ strict: false }) as RelationsSearch;
  const navigate = useNavigate();
  const [dialog, setDialog] = useState<{ relationId?: string } | null>(null);
  const [removing, setRemoving] = useState<Relation | null>(null);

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
          ...(search.validity ? { validity: search.validity } : {}),
        },
      },
    },
  );
  // The rows with a free relation: the section still shows free relations only until its typed rows arrive (spec 010).
  const relations = (data ?? []).flatMap((row) => (row.relation ? [row.relation] : []));
  const categories = $api.useQuery("get", "/api/campaigns/{campaignId}/relation-categories", {
    params: { path: { campaignId } },
  });
  const filtered = Boolean(search.entity || search.category || search.validity);

  function setFilters(next: RelationsSearch) {
    const clean: RelationsSearch = {};
    if (next.entity) clean.entity = next.entity;
    if (next.entity && next.other) clean.other = next.other;
    if (next.category) clean.category = next.category;
    if (next.validity) clean.validity = next.validity;
    void navigate({
      to: "/campaigns/$campaignId/relations",
      params: { campaignId },
      search: clean,
      replace: true,
    });
  }

  const categoryOptions = [...(categories.data ?? [])];
  if (search.category && !categoryOptions.includes(search.category))
    categoryOptions.push(search.category);

  return (
    <Stack gap="md" data-testid="section-relations">
      <Group justify="space-between">
        <Title order={2} size="h3">
          {t("relations.title")}
        </Title>
        <Button onClick={() => setDialog({})}>{t("relations.create.open")}</Button>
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
          label={t("relations.filters.category")}
          data={categoryOptions}
          value={search.category ?? null}
          onChange={(category) => setFilters({ ...search, category: category ?? undefined })}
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
      {data && relations.length === 0 && (
        <Text data-testid="relations-empty">
          {t(filtered ? "relations.list.noMatch" : "relations.list.empty")}
        </Text>
      )}
      {data && relations.length > 0 && (
        <Stack
          component="ul"
          gap="xs"
          style={{ listStyle: "none", margin: 0, padding: 0 }}
          aria-label={t("relations.list.label")}
          data-testid="relations-list"
        >
          {relations.map((relation) => (
            <RelationRow
              key={relation.id}
              campaignId={campaignId}
              relation={relation}
              fromId={search.entity}
              onEdit={() => setDialog({ relationId: relation.id })}
              onRemove={() => setRemoving(relation)}
            />
          ))}
        </Stack>
      )}
      {dialog && (
        <RelationDialog
          campaignId={campaignId}
          relationId={dialog.relationId}
          initialSourceId={search.entity}
          onClose={() => setDialog(null)}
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
