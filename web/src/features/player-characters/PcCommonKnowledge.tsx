// SPDX-License-Identifier: AGPL-3.0-or-later
import {
  Alert,
  Badge,
  Button,
  Group,
  Modal,
  Stack,
  Tabs,
  Text,
  Title,
  UnstyledButton,
} from "@mantine/core";
import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import type { components } from "../../api/schema";
import { RichTextEditor } from "../../components/RichTextEditor";
import { usePcCommonKnowledge } from "../../components/useCommonKnowledge";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";

type Copy = components["schemas"]["CommonKnowledgeCopyDto"];

/**
 * The common knowledge of a PC (spec 008 FR-016, FR-017): a collapsible section "Conocimiento común (N)", folded by
 * default, with one inner tab per copy named after its source (alphabetically), the copied text as read-only rich
 * text, the mark "Desactualizado" and "Quitar" with its confirmation. Fully usable with the keyboard (NFR-006).
 */
export function PcCommonKnowledge({
  campaignId,
  pcId,
  pcName,
}: {
  campaignId: string;
  pcId: string;
  pcName: string;
}) {
  const { t } = useTranslation();
  const bodyId = useId();
  const knowledge = usePcCommonKnowledge(campaignId, pcId);
  const [open, setOpen] = useState(false);
  const [picked, setPicked] = useState<string | null>(null);
  if (knowledge.isError) return null;
  const copies = [...(knowledge.data?.copies ?? [])].sort((a, b) =>
    a.source.name.localeCompare(b.source.name, "es", { sensitivity: "base" }),
  );
  const current = copies.find((copy) => copy.source.id === picked) ?? copies[0];
  const count = knowledge.data ? copies.length : 0;

  return (
    <Stack gap="xs" component="section" aria-label={t("commonKnowledge.title")}>
      <UnstyledButton
        onClick={() => setOpen((value) => !value)}
        aria-expanded={open}
        aria-controls={bodyId}
        data-testid="pc-common-knowledge-toggle"
      >
        <Title order={3} size="h5">
          <span aria-hidden="true">{open ? "▾" : "▸"}</span>{" "}
          {t("commonKnowledge.pc.section", { count })}
        </Title>
      </UnstyledButton>
      <div id={bodyId} hidden={!open}>
        {open && copies.length === 0 && <Text c="dimmed">{t("commonKnowledge.pc.empty")}</Text>}
        {open && current && (
          <Tabs value={current.source.id} onChange={setPicked} keepMounted={false}>
            <Tabs.List aria-label={t("commonKnowledge.pc.tabs")}>
              {copies.map((copy) => (
                <Tabs.Tab key={copy.source.id} value={copy.source.id}>
                  <Group gap={6} wrap="nowrap">
                    <span>
                      {copy.source.exists
                        ? copy.source.name
                        : t("commonKnowledge.pc.deletedSource", { name: copy.source.name })}
                    </span>
                    {copy.source.exists && (
                      <Badge size="xs" variant="light">
                        {t(`search.types.${copy.source.type.toLowerCase()}`, {
                          defaultValue: copy.source.type,
                        })}
                      </Badge>
                    )}
                  </Group>
                </Tabs.Tab>
              ))}
            </Tabs.List>
            {copies.map((copy) => (
              <Tabs.Panel key={copy.source.id} value={copy.source.id} pt="sm">
                <CopyPanel campaignId={campaignId} pcId={pcId} pcName={pcName} copy={copy} />
              </Tabs.Panel>
            ))}
          </Tabs>
        )}
      </div>
    </Stack>
  );
}

function CopyPanel({
  campaignId,
  pcId,
  pcName,
  copy,
}: {
  campaignId: string;
  pcId: string;
  pcName: string;
  copy: Copy;
}) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const remove = $api.useMutation(
    "delete",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/common-knowledge/{sourceId}",
  );
  const [confirming, setConfirming] = useState(false);
  const [message, setMessage] = useState<string | null>(null);

  async function confirm() {
    setMessage(null);
    try {
      await remove.mutateAsync({
        params: { path: { campaignId, pcId, sourceId: copy.source.id } },
      });
      setConfirming(false);
      await invalidate();
    } catch (error) {
      setMessage(t(problemMessageKey(parseProblem(error).slug)));
    }
  }

  return (
    <Stack gap="xs" data-testid="pc-common-knowledge-copy">
      <Group gap="xs">
        {copy.outdated && (
          <Badge color="orange" variant="light" data-testid="common-knowledge-outdated">
            {t("commonKnowledge.pc.outdated")}
          </Badge>
        )}
        <Button size="xs" variant="default" color="red" onClick={() => setConfirming(true)}>
          {t("commonKnowledge.pc.remove")}
        </Button>
      </Group>
      {message && !confirming && <Alert color="red">{message}</Alert>}
      <RichTextEditor
        key={`${copy.source.id}:${copy.copiedAt}`}
        ariaLabel={t("commonKnowledge.title")}
        campaignId={campaignId}
        value={copy.text}
        onChange={() => undefined}
        readOnly
      />
      {confirming && (
        <Modal
          opened
          onClose={() => setConfirming(false)}
          title={t("commonKnowledge.pc.removeTitle", { name: copy.source.name })}
        >
          <Stack>
            <Text>
              {t("commonKnowledge.pc.removeConfirm", { name: copy.source.name, pc: pcName })}
            </Text>
            {message && <Alert color="red">{message}</Alert>}
            <Group justify="flex-end">
              <Button variant="default" onClick={() => setConfirming(false)}>
                {t("commonKnowledge.pc.removeCancel")}
              </Button>
              <Button color="red" loading={remove.isPending} onClick={() => void confirm()}>
                {t("commonKnowledge.pc.removeSubmit")}
              </Button>
            </Group>
          </Stack>
        </Modal>
      )}
    </Stack>
  );
}

/**
 * Next to the roles of a PC (spec 008 FR-013): adds or updates, in one step, the copies of every class or trade of
 * the PC that has a block. Disabled when there is nothing to add or update.
 */
export function PcClassesKnowledgeButton({
  campaignId,
  pcId,
}: {
  campaignId: string;
  pcId: string;
}) {
  const { t } = useTranslation();
  const knowledge = usePcCommonKnowledge(campaignId, pcId);
  const invalidate = useInvalidateWorld();
  const update = $api.useMutation(
    "post",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/common-knowledge/classes",
  );
  const [message, setMessage] = useState<string | null>(null);
  const pending = (knowledge.data?.sources ?? []).some(
    (source) =>
      source.type === "CHARACTER_CLASS" &&
      (source.state === "MISSING" || source.state === "OUTDATED"),
  );

  async function press() {
    setMessage(null);
    try {
      await update.mutateAsync({ params: { path: { campaignId, pcId } } });
      await invalidate();
    } catch (error) {
      setMessage(t(problemMessageKey(parseProblem(error).slug)));
    }
  }

  return (
    <Stack gap="xs" align="flex-start">
      {message && <Alert color="red">{message}</Alert>}
      <Button
        size="xs"
        variant="default"
        disabled={!pending}
        loading={update.isPending}
        onClick={() => void press()}
      >
        {t("commonKnowledge.pc.classesButton")}
      </Button>
    </Stack>
  );
}
