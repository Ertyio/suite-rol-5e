// SPDX-License-Identifier: AGPL-3.0-or-later
import {
  ActionIcon,
  Alert,
  Button,
  Group,
  List,
  Loader,
  Menu,
  Modal,
  Stack,
  Text,
} from "@mantine/core";
import { useQuery } from "@tanstack/react-query";
import { useNavigate } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { apiClient } from "../api/client";
import { parseProblem, problemMessageKey } from "../api/problems";
import type { components } from "../api/schema";
import { useInvalidateWorld } from "./useInvalidateWorld";

type Impact = components["schemas"]["DeletionImpactDto"];
type ConceptImpact = components["schemas"]["WorldConceptImpactDto"];

/** A concept's impact is flat (spec 014 FR-008); the dialog reads it as the others: free relations and the
 * information items about it are links, its mentions are the texts that mention it. */
function conceptImpact(flat: ConceptImpact): Impact {
  return {
    name: flat.name,
    links: {
      memberships: 0,
      attitudes: 0,
      frequents: 0,
      operatesIn: 0,
      about: flat.informationItems,
      highlights: 0,
      roles: 0,
      freeRelations: flat.freeRelations,
      specializations: 0,
      informationItems: 0,
    },
    mentionedIn: flat.mentions,
    commonKnowledgeCopies: flat.copiesKept,
  };
}

export type DeletableKind =
  | "npcs"
  | "player-characters"
  | "organizations"
  | "locations"
  | "information"
  | "character-classes"
  | "concepts";
type Mode = "delete" | "moveUp";

const LINK_KINDS = [
  "memberships",
  "attitudes",
  "frequents",
  "operatesIn",
  "about",
  "highlights",
  "roles",
  "freeRelations",
  "specializations",
  "informationItems",
] as const;

const PERSONAL: DeletableKind[] = ["npcs", "player-characters"];

interface DialogProps {
  campaignId: string;
  kind: DeletableKind;
  id: string;
  onClose: () => void;
  /** Called once the entity is gone. */
  onDeleted: () => void;
}

/**
 * Impact summary and confirmation of a deletion (spec 007 FR-011, FR-014, FR-015). It is mounted only while open,
 * so the impact is always read after it opened and never from a cache that may predate a write.
 */
export function DeleteEntityDialog({ campaignId, kind, id, onClose, onDeleted }: DialogProps) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const [mode, setMode] = useState<Mode | null>(null);
  const [pending, setPending] = useState(false);
  const [failure, setFailure] = useState<string | null>(null);

  const impact = useQuery({
    queryKey: [`/api/campaigns/{campaignId}/deletion-impact`, campaignId, kind, id, mode],
    gcTime: 0,
    staleTime: 0,
    queryFn: async (): Promise<Impact> => {
      const query = kind === "locations" && mode ? { contained: mode } : undefined;
      const { data, error } = await apiClient.GET(
        `/api/campaigns/{campaignId}/${kind}/{id}/deletion-impact` as never,
        { params: { path: { campaignId, id }, query } } as never,
      );
      if (error || !data) throw error ?? new Error("empty");
      return kind === "concepts" ? conceptImpact(data as ConceptImpact) : (data as Impact);
    },
  });

  const data = impact.data;
  const contained = kind === "locations" ? (data?.contained ?? 0) : 0;
  const choosing = contained > 0 && mode === null;

  async function confirm() {
    setPending(true);
    setFailure(null);
    try {
      const query = kind === "locations" && contained > 0 && mode ? { contained: mode } : undefined;
      const { error } = await apiClient.DELETE(
        `/api/campaigns/{campaignId}/${kind}/{id}` as never,
        { params: { path: { campaignId, id }, query } } as never,
      );
      if (error) throw error;
      onDeleted();
      void invalidate();
    } catch (error) {
      setPending(false);
      setFailure(t(problemMessageKey(parseProblem(error).slug)));
    }
  }

  const counts = data
    ? LINK_KINDS.filter((key) => data.links[key] > 0).map((key) => ({
        key,
        // For an information item, its `about` links point to entities, not to other items.
        text: t(
          `deletion.links.${kind === "information" && key === "about" ? "aboutEntities" : key}`,
          {
            count: data.links[key],
          },
        ),
      }))
    : [];
  const title = data
    ? t(PERSONAL.includes(kind) ? "deletion.titlePerson" : "deletion.title", { name: data.name })
    : t("deletion.loadingTitle");

  return (
    <Modal opened onClose={onClose} title={title}>
      <Stack>
        {impact.isError && <Alert color="red">{t("deletion.error")}</Alert>}
        {!data && !impact.isError && (
          <Group role="status">
            <Loader size="sm" />
            <Text>{t("deletion.loading")}</Text>
          </Group>
        )}
        {data && (
          <>
            {contained > 0 && <Text>{t("deletion.contains", { count: contained })}</Text>}
            {mode !== null && contained > 0 && (
              <Text fw={600}>
                {t(mode === "moveUp" ? "deletion.chosenMoveUp" : "deletion.chosenDelete", {
                  count: contained,
                })}
              </Text>
            )}
            {counts.length > 0 || data.mentionedIn > 0 || data.commonKnowledgeCopies > 0 ? (
              <List aria-label={t("deletion.summary")} data-testid="deletion-summary">
                {counts.map((item) => (
                  <List.Item key={item.key}>{item.text}</List.Item>
                ))}
                {data.mentionedIn > 0 && (
                  <List.Item>{t("deletion.mentionedIn", { count: data.mentionedIn })}</List.Item>
                )}
                {data.commonKnowledgeCopies > 0 && (
                  <List.Item>
                    {t(
                      // A PC's own copies go with it; a source's copies stay with their PCs (FR-020).
                      kind === "player-characters"
                        ? "deletion.copiesDeleted"
                        : "deletion.copiesKept",
                      { count: data.commonKnowledgeCopies },
                    )}
                  </List.Item>
                )}
              </List>
            ) : (
              <Text c="dimmed">{t("deletion.noLinks")}</Text>
            )}
            <Text>{t("deletion.mentionsStay")}</Text>
            <Text fw={600}>{t("deletion.irreversible")}</Text>
            {failure && <Alert color="red">{failure}</Alert>}
            <Group justify="flex-end">
              <Button variant="default" onClick={onClose}>
                {t("deletion.cancel")}
              </Button>
              {choosing && (
                <>
                  <Button onClick={() => setMode("moveUp")}>{t("deletion.moveUp")}</Button>
                  <Button color="red" onClick={() => setMode("delete")}>
                    {t("deletion.deleteContained", { count: contained })}
                  </Button>
                </>
              )}
              {!choosing && (
                <>
                  {mode !== null && contained > 0 && (
                    <Button variant="subtle" onClick={() => setMode(null)}>
                      {t("deletion.back")}
                    </Button>
                  )}
                  <Button color="red" loading={pending} onClick={() => void confirm()}>
                    {t("deletion.submit")}
                  </Button>
                </>
              )}
            </Group>
          </>
        )}
      </Stack>
    </Modal>
  );
}

interface MenuProps {
  campaignId: string;
  kind: DeletableKind;
  id: string;
  /** Replaces the default, which closes the sheet by going to the section's list. */
  onDeleted?: () => void;
}

/** The "⋯" menu of a sheet with its "Eliminar" item and the dialog it opens. */
export function DeleteEntityMenu({ campaignId, kind, id, onDeleted }: MenuProps) {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);

  function closeSheet() {
    if (onDeleted) return onDeleted();
    switch (kind) {
      case "npcs":
        return void navigate({
          to: "/campaigns/$campaignId/npcs/{-$npcId}",
          params: { campaignId, npcId: undefined },
        });
      case "player-characters":
        return void navigate({
          to: "/campaigns/$campaignId/player-characters/{-$pcId}",
          params: { campaignId, pcId: undefined },
        });
      case "organizations":
        return void navigate({
          to: "/campaigns/$campaignId/organizations/{-$organizationId}",
          params: { campaignId, organizationId: undefined },
        });
      case "character-classes":
        return void navigate({
          to: "/campaigns/$campaignId/character-classes/{-$classId}",
          params: { campaignId, classId: undefined },
        });
      case "concepts":
        return void navigate({
          to: "/campaigns/$campaignId/concepts/{-$conceptId}",
          params: { campaignId, conceptId: undefined },
        });
      case "locations":
        return void navigate({
          to: "/campaigns/$campaignId/locations/{-$locationId}",
          params: { campaignId, locationId: undefined },
        });
      default:
        return undefined;
    }
  }

  return (
    <>
      <Menu position="bottom-end">
        <Menu.Target>
          <ActionIcon variant="subtle" color="gray" aria-label={t("deletion.menu")}>
            {"⋯"}
          </ActionIcon>
        </Menu.Target>
        <Menu.Dropdown>
          <Menu.Item color="red" onClick={() => setOpen(true)}>
            {t("deletion.menuItem")}
          </Menu.Item>
        </Menu.Dropdown>
      </Menu>
      {open && (
        <DeleteEntityDialog
          campaignId={campaignId}
          kind={kind}
          id={id}
          onClose={() => setOpen(false)}
          onDeleted={closeSheet}
        />
      )}
    </>
  );
}
