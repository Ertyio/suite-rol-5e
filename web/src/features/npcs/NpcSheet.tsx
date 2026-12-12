// SPDX-License-Identifier: AGPL-3.0-or-later
import {
  Alert,
  Box,
  Group,
  Loader,
  NativeSelect,
  Stack,
  Text,
  Textarea,
  TextInput,
  Title,
} from "@mantine/core";
import { useDebouncedValue } from "@mantine/hooks";
import { useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { RichTextEditor } from "../../components/RichTextEditor";
import { useAutosaveField, useSaveQueue } from "../../components/useAutosaveField";
import type { components } from "../../api/schema";
import { parseProblem } from "../../api/problems";
import { DeleteEntityMenu } from "../../components/DeleteEntityDialog";
import { FreeRelationsGroup } from "../../components/FreeRelationsGroup";
import { InformationBlock } from "../../components/InformationBlock";
import { InventoryBlock } from "../../components/InventoryBlock";
import { MentionedInBlock } from "../../components/MentionedInBlock";
import { SecretPart } from "../../components/SecretPart";
import { SheetPortrait } from "../../components/SheetPortrait";
import { AttitudeBlock } from "./AttitudeBlock";
import { NARRATIVE_STATUSES, PARTY_STANCES } from "./npcDimensions";
import { FrequentedLocations } from "./FrequentedLocations";
import { NpcOrganizations } from "./NpcOrganizations";
import { RolesInput } from "../../components/RolesInput";
import { DuplicateNameDialog } from "./DuplicateNameDialog";
import { npcLabel } from "./npcLabel";
import { useInvalidateNpcs } from "./useInvalidateNpcs";
import { useNpcWrite } from "./useNpcWrite";

type Npc = components["schemas"]["NpcDto"];

interface Props {
  campaignId: string;
  npcId: string;
  onOpenNpc: (npcId: string) => void;
}

/** Loads the sheet; the form below is keyed by id so its state restarts when another NPC is selected. */
export function NpcSheet({ campaignId, npcId, onOpenNpc }: Props) {
  const { t } = useTranslation();
  const { data, isPending, isFetchedAfterMount, error } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/npcs/{npcId}",
    {
      params: { path: { campaignId, npcId } },
    },
  );
  // The form copies the entity once, so it waits for a read made after opening the sheet: a cached copy may
  // predate a save that ended after the sheet was closed.
  if ((isPending || !isFetchedAfterMount) && !error) {
    return (
      <Group role="status">
        <Loader size="sm" />
        <Text>{t("npcs.sheet.loading")}</Text>
      </Group>
    );
  }
  if (error || !data) {
    const notFound = parseProblem(error).status === 404;
    return <Alert color="red">{t(notFound ? "npcs.sheet.notFound" : "npcs.sheet.error")}</Alert>;
  }
  return <NpcForm key={data.id} campaignId={campaignId} npc={data} onOpenNpc={onOpenNpc} />;
}

function NpcForm({
  campaignId,
  npc,
  onOpenNpc,
}: {
  campaignId: string;
  npc: Npc;
  onOpenNpc: (id: string) => void;
}) {
  const { t } = useTranslation();
  const patch = $api.useMutation("patch", "/api/campaigns/{campaignId}/npcs/{npcId}");
  const invalidate = useInvalidateNpcs();
  const { state, fail, reset } = useNpcWrite();
  const queue = useSaveQueue();
  const [saved, setSaved] = useState(npc);
  const [roles, setRoles] = useState(npc.roles);
  const rolesRef = useRef(npc.roles);
  const [roleSearch, setRoleSearch] = useState("");
  const [prefix] = useDebouncedValue(roleSearch.trim(), 150);
  const [justSaved, setJustSaved] = useState(false);

  const suggestions = $api.useQuery("get", "/api/campaigns/{campaignId}/npc-roles", {
    params: { path: { campaignId }, query: { prefix } },
  });

  // The "Guardado" mark fades after a moment.
  useEffect(() => {
    if (!justSaved) return;
    const timer = setTimeout(() => setJustSaved(false), 2500);
    return () => clearTimeout(timer);
  }, [justSaved]);

  /** PATCHes only the given fields (the body type is generic in the schema); returns the NPC or `null` on failure. */
  async function send(body: Record<string, string | string[] | null>): Promise<Npc | null> {
    reset();
    try {
      const updated = await patch.mutateAsync({
        params: { path: { campaignId, npcId: npc.id } },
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

  const clearErrors = reset;
  const name = useAutosaveField({
    saved: saved.name,
    queue,
    onRestore: clearErrors,
    save: async (value) => (await send({ name: value }))?.name ?? null,
  });
  const disambiguator = useAutosaveField({
    saved: saved.disambiguator ?? "",
    queue,
    onRestore: clearErrors,
    save: async (value) => {
      const updated = await send({ disambiguator: value.trim() || null });
      return updated ? (updated.disambiguator ?? "") : null;
    },
  });
  const description = useAutosaveField({
    saved: saved.description ?? "",
    queue,
    multiline: true,
    onRestore: clearErrors,
    save: async (value) => {
      const updated = await send({ description: value || null });
      return updated ? (updated.description ?? "") : null;
    },
  });
  const motivations = useAutosaveField({
    saved: saved.motivations ?? "",
    queue,
    multiline: true,
    onRestore: clearErrors,
    save: async (value) => {
      const updated = await send({ motivations: value || null });
      return updated ? (updated.motivations ?? "") : null;
    },
  });

  const secret = useAutosaveField({
    saved: saved.secret ?? "",
    queue,
    multiline: true,
    onRestore: clearErrors,
    save: async (value) => {
      const updated = await send({ secret: value || null });
      return updated ? (updated.secret ?? "") : null;
    },
  });

  function changeDimension(field: "partyStance" | "narrativeStatus", value: string) {
    void queue(async () => {
      await send({ [field]: value || null });
    });
  }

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

  const heading = npcLabel({ name: saved.name, disambiguator: saved.disambiguator });

  return (
    <>
      <Box component="section" aria-label={t("npcs.sheet.label", { name: heading })}>
        <Stack>
          <Group align="flex-start" wrap="nowrap">
            <SheetPortrait
              campaignId={campaignId}
              kind="npcs"
              id={npc.id}
              name={heading}
              portraitImageId={npc.portraitImageId}
            />
            <Stack gap="sm" style={{ flex: 1, minWidth: 0 }}>
              <Group justify="space-between" align="flex-start" wrap="nowrap">
                <Title order={2} data-testid="npc-heading">
                  {heading}
                </Title>
                <Group gap="xs" wrap="nowrap">
                  {/* Always mounted so screen readers announce the text when it appears. */}
                  <Text size="sm" c="green.9" role="status" aria-live="polite">
                    {justSaved ? t("npcs.sheet.saved") : ""}
                  </Text>
                  <DeleteEntityMenu campaignId={campaignId} kind="NPC" id={npc.id} />
                </Group>
              </Group>
              {state.message && <Alert color="red">{state.message}</Alert>}
              <TextInput
                label={t("npcs.fields.name")}
                {...name.inputProps}
                error={state.fieldErrors.name}
              />
              <TextInput
                label={t("npcs.fields.disambiguator")}
                {...disambiguator.inputProps}
                error={state.fieldErrors.disambiguator}
              />
            </Stack>
          </Group>
          <RichTextEditor
            label={t("npcs.fields.description")}
            campaignId={campaignId}
            entityId={npc.id}
            aliases
            {...description.editorProps}
            error={state.fieldErrors.description}
          />
          <Textarea
            label={t("npcs.fields.motivations")}
            {...motivations.inputProps}
            error={state.fieldErrors.motivations}
            minRows={3}
          />
          <Group grow align="flex-start">
            <NativeSelect
              label={t("npcs.fields.partyStance")}
              value={saved.partyStance ?? ""}
              onChange={(event) => changeDimension("partyStance", event.currentTarget.value)}
              error={state.fieldErrors.partyStance}
              data={[
                { value: "", label: t("npcs.unset") },
                ...PARTY_STANCES.map((value) => ({ value, label: t(`npcs.stance.${value}`) })),
              ]}
            />
            <NativeSelect
              label={t("npcs.fields.narrativeStatus")}
              value={saved.narrativeStatus ?? ""}
              onChange={(event) => changeDimension("narrativeStatus", event.currentTarget.value)}
              error={state.fieldErrors.narrativeStatus}
              data={[
                { value: "", label: t("npcs.unset") },
                ...NARRATIVE_STATUSES.map((value) => ({ value, label: t(`npcs.status.${value}`) })),
              ]}
            />
          </Group>
          <RolesInput
            campaignId={campaignId}
            owner="npcs"
            ownerId={npc.id}
            roles={roles}
            onChange={changeRoles}
            search={roleSearch}
            onSearchChange={setRoleSearch}
            suggestions={suggestions.data ?? []}
            error={state.fieldErrors.roles}
          />
          <FrequentedLocations campaignId={campaignId} ownerId={npc.id} />
          <NpcOrganizations campaignId={campaignId} npcId={npc.id} />
          <InventoryBlock
            campaignId={campaignId}
            owner="npcs"
            ownerId={npc.id}
            ownerName={npcLabel(saved)}
          />
          <AttitudeBlock campaignId={campaignId} npcId={npc.id} />
          <FreeRelationsGroup campaignId={campaignId} entityId={npc.id} />
          <InformationBlock campaignId={campaignId} entityId={npc.id} />
          <MentionedInBlock campaignId={campaignId} entityId={npc.id} />
          <SecretPart>
            <RichTextEditor
              ariaLabel={t("secret.title")}
              campaignId={campaignId}
              entityId={npc.id}
              aliases
              {...secret.editorProps}
              error={state.fieldErrors.secret}
            />
          </SecretPart>
        </Stack>
      </Box>
      {state.duplicate && (
        <DuplicateNameDialog
          matches={state.duplicate}
          initialDisambiguator={disambiguator.value}
          pending={patch.isPending}
          onOpen={(match) => {
            reset();
            name.reset();
            onOpenNpc(match.id);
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
