// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Modal, Stack, Text } from "@mantine/core";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { parseProblem, problemMessageKey } from "../../api/problems";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";
import { ReadingView } from "./RelationHeader";
import type { Reading } from "./relationText";
import { removeTypedLink, type TypedLink } from "./typedKinds";

interface Props {
  campaignId: string;
  /** The typed links of the row, which has no free relation. */
  links: TypedLink[];
  /** The line of the row, as it reads there. */
  reading: Reading;
  onClose: () => void;
}

/** Small confirmation of "×" on a row with only typed links: shows the row's line, then removes them (spec 010 FR-008). */
export function DeleteTypedDialog({ campaignId, links, reading, onClose }: Props) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const [pending, setPending] = useState(false);
  const [failure, setFailure] = useState<string | null>(null);

  async function confirm() {
    setPending(true);
    setFailure(null);
    try {
      for (const link of links) {
        const { error } = await removeTypedLink(campaignId, link);
        if (error) throw error;
      }
      await invalidate();
      onClose();
    } catch (error) {
      await invalidate();
      setPending(false);
      setFailure(t(problemMessageKey(parseProblem(error).slug)));
    }
  }

  return (
    <Modal opened onClose={onClose} title={t("relations.removeTyped.title")} size="sm">
      <Stack>
        {failure && <Alert color="red">{failure}</Alert>}
        <div data-testid="typed-removal-header">
          <ReadingView campaignId={campaignId} reading={reading} links={false} />
        </div>
        <Text size="sm">{t("relations.removeTyped.text")}</Text>
        <Group justify="flex-end">
          <Button variant="default" onClick={onClose}>
            {t("relations.removeTyped.cancel")}
          </Button>
          <Button color="red" loading={pending} onClick={() => void confirm()}>
            {t("relations.removeTyped.submit")}
          </Button>
        </Group>
      </Stack>
    </Modal>
  );
}
