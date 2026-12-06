// SPDX-License-Identifier: AGPL-3.0-or-later
import { Button, Text } from "@mantine/core";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { parseProblem, problemMessageKey } from "../api/problems";
import { useCopyToPcs, usePcCommonKnowledge } from "./useCommonKnowledge";

interface Props {
  campaignId: string;
  pcId: string;
  /** The organization or location of the row. */
  sourceId: string;
  /** Its name, for the accessible name of the button. */
  sourceName: string;
  /** Reports a failure to the tab that holds the row. */
  onError?: (message: string) => void;
}

/**
 * The button of a row in the PC's "Organizaciones" and "Ubicaciones conocidas" tabs (spec 008 FR-012):
 * "Añadir conocimiento común" with no copy, "Actualizar conocimiento común" when it is outdated, the text
 * "Conocimiento común al día" when it is up to date, and nothing when the source has no block. It acts on this PC
 * and this source only, without a dialog.
 */
export function CommonKnowledgeRowButton({
  campaignId,
  pcId,
  sourceId,
  sourceName,
  onError,
}: Props) {
  const { t } = useTranslation();
  const knowledge = usePcCommonKnowledge(campaignId, pcId);
  const copy = useCopyToPcs(campaignId);
  const [failed, setFailed] = useState(false);
  const state = knowledge.data?.sources.find((source) => source.sourceId === sourceId)?.state;
  if (!state) return null;
  if (state === "UP_TO_DATE") {
    return (
      <Text size="sm" c="dimmed" data-testid="common-knowledge-up-to-date">
        {t("commonKnowledge.row.upToDate")}
      </Text>
    );
  }
  const outdated = state === "OUTDATED";
  async function press() {
    setFailed(false);
    try {
      await copy.run(sourceId, [pcId]);
    } catch (error) {
      setFailed(true);
      onError?.(t(problemMessageKey(parseProblem(error).slug)));
    }
  }
  return (
    <Button
      size="compact-xs"
      variant="default"
      color={failed ? "red" : undefined}
      loading={copy.isPending}
      aria-label={t(outdated ? "commonKnowledge.row.updateFor" : "commonKnowledge.row.addFor", {
        name: sourceName,
      })}
      onClick={() => void press()}
    >
      {t(outdated ? "commonKnowledge.row.update" : "commonKnowledge.row.add")}
    </Button>
  );
}
