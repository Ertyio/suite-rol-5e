// SPDX-License-Identifier: AGPL-3.0-or-later
import { Title } from "@mantine/core";
import { useTranslation } from "react-i18next";

/** Empty content of a campaign section until its screens exist (NPCs: T11, locations: T12). */
export function SectionPlaceholder({ section }: { section: "npcs" | "locations" }) {
  const { t } = useTranslation();
  return (
    <Title order={2} data-testid={`section-${section}`}>
      {t(`shell.${section}`)}
    </Title>
  );
}
