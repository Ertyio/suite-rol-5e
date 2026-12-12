// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Loader, Text } from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api, apiClient } from "../api/client";
import { parseProblem, problemMessageKey } from "../api/problems";
import { useEntityIndex } from "../features/relations/useEntityIndex";
import { EntitySelect, refLabel } from "./EntitySelect";
import { putHolding, removeHolding, type LinkQuantity } from "./holdingApi";
import {
  ConfirmRemoveDialog,
  EditLinkQuantityDialog,
  LinkQuantityDialog,
} from "./LinkQuantityDialog";
import { LinkRowActions } from "./LinkRowActions";
import { relationSuffix } from "./quantity";
import { SheetGroup } from "./SheetGroup";
import { useInvalidateWorld } from "./useInvalidateWorld";
import { usePendingWrites } from "./usePendingWrites";

interface Props {
  campaignId: string;
  /** The NPC or PC whose inventory is shown: the same block on both sheets (spec 016 FR-014). */
  owner: "npcs" | "player-characters";
  ownerId: string;
  ownerName: string;
}

interface Row {
  linkId: string;
  item: { id: string; name: string; disambiguator?: string | null };
  quantity?: string | null;
  unit?: string | null;
}

/** The objects a PC or NPC has, read from the route of its type. */
function useInventory(campaignId: string, owner: Props["owner"], ownerId: string) {
  const npc = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/npcs/{npcId}/items",
    { params: { path: { campaignId, npcId: ownerId } } },
    { enabled: owner === "npcs" },
  );
  const pc = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/items",
    { params: { path: { campaignId, pcId: ownerId } } },
    { enabled: owner === "player-characters" },
  );
  return owner === "npcs" ? npc : pc;
}

async function readInventory(
  campaignId: string,
  owner: Props["owner"],
  ownerId: string,
): Promise<Row[]> {
  const result =
    owner === "npcs"
      ? await apiClient.GET("/api/campaigns/{campaignId}/npcs/{npcId}/items", {
          params: { path: { campaignId, npcId: ownerId } },
        })
      : await apiClient.GET("/api/campaigns/{campaignId}/player-characters/{pcId}/items", {
          params: { path: { campaignId, pcId: ownerId } },
        });
  if (result.error || !result.data) throw result.error ?? new Error("empty");
  return result.data;
}

/**
 * "Inventario" (spec 016 FR-014, FR-015): the objects a PC or an NPC has, each with its quantity and unit, with
 * "Añadir al inventario" (a selector of the objects not yet in it, which also creates one), "Editar" and "×". The
 * same component serves both sheets; only its place differs.
 */
export function InventoryBlock({ campaignId, owner, ownerId, ownerName }: Props) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const writes = usePendingWrites();
  const index = useEntityIndex(campaignId);
  const inventory = useInventory(campaignId, owner, ownerId);
  const [adding, setAdding] = useState(false);
  const [picked, setPicked] = useState<string | null>(null);
  const [editing, setEditing] = useState<Row | null>(null);
  const [removing, setRemoving] = useState<Row | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const rows: Row[] = inventory.data ?? [];

  function save(itemId: string) {
    return (value: LinkQuantity) =>
      writes.run(async () => {
        await putHolding(campaignId, itemId, ownerId, value);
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
        await removeHolding(campaignId, target.item.id, ownerId);
        await invalidate();
      });
    } catch (error) {
      setMessage(t(problemMessageKey(parseProblem(error).slug)));
    }
  }

  const pickedName = picked ? index.get(picked)?.name : undefined;

  return (
    <>
      <SheetGroup
        id={`${ownerId}:inventory`}
        title={t("holdings.inventory.title")}
        kind="world"
        editable
        listTestId="inventory"
        actions={
          !adding && (
            <Button size="xs" variant="default" onClick={() => setAdding(true)}>
              {t("holdings.inventory.add")}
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
                    label={t("holdings.inventory.select")}
                    placeholder={t("holdings.inventory.placeholder")}
                    excludeIds={rows.map((row) => row.item.id)}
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
            {inventory.isPending && (
              <Group role="status">
                <Loader size="sm" />
                <Text>{t("holdings.inventory.loading")}</Text>
              </Group>
            )}
            {inventory.isError && <Alert color="red">{t("holdings.inventory.error")}</Alert>}
            {inventory.isSuccess && rows.length === 0 && (
              <Text c="dimmed">{t("holdings.inventory.empty")}</Text>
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
            <LinkRowActions
              name={refLabel(row.item)}
              onEdit={() => setEditing(row)}
              onRemove={() => setRemoving(row)}
            />
          </Group>
        ))}
      />
      {picked && pickedName !== undefined && (
        <LinkQuantityDialog
          title={t("holdings.inventory.dialogTitle", { item: pickedName })}
          onSave={save(picked)}
          onClose={() => setPicked(null)}
        />
      )}
      {editing && (
        <EditLinkQuantityDialog
          title={t("holdings.inventory.dialogTitle", { item: editing.item.name })}
          settled={writes.settled}
          load={async () => {
            const fresh = (await readInventory(campaignId, owner, ownerId)).find(
              (row) => row.item.id === editing.item.id,
            );
            return fresh ? { quantity: fresh.quantity ?? null, unit: fresh.unit ?? null } : null;
          }}
          onSave={save(editing.item.id)}
          onClose={() => setEditing(null)}
        />
      )}
      {removing && (
        <ConfirmRemoveDialog
          title={t("holdings.inventory.confirmRemove", {
            item: removing.item.name,
            holder: ownerName,
          })}
          onConfirm={() => void confirmRemoval()}
          onCancel={() => setRemoving(null)}
        />
      )}
    </>
  );
}
