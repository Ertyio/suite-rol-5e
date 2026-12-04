// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Loader, NavLink, Stack, Text, Title } from "@mantine/core";
import { Link, useNavigate, useParams } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { NpcCreateModal } from "./NpcCreateModal";
import { NpcSheet } from "./NpcSheet";
import { npcLabel } from "./npcLabel";

/** NPC section: the alphabetical list (FR-014) with the selected sheet next to it, edited in place (FR-027). */
export function NpcsPage() {
  const { t } = useTranslation();
  const { campaignId = "", npcId } = useParams({ strict: false });
  const navigate = useNavigate();
  const { data, isPending, isError } = $api.useQuery("get", "/api/campaigns/{campaignId}/npcs", {
    params: { path: { campaignId } },
  });
  const [creating, setCreating] = useState(false);

  const openNpc = (id: string) =>
    void navigate({
      to: "/campaigns/$campaignId/npcs/{-$npcId}",
      params: { campaignId, npcId: id },
    });

  return (
    <Group align="flex-start" wrap="nowrap" gap="xl" data-testid="section-npcs">
      <Stack w={260} miw={220} gap="sm" component="section" aria-label={t("npcs.list.label")}>
        <Group justify="space-between">
          <Title order={2} size="h3">
            {t("npcs.title")}
          </Title>
          <Button size="xs" onClick={() => setCreating(true)}>
            {t("npcs.create.open")}
          </Button>
        </Group>
        {isPending && (
          <Group role="status">
            <Loader size="sm" />
            <Text>{t("npcs.list.loading")}</Text>
          </Group>
        )}
        {isError && <Alert color="red">{t("npcs.list.error")}</Alert>}
        {data && data.length === 0 && <Text>{t("npcs.list.empty")}</Text>}
        {data && data.length > 0 && (
          <ul style={{ listStyle: "none", margin: 0, padding: 0 }} data-testid="npc-list">
            {data.map((npc) => (
              <li key={npc.id}>
                <NavLink
                  label={npcLabel(npc)}
                  active={npc.id === npcId}
                  aria-current={npc.id === npcId ? "page" : undefined}
                  renderRoot={(props) => (
                    <Link
                      {...props}
                      to="/campaigns/$campaignId/npcs/{-$npcId}"
                      params={{ campaignId, npcId: npc.id }}
                    />
                  )}
                />
              </li>
            ))}
          </ul>
        )}
      </Stack>
      <div style={{ flex: 1, minWidth: 0 }}>
        {npcId ? (
          <NpcSheet campaignId={campaignId} npcId={npcId} onOpenNpc={openNpc} />
        ) : (
          <Text c="dimmed">{t("npcs.sheet.none")}</Text>
        )}
      </div>
      {creating && (
        <NpcCreateModal
          campaignId={campaignId}
          onClose={() => setCreating(false)}
          onOpenNpc={(id) => {
            setCreating(false);
            openNpc(id);
          }}
        />
      )}
    </Group>
  );
}
