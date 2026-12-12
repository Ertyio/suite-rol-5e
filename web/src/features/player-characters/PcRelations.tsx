// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Badge, Button, Group, Loader, Stack, Text } from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import type { components } from "../../api/schema";
import { CommonKnowledgeRowButton } from "../../components/CommonKnowledgeRowButton";
import { FreeRelationText, useFreeRelations } from "../../components/FreeRelationsGroup";
import { EntitySelect, refLabel } from "../../components/EntitySelect";
import { Portrait } from "../../components/Portrait";
import { RelationItem } from "../../components/RelationItem";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";

type Attitude = components["schemas"]["AttitudeTowardsPcDto"];
type Membership = components["schemas"]["OrganizationOfPcDto"];

/** The relations of a PC that tabs show: the attitudes of NPCs towards it and its organizations (FR-004). */
export function usePcRelations(campaignId: string, pcId: string) {
  const params = { params: { path: { campaignId, pcId } } };
  const attitudes = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/attitudes",
    params,
  );
  const organizations = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/organizations",
    params,
  );
  const free = useFreeRelations(campaignId, pcId);
  return { attitudes, organizations, free };
}

/** Stores or removes a highlight of the PC's sheet (FR-025) and reports a failure as a message. */
function useHighlight(campaignId: string, pcId: string) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const [message, setMessage] = useState<string | null>(null);
  const put = $api.useMutation(
    "put",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/highlights/{linkId}",
  );
  const remove = $api.useMutation(
    "delete",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/highlights/{linkId}",
  );
  async function toggle(linkId: string, highlighted: boolean) {
    setMessage(null);
    const params = { params: { path: { campaignId, pcId, linkId } } };
    try {
      if (highlighted) await remove.mutateAsync(params);
      else await put.mutateAsync(params);
      await invalidate();
    } catch (error) {
      setMessage(t(problemMessageKey(parseProblem(error).slug)));
    }
  }
  return { toggle, message };
}

function AttitudeItem({
  campaignId,
  attitude,
  defaultOpen,
  onToggleStar,
}: {
  campaignId: string;
  attitude: Attitude;
  defaultOpen?: boolean;
  onToggleStar: () => void;
}) {
  const { t } = useTranslation();
  const name = refLabel(attitude.npc);
  return (
    <RelationItem
      name={name}
      defaultOpen={defaultOpen}
      starred={attitude.highlighted}
      onToggleStar={onToggleStar}
      testId="pc-attitude"
      stateId={`attitude:${attitude.linkId}${defaultOpen ? ":highlights" : ""}`}
      header={
        <>
          <Portrait campaignId={campaignId} imageId={attitude.npc.portraitImageId} size={20} />
          <Text fw={500}>{name}</Text>
          <Badge variant="light" color="grape">
            {t(`npcs.attitudes.values.${attitude.value}`, { defaultValue: attitude.value })}
          </Badge>
        </>
      }
    >
      <Stack gap={4}>
        <Text data-testid="relation-note">{attitude.note || t("pcs.relations.noNote")}</Text>
        <Link
          to="/campaigns/$campaignId/npcs/{-$npcId}"
          params={{ campaignId, npcId: attitude.npc.id }}
        >
          {t("pcs.relations.openSheet", { name })}
        </Link>
      </Stack>
    </RelationItem>
  );
}

function MembershipItem({
  campaignId,
  membership,
  pcId,
  defaultOpen,
  onToggleStar,
  onRemove,
  onError,
  withKnowledge = false,
}: {
  campaignId: string;
  membership: Membership;
  pcId: string;
  defaultOpen?: boolean;
  onToggleStar: () => void;
  onRemove?: () => void;
  onError?: (message: string) => void;
  /** Shows the row button of the common knowledge (only in the "Organizaciones" tab, spec 008 FR-012). */
  withKnowledge?: boolean;
}) {
  const { t } = useTranslation();
  const name = refLabel(membership.organization);
  return (
    <RelationItem
      name={name}
      defaultOpen={defaultOpen}
      starred={membership.highlighted}
      onToggleStar={onToggleStar}
      onRemove={onRemove}
      actions={
        withKnowledge ? (
          <CommonKnowledgeRowButton
            campaignId={campaignId}
            pcId={pcId}
            sourceId={membership.organization.id}
            sourceName={name}
            onError={onError}
          />
        ) : undefined
      }
      testId="pc-membership"
      stateId={`membership:${membership.linkId}${defaultOpen ? ":highlights" : ""}`}
      header={
        <>
          <Text fw={500}>{name}</Text>
          {membership.types.map((type) => (
            <Badge key={type} variant="light" color="orange">
              {type}
            </Badge>
          ))}
        </>
      }
    >
      <Stack gap={4}>
        <Text data-testid="relation-description">
          {membership.description || t("pcs.relations.noDescription")}
        </Text>
        <Link
          to="/campaigns/$campaignId/organizations/{-$organizationId}"
          params={{ campaignId, organizationId: membership.organization.id }}
        >
          {t("pcs.relations.openSheet", { name })}
        </Link>
      </Stack>
    </RelationItem>
  );
}

type Relations = ReturnType<typeof usePcRelations>;

function List({ children }: { children: React.ReactNode }) {
  return (
    <Stack gap="xs" component="ul" style={{ listStyle: "none", margin: 0, padding: 0 }}>
      {children}
    </Stack>
  );
}

function Loading({ label }: { label: string }) {
  return (
    <Group role="status">
      <Loader size="sm" />
      <Text>{label}</Text>
    </Group>
  );
}

/** "Destacadas" (FR-025): the highlighted relations of every type, unfolded, attitudes first and then organizations. */
export function HighlightsTab({
  campaignId,
  pcId,
  relations,
}: {
  campaignId: string;
  pcId: string;
  relations: Relations;
}) {
  const { t } = useTranslation();
  const highlight = useHighlight(campaignId, pcId);
  const { attitudes, organizations, free } = relations;
  if (attitudes.isPending || organizations.isPending || free.query.isPending)
    return <Loading label={t("pcs.loading")} />;
  if (attitudes.isError || organizations.isError || !attitudes.data || !organizations.data) {
    return <Alert color="red">{t("pcs.relations.error")}</Alert>;
  }
  // The highlighted free relations come after attitudes and organizations, read-only (spec 011 FR-008).
  const starredFree = free.relations.filter((relation) => relation.highlighted);
  const starredAttitudes = attitudes.data.filter((attitude) => attitude.highlighted);
  const starredOrganizations = organizations.data.filter((membership) => membership.highlighted);
  return (
    <Stack gap="sm" data-testid="pc-highlights">
      {highlight.message && <Alert color="red">{highlight.message}</Alert>}
      {free.query.isError && (
        <Text c="red" size="sm">
          {t("groups.free.error")}
        </Text>
      )}
      {starredAttitudes.length + starredOrganizations.length + starredFree.length === 0 ? (
        <Text c="dimmed" data-testid="highlights-empty">
          {t("pcs.highlights.empty")}
        </Text>
      ) : (
        <List>
          {starredAttitudes.map((attitude) => (
            <AttitudeItem
              key={attitude.linkId}
              campaignId={campaignId}
              attitude={attitude}
              defaultOpen
              onToggleStar={() => void highlight.toggle(attitude.linkId, true)}
            />
          ))}
          {starredOrganizations.map((membership) => (
            <MembershipItem
              key={membership.linkId}
              campaignId={campaignId}
              membership={membership}
              pcId={pcId}
              defaultOpen
              onToggleStar={() => void highlight.toggle(membership.linkId, true)}
            />
          ))}
          {starredFree.map((relation) => (
            <li key={relation.id} data-testid="pc-free-relation">
              <FreeRelationText campaignId={campaignId} entityId={pcId} relation={relation} />
            </li>
          ))}
        </List>
      )}
    </Stack>
  );
}

/** "PNJs (n)" (FR-004, FR-024): the attitudes of NPCs towards this PC, read-only, each a folded collapsible. */
export function NpcsTab({
  campaignId,
  pcId,
  relations,
}: {
  campaignId: string;
  pcId: string;
  relations: Relations;
}) {
  const { t } = useTranslation();
  const highlight = useHighlight(campaignId, pcId);
  const { data, isPending, isError } = relations.attitudes;
  if (isPending) return <Loading label={t("pcs.loading")} />;
  if (isError || !data) return <Alert color="red">{t("pcs.relations.error")}</Alert>;
  return (
    <Stack gap="sm" data-testid="pc-npcs">
      {highlight.message && <Alert color="red">{highlight.message}</Alert>}
      {data.length === 0 ? (
        <Text c="dimmed">{t("pcs.npcs.empty")}</Text>
      ) : (
        <List>
          {data.map((attitude) => (
            <AttitudeItem
              key={attitude.linkId}
              campaignId={campaignId}
              attitude={attitude}
              onToggleStar={() => void highlight.toggle(attitude.linkId, attitude.highlighted)}
            />
          ))}
        </List>
      )}
    </Stack>
  );
}

/** "Organizaciones (n)" (FR-014, FR-024): memberships as folded collapsibles, with "Añadir organización". */
export function OrganizationsTab({
  campaignId,
  pcId,
  relations,
}: {
  campaignId: string;
  pcId: string;
  relations: Relations;
}) {
  const { t } = useTranslation();
  const highlight = useHighlight(campaignId, pcId);
  const invalidate = useInvalidateWorld();
  const [adding, setAdding] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const add = $api.useMutation(
    "put",
    "/api/campaigns/{campaignId}/organizations/{organizationId}/members/{memberId}",
  );
  const remove = $api.useMutation(
    "delete",
    "/api/campaigns/{campaignId}/organizations/{organizationId}/members/{memberId}",
  );
  const { data, isPending, isError } = relations.organizations;
  if (isPending) return <Loading label={t("pcs.loading")} />;
  if (isError || !data) return <Alert color="red">{t("pcs.relations.error")}</Alert>;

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
    params: { path: { campaignId, organizationId, memberId: pcId } },
  });

  return (
    <Stack gap="sm" data-testid="pc-organizations">
      {(message || highlight.message) && <Alert color="red">{message ?? highlight.message}</Alert>}
      {adding ? (
        <Group align="flex-end" wrap="nowrap">
          <div style={{ flex: 1 }}>
            <EntitySelect
              campaignId={campaignId}
              kind="ORGANIZATION"
              creatable={["ORGANIZATION"]}
              label={t("pcs.organizations.select")}
              placeholder={t("pcs.organizations.placeholder")}
              excludeIds={data.map((membership) => membership.organization.id)}
              focusOnMount
              onChange={(organizationId) => {
                if (!organizationId) return;
                setAdding(false);
                void write(() => add.mutateAsync(params(organizationId)));
              }}
            />
          </div>
          <Button variant="subtle" onClick={() => setAdding(false)}>
            {t("pcs.organizations.cancel")}
          </Button>
        </Group>
      ) : (
        <Group>
          <Button size="xs" variant="default" onClick={() => setAdding(true)}>
            {t("pcs.organizations.add")}
          </Button>
        </Group>
      )}
      {data.length === 0 ? (
        <Text c="dimmed">{t("pcs.organizations.empty")}</Text>
      ) : (
        <List>
          {data.map((membership) => (
            <MembershipItem
              key={membership.linkId}
              campaignId={campaignId}
              membership={membership}
              pcId={pcId}
              onError={setMessage}
              withKnowledge
              onToggleStar={() => void highlight.toggle(membership.linkId, membership.highlighted)}
              onRemove={() =>
                void write(() => remove.mutateAsync(params(membership.organization.id)))
              }
            />
          ))}
        </List>
      )}
    </Stack>
  );
}
