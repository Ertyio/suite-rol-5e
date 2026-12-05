// SPDX-License-Identifier: AGPL-3.0-or-later
import { ActionIcon, Alert, Button, Group, List, Stack, Text, Title } from "@mantine/core";
import { useQueryClient } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import { EntitySelect, pathLabel, refLabel } from "../../components/EntitySelect";

const AFFECTED_PATHS = [
  "/api/campaigns/{campaignId}/npcs/{npcId}/frequented-locations",
  "/api/campaigns/{campaignId}/locations/{locationId}/npcs",
  "/api/campaigns/{campaignId}/locations/{locationId}",
];

interface Props {
  campaignId: string;
  npcId: string;
}

/**
 * Locations an NPC frequents (FR-021, FR-023), each with its path, and removable. "Añadir ubicación" shows one
 * searchable selector of the existing locations; choosing one saves it at once (spec 004 §8). It also offers
 * "Crear ubicación «texto»", which creates the location at the root and links it (spec 005 FR-027).
 */
export function FrequentedLocations({ campaignId, npcId }: Props) {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const [adding, setAdding] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const { data, isPending, isError } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/npcs/{npcId}/frequented-locations",
    { params: { path: { campaignId, npcId } } },
  );
  const add = $api.useMutation(
    "put",
    "/api/campaigns/{campaignId}/npcs/{npcId}/frequented-locations/{locationId}",
  );
  const remove = $api.useMutation(
    "delete",
    "/api/campaigns/{campaignId}/npcs/{npcId}/frequented-locations/{locationId}",
  );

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

  return (
    <Stack gap="xs" component="section" aria-label={t("npcs.locations.title")}>
      <Group justify="space-between">
        <Title order={3} size="h5">
          {t("npcs.locations.title")}
        </Title>
        {!adding && (
          <Button size="xs" variant="default" onClick={() => setAdding(true)}>
            {t("npcs.locations.add")}
          </Button>
        )}
      </Group>
      {message && <Alert color="red">{message}</Alert>}
      {adding && (
        <Group align="flex-end" wrap="nowrap">
          <div style={{ flex: 1 }}>
            <EntitySelect
              campaignId={campaignId}
              kind="location"
              creatable={["location"]}
              label={t("npcs.locations.select")}
              placeholder={t("npcs.locations.placeholder")}
              value={null}
              excludeIds={[...chosen]}
              focusOnMount
              onChange={(locationId) => {
                if (!locationId) return;
                setAdding(false);
                void write(() =>
                  add.mutateAsync({ params: { path: { campaignId, npcId, locationId } } }),
                );
              }}
            />
          </div>
          <Button variant="subtle" onClick={() => setAdding(false)}>
            {t("npcs.locations.cancel")}
          </Button>
        </Group>
      )}
      {isPending && <Text c="dimmed">{t("npcs.locations.loading")}</Text>}
      {isError && <Alert color="red">{t("npcs.locations.error")}</Alert>}
      {data && data.length === 0 && <Text c="dimmed">{t("npcs.locations.empty")}</Text>}
      {data && data.length > 0 && (
        <List listStyleType="none" spacing={4} data-testid="npc-locations">
          {data.map((entry) => (
            <List.Item key={entry.location.id}>
              <Group gap="xs" wrap="nowrap">
                <Link
                  to="/campaigns/$campaignId/locations/{-$locationId}"
                  params={{ campaignId, locationId: entry.location.id }}
                >
                  {pathLabel(entry.path)}
                </Link>
                <ActionIcon
                  variant="subtle"
                  color="red"
                  size="sm"
                  aria-label={t("npcs.locations.remove", { name: refLabel(entry.location) })}
                  onClick={() =>
                    void write(() =>
                      remove.mutateAsync({
                        params: { path: { campaignId, npcId, locationId: entry.location.id } },
                      }),
                    )
                  }
                >
                  {"×"}
                </ActionIcon>
              </Group>
            </List.Item>
          ))}
        </List>
      )}
    </Stack>
  );
}
