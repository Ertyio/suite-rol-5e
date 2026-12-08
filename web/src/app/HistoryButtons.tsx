// SPDX-License-Identifier: AGPL-3.0-or-later
import { ActionIcon, Group } from "@mantine/core";
import { useRouter } from "@tanstack/react-router";
import { useTranslation } from "react-i18next";
import { useHistoryPosition } from "./historyPosition";

/** "Atrás" and "Adelante" in the campaign header: the browser's own back and forward (spec 011 FR-014). */
export function HistoryButtons() {
  const { t } = useTranslation();
  const router = useRouter();
  const { index, highest } = useHistoryPosition();
  return (
    <Group gap={4} wrap="nowrap">
      <ActionIcon
        variant="default"
        aria-label={t("shell.back")}
        title={t("shell.back")}
        disabled={index <= 0}
        onClick={() => router.history.back()}
      >
        <span aria-hidden="true">{"←"}</span>
      </ActionIcon>
      <ActionIcon
        variant="default"
        aria-label={t("shell.forward")}
        title={t("shell.forward")}
        disabled={index >= highest}
        onClick={() => router.history.forward()}
      >
        <span aria-hidden="true">{"→"}</span>
      </ActionIcon>
    </Group>
  );
}
