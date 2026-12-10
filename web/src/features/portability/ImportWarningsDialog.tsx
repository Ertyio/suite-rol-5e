// SPDX-License-Identifier: AGPL-3.0-or-later
import { Button, Group, Modal, Stack } from "@mantine/core";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { IssueList } from "./IssueList";
import { usePortability } from "./usePortability";

/** In the opened campaign: the warnings of the import that created it, until "Entendido" (FR-013). */
export function ImportWarningsDialog({ campaignId }: { campaignId: string }) {
  const { t } = useTranslation();
  const { takeWarnings, forgetWarnings } = usePortability();
  const [warnings] = useState(() => takeWarnings(campaignId));
  const [opened, setOpened] = useState(warnings.length > 0);

  function close() {
    forgetWarnings(campaignId);
    setOpened(false);
  }

  if (!opened) return null;
  return (
    <Modal opened onClose={close} title={t("portability.warningsTitle")} size="lg">
      <Stack>
        <IssueList issues={warnings} kind="warnings" testId="import-warnings" />
        <Group justify="flex-end">
          <Button onClick={close} data-autofocus>
            {t("portability.understood")}
          </Button>
        </Group>
      </Stack>
    </Modal>
  );
}
