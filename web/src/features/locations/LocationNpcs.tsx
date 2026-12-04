// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Checkbox, Group, List, Loader, Stack, Text, Title } from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { pathLabel, refLabel } from "../../components/LocationSelect";
import { LocationNpcCreateModal } from "./LocationNpcCreateModal";

interface Props {
  campaignId: string;
  locationId: string;
}

/** NPCs that frequent a location, optionally with those of the locations inside it (FR-023), and "create NPC here". */
export function LocationNpcs({ campaignId, locationId }: Props) {
  const { t } = useTranslation();
  const [includeContained, setIncludeContained] = useState(false);
  const [creating, setCreating] = useState(false);
  const { data, isPending, isError } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/locations/{locationId}/npcs",
    {
      params: {
        path: { campaignId, locationId },
        query: { includeContained: includeContained ? "true" : "false" },
      },
    },
  );

  return (
    <Stack gap="xs" component="section" aria-label={t("locations.npcs.title")}>
      <Group justify="space-between">
        <Title order={3} size="h5">
          {t("locations.npcs.title")}
        </Title>
        <Button size="xs" variant="default" onClick={() => setCreating(true)}>
          {t("locations.npcs.create")}
        </Button>
      </Group>
      <Checkbox
        label={t("locations.npcs.includeContained")}
        checked={includeContained}
        onChange={(event) => setIncludeContained(event.currentTarget.checked)}
      />
      {isPending && (
        <Group role="status">
          <Loader size="sm" />
          <Text>{t("locations.npcs.loading")}</Text>
        </Group>
      )}
      {isError && <Alert color="red">{t("locations.npcs.error")}</Alert>}
      {data && data.length === 0 && <Text c="dimmed">{t("locations.npcs.empty")}</Text>}
      {data && data.length > 0 && (
        <List listStyleType="none" spacing={4} data-testid="location-npcs">
          {data.map((entry) => (
            <List.Item key={`${entry.npc.id}-${entry.location.id}`}>
              <Link
                to="/campaigns/$campaignId/npcs/{-$npcId}"
                params={{ campaignId, npcId: entry.npc.id }}
              >
                {refLabel(entry.npc)}
              </Link>
              {entry.relativePath.length > 0 && (
                <Text span c="dimmed" size="sm">
                  {" "}
                  {t("locations.npcs.in", { path: pathLabel(entry.relativePath) })}
                </Text>
              )}
            </List.Item>
          ))}
        </List>
      )}
      {creating && (
        <LocationNpcCreateModal
          campaignId={campaignId}
          locationId={locationId}
          onClose={() => setCreating(false)}
        />
      )}
    </Stack>
  );
}
