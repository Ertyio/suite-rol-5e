// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Checkbox, Group, Loader, Modal, Stack, Text } from "@mantine/core";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../api/client";
import { parseProblem, problemMessageKey } from "../api/problems";
import { refLabel } from "./EntitySelect";
import { InactiveMark } from "./InactiveMark";
import type { CommonKnowledgeBlockData } from "./useCommonKnowledge";
import { useCopyToPcs } from "./useCommonKnowledge";

interface Props {
  campaignId: string;
  sourceId: string;
  sourceName: string;
  assignees: CommonKnowledgeBlockData["assignees"];
  onClose: () => void;
  /** Runs the copy after the pending saves of the sheet, so a block just typed is the one that is copied. */
  beforeCopy?: () => Promise<unknown>;
}

/**
 * The PCs of the campaign with a check box, the state of each one and two shortcuts, "Todos" and "Los activos"
 * (spec 008 FR-014). Nothing starts checked; unchecking removes nothing. It is mounted only while open.
 */
export function CommonKnowledgeDialog({
  campaignId,
  sourceId,
  sourceName,
  assignees,
  onClose,
  beforeCopy,
}: Props) {
  const { t } = useTranslation();
  const pcs = $api.useQuery("get", "/api/campaigns/{campaignId}/player-characters", {
    params: { path: { campaignId } },
  });
  const copy = useCopyToPcs(campaignId);
  const [checked, setChecked] = useState<Set<string>>(new Set());
  const [message, setMessage] = useState<string | null>(null);

  const stateOf = new Map(assignees.map((assignee) => [assignee.pcId, assignee.state]));
  // Alphabetical, inactive last (spec 008 §8).
  const rows = [...(pcs.data ?? [])].sort(
    (a, b) =>
      Number(!a.active) - Number(!b.active) ||
      a.name.localeCompare(b.name, "es", { sensitivity: "base" }),
  );

  function pick(ids: string[]) {
    setChecked(new Set(ids));
  }

  async function submit() {
    setMessage(null);
    try {
      await beforeCopy?.();
      await copy.run(sourceId, [...checked]);
      onClose();
    } catch (error) {
      setMessage(t(problemMessageKey(parseProblem(error).slug)));
    }
  }

  return (
    <Modal opened onClose={onClose} title={t("commonKnowledge.dialog.title", { name: sourceName })}>
      <Stack>
        {pcs.isPending && (
          <Group role="status">
            <Loader size="sm" />
            <Text>{t("commonKnowledge.dialog.loading")}</Text>
          </Group>
        )}
        {pcs.isError && <Alert color="red">{t("commonKnowledge.dialog.error")}</Alert>}
        {pcs.data && rows.length === 0 && (
          <Text c="dimmed">{t("commonKnowledge.dialog.empty")}</Text>
        )}
        {rows.length > 0 && (
          <>
            <Group gap="xs">
              <Button
                size="xs"
                variant="default"
                data-autofocus
                onClick={() => pick(rows.map((pc) => pc.id))}
              >
                {t("commonKnowledge.dialog.all")}
              </Button>
              <Button
                size="xs"
                variant="default"
                onClick={() => pick(rows.filter((pc) => pc.active).map((pc) => pc.id))}
              >
                {t("commonKnowledge.dialog.active")}
              </Button>
            </Group>
            <Stack
              gap="xs"
              component="ul"
              aria-label={t("commonKnowledge.dialog.list")}
              style={{ listStyle: "none", margin: 0, padding: 0 }}
              data-testid="common-knowledge-pcs"
            >
              {rows.map((pc) => {
                const state = stateOf.get(pc.id) ?? "NONE";
                const label = refLabel(pc);
                return (
                  <li key={pc.id} data-testid="common-knowledge-pc">
                    <Group justify="space-between" wrap="nowrap">
                      <Group gap="xs" wrap="nowrap">
                        <Checkbox
                          label={label}
                          checked={checked.has(pc.id)}
                          onChange={(event) => {
                            const next = new Set(checked);
                            if (event.currentTarget.checked) next.add(pc.id);
                            else next.delete(pc.id);
                            setChecked(next);
                          }}
                        />
                        {!pc.active && <InactiveMark />}
                      </Group>
                      <Text size="sm" c="dimmed" data-testid="common-knowledge-state">
                        {t(`commonKnowledge.states.${state}`)}
                      </Text>
                    </Group>
                  </li>
                );
              })}
            </Stack>
          </>
        )}
        {message && <Alert color="red">{message}</Alert>}
        <Group justify="flex-end">
          <Button variant="default" onClick={onClose}>
            {t("commonKnowledge.dialog.cancel")}
          </Button>
          <Button
            loading={copy.isPending}
            disabled={checked.size === 0}
            onClick={() => void submit()}
          >
            {t("commonKnowledge.dialog.submit")}
          </Button>
        </Group>
      </Stack>
    </Modal>
  );
}
