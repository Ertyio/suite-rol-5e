// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Loader, Text } from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api, apiClient } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import type { components } from "../../api/schema";
import { EntitySelect, pathLabel, refLabel } from "../../components/EntitySelect";
import { putLocatedIn, removeLocatedIn, type LinkQuantity } from "../../components/holdingApi";
import {
  ConfirmRemoveDialog,
  EditLinkQuantityDialog,
  LinkQuantityDialog,
} from "../../components/LinkQuantityDialog";
import { LinkRowActions } from "../../components/LinkRowActions";
import { relationSuffix } from "../../components/quantity";
import { SheetGroup } from "../../components/SheetGroup";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";
import { usePendingWrites } from "../../components/usePendingWrites";
import { useEntityIndex } from "../relations/useEntityIndex";

interface Props {
  campaignId: string;
  locationId: string;
  /** The name of the location, for the confirmation of "×". */
  locationName: string;
  /** The switch "Incluir las ubicaciones contenidas" of the sheet, shared with the people of the location. */
  includeContained: boolean;
}

type Entry = components["schemas"]["ItemAtLocationDto"];

/**
 * "Objetos" on a location's sheet (spec 016 FR-013): the objects in it with their quantity, and with the switch on
 * those of the locations inside it, each with "en <ruta>" and no actions. "Añadir…" opens a selector of the objects
 * not yet here, which also creates one; "Editar" and "×" are those of the rows of this very location.
 */
export function LocationItems({ campaignId, locationId, locationName, includeContained }: Props) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const writes = usePendingWrites();
  const index = useEntityIndex(campaignId);
  const items = $api.useQuery("get", "/api/campaigns/{campaignId}/locations/{locationId}/items", {
    params: {
      path: { campaignId, locationId },
      query: { includeContained: includeContained ? "true" : "false" },
    },
  });
  const [adding, setAdding] = useState(false);
  const [picked, setPicked] = useState<string | null>(null);
  const [editing, setEditing] = useState<Entry | null>(null);
  const [removing, setRemoving] = useState<Entry | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const rows = items.data ?? [];
  // Only those in this very location are excluded, not those of the locations inside it.
  const here = rows.filter((row) => row.relativePath.length === 0).map((row) => row.item.id);

  function save(itemId: string) {
    return (value: LinkQuantity) =>
      writes.run(async () => {
        await putLocatedIn(campaignId, itemId, locationId, value);
        await invalidate();
      });
  }

  async function confirmRemoval() {
    const target = removing;
    setRemoving(null);
    if (!target) return;
    setMessage(null);
    try {
      await writes.run(async () => {
        await removeLocatedIn(campaignId, target.item.id, locationId);
        await invalidate();
      });
    } catch (error) {
      setMessage(t(problemMessageKey(parseProblem(error).slug)));
    }
  }

  const pickedItem = picked ? index.get(picked) : undefined;

  return (
    <>
      <SheetGroup
        id={`${locationId}:items`}
        title={t("holdings.locationItems.title")}
        kind="world"
        editable
        listTestId="location-items"
        actions={
          !adding && (
            <Button size="xs" variant="default" onClick={() => setAdding(true)}>
              {t("holdings.add")}
            </Button>
          )
        }
        top={
          <>
            {message && <Alert color="red">{message}</Alert>}
            {adding && (
              <Group align="flex-end" wrap="nowrap">
                <div style={{ flex: 1 }}>
                  <EntitySelect
                    campaignId={campaignId}
                    kind="ITEM"
                    creatable={["ITEM"]}
                    createOnlyWithoutMatch
                    label={t("holdings.locationItems.select")}
                    placeholder={t("holdings.locationItems.placeholder")}
                    excludeIds={here}
                    focusOnMount
                    onChange={(itemId) => {
                      if (!itemId) return;
                      setAdding(false);
                      setPicked(itemId);
                    }}
                  />
                </div>
                <Button variant="subtle" onClick={() => setAdding(false)}>
                  {t("holdings.cancel")}
                </Button>
              </Group>
            )}
            {items.isPending && (
              <Group role="status">
                <Loader size="sm" />
                <Text>{t("holdings.locationItems.loading")}</Text>
              </Group>
            )}
            {items.isError && <Alert color="red">{t("holdings.locationItems.error")}</Alert>}
            {items.isSuccess && rows.length === 0 && (
              <Text c="dimmed">{t("holdings.locationItems.empty")}</Text>
            )}
          </>
        }
        items={rows.map((row) => (
          <Group gap="xs" wrap="nowrap" key={row.linkId}>
            <Link
              to="/campaigns/$campaignId/items/{-$itemId}"
              params={{ campaignId, itemId: row.item.id }}
            >
              {refLabel(row.item)}
            </Link>
            {relationSuffix(row.quantity, row.unit) !== "" && (
              <Text span size="sm">
                {relationSuffix(row.quantity, row.unit)}
              </Text>
            )}
            {row.relativePath.length > 0 ? (
              <Text span c="dimmed" size="sm">
                {t("holdings.locationItems.in", { path: pathLabel(row.relativePath) })}
              </Text>
            ) : (
              <LinkRowActions
                name={refLabel(row.item)}
                onEdit={() => setEditing(row)}
                onRemove={() => setRemoving(row)}
              />
            )}
          </Group>
        ))}
      />
      {picked && pickedItem && (
        <LinkQuantityDialog
          title={t("holdings.locationItems.dialogTitle", { item: pickedItem.name })}
          onSave={save(picked)}
          onClose={() => setPicked(null)}
        />
      )}
      {editing && (
        <EditLinkQuantityDialog
          title={t("holdings.locationItems.dialogTitle", { item: editing.item.name })}
          settled={writes.settled}
          load={async () => {
            const result = await apiClient.GET(
              "/api/campaigns/{campaignId}/locations/{locationId}/items",
              {
                params: {
                  path: { campaignId, locationId },
                  query: { includeContained: "false" },
                },
              },
            );
            if (result.error || !result.data) throw result.error ?? new Error("empty");
            const fresh = result.data.find((row) => row.item.id === editing.item.id);
            return fresh ? { quantity: fresh.quantity ?? null, unit: fresh.unit ?? null } : null;
          }}
          onSave={save(editing.item.id)}
          onClose={() => setEditing(null)}
        />
      )}
      {removing && (
        <ConfirmRemoveDialog
          title={t("holdings.locationItems.confirmRemove", {
            item: removing.item.name,
            location: locationName,
          })}
          onConfirm={() => void confirmRemoval()}
          onCancel={() => setRemoving(null)}
        />
      )}
    </>
  );
}
