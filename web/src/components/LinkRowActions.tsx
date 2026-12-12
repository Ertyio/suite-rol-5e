// SPDX-License-Identifier: AGPL-3.0-or-later
import { ActionIcon, Button } from "@mantine/core";
import { useTranslation } from "react-i18next";

interface Props {
  /** The name of the row, to tell the buttons apart for a screen reader. */
  name: string;
  onEdit: () => void;
  onRemove: () => void;
}

/** "Editar" and "×" of a "Tiene" or an "Está en" row (spec 016 FR-012, FR-013, FR-015). */
export function LinkRowActions({ name, onEdit, onRemove }: Props) {
  const { t } = useTranslation();
  return (
    <>
      <Button
        size="compact-xs"
        variant="subtle"
        aria-label={t("holdings.editLabel", { name })}
        onClick={onEdit}
      >
        {t("holdings.edit")}
      </Button>
      <ActionIcon
        variant="subtle"
        color="red"
        size="sm"
        aria-label={t("holdings.removeLabel", { name })}
        onClick={onRemove}
      >
        {t("holdings.remove")}
      </ActionIcon>
    </>
  );
}
