// SPDX-License-Identifier: AGPL-3.0-or-later
import { Button, Text } from "@mantine/core";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { parseProblem, problemMessageKey } from "../../api/problems";
import { PortabilityError, usePortability } from "./usePortability";

interface Props {
  campaignId: string;
  campaignName: string;
}

/** "Exportar campaña" in the campaign header: busy and disabled until the package is received (FR-001). */
export function ExportButton({ campaignId, campaignName }: Props) {
  const { t } = useTranslation();
  const { exportCampaign } = usePortability();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function run() {
    setBusy(true);
    setError(null);
    try {
      await exportCampaign(campaignId, campaignName);
    } catch (caught) {
      const body = caught instanceof PortabilityError ? caught.body : null;
      setError(t(problemMessageKey(parseProblem(body).slug)));
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <Button
        variant="default"
        loading={busy}
        disabled={busy}
        onClick={() => void run()}
        data-testid="export-button"
      >
        {t("portability.export")}
      </Button>
      {error && (
        <Text size="sm" c="red" role="alert">
          {error}
        </Text>
      )}
    </>
  );
}
