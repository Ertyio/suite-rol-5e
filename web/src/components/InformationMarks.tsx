// SPDX-License-Identifier: AGPL-3.0-or-later
import { Badge, Group } from "@mantine/core";
import { useTranslation } from "react-i18next";

/** The badges of an information item's marks (FR-011): none for a canon item that is not a rumour. */
export function InformationMarks({ draft, rumor }: { draft: boolean; rumor: boolean }) {
  const { t } = useTranslation();
  if (!draft && !rumor) return null;
  return (
    <Group gap={4} wrap="nowrap" data-testid="information-marks">
      {draft && (
        <Badge size="sm" variant="light" color="gray">
          {t("information.marks.draft")}
        </Badge>
      )}
      {rumor && (
        <Badge size="sm" variant="light" color="yellow">
          {t("information.marks.rumor")}
        </Badge>
      )}
    </Group>
  );
}
