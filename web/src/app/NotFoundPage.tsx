// SPDX-License-Identifier: AGPL-3.0-or-later
import { Text } from "@mantine/core";
import { useTranslation } from "react-i18next";

export function NotFoundPage() {
  const { t } = useTranslation();
  return <Text component="main">{t("notFound.title")}</Text>;
}
