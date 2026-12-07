// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Text } from "@mantine/core";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { apiClient } from "../../api/client";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";
import type { IndexedEntity } from "./useEntityIndex";
import { typedRelationFor, type TypedRelationKind } from "./typedRelation";

interface Props {
  campaignId: string;
  source: IndexedEntity;
  target: IndexedEntity;
  label: string;
  /** Called after the typed link was created; the dialog closes and no free relation is created. */
  onAccepted: () => void;
}

/** Calls the route of the sheet that holds the typed link (spec 009 FR-017, plan §1: no new route). */
async function createTypedLink(
  campaignId: string,
  kind: TypedRelationKind,
  source: string,
  target: string,
) {
  switch (kind) {
    case "member":
      return apiClient.PUT(
        "/api/campaigns/{campaignId}/organizations/{organizationId}/members/{memberId}",
        {
          params: { path: { campaignId, organizationId: target, memberId: source } },
        },
      );
    case "frequents":
      return apiClient.PUT(
        "/api/campaigns/{campaignId}/npcs/{npcId}/frequented-locations/{locationId}",
        { params: { path: { campaignId, npcId: source, locationId: target } } },
      );
    case "knows":
      return apiClient.PUT(
        "/api/campaigns/{campaignId}/player-characters/{pcId}/frequented-locations/{locationId}",
        { params: { path: { campaignId, pcId: source, locationId: target } } },
      );
    case "operates":
      return apiClient.PUT(
        "/api/campaigns/{campaignId}/organizations/{organizationId}/locations/{locationId}",
        { params: { path: { campaignId, organizationId: source, locationId: target } } },
      );
  }
}

/**
 * When the label names a typed link that the two ends admit ("miembro de", "frecuenta", "conoce", "opera en"),
 * offers to create that link on the sheets instead. It can be ignored (spec 009 FR-017).
 */
export function TypedRelationHint({ campaignId, source, target, label, onAccepted }: Props) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const [pending, setPending] = useState(false);
  const [failed, setFailed] = useState(false);
  const kind = typedRelationFor(label, source.type, target.type);
  if (!kind) return null;

  async function accept() {
    if (!kind) return;
    setPending(true);
    setFailed(false);
    try {
      const { error } = await createTypedLink(campaignId, kind, source.id, target.id);
      if (error) throw error;
      await invalidate();
      onAccepted();
    } catch {
      setPending(false);
      setFailed(true);
    }
  }

  return (
    <Alert color="blue" variant="light" data-testid="typed-relation-hint" role="group">
      <Group justify="space-between" wrap="nowrap" align="flex-start">
        <Text size="sm">
          {t("relations.hint.intro")}{" "}
          {t(`relations.hint.${kind}`, { source: source.name, target: target.name })}
        </Text>
        <Button size="xs" loading={pending} onClick={() => void accept()}>
          {t("relations.hint.accept")}
        </Button>
      </Group>
      {failed && (
        <Text size="sm" c="red">
          {t("relations.hint.error")}
        </Text>
      )}
    </Alert>
  );
}
