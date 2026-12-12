// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Badge, Button, Group, Loader, Text } from "@mantine/core";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api, apiClient } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import type { components } from "../../api/schema";
import { EntitySelect, refLabel } from "../../components/EntitySelect";
import { putHolding, removeHolding, type LinkQuantity } from "../../components/holdingApi";
import {
  ConfirmRemoveDialog,
  EditLinkQuantityDialog,
  LinkQuantityDialog,
} from "../../components/LinkQuantityDialog";
import { LinkRowActions } from "../../components/LinkRowActions";
import { Portrait } from "../../components/Portrait";
import { relationSuffix } from "../../components/quantity";
import { SheetGroup } from "../../components/SheetGroup";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";
import { usePendingWrites } from "../../components/usePendingWrites";
import { entityTypes } from "../../entityTypes";
import { EntitySheetLink } from "../../entityTypes/EntitySheetLink";
import { useEntityIndex } from "../relations/useEntityIndex";

interface Props {
  campaignId: string;
  itemId: string;
  itemName: string;
}

type Holder = components["schemas"]["ItemHolderDto"];

/**
 * "Lo tienen" on an object's sheet (spec 016 FR-012): the PCs and NPCs that have it, each with its type badge and
 * quantity, with "Añadir…" (a selector of PCs and NPCs without those already in the group), "Editar" and "×".
 */
export function ItemHolders({ campaignId, itemId, itemName }: Props) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const writes = usePendingWrites();
  const index = useEntityIndex(campaignId);
  const holders = $api.useQuery("get", "/api/campaigns/{campaignId}/items/{itemId}/holders", {
    params: { path: { campaignId, itemId } },
  });
  const [adding, setAdding] = useState(false);
  const [picked, setPicked] = useState<string | null>(null);
  const [editing, setEditing] = useState<Holder | null>(null);
  const [removing, setRemoving] = useState<Holder | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const rows = holders.data ?? [];

  function save(holderId: string) {
    return (value: LinkQuantity) =>
      writes.run(async () => {
        await putHolding(campaignId, itemId, holderId, value);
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
        await removeHolding(campaignId, itemId, target.holder.id);
        await invalidate();
      });
    } catch (error) {
      setMessage(t(problemMessageKey(parseProblem(error).slug)));
    }
  }

  const dialogTitle = t("holdings.holders.dialogTitle", { item: itemName });
  const pickedHolder = picked ? index.get(picked) : undefined;

  return (
    <>
      <SheetGroup
        id={`${itemId}:holders`}
        title={t("holdings.holders.title")}
        kind="world"
        editable
        listTestId="item-holders"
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
                    kind="member"
                    typeBadges
                    label={t("holdings.holders.select")}
                    placeholder={t("holdings.holders.placeholder")}
                    excludeIds={rows.map((row) => row.holder.id)}
                    focusOnMount
                    onChange={(holderId) => {
                      if (!holderId) return;
                      setAdding(false);
                      setPicked(holderId);
                    }}
                  />
                </div>
                <Button variant="subtle" onClick={() => setAdding(false)}>
                  {t("holdings.cancel")}
                </Button>
              </Group>
            )}
            {holders.isPending && (
              <Group role="status">
                <Loader size="sm" />
                <Text>{t("holdings.holders.loading")}</Text>
              </Group>
            )}
            {holders.isError && <Alert color="red">{t("holdings.holders.error")}</Alert>}
            {holders.isSuccess && rows.length === 0 && (
              <Text c="dimmed">{t("holdings.holders.empty")}</Text>
            )}
          </>
        }
        items={rows.map((row) => (
          <Group gap="xs" wrap="nowrap" key={row.linkId}>
            <Portrait campaignId={campaignId} imageId={row.holder.portraitImageId} size={20} />
            <EntitySheetLink campaignId={campaignId} type={row.holder.type} id={row.holder.id}>
              {refLabel(row.holder)}
            </EntitySheetLink>
            <Badge size="xs" variant="light">
              {t(entityTypes[row.holder.type].labels.name)}
            </Badge>
            {relationSuffix(row.quantity, row.unit) !== "" && (
              <Text span size="sm">
                {relationSuffix(row.quantity, row.unit)}
              </Text>
            )}
            <LinkRowActions
              name={refLabel(row.holder)}
              onEdit={() => setEditing(row)}
              onRemove={() => setRemoving(row)}
            />
          </Group>
        ))}
      />
      {picked && pickedHolder && (
        <LinkQuantityDialog
          title={dialogTitle}
          onSave={save(picked)}
          onClose={() => setPicked(null)}
        />
      )}
      {editing && (
        <EditLinkQuantityDialog
          title={dialogTitle}
          settled={writes.settled}
          load={async () => {
            const result = await apiClient.GET(
              "/api/campaigns/{campaignId}/items/{itemId}/holders",
              { params: { path: { campaignId, itemId } } },
            );
            if (result.error || !result.data) throw result.error ?? new Error("empty");
            const fresh = result.data.find((row) => row.holder.id === editing.holder.id);
            return fresh ? { quantity: fresh.quantity ?? null, unit: fresh.unit ?? null } : null;
          }}
          onSave={save(editing.holder.id)}
          onClose={() => setEditing(null)}
        />
      )}
      {removing && (
        <ConfirmRemoveDialog
          title={t("holdings.holders.confirmRemove", {
            holder: refLabel(removing.holder),
            item: itemName,
          })}
          onConfirm={() => void confirmRemoval()}
          onCancel={() => setRemoving(null)}
        />
      )}
    </>
  );
}
