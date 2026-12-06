// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, List, Loader, Stack, Text, Title } from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../api/client";
import { parseProblem, problemMessageKey } from "../api/problems";
import { CommonKnowledgeDialog } from "./CommonKnowledgeDialog";
import { RichTextEditor } from "./RichTextEditor";
import { useAutosaveField, useSaveQueue } from "./useAutosaveField";
import { useCommonKnowledgeBlock, type CommonKnowledgeBlockData } from "./useCommonKnowledge";
import { useInvalidateWorld } from "./useInvalidateWorld";

/** Approximate height in pixels of the block with its editor, title and buttons. */
const BLOCK_HEIGHT = 250;

interface Props {
  campaignId: string;
  /** The organization, location or class whose sheet shows the block. */
  sourceId: string;
}

/**
 * "Conocimiento común" of an organization, a location or a class (spec 008 FR-008-FR-010, FR-014): a rich text
 * with `@` mentions that saves on blur, "Asignado a N PJs" (or "Sin asignar") with a drop-down of those PCs and
 * their states, and "Actualizar conocimiento común", which opens the dialog that gives copies to PCs.
 */
export function CommonKnowledgeBlock({ campaignId, sourceId }: Props) {
  const { t } = useTranslation();
  const { data, isPending, isFetchedAfterMount, isError } = useCommonKnowledgeBlock(
    campaignId,
    sourceId,
  );
  // The editor copies the text once, so it waits for a read made after the sheet opened (a cached block may
  // predate a save that ended after the sheet was closed).
  if (isError) return <Alert color="red">{t("commonKnowledge.error")}</Alert>;
  if (isPending || !isFetchedAfterMount || !data) {
    return (
      // Reserves the height of the loaded block, so the fields below do not jump while it loads.
      <Group role="status" align="flex-start" mih={BLOCK_HEIGHT}>
        <Loader size="sm" />
        <Text>{t("commonKnowledge.loading")}</Text>
      </Group>
    );
  }
  return <BlockForm key={sourceId} campaignId={campaignId} sourceId={sourceId} block={data} />;
}

function BlockForm({
  campaignId,
  sourceId,
  block,
}: {
  campaignId: string;
  sourceId: string;
  block: CommonKnowledgeBlockData;
}) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const queue = useSaveQueue();
  const write = $api.useMutation(
    "put",
    "/api/campaigns/{campaignId}/common-knowledge/blocks/{sourceId}",
  );
  const [saved, setSaved] = useState(block.text ?? "");
  const [message, setMessage] = useState<string | null>(null);
  const [choosing, setChoosing] = useState(false);
  const [listing, setListing] = useState(false);

  const text = useAutosaveField({
    saved,
    queue,
    multiline: true,
    onRestore: () => setMessage(null),
    save: async (value) => {
      setMessage(null);
      try {
        const updated = await write.mutateAsync({
          params: { path: { campaignId, sourceId } },
          body: { text: value.trim() ? value : null },
        });
        const kept = updated.text ?? "";
        setSaved(kept);
        void invalidate();
        return kept;
      } catch (error) {
        setMessage(t(problemMessageKey(parseProblem(error).slug)));
        return null;
      }
    },
  });

  const assignees = block.assignees;
  const hasText = text.value.trim() !== "";
  return (
    <Stack gap="xs" component="section" aria-label={t("commonKnowledge.title")}>
      <Title order={3} size="h5">
        {t("commonKnowledge.title")}
      </Title>
      {message && <Alert color="red">{message}</Alert>}
      <RichTextEditor
        label={t("commonKnowledge.editor")}
        campaignId={campaignId}
        entityId={sourceId}
        {...text.editorProps}
      />
      <Group gap="xs">
        {assignees.length === 0 ? (
          <Text size="sm" data-testid="common-knowledge-assigned">
            {t("commonKnowledge.unassigned")}
          </Text>
        ) : (
          <Button
            size="compact-sm"
            variant="subtle"
            aria-expanded={listing}
            data-testid="common-knowledge-assigned"
            onClick={() => setListing((open) => !open)}
          >
            {`${listing ? "▾" : "▸"} ${t("commonKnowledge.assigned", { count: assignees.length })}`}
          </Button>
        )}
        <Button size="xs" variant="default" disabled={!hasText} onClick={() => setChoosing(true)}>
          {t("commonKnowledge.update")}
        </Button>
      </Group>
      {listing && assignees.length > 0 && (
        <List
          listStyleType="none"
          spacing={4}
          aria-label={t("commonKnowledge.assignees")}
          data-testid="common-knowledge-assignees"
        >
          {assignees.map((assignee) => (
            <List.Item key={assignee.pcId}>
              <Group gap="xs" wrap="nowrap">
                <Link
                  to="/campaigns/$campaignId/player-characters/{-$pcId}"
                  params={{ campaignId, pcId: assignee.pcId }}
                >
                  {assignee.name}
                </Link>
                <Text size="sm" c="dimmed">
                  {t(`commonKnowledge.states.${assignee.state}`, { defaultValue: assignee.state })}
                </Text>
              </Group>
            </List.Item>
          ))}
        </List>
      )}
      {choosing && (
        <CommonKnowledgeDialog
          campaignId={campaignId}
          sourceId={sourceId}
          sourceName={block.source.name}
          assignees={assignees}
          beforeCopy={() => queue(async () => undefined)}
          onClose={() => setChoosing(false)}
        />
      )}
    </Stack>
  );
}
