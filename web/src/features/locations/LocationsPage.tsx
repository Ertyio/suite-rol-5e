// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Loader, Stack, Text, Title } from "@mantine/core";
import { useNavigate, useParams } from "@tanstack/react-router";
import { useMemo, useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import type { components } from "../../api/schema";
import { LocationCreateModal } from "./LocationCreateModal";
import { LocationSheet } from "./LocationSheet";
import { LocationTree, parentIndex } from "./LocationTree";
import { useInvalidateLocations } from "./useInvalidateLocations";

type Node = components["schemas"]["LocationNodeDto"];

/** Ids from the root down to `id` (inclusive), or `null` when the tree does not contain it. */
function chainTo(nodes: Node[], id: string): string[] | null {
  for (const node of nodes) {
    if (node.id === id) return [node.id];
    const below = chainTo(node.children, id);
    if (below) return [node.id, ...below];
  }
  return null;
}

/** Locations section: the tree (FR-020) with the selected sheet next to it, edited in place (FR-027). */
export function LocationsPage() {
  const { t } = useTranslation();
  const { campaignId = "", locationId } = useParams({ strict: false });
  const navigate = useNavigate();
  const { data, isPending, isError } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/locations",
    { params: { path: { campaignId } } },
  );
  const patch = $api.useMutation("patch", "/api/campaigns/{campaignId}/locations/{locationId}");
  const invalidate = useInvalidateLocations();
  const [creating, setCreating] = useState(false);
  const [expanded, setExpanded] = useState<Set<string>>(new Set());
  const [moveError, setMoveError] = useState<string | null>(null);
  const parents = useMemo(() => parentIndex(data ?? []), [data]);

  // Opening a location (for instance from a link) unfolds the branch that holds it, once.
  const [revealedFor, setRevealedFor] = useState<string | null>(null);
  if (locationId && data && revealedFor !== locationId) {
    const chain = chainTo(data, locationId);
    if (chain) {
      setRevealedFor(locationId);
      setExpanded((current) => new Set([...current, ...chain.slice(0, -1)]));
    }
  }

  const openLocation = (id: string) =>
    void navigate({
      to: "/campaigns/$campaignId/locations/{-$locationId}",
      params: { campaignId, locationId: id },
    });

  function toggle(id: string) {
    setExpanded((current) => {
      const next = new Set(current);
      if (!next.delete(id)) next.add(id);
      return next;
    });
  }

  async function move(id: string, parentId: string | null) {
    setMoveError(null);
    if (parents.get(id) === parentId) return;
    try {
      await patch.mutateAsync({
        params: { path: { campaignId, locationId: id } },
        body: { parentId } as never,
      });
      if (parentId) setExpanded((current) => new Set([...current, parentId]));
      await invalidate();
      openLocation(id);
    } catch (error) {
      setMoveError(t(problemMessageKey(parseProblem(error).slug)));
    }
  }

  return (
    <Group align="flex-start" wrap="nowrap" gap="xl" data-testid="section-locations">
      <Stack w={300} miw={240} gap="sm" component="section" aria-label={t("locations.list.label")}>
        <Group justify="space-between">
          <Title order={2} size="h3">
            {t("locations.title")}
          </Title>
          <Button size="xs" onClick={() => setCreating(true)}>
            {t("locations.create.open")}
          </Button>
        </Group>
        {moveError && (
          <Alert color="red" role="alert" withCloseButton onClose={() => setMoveError(null)}>
            {moveError}
          </Alert>
        )}
        {isPending && (
          <Group role="status">
            <Loader size="sm" />
            <Text>{t("locations.list.loading")}</Text>
          </Group>
        )}
        {isError && <Alert color="red">{t("locations.list.error")}</Alert>}
        {data && data.length === 0 && <Text>{t("locations.list.empty")}</Text>}
        {data && (
          <LocationTree
            nodes={data}
            selectedId={locationId}
            expanded={expanded}
            onToggle={toggle}
            onOpen={openLocation}
            onMove={(id, parentId) => void move(id, parentId)}
          />
        )}
      </Stack>
      <div style={{ flex: 1, minWidth: 0 }}>
        {locationId ? (
          <LocationSheet
            campaignId={campaignId}
            locationId={locationId}
            onOpenLocation={openLocation}
          />
        ) : (
          <Text c="dimmed">{t("locations.sheet.none")}</Text>
        )}
      </div>
      {creating && (
        <LocationCreateModal
          campaignId={campaignId}
          onClose={() => setCreating(false)}
          onOpenLocation={(id) => {
            setCreating(false);
            openLocation(id);
          }}
        />
      )}
    </Group>
  );
}
