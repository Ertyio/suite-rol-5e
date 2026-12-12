// SPDX-License-Identifier: AGPL-3.0-or-later
import { ActionIcon, Alert, Button, Group, Text } from "@mantine/core";
import { useQueryClient } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import { CommonKnowledgeRowButton } from "../../components/CommonKnowledgeRowButton";
import { EntitySelect, pathLabel, refLabel } from "../../components/EntitySelect";
import { SheetGroup } from "../../components/SheetGroup";

const AFFECTED_PATHS = [
  "/api/campaigns/{campaignId}/npcs/{npcId}/frequented-locations",
  "/api/campaigns/{campaignId}/player-characters/{pcId}/frequented-locations",
  "/api/campaigns/{campaignId}/player-characters/{pcId}",
  "/api/campaigns/{campaignId}/player-characters",
  "/api/campaigns/{campaignId}/search",
  "/api/campaigns/{campaignId}/locations/{locationId}/npcs",
  "/api/campaigns/{campaignId}/locations/{locationId}",
];

interface Props {
  campaignId: string;
  /** The NPC or PC whose locations are listed. */
  ownerId: string;
  /** NPCs frequent locations; PCs know them (spec 008 FR-007). Same routes and shapes. */
  owner?: "npcs" | "player-characters";
}

/**
 * Locations an NPC frequents (FR-021, FR-023), each with its path, and removable. "Añadir ubicación" shows one
 * searchable selector of the existing locations; choosing one saves it at once (spec 004 §8). It also offers
 * "Crear ubicación «texto»", which creates the location at the root and links it (spec 005 FR-027). The same
 * component serves the PC tab "Ubicaciones conocidas" (spec 008 FR-007) with its own texts.
 */
export function FrequentedLocations({ campaignId, ownerId, owner = "npcs" }: Props) {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const [adding, setAdding] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const isNpc = owner === "npcs";
  const texts = isNpc ? "npcs.locations" : "pcs.locations";
  const npcList = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/npcs/{npcId}/frequented-locations",
    { params: { path: { campaignId, npcId: ownerId } } },
    { enabled: isNpc },
  );
  const pcList = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/frequented-locations",
    { params: { path: { campaignId, pcId: ownerId } } },
    { enabled: !isNpc },
  );
  const { data, isPending, isError } = isNpc ? npcList : pcList;
  const addNpc = $api.useMutation(
    "put",
    "/api/campaigns/{campaignId}/npcs/{npcId}/frequented-locations/{locationId}",
  );
  const addPc = $api.useMutation(
    "put",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/frequented-locations/{locationId}",
  );
  const removeNpc = $api.useMutation(
    "delete",
    "/api/campaigns/{campaignId}/npcs/{npcId}/frequented-locations/{locationId}",
  );
  const removePc = $api.useMutation(
    "delete",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/frequented-locations/{locationId}",
  );
  const addLocation = (locationId: string) =>
    isNpc
      ? addNpc.mutateAsync({ params: { path: { campaignId, npcId: ownerId, locationId } } })
      : addPc.mutateAsync({ params: { path: { campaignId, pcId: ownerId, locationId } } });
  const removeLocation = (locationId: string) =>
    isNpc
      ? removeNpc.mutateAsync({ params: { path: { campaignId, npcId: ownerId, locationId } } })
      : removePc.mutateAsync({ params: { path: { campaignId, pcId: ownerId, locationId } } });

  const refresh = () =>
    queryClient.invalidateQueries({
      predicate: (query) => AFFECTED_PATHS.includes(String(query.queryKey[1])),
    });

  async function write(action: () => Promise<unknown>) {
    setMessage(null);
    try {
      await action();
      await refresh();
    } catch (error) {
      setMessage(t(problemMessageKey(parseProblem(error).slug)));
    }
  }

  const chosen = new Set((data ?? []).map((entry) => entry.location.id));

  const top = (
    <>
      {message && <Alert color="red">{message}</Alert>}
      {adding && (
        <Group align="flex-end" wrap="nowrap">
          <div style={{ flex: 1 }}>
            <EntitySelect
              campaignId={campaignId}
              kind="LOCATION"
              creatable={["LOCATION"]}
              label={t(`${texts}.select`)}
              placeholder={t(`${texts}.placeholder`)}
              value={null}
              excludeIds={[...chosen]}
              focusOnMount
              onChange={(locationId) => {
                if (!locationId) return;
                setAdding(false);
                void write(() => addLocation(locationId));
              }}
            />
          </div>
          <Button variant="subtle" onClick={() => setAdding(false)}>
            {t(`${texts}.cancel`)}
          </Button>
        </Group>
      )}
      {isPending && <Text c="dimmed">{t(`${texts}.loading`)}</Text>}
      {isError && <Alert color="red">{t(`${texts}.error`)}</Alert>}
      {/* The PC's tab keeps its empty text; a group without items is one line (spec 011 FR-004). */}
      {!isNpc && data && data.length === 0 && <Text c="dimmed">{t(`${texts}.empty`)}</Text>}
    </>
  );

  return (
    <SheetGroup
      id={`${ownerId}:locations`}
      title={t(`${texts}.title`)}
      kind="world"
      editable
      uncut={!isNpc}
      icon={isNpc}
      listTestId={isNpc ? "npc-locations" : "pc-locations"}
      actions={
        !adding && (
          <Button size="xs" variant="default" onClick={() => setAdding(true)}>
            {t(`${texts}.add`)}
          </Button>
        )
      }
      top={top}
      items={(data ?? []).map((entry) => (
        <Group gap="xs" wrap="nowrap" key={entry.location.id}>
          <Link
            to="/campaigns/$campaignId/locations/{-$locationId}"
            params={{ campaignId, locationId: entry.location.id }}
          >
            {pathLabel(entry.path)}
          </Link>
          {!isNpc && (
            <CommonKnowledgeRowButton
              campaignId={campaignId}
              pcId={ownerId}
              sourceId={entry.location.id}
              sourceName={refLabel(entry.location)}
              onError={setMessage}
            />
          )}
          <ActionIcon
            variant="subtle"
            color="red"
            size="sm"
            aria-label={t(`${texts}.remove`, { name: refLabel(entry.location) })}
            onClick={() => void write(() => removeLocation(entry.location.id))}
          >
            {"×"}
          </ActionIcon>
        </Group>
      ))}
    />
  );
}
