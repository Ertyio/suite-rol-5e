// SPDX-License-Identifier: AGPL-3.0-or-later
import {
  Alert,
  Box,
  Checkbox,
  Group,
  Loader,
  Stack,
  Tabs,
  Text,
  TextInput,
  Title,
} from "@mantine/core";
import { useDebouncedValue } from "@mantine/hooks";
import { useEffect, useId, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem } from "../../api/problems";
import type { components } from "../../api/schema";
import { DuplicateNameDialog } from "../../components/DuplicateNameDialog";
import { refLabel } from "../../components/EntitySelect";
import { SheetPortrait } from "../../components/SheetPortrait";
import { RichTextEditor } from "../../components/RichTextEditor";
import { useAutosaveField, useSaveQueue } from "../../components/useAutosaveField";
import { useEntityWrite } from "../../components/useEntityWrite";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";
import { DeleteEntityMenu } from "../../components/DeleteEntityDialog";
import { FreeRelationsGroup } from "../../components/FreeRelationsGroup";
import { KindIcon, type GroupKind } from "../../components/KindIcon";
import { InformationBlock } from "../../components/InformationBlock";
import { InventoryBlock } from "../../components/InventoryBlock";
import { MentionedInBlock } from "../../components/MentionedInBlock";
import { useMentionedIn } from "../../components/useMentionedIn";
import { useEntityInformation } from "../../components/useEntityInformation";
import { RolesInput } from "../../components/RolesInput";
import { FrequentedLocations } from "../npcs/FrequentedLocations";
import { PcClassesKnowledgeButton, PcCommonKnowledge } from "./PcCommonKnowledge";
import { isPcTab, type PcTab } from "./pcSearch";
import { HighlightsTab, NpcsTab, OrganizationsTab, usePcRelations } from "./PcRelations";

type Pc = components["schemas"]["PlayerCharacterDto"];

interface Props {
  campaignId: string;
  pcId: string;
  /** Opens on "Ficha" instead of "Destacadas": right after creating the PC (FR-025). */
  openOnSheet: boolean;
  /** The tab in the address (FR-013); absent keeps the default. */
  tab?: PcTab;
  onTab: (tab: PcTab) => void;
  onOpenPc: (pcId: string) => void;
}

/** A tab that holds a group: its label plus the kind of link, as description and as a tooltip on focus (FR-002). */
function KindTab({
  value,
  kind,
  label,
  kindIds,
}: {
  value: string;
  kind: GroupKind;
  label: string;
  /** Prefix of the ids of the kind descriptions that `KindDescriptions` renders outside the tab list. */
  kindIds: string;
}) {
  const [focused, setFocused] = useState(false);
  const describedBy = `${kindIds}-${kind}`;
  return (
    <Tabs.Tab
      value={value}
      aria-label={label}
      aria-describedby={describedBy}
      onFocus={() => setFocused(true)}
      onBlur={() => setFocused(false)}
      leftSection={<KindIcon kind={kind} focusable={false} tooltipOpened={focused || undefined} />}
    >
      {label}
    </Tabs.Tab>
  );
}

/**
 * The kind names the tabs point at with `aria-describedby`: outside the tab list, which owns only tabs, and outside
 * the tabs, whose text stays the label. A hidden element still serves as a description.
 */
function KindDescriptions({ kindIds }: { kindIds: string }) {
  const { t } = useTranslation();
  const kinds: GroupKind[] = ["world", "free", "reference"];
  return (
    <>
      {kinds.map((kind) => (
        <span key={kind} id={`${kindIds}-${kind}`} hidden>
          {t(`groups.kinds.${kind}`)}
        </span>
      ))}
    </>
  );
}

/** Loads the sheet; the form below is keyed by id so its state restarts when another PC is selected. */

export function PcSheet({ campaignId, pcId, openOnSheet, tab, onTab, onOpenPc }: Props) {
  const { t } = useTranslation();
  const { data, isPending, isFetchedAfterMount, error } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/player-characters/{pcId}",
    { params: { path: { campaignId, pcId } } },
  );
  // The form copies the entity once, so it waits for a read made after opening the sheet: a cached copy may
  // predate a save that ended after the sheet was closed.
  if ((isPending || !isFetchedAfterMount) && !error) {
    return (
      <Group role="status">
        <Loader size="sm" />
        <Text>{t("pcs.sheet.loading")}</Text>
      </Group>
    );
  }
  if (error || !data) {
    const notFound = parseProblem(error).status === 404;
    return <Alert color="red">{t(notFound ? "pcs.sheet.notFound" : "pcs.sheet.error")}</Alert>;
  }
  return (
    <PcForm
      key={data.id}
      campaignId={campaignId}
      pc={data}
      openOnSheet={openOnSheet}
      tab={tab}
      onTab={onTab}
      onOpenPc={onOpenPc}
    />
  );
}

function PcForm({
  campaignId,
  pc,
  openOnSheet,
  tab: tabInAddress,
  onTab,
  onOpenPc,
}: {
  campaignId: string;
  pc: Pc;
  openOnSheet: boolean;
  tab?: PcTab;
  onTab: (tab: PcTab) => void;
  onOpenPc: (id: string) => void;
}) {
  const { t } = useTranslation();
  const kindIds = useId();
  const patch = $api.useMutation("patch", "/api/campaigns/{campaignId}/player-characters/{pcId}");
  const invalidate = useInvalidateWorld();
  const { state, fail, reset } = useEntityWrite();
  const queue = useSaveQueue();
  const [saved, setSaved] = useState(pc);
  const [justSaved, setJustSaved] = useState(false);
  // Shown at once; goes back to the saved value if the save fails.
  const [active, setActive] = useState(pc.active);
  const tab: PcTab = tabInAddress ?? (openOnSheet ? "sheet" : "highlights");
  const relations = usePcRelations(campaignId, pc.id);
  const [roles, setRoles] = useState(pc.roles ?? []);
  const rolesRef = useRef(pc.roles ?? []);
  const [roleSearch, setRoleSearch] = useState("");
  const [prefix] = useDebouncedValue(roleSearch.trim(), 150);
  const roleSuggestions = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/player-characters/roles",
    { params: { path: { campaignId }, query: { prefix } } },
  );
  const inventory = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/items",
    { params: { path: { campaignId, pcId: pc.id } } },
  );
  const knownLocations = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/frequented-locations",
    { params: { path: { campaignId, pcId: pc.id } } },
  );

  // The "Guardado" mark fades after a moment.
  useEffect(() => {
    if (!justSaved) return;
    const timer = setTimeout(() => setJustSaved(false), 2500);
    return () => clearTimeout(timer);
  }, [justSaved]);

  /** PATCHes only the given fields; returns the PC or `null` on failure. */
  async function send(
    body: Record<string, string | boolean | string[] | null>,
  ): Promise<Pc | null> {
    reset();
    try {
      const updated = await patch.mutateAsync({
        params: { path: { campaignId, pcId: pc.id } },
        body: body as never,
      });
      setSaved(updated);
      setJustSaved(true);
      void invalidate();
      return updated;
    } catch (error) {
      setJustSaved(false);
      fail(error);
      return null;
    }
  }

  const text = (field: "player" | "description" | "bonds", multiline: boolean) => ({
    saved: saved[field] ?? "",
    queue,
    multiline,
    onRestore: reset,
    save: async (value: string) => {
      const updated = await send({ [field]: value.trim() ? value : null });
      return updated ? (updated[field] ?? "") : null;
    },
  });
  const name = useAutosaveField({
    saved: saved.name,
    queue,
    onRestore: reset,
    save: async (value) => (await send({ name: value }))?.name ?? null,
  });
  const disambiguator = useAutosaveField({
    saved: saved.disambiguator ?? "",
    queue,
    onRestore: reset,
    save: async (value) => {
      const updated = await send({ disambiguator: value.trim() || null });
      return updated ? (updated.disambiguator ?? "") : null;
    },
  });
  const player = useAutosaveField(text("player", false));
  const description = useAutosaveField(text("description", true));
  const bonds = useAutosaveField(text("bonds", true));

  function changeRoles(next: string[]) {
    rolesRef.current = next;
    setRoles(next);
    // Send the latest list when the queued save runs, so quick changes are never lost.
    void queue(async () => {
      await send({ roles: rolesRef.current });
    });
  }

  async function confirmDuplicate(value: string) {
    const typedName = name.value;
    const updated = await queue(() =>
      send({ name: typedName, disambiguator: value.trim() || null }),
    );
    if (!updated) disambiguator.setValue(value);
  }

  const heading = refLabel({ name: saved.name, disambiguator: saved.disambiguator });
  const npcCount = relations.attitudes.data?.length ?? 0;
  const organizationCount = relations.organizations.data?.length ?? 0;
  const mentionedCount = useMentionedIn(campaignId, pc.id).data?.length ?? 0;
  const locationCount = knownLocations.data?.length ?? 0;
  const inventoryCount = inventory.data?.length ?? 0;
  const relationCount = relations.free.relations.length;
  const informationCount = useEntityInformation(campaignId, pc.id).data?.length ?? 0;

  return (
    <>
      <Box component="section" aria-label={t("pcs.sheet.label", { name: heading })}>
        <Stack>
          <Stack gap="xs" component="header" data-testid="pc-header">
            <Group align="flex-start" wrap="nowrap">
              <SheetPortrait
                campaignId={campaignId}
                kind="player-characters"
                id={pc.id}
                name={heading}
                portraitImageId={pc.portraitImageId}
              />
              <Stack gap="xs" style={{ flex: 1 }}>
                <Group justify="space-between" align="flex-start" wrap="nowrap">
                  <Title order={2} data-testid="pc-heading">
                    {heading}
                  </Title>
                  <Group gap="xs" wrap="nowrap">
                    {/* Always mounted so screen readers announce the text when it appears. */}
                    <Text size="sm" c="green.9" role="status" aria-live="polite">
                      {justSaved ? t("pcs.sheet.saved") : ""}
                    </Text>
                    <DeleteEntityMenu campaignId={campaignId} kind="PC" id={pc.id} />
                  </Group>
                </Group>
                {state.message && <Alert color="red">{state.message}</Alert>}
                <Group grow align="flex-start">
                  <TextInput
                    label={t("pcs.fields.name")}
                    {...name.inputProps}
                    error={state.fieldErrors.name}
                  />
                  <TextInput
                    label={t("pcs.fields.disambiguator")}
                    {...disambiguator.inputProps}
                    error={state.fieldErrors.disambiguator}
                  />
                </Group>
                <Checkbox
                  label={t("pcs.fields.active")}
                  checked={active}
                  onChange={(event) => {
                    const next = event.currentTarget.checked;
                    setActive(next);
                    void queue(async () => {
                      const updated = await send({ active: next });
                      setActive(updated ? updated.active : saved.active);
                    });
                  }}
                  error={state.fieldErrors.active}
                />
              </Stack>
            </Group>
          </Stack>
          <Tabs value={tab} onChange={(next) => isPcTab(next) && onTab(next)} keepMounted={false}>
            <Tabs.List aria-label={t("pcs.tabs.label")}>
              <Tabs.Tab value="highlights">{t("pcs.tabs.highlights")}</Tabs.Tab>
              <Tabs.Tab value="sheet">{t("pcs.tabs.sheet")}</Tabs.Tab>
              <KindTab
                kindIds={kindIds}
                value="npcs"
                kind="world"
                label={t("pcs.tabs.npcs", { count: npcCount })}
              />
              <KindTab
                kindIds={kindIds}
                value="relations"
                kind="free"
                label={t("pcs.tabs.relations", { count: relationCount })}
              />
              <KindTab
                kindIds={kindIds}
                value="organizations"
                kind="world"
                label={t("pcs.tabs.organizations", { count: organizationCount })}
              />
              <KindTab
                kindIds={kindIds}
                value="locations"
                kind="world"
                label={t("pcs.tabs.locations", { count: locationCount })}
              />
              <KindTab
                kindIds={kindIds}
                value="inventory"
                kind="world"
                label={t("pcs.tabs.inventory", { count: inventoryCount })}
              />
              <KindTab
                kindIds={kindIds}
                value="information"
                kind="reference"
                label={t("pcs.tabs.information", { count: informationCount })}
              />
              <KindTab
                kindIds={kindIds}
                value="mentioned"
                kind="reference"
                label={t("pcs.tabs.mentionedIn", { count: mentionedCount })}
              />
            </Tabs.List>
            <KindDescriptions kindIds={kindIds} />
            <Tabs.Panel value="highlights" pt="md">
              <HighlightsTab campaignId={campaignId} pcId={pc.id} relations={relations} />
            </Tabs.Panel>
            <Tabs.Panel value="sheet" pt="md">
              <Stack>
                <TextInput
                  label={t("pcs.fields.player")}
                  {...player.inputProps}
                  error={state.fieldErrors.player}
                />
                <RichTextEditor
                  label={t("pcs.fields.description")}
                  campaignId={campaignId}
                  entityId={pc.id}
                  aliases
                  {...description.editorProps}
                  error={state.fieldErrors.description}
                />
                <RichTextEditor
                  label={t("pcs.fields.bonds")}
                  campaignId={campaignId}
                  entityId={pc.id}
                  {...bonds.editorProps}
                  error={state.fieldErrors.bonds}
                />
                <RolesInput
                  campaignId={campaignId}
                  owner="player-characters"
                  ownerId={pc.id}
                  roles={roles}
                  onChange={changeRoles}
                  search={roleSearch}
                  onSearchChange={setRoleSearch}
                  suggestions={roleSuggestions.data ?? []}
                  error={state.fieldErrors.roles}
                />
                <PcClassesKnowledgeButton campaignId={campaignId} pcId={pc.id} />
                <PcCommonKnowledge campaignId={campaignId} pcId={pc.id} pcName={pc.name} />
              </Stack>
            </Tabs.Panel>
            <Tabs.Panel value="npcs" pt="md">
              <NpcsTab campaignId={campaignId} pcId={pc.id} relations={relations} />
            </Tabs.Panel>
            <Tabs.Panel value="relations" pt="md">
              <FreeRelationsGroup campaignId={campaignId} entityId={pc.id} tab />
            </Tabs.Panel>
            <Tabs.Panel value="organizations" pt="md">
              <OrganizationsTab campaignId={campaignId} pcId={pc.id} relations={relations} />
            </Tabs.Panel>
            <Tabs.Panel value="locations" pt="md">
              <FrequentedLocations
                campaignId={campaignId}
                ownerId={pc.id}
                owner="player-characters"
              />
            </Tabs.Panel>
            <Tabs.Panel value="inventory" pt="md">
              <InventoryBlock
                campaignId={campaignId}
                owner="player-characters"
                ownerId={pc.id}
                ownerName={refLabel(saved)}
              />
            </Tabs.Panel>
            <Tabs.Panel value="information" pt="md">
              <InformationBlock campaignId={campaignId} entityId={pc.id} titled={false} />
            </Tabs.Panel>
            <Tabs.Panel value="mentioned" pt="md">
              <MentionedInBlock campaignId={campaignId} entityId={pc.id} titled={false} showEmpty />
            </Tabs.Panel>
          </Tabs>
        </Stack>
      </Box>
      {state.duplicate && (
        <DuplicateNameDialog
          texts="pcs.duplicate"
          matches={state.duplicate}
          initialDisambiguator={disambiguator.value}
          pending={patch.isPending}
          onOpen={(match) => {
            reset();
            name.reset();
            onOpenPc(match.id);
          }}
          onConfirm={(value) => void confirmDuplicate(value)}
          onCancel={() => {
            reset();
            name.reset();
          }}
        />
      )}
    </>
  );
}
