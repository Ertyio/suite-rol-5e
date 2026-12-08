// SPDX-License-Identifier: AGPL-3.0-or-later
import { Button, Group, Modal, Stack, Text } from "@mantine/core";
import { useTranslation } from "react-i18next";
import { ReadingView } from "./RelationHeader";
import type { TypedLink } from "./typedKinds";
import { typedReading } from "./typedReading";

interface Props {
  campaignId: string;
  /** The typed links the save would delete, shown as they read from "Desde". */
  links: TypedLink[];
  fromId: string;
  onConfirm: () => void;
  onCancel: () => void;
}

/** The confirmation of unmarking a basic category that exists: it names what saving will delete (spec 010 FR-007). */
export function UnmarkDialog({ campaignId, links, fromId, onConfirm, onCancel }: Props) {
  const { t } = useTranslation();
  return (
    <Modal opened onClose={onCancel} title={t("relations.unmark.title")} size="sm">
      <Stack>
        {links.map((link) => (
          <div key={link.key} data-testid="unmark-line">
            <ReadingView
              campaignId={campaignId}
              reading={typedReading(t, link, fromId)}
              links={false}
            />
          </div>
        ))}
        <Text size="sm">{t("relations.unmark.text")}</Text>
        <Group justify="flex-end">
          <Button variant="default" onClick={onCancel}>
            {t("relations.unmark.cancel")}
          </Button>
          <Button color="red" onClick={onConfirm} data-autofocus>
            {t("relations.unmark.submit")}
          </Button>
        </Group>
      </Stack>
    </Modal>
  );
}
