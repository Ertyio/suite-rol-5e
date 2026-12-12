// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Box, Group, Loader, Stack, Text, TextInput, Title } from "@mantine/core";
import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem } from "../../api/problems";
import type { components } from "../../api/schema";
import { CommonKnowledgeBlock } from "../../components/CommonKnowledgeBlock";
import { DeleteEntityMenu } from "../../components/DeleteEntityDialog";
import { FreeRelationsGroup } from "../../components/FreeRelationsGroup";
import { InformationBlock } from "../../components/InformationBlock";
import { MentionedInBlock } from "../../components/MentionedInBlock";
import { RichTextEditor } from "../../components/RichTextEditor";
import { useAutosaveField, useSaveQueue } from "../../components/useAutosaveField";
import { useEntityWrite } from "../../components/useEntityWrite";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";
import { ClassDuplicateDialog } from "./ClassDuplicateDialog";
import { ClassHolders } from "./ClassHolders";
import { ClassSpecializations } from "./ClassSpecializations";

type CharacterClass = components["schemas"]["CharacterClassDto"];

interface Props {
  campaignId: string;
  classId: string;
  onOpenClass: (classId: string) => void;
}

/** Loads the sheet; the form below is keyed by id so its state restarts when another class is selected. */
export function CharacterClassSheet({ campaignId, classId, onOpenClass }: Props) {
  const { t } = useTranslation();
  const { data, isPending, isFetchedAfterMount, error } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/character-classes/{classId}",
    { params: { path: { campaignId, classId } } },
  );
  // The form copies the entity once, so it waits for a read made after opening the sheet: a cached copy may
  // predate a save that ended after the sheet was closed.
  if ((isPending || !isFetchedAfterMount) && !error) {
    return (
      <Group role="status">
        <Loader size="sm" />
        <Text>{t("classes.sheet.loading")}</Text>
      </Group>
    );
  }
  if (error || !data) {
    const notFound = parseProblem(error).status === 404;
    return (
      <Alert color="red">{t(notFound ? "classes.sheet.notFound" : "classes.sheet.error")}</Alert>
    );
  }
  return <ClassForm key={data.id} campaignId={campaignId} item={data} onOpenClass={onOpenClass} />;
}

function ClassForm({
  campaignId,
  item,
  onOpenClass,
}: {
  campaignId: string;
  item: CharacterClass;
  onOpenClass: (id: string) => void;
}) {
  const { t } = useTranslation();
  const patch = $api.useMutation(
    "patch",
    "/api/campaigns/{campaignId}/character-classes/{classId}",
  );
  const invalidate = useInvalidateWorld();
  const { state, fail, reset } = useEntityWrite();
  const queue = useSaveQueue();
  const [saved, setSaved] = useState(item);
  const [justSaved, setJustSaved] = useState(false);

  // The "Guardado" mark fades after a moment.
  useEffect(() => {
    if (!justSaved) return;
    const timer = setTimeout(() => setJustSaved(false), 2500);
    return () => clearTimeout(timer);
  }, [justSaved]);

  /** PATCHes only the given fields; returns the class or `null` on failure. */
  async function send(body: Record<string, string | null>): Promise<CharacterClass | null> {
    reset();
    try {
      const updated = await patch.mutateAsync({
        params: { path: { campaignId, classId: item.id } },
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

  const name = useAutosaveField({
    saved: saved.name,
    queue,
    onRestore: reset,
    save: async (value) => (await send({ name: value }))?.name ?? null,
  });
  const description = useAutosaveField({
    saved: saved.description ?? "",
    queue,
    multiline: true,
    onRestore: reset,
    save: async (value) => {
      const updated = await send({ description: value || null });
      return updated ? (updated.description ?? "") : null;
    },
  });

  return (
    <>
      <Box component="section" aria-label={t("classes.sheet.label", { name: saved.name })}>
        <Stack>
          <Group justify="space-between" align="flex-start" wrap="nowrap">
            <Title order={2} data-testid="class-heading">
              {saved.name}
            </Title>
            <Group gap="xs" wrap="nowrap">
              {/* Always mounted so screen readers announce the text when it appears. */}
              <Text size="sm" c="green.9" role="status" aria-live="polite">
                {justSaved ? t("classes.sheet.saved") : ""}
              </Text>
              <DeleteEntityMenu campaignId={campaignId} kind="CHARACTER_CLASS" id={item.id} />
            </Group>
          </Group>
          {state.message && <Alert color="red">{state.message}</Alert>}
          <TextInput
            label={t("classes.fields.name")}
            {...name.inputProps}
            error={state.fieldErrors.name}
          />
          <RichTextEditor
            label={t("classes.fields.description")}
            campaignId={campaignId}
            entityId={item.id}
            aliases
            {...description.editorProps}
            error={state.fieldErrors.description}
          />
          <CommonKnowledgeBlock campaignId={campaignId} sourceId={item.id} />
          <ClassHolders campaignId={campaignId} classId={item.id} />
          <ClassSpecializations key={item.id} campaignId={campaignId} classId={item.id} />
          <FreeRelationsGroup campaignId={campaignId} entityId={item.id} />
          <InformationBlock campaignId={campaignId} entityId={item.id} />
          <MentionedInBlock campaignId={campaignId} entityId={item.id} />
        </Stack>
      </Box>
      {state.duplicate && (
        <ClassDuplicateDialog
          matches={state.duplicate}
          onOpen={(match) => {
            reset();
            name.reset();
            onOpenClass(match.id);
          }}
          onRename={() => reset()}
        />
      )}
    </>
  );
}
