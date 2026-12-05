// SPDX-License-Identifier: AGPL-3.0-or-later
import { Badge } from "@mantine/core";
import { useTranslation } from "react-i18next";

/** The "Inactivo" mark of an inactive PC wherever PCs are listed or chosen (FR-005). */
export function InactiveMark() {
  const { t } = useTranslation();
  return (
    <Badge size="xs" variant="outline" color="gray" data-testid="inactive-mark">
      {t("common.inactive")}
    </Badge>
  );
}
