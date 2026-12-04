// SPDX-License-Identifier: AGPL-3.0-or-later
import {
  Alert,
  Button,
  Group,
  Loader,
  Stack,
  Text,
  Textarea,
  TextInput,
  Title,
} from "@mantine/core";
import { useDebouncedValue } from "@mantine/hooks";
import { useState, type FormEvent } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import type { components } from "../../api/schema";
import { parseProblem } from "../../api/problems";
import { RolesInput } from "./RolesInput";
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
  const { data, isPending, error } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/npcs/{npcId}",
    {
      params: { path: { campaignId, npcId } },
    },
  );
  if (isPending && !error) {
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
  const [saved, setSaved] = useState(npc);
  const [name, setName] = useState(npc.name);
  const [disambiguator, setDisambiguator] = useState(npc.disambiguator ?? "");
  const [description, setDescription] = useState(npc.description ?? "");
  const [motivations, setMotivations] = useState(npc.motivations ?? "");
  const [roles, setRoles] = useState(npc.roles);
  const [roleSearch, setRoleSearch] = useState("");
  const [prefix] = useDebouncedValue(roleSearch.trim(), 150);
  const [dialogError, setDialogError] = useState<string | null>(null);
  const [justSaved, setJustSaved] = useState(false);

  const suggestions = $api.useQuery("get", "/api/campaigns/{campaignId}/npc-roles", {
    params: { path: { campaignId }, query: { prefix } },
  });

  async function save(overrideDisambiguator?: string) {
    reset();
    setJustSaved(false);
    // The PATCH body is typed as a generic object by the generator: send only what changed.
    const body: Record<string, string | string[] | null> = {};
    const disamb = overrideDisambiguator ?? disambiguator;
    if (name !== saved.name) body.name = name;
    if (disamb !== (saved.disambiguator ?? "")) body.disambiguator = disamb.trim() || null;
    if (description !== (saved.description ?? "")) body.description = description || null;
    if (motivations !== (saved.motivations ?? "")) body.motivations = motivations || null;
    if (roles.join("\n") !== saved.roles.join("\n")) body.roles = roles;
    try {
      const updated = await patch.mutateAsync({
        params: { path: { campaignId, npcId: npc.id } },
        body: body as never,
      });
      setSaved(updated);
      setName(updated.name);
      setDisambiguator(updated.disambiguator ?? "");
      setDescription(updated.description ?? "");
      setMotivations(updated.motivations ?? "");
      setRoles(updated.roles);
      setDialogError(null);
      setJustSaved(true);
      await invalidate();
    } catch (error) {
      if (overrideDisambiguator !== undefined) {
        const problem = parseProblem(error);
        setDialogError(problem.slug === "validation-failed" ? t("npcs.duplicate.invalid") : null);
      }
      if (overrideDisambiguator !== undefined) setDisambiguator(overrideDisambiguator);
      fail(error);
    }
  }

  function onSubmit(event: FormEvent) {
    event.preventDefault();
    void save();
  }

  const heading = npcLabel({ name: saved.name, disambiguator: saved.disambiguator });

  return (
    <>
      <form onSubmit={onSubmit} aria-label={t("npcs.sheet.label", { name: heading })}>
        <Stack>
          <Title order={2} data-testid="npc-heading">
            {heading}
          </Title>
          {state.message && <Alert color="red">{state.message}</Alert>}
          {justSaved && (
            <Alert color="green" role="status">
              {t("npcs.sheet.saved")}
            </Alert>
          )}
          <TextInput
            label={t("npcs.fields.name")}
            value={name}
            onChange={(event) => setName(event.currentTarget.value)}
            error={state.fieldErrors.name}
          />
          <TextInput
            label={t("npcs.fields.disambiguator")}
            value={disambiguator}
            onChange={(event) => setDisambiguator(event.currentTarget.value)}
            error={state.fieldErrors.disambiguator}
          />
          <Textarea
            label={t("npcs.fields.description")}
            value={description}
            onChange={(event) => setDescription(event.currentTarget.value)}
            error={state.fieldErrors.description}
            minRows={3}
          />
          <Textarea
            label={t("npcs.fields.motivations")}
            value={motivations}
            onChange={(event) => setMotivations(event.currentTarget.value)}
            error={state.fieldErrors.motivations}
            minRows={3}
          />
          <RolesInput
            roles={roles}
            onChange={setRoles}
            search={roleSearch}
            onSearchChange={setRoleSearch}
            suggestions={suggestions.data ?? []}
            error={state.fieldErrors.roles}
          />
          <Group justify="flex-end">
            <Button type="submit" loading={patch.isPending}>
              {t("npcs.sheet.save")}
            </Button>
          </Group>
        </Stack>
      </form>
      {state.duplicate && (
        <DuplicateNameDialog
          matches={state.duplicate}
          initialDisambiguator={disambiguator}
          error={dialogError}
          pending={patch.isPending}
          onOpen={(match) => {
            reset();
            onOpenNpc(match.id);
          }}
          onConfirm={(value) => void save(value)}
          onCancel={reset}
        />
      )}
    </>
  );
}
