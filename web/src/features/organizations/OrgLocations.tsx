// SPDX-License-Identifier: AGPL-3.0-or-later
import { ActionIcon, Alert, Button, Group, List, Loader, Stack, Text, Title } from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import { EntitySelect, pathLabel, refLabel } from "../../components/EntitySelect";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";

interface Props {
  campaignId: string;
  organizationId: string;
}

/** Locations where an organization operates ("opera en", FR-013, FR-015), each with its path, and "Añadir ubicación". */
export function OrgLocations({ campaignId, organizationId }: Props) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const [adding, setAdding] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const { data, isPending, isError } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/organizations/{organizationId}/locations",
    { params: { path: { campaignId, organizationId } } },
  );
  const add = $api.useMutation(
    "put",
    "/api/campaigns/{campaignId}/organizations/{organizationId}/locations/{locationId}",
  );
  const remove = $api.useMutation(
    "delete",
    "/api/campaigns/{campaignId}/organizations/{organizationId}/locations/{locationId}",
  );

  async function write(action: () => Promise<unknown>) {
    setMessage(null);
    try {
      await action();
      await invalidate();
    } catch (error) {
      setMessage(t(problemMessageKey(parseProblem(error).slug)));
    }
  }
  const params = (locationId: string) => ({
    params: { path: { campaignId, organizationId, locationId } },
  });

  return (
    <Stack gap="xs" component="section" aria-label={t("organizations.locations.title")}>
      <Group justify="space-between">
        <Title order={3} size="h5">
          {t("organizations.locations.title")}
        </Title>
        {!adding && (
          <Button size="xs" variant="default" onClick={() => setAdding(true)}>
            {t("organizations.locations.add")}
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
              label={t("organizations.locations.select")}
              placeholder={t("organizations.locations.placeholder")}
              excludeIds={(data ?? []).map((entry) => entry.location.id)}
              focusOnMount
              onChange={(locationId) => {
                if (!locationId) return;
                setAdding(false);
                void write(() => add.mutateAsync(params(locationId)));
              }}
            />
          </div>
          <Button variant="subtle" onClick={() => setAdding(false)}>
            {t("organizations.locations.cancel")}
          </Button>
        </Group>
      )}
      {isPending && (
        <Group role="status">
          <Loader size="sm" />
          <Text>{t("organizations.locations.loading")}</Text>
        </Group>
      )}
      {isError && <Alert color="red">{t("organizations.locations.error")}</Alert>}
      {data && data.length === 0 && <Text c="dimmed">{t("organizations.locations.empty")}</Text>}
      {data && data.length > 0 && (
        <List listStyleType="none" spacing={4} data-testid="organization-locations">
          {data.map((entry) => (
            <List.Item key={entry.linkId}>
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
                  aria-label={t("organizations.locations.remove", {
                    name: refLabel(entry.location),
                  })}
                  onClick={() => void write(() => remove.mutateAsync(params(entry.location.id)))}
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
