// SPDX-License-Identifier: AGPL-3.0-or-later
import { ActionIcon, Alert, Button, Group, List, Stack, Text, Title } from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import { EntitySelect, refLabel } from "../../components/EntitySelect";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";

interface Props {
  campaignId: string;
  npcId: string;
}

/**
 * Organizations an NPC belongs to (FR-014, FR-016): each linked to its sheet and removable; "Añadir organización"
 * shows one searchable selector of the existing organizations and saves the choice at once.
 */
export function NpcOrganizations({ campaignId, npcId }: Props) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const [adding, setAdding] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const { data, isPending, isError } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/npcs/{npcId}/organizations",
    { params: { path: { campaignId, npcId } } },
  );
  const add = $api.useMutation(
    "put",
    "/api/campaigns/{campaignId}/organizations/{organizationId}/members/{memberId}",
  );
  const remove = $api.useMutation(
    "delete",
    "/api/campaigns/{campaignId}/organizations/{organizationId}/members/{memberId}",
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
  const params = (organizationId: string) => ({
    params: { path: { campaignId, organizationId, memberId: npcId } },
  });

  return (
    <Stack gap="xs" component="section" aria-label={t("npcs.organizations.title")}>
      <Group justify="space-between">
        <Title order={3} size="h5">
          {t("npcs.organizations.title")}
        </Title>
        {!adding && (
          <Button size="xs" variant="default" onClick={() => setAdding(true)}>
            {t("npcs.organizations.add")}
          </Button>
        )}
      </Group>
      {message && <Alert color="red">{message}</Alert>}
      {adding && (
        <Group align="flex-end" wrap="nowrap">
          <div style={{ flex: 1 }}>
            <EntitySelect
              campaignId={campaignId}
              kind="organization"
              creatable={["organization"]}
              label={t("npcs.organizations.select")}
              placeholder={t("npcs.organizations.placeholder")}
              excludeIds={(data ?? []).map((entry) => entry.organization.id)}
              focusOnMount
              onChange={(organizationId) => {
                if (!organizationId) return;
                setAdding(false);
                void write(() => add.mutateAsync(params(organizationId)));
              }}
            />
          </div>
          <Button variant="subtle" onClick={() => setAdding(false)}>
            {t("npcs.organizations.cancel")}
          </Button>
        </Group>
      )}
      {isPending && <Text c="dimmed">{t("npcs.organizations.loading")}</Text>}
      {isError && <Alert color="red">{t("npcs.organizations.error")}</Alert>}
      {data && data.length === 0 && <Text c="dimmed">{t("npcs.organizations.empty")}</Text>}
      {data && data.length > 0 && (
        <List listStyleType="none" spacing={4} data-testid="npc-organizations">
          {data.map((entry) => (
            <List.Item key={entry.linkId}>
              <Group gap="xs" wrap="nowrap">
                <Link
                  to="/campaigns/$campaignId/organizations/{-$organizationId}"
                  params={{ campaignId, organizationId: entry.organization.id }}
                >
                  {refLabel(entry.organization)}
                </Link>
                <ActionIcon
                  variant="subtle"
                  color="red"
                  size="sm"
                  aria-label={t("npcs.organizations.remove", {
                    name: refLabel(entry.organization),
                  })}
                  onClick={() =>
                    void write(() => remove.mutateAsync(params(entry.organization.id)))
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
