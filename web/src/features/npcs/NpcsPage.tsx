// SPDX-License-Identifier: AGPL-3.0-or-later
import {
  Alert,
  Badge,
  Button,
  Group,
  Loader,
  NativeSelect,
  NavLink,
  Stack,
  Text,
  Title,
} from "@mantine/core";
import { Link, useNavigate, useParams } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import {
  ClassificationFilter,
  NothingWithFilter,
  valueParam,
} from "../../components/ClassificationFilter";
import { Portrait } from "../../components/Portrait";
import { NpcCreateModal } from "./NpcCreateModal";
import { NpcSheet } from "./NpcSheet";
import { npcLabel } from "./npcLabel";
import { isKnown, NARRATIVE_STATUSES, PARTY_STANCES } from "./npcDimensions";

/** NPC section: the alphabetical list (FR-014) with the selected sheet next to it, edited in place (FR-027). */
export function NpcsPage() {
  const { t } = useTranslation();
  const { campaignId = "", npcId } = useParams({ strict: false });
  const navigate = useNavigate();
  // The filters are not remembered: they live in this component and restart when the section is left (FR-009).
  const [stanceFilter, setStanceFilter] = useState("");
  const [statusFilter, setStatusFilter] = useState("");
  const [roles, setRoles] = useState<string[]>([]);
  const filtered = stanceFilter !== "" || statusFilter !== "" || roles.length > 0;
  const { data, isPending, isError } = $api.useQuery("get", "/api/campaigns/{campaignId}/npcs", {
    params: {
      path: { campaignId },
      query: {
        partyStance: stanceFilter || undefined,
        narrativeStatus: statusFilter || undefined,
        value: valueParam(roles),
      },
    },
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
        <Group grow gap="xs" align="flex-start">
          <NativeSelect
            size="xs"
            label={t("npcs.filters.partyStance")}
            value={stanceFilter}
            onChange={(event) => setStanceFilter(event.currentTarget.value)}
            data={[
              { value: "", label: t("npcs.filters.all") },
              { value: "NONE", label: t("npcs.unset") },
              ...PARTY_STANCES.map((value) => ({ value, label: t(`npcs.stance.${value}`) })),
            ]}
          />
          <NativeSelect
            size="xs"
            label={t("npcs.filters.narrativeStatus")}
            value={statusFilter}
            onChange={(event) => setStatusFilter(event.currentTarget.value)}
            data={[
              { value: "", label: t("npcs.filters.all") },
              { value: "NONE", label: t("npcs.unset") },
              ...NARRATIVE_STATUSES.map((value) => ({ value, label: t(`npcs.status.${value}`) })),
            ]}
          />
        </Group>
        <ClassificationFilter
          campaignId={campaignId}
          type="NPC"
          kind="ROLE"
          value={roles}
          onChange={setRoles}
        />
        {isPending && (
          <Group role="status">
            <Loader size="sm" />
            <Text>{t("npcs.list.loading")}</Text>
          </Group>
        )}
        {isError && <Alert color="red">{t("npcs.list.error")}</Alert>}
        {data && data.length === 0 && roles.length > 0 && (
          <NothingWithFilter
            onClear={() => {
              setRoles([]);
              setStanceFilter("");
              setStatusFilter("");
            }}
          />
        )}
        {data && data.length === 0 && roles.length === 0 && (
          <Text>{t(filtered ? "npcs.list.noMatch" : "npcs.list.empty")}</Text>
        )}
        {data && data.length > 0 && (
          <ul style={{ listStyle: "none", margin: 0, padding: 0 }} data-testid="npc-list">
            {data.map((npc) => (
              <li key={npc.id}>
                <NavLink
                  label={
                    <Group gap="xs" wrap="nowrap" align="flex-start">
                      <Portrait campaignId={campaignId} imageId={npc.portraitImageId} size={28} />
                      <Group gap={4} wrap="wrap">
                        <span>{npcLabel(npc)}</span>
                        {isKnown(PARTY_STANCES, npc.partyStance) && (
                          <Badge size="xs" variant="light" data-testid="npc-stance-badge">
                            {t(`npcs.stance.${npc.partyStance}`)}
                          </Badge>
                        )}
                        {isKnown(NARRATIVE_STATUSES, npc.narrativeStatus) && (
                          <Badge
                            size="xs"
                            variant="light"
                            color="orange"
                            data-testid="npc-status-badge"
                          >
                            {t(`npcs.status.${npc.narrativeStatus}`)}
                          </Badge>
                        )}
                      </Group>
                    </Group>
                  }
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
