// SPDX-License-Identifier: AGPL-3.0-or-later
import {
  ActionIcon,
  Alert,
  Button,
  Checkbox,
  Group,
  Loader,
  Modal,
  Stack,
  Text,
} from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useState, type ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import { EntitySelect, pathLabel, refLabel } from "../../components/EntitySelect";
import { InactiveMark } from "../../components/InactiveMark";
import { Portrait } from "../../components/Portrait";
import { SheetGroup } from "../../components/SheetGroup";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";
import { LocationNpcCreateModal } from "./LocationNpcCreateModal";

interface Props {
  campaignId: string;
  locationId: string;
  /** The name of the location, for the confirmation of "×". */
  locationName: string;
  /** Drawn right after "PNJs que la frecuentan", with the state of the shared switch (spec 016 FR-013). */
  afterNpcs?: (includeContained: boolean) => ReactNode;
}

/** The NPC or PC of a row whose "×" waits for the confirmation. */
interface Removing {
  kind: "NPC" | "PC";
  id: string;
  name: string;
}

/**
 * The people of a location (spec 011 FR-010, FR-011): the NPCs that frequent it ("PNJs que la frecuentan", with "Crear
 * PNJ aquí" and "Añadir…") and the PCs who know it ("PJs que la conocen"). One checkbox, "Incluir las ubicaciones
 * contenidas", applies to both. "Añadir…" opens one selector of NPCs and PCs without those already linked to this very
 * location; a row of this location has "×", which asks first; a row of a contained location has none.
 */
export function LocationPeople({ campaignId, locationId, locationName, afterNpcs }: Props) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const [includeContained, setIncludeContained] = useState(false);
  const [creating, setCreating] = useState(false);
  const [adding, setAdding] = useState(false);
  const [removing, setRemoving] = useState<Removing | null>(null);
  // The last row asked about: the confirmation keeps its name while it closes.
  const [lastRemoving, setLastRemoving] = useState<Removing | null>(null);
  // A failed write shows its message in the group it belongs to.
  const [messages, setMessages] = useState<{ npcs: string | null; pcs: string | null }>({
    npcs: null,
    pcs: null,
  });
  function ask(target: Removing) {
    setLastRemoving(target);
    setRemoving(target);
  }
  const query = {
    params: {
      path: { campaignId, locationId },
      query: { includeContained: includeContained ? "true" : "false" },
    },
  };
  const npcs = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/locations/{locationId}/npcs",
    query,
  );
  const pcs = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/locations/{locationId}/player-characters",
    query,
  );
  const addNpc = $api.useMutation(
    "put",
    "/api/campaigns/{campaignId}/npcs/{npcId}/frequented-locations/{locationId}",
  );
  const addPc = $api.useMutation(
    "put",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/frequented-locations/{locationId}",
  );
  const removeNpc = $api.useMutation(
    "delete",
    "/api/campaigns/{campaignId}/npcs/{npcId}/frequented-locations/{locationId}",
  );
  const removePc = $api.useMutation(
    "delete",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/frequented-locations/{locationId}",
  );

  async function write(group: "npcs" | "pcs", action: () => Promise<unknown>) {
    setMessages({ npcs: null, pcs: null });
    try {
      await action();
      await invalidate();
    } catch (error) {
      const text = t(problemMessageKey(parseProblem(error).slug));
      setMessages((current) => ({ ...current, [group]: text }));
    }
  }

  // Only those linked to this very location are excluded, not those of the locations inside it.
  const linked = [
    ...(npcs.data ?? []).filter((entry) => entry.relativePath.length === 0).map((e) => e.npc.id),
    ...(pcs.data ?? []).filter((entry) => entry.relativePath.length === 0).map((e) => e.pc.id),
  ];

  // The selector lists NPCs and PCs together; the PCs of the campaign tell which one was picked (the same read the
  // selector makes).
  const pcList = $api.useQuery("get", "/api/campaigns/{campaignId}/player-characters", {
    params: { path: { campaignId } },
  });
  function add(id: string) {
    setAdding(false);
    const isPc = (pcList.data ?? []).some((pc) => pc.id === id);
    void write(isPc ? "pcs" : "npcs", () =>
      isPc
        ? addPc.mutateAsync({ params: { path: { campaignId, pcId: id, locationId } } })
        : addNpc.mutateAsync({ params: { path: { campaignId, npcId: id, locationId } } }),
    );
  }

  function confirmRemoval() {
    if (!removing) return;
    const target = removing;
    setRemoving(null);
    void write(target.kind === "PC" ? "pcs" : "npcs", () =>
      target.kind === "PC"
        ? removePc.mutateAsync({ params: { path: { campaignId, pcId: target.id, locationId } } })
        : removeNpc.mutateAsync({ params: { path: { campaignId, npcId: target.id, locationId } } }),
    );
  }

  const loading = (text: string) => (
    <Group role="status">
      <Loader size="sm" />
      <Text>{text}</Text>
    </Group>
  );

  return (
    <>
      {/* One checkbox for both groups, above them (FR-010; placed after the owner's manual test, 2026-12-08). */}
      <Checkbox
        label={t("locations.npcs.includeContained")}
        checked={includeContained}
        onChange={(event) => setIncludeContained(event.currentTarget.checked)}
      />
      <SheetGroup
        id={`${locationId}:npcs`}
        title={t("locations.npcs.title")}
        kind="world"
        editable
        listTestId="location-npcs"
        actions={
          <>
            {!adding && (
              <Button size="xs" variant="default" onClick={() => setAdding(true)}>
                {t("locations.npcs.add")}
              </Button>
            )}
            <Button size="xs" variant="default" onClick={() => setCreating(true)}>
              {t("locations.npcs.create")}
            </Button>
          </>
        }
        top={
          <>
            {messages.npcs && <Alert color="red">{messages.npcs}</Alert>}
            {adding && (
              <Group align="flex-end" wrap="nowrap">
                <div style={{ flex: 1 }}>
                  <EntitySelect
                    campaignId={campaignId}
                    kind="member"
                    typeBadges
                    label={t("locations.npcs.select")}
                    placeholder={t("locations.npcs.placeholder")}
                    excludeIds={linked}
                    focusOnMount
                    onChange={(id) => {
                      if (id) add(id);
                    }}
                  />
                </div>
                <Button variant="subtle" onClick={() => setAdding(false)}>
                  {t("locations.npcs.cancel")}
                </Button>
              </Group>
            )}
            {npcs.isPending && loading(t("locations.npcs.loading"))}
            {npcs.isError && <Alert color="red">{t("locations.npcs.error")}</Alert>}
          </>
        }
        items={(npcs.data ?? []).map((entry) => (
          <Group gap="xs" wrap="nowrap" key={`${entry.npc.id}-${entry.location.id}`}>
            <Portrait campaignId={campaignId} imageId={entry.npc.portraitImageId} size={20} />
            <Link
              to="/campaigns/$campaignId/npcs/{-$npcId}"
              params={{ campaignId, npcId: entry.npc.id }}
            >
              {refLabel(entry.npc)}
            </Link>
            {entry.relativePath.length > 0 && (
              <Text span c="dimmed" size="sm">
                {t("locations.npcs.in", { path: pathLabel(entry.relativePath) })}
              </Text>
            )}
            {entry.relativePath.length === 0 && (
              <ActionIcon
                variant="subtle"
                color="red"
                size="sm"
                aria-label={t("locations.npcs.remove", { name: refLabel(entry.npc) })}
                onClick={() => ask({ kind: "NPC", id: entry.npc.id, name: refLabel(entry.npc) })}
              >
                {"×"}
              </ActionIcon>
            )}
          </Group>
        ))}
      />
      {afterNpcs?.(includeContained)}
      <SheetGroup
        id={`${locationId}:pcs`}
        title={t("locations.pcs.title")}
        kind="world"
        editable
        listTestId="location-pcs"
        top={
          <>
            {messages.pcs && <Alert color="red">{messages.pcs}</Alert>}
            {pcs.isPending && loading(t("locations.pcs.loading"))}
            {pcs.isError && <Alert color="red">{t("locations.pcs.error")}</Alert>}
          </>
        }
        items={(pcs.data ?? []).map((entry) => (
          <Group gap="xs" wrap="nowrap" key={`${entry.pc.id}-${entry.location.id}`}>
            <Portrait campaignId={campaignId} imageId={entry.pc.portraitImageId} size={20} />
            <Link
              to="/campaigns/$campaignId/player-characters/{-$pcId}"
              params={{ campaignId, pcId: entry.pc.id }}
            >
              {refLabel(entry.pc)}
            </Link>
            {!entry.pc.active && <InactiveMark />}
            {entry.relativePath.length > 0 && (
              <Text span c="dimmed" size="sm">
                {t("locations.pcs.in", { path: pathLabel(entry.relativePath) })}
              </Text>
            )}
            {entry.relativePath.length === 0 && (
              <ActionIcon
                variant="subtle"
                color="red"
                size="sm"
                aria-label={t("locations.pcs.remove", { name: refLabel(entry.pc) })}
                onClick={() => ask({ kind: "PC", id: entry.pc.id, name: refLabel(entry.pc) })}
              >
                {"×"}
              </ActionIcon>
            )}
          </Group>
        ))}
      />
      {creating && (
        <LocationNpcCreateModal
          campaignId={campaignId}
          locationId={locationId}
          onClose={() => setCreating(false)}
        />
      )}
      <Modal
        opened={removing !== null}
        onClose={() => setRemoving(null)}
        title={t("locations.confirmRemove.title", {
          name: (removing ?? lastRemoving)?.name ?? "",
          location: locationName,
        })}
      >
        <Stack>
          <Group justify="flex-end">
            <Button variant="default" onClick={() => setRemoving(null)} data-autofocus>
              {t("locations.confirmRemove.cancel")}
            </Button>
            <Button color="red" onClick={confirmRemoval}>
              {t("locations.confirmRemove.confirm")}
            </Button>
          </Group>
        </Stack>
      </Modal>
    </>
  );
}
