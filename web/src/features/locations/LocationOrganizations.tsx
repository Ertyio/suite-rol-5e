// SPDX-License-Identifier: AGPL-3.0-or-later
import {
  ActionIcon,
  Alert,
  Button,
  Checkbox,
  Group,
  List,
  Loader,
  Stack,
  Text,
  Title,
} from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import { EntitySelect, pathLabel, refLabel } from "../../components/EntitySelect";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";

interface Props {
  campaignId: string;
  locationId: string;
}

/**
 * Organizations operating in a location (FR-015, FR-016), optionally with those of the locations inside it, each
 * with the path of its location relative to this one. "Añadir organización" saves the choice at once.
 */
export function LocationOrganizations({ campaignId, locationId }: Props) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const [includeContained, setIncludeContained] = useState(false);
  const [adding, setAdding] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const { data, isPending, isError } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/locations/{locationId}/organizations",
    {
      params: {
        path: { campaignId, locationId },
        query: { includeContained: includeContained ? "true" : "false" },
      },
    },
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
  const params = (organizationId: string, atLocationId: string) => ({
    params: { path: { campaignId, organizationId, locationId: atLocationId } },
  });
  // Organizations already operating in this very location cannot be added again.
  const direct = (data ?? [])
    .filter((entry) => entry.relativePath.length === 0)
    .map((entry) => entry.organization.id);

  return (
    <Stack gap="xs" component="section" aria-label={t("locations.organizations.title")}>
      <Group justify="space-between">
        <Title order={3} size="h5">
          {t("locations.organizations.title")}
        </Title>
        {!adding && (
          <Button size="xs" variant="default" onClick={() => setAdding(true)}>
            {t("locations.organizations.add")}
          </Button>
        )}
      </Group>
      <Checkbox
        label={t("locations.organizations.includeContained")}
        checked={includeContained}
        onChange={(event) => setIncludeContained(event.currentTarget.checked)}
      />
      {message && <Alert color="red">{message}</Alert>}
      {adding && (
        <Group align="flex-end" wrap="nowrap">
          <div style={{ flex: 1 }}>
            <EntitySelect
              campaignId={campaignId}
              kind="organization"
              creatable={["organization"]}
              label={t("locations.organizations.select")}
              placeholder={t("locations.organizations.placeholder")}
              excludeIds={direct}
              focusOnMount
              onChange={(organizationId) => {
                if (!organizationId) return;
                setAdding(false);
                void write(() => add.mutateAsync(params(organizationId, locationId)));
              }}
            />
          </div>
          <Button variant="subtle" onClick={() => setAdding(false)}>
            {t("locations.organizations.cancel")}
          </Button>
        </Group>
      )}
      {isPending && (
        <Group role="status">
          <Loader size="sm" />
          <Text>{t("locations.organizations.loading")}</Text>
        </Group>
      )}
      {isError && <Alert color="red">{t("locations.organizations.error")}</Alert>}
      {data && data.length === 0 && <Text c="dimmed">{t("locations.organizations.empty")}</Text>}
      {data && data.length > 0 && (
        <List listStyleType="none" spacing={4} data-testid="location-organizations">
          {data.map((entry) => (
            <List.Item key={entry.linkId}>
              <Group gap="xs" wrap="nowrap">
                <Link
                  to="/campaigns/$campaignId/organizations/{-$organizationId}"
                  params={{ campaignId, organizationId: entry.organization.id }}
                >
                  {refLabel(entry.organization)}
                </Link>
                {entry.relativePath.length > 0 && (
                  <Text span c="dimmed" size="sm">
                    {t("locations.organizations.in", { path: pathLabel(entry.relativePath) })}
                  </Text>
                )}
                <ActionIcon
                  variant="subtle"
                  color="red"
                  size="sm"
                  aria-label={t("locations.organizations.remove", {
                    name: refLabel(entry.organization),
                  })}
                  onClick={() =>
                    void write(() =>
                      remove.mutateAsync(params(entry.organization.id, entry.location.id)),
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
