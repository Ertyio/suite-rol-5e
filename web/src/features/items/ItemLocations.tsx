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
  itemId: string;
  itemName: string;
}

type Place = components["schemas"]["ItemLocationDto"];

/**
 * "Está en" on an object's sheet (spec 016 FR-013): the locations where the object is, each with its quantity, with
 * "Añadir…" (a selector of locations without those already in the group, which also creates one), "Editar" and "×".
 */
export function ItemLocations({ campaignId, itemId, itemName }: Props) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const writes = usePendingWrites();
  const index = useEntityIndex(campaignId);
  const places = $api.useQuery("get", "/api/campaigns/{campaignId}/items/{itemId}/locations", {
    params: { path: { campaignId, itemId } },
  });
  const [adding, setAdding] = useState(false);
  const [picked, setPicked] = useState<string | null>(null);
  const [editing, setEditing] = useState<Place | null>(null);
  const [removing, setRemoving] = useState<Place | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const rows = places.data ?? [];

  function save(locationId: string) {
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
        await removeLocatedIn(campaignId, itemId, target.location.id);
        await invalidate();
      });
    } catch (error) {
      setMessage(t(problemMessageKey(parseProblem(error).slug)));
    }
  }

  const pickedLocation = picked ? index.get(picked) : undefined;

  return (
    <>
      <SheetGroup
        id={`${itemId}:locations`}
        title={t("holdings.locations.title")}
        kind="world"
        editable
        listTestId="item-locations"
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
                    kind="LOCATION"
                    creatable={["LOCATION"]}
                    label={t("holdings.locations.select")}
                    placeholder={t("holdings.locations.placeholder")}
                    excludeIds={rows.map((row) => row.location.id)}
                    focusOnMount
                    onChange={(locationId) => {
                      if (!locationId) return;
                      setAdding(false);
                      setPicked(locationId);
                    }}
                  />
                </div>
                <Button variant="subtle" onClick={() => setAdding(false)}>
                  {t("holdings.cancel")}
                </Button>
              </Group>
            )}
            {places.isPending && (
              <Group role="status">
                <Loader size="sm" />
                <Text>{t("holdings.locations.loading")}</Text>
              </Group>
            )}
            {places.isError && <Alert color="red">{t("holdings.locations.error")}</Alert>}
            {places.isSuccess && rows.length === 0 && (
              <Text c="dimmed">{t("holdings.locations.empty")}</Text>
            )}
          </>
        }
        items={rows.map((row) => (
          <Group gap="xs" wrap="nowrap" key={row.linkId}>
            <Link
              to="/campaigns/$campaignId/locations/{-$locationId}"
              params={{ campaignId, locationId: row.location.id }}
            >
              {pathLabel(row.path)}
            </Link>
            {relationSuffix(row.quantity, row.unit) !== "" && (
              <Text span size="sm">
                {relationSuffix(row.quantity, row.unit)}
              </Text>
            )}
            <LinkRowActions
              name={refLabel(row.location)}
              onEdit={() => setEditing(row)}
              onRemove={() => setRemoving(row)}
            />
          </Group>
        ))}
      />
      {picked && pickedLocation && (
        <LinkQuantityDialog
          title={t("holdings.locations.dialogTitle", { location: pickedLocation.name })}
          onSave={save(picked)}
          onClose={() => setPicked(null)}
        />
      )}
      {editing && (
        <EditLinkQuantityDialog
          title={t("holdings.locations.dialogTitle", { location: editing.location.name })}
          settled={writes.settled}
          load={async () => {
            const result = await apiClient.GET(
              "/api/campaigns/{campaignId}/items/{itemId}/locations",
              { params: { path: { campaignId, itemId } } },
            );
            if (result.error || !result.data) throw result.error ?? new Error("empty");
            const fresh = result.data.find((row) => row.location.id === editing.location.id);
            return fresh ? { quantity: fresh.quantity ?? null, unit: fresh.unit ?? null } : null;
          }}
          onSave={save(editing.location.id)}
          onClose={() => setEditing(null)}
        />
      )}
      {removing && (
        <ConfirmRemoveDialog
          title={t("holdings.locations.confirmRemove", {
            item: itemName,
            location: refLabel(removing.location),
          })}
          onConfirm={() => void confirmRemoval()}
          onCancel={() => setRemoving(null)}
        />
      )}
    </>
  );
}
