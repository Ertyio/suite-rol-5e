// SPDX-License-Identifier: AGPL-3.0-or-later
import { ActionIcon, Alert, Button, Group, List, Loader, Stack, Text, Title } from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import { EntitySelect, refLabel } from "../../components/EntitySelect";
import { InactiveMark } from "../../components/InactiveMark";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";

interface Props {
  campaignId: string;
  organizationId: string;
}

/**
 * Members of an organization (FR-013, FR-014): NPCs first, then PCs with the active ones first (the API's order),
 * the inactive PCs marked. "Añadir miembro" shows one searchable selector; choosing saves at once (FR-016).
 */
export function OrgMembers({ campaignId, organizationId }: Props) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const [adding, setAdding] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const { data, isPending, isError } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/organizations/{organizationId}/members",
    { params: { path: { campaignId, organizationId } } },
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
  const params = (memberId: string) => ({
    params: { path: { campaignId, organizationId, memberId } },
  });

  return (
    <Stack gap="xs" component="section" aria-label={t("organizations.members.title")}>
      <Group justify="space-between">
        <Title order={3} size="h5">
          {t("organizations.members.title")}
        </Title>
        {!adding && (
          <Button size="xs" variant="default" onClick={() => setAdding(true)}>
            {t("organizations.members.add")}
          </Button>
        )}
      </Group>
      {message && <Alert color="red">{message}</Alert>}
      {adding && (
        <Group align="flex-end" wrap="nowrap">
          <div style={{ flex: 1 }}>
            <EntitySelect
              campaignId={campaignId}
              kind="member"
              creatable={["npc", "pc"]}
              label={t("organizations.members.select")}
              placeholder={t("organizations.members.placeholder")}
              excludeIds={(data ?? []).map((entry) => entry.member.id)}
              focusOnMount
              onChange={(memberId) => {
                if (!memberId) return;
                setAdding(false);
                void write(() => add.mutateAsync(params(memberId)));
              }}
            />
          </div>
          <Button variant="subtle" onClick={() => setAdding(false)}>
            {t("organizations.members.cancel")}
          </Button>
        </Group>
      )}
      {isPending && (
        <Group role="status">
          <Loader size="sm" />
          <Text>{t("organizations.members.loading")}</Text>
        </Group>
      )}
      {isError && <Alert color="red">{t("organizations.members.error")}</Alert>}
      {data && data.length === 0 && <Text c="dimmed">{t("organizations.members.empty")}</Text>}
      {data && data.length > 0 && (
        <List listStyleType="none" spacing={4} data-testid="organization-members">
          {data.map(({ linkId, member }) => (
            <List.Item key={linkId}>
              <Group gap="xs" wrap="nowrap">
                {member.type === "PC" ? (
                  <Link
                    to="/campaigns/$campaignId/player-characters/{-$pcId}"
                    params={{ campaignId, pcId: member.id }}
                  >
                    {refLabel(member)}
                  </Link>
                ) : (
                  <Link
                    to="/campaigns/$campaignId/npcs/{-$npcId}"
                    params={{ campaignId, npcId: member.id }}
                  >
                    {refLabel(member)}
                  </Link>
                )}
                <Text span size="xs" c="dimmed">
                  {t(member.type === "PC" ? "search.types.pc" : "search.types.npc")}
                </Text>
                {member.inactive && <InactiveMark />}
                <ActionIcon
                  variant="subtle"
                  color="red"
                  size="sm"
                  aria-label={t("organizations.members.remove", { name: refLabel(member) })}
                  onClick={() => void write(() => remove.mutateAsync(params(member.id)))}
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
