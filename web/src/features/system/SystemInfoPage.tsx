// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Loader, Stack, Text, Title } from "@mantine/core";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import classes from "./SystemInfoPage.module.css";

export function SystemInfoPage() {
  const { t } = useTranslation();
  const { data, isPending, isError } = $api.useQuery("get", "/api/system/info");

  return (
    <Stack className={classes.page} component="main">
      <Title order={1}>{t("app.title")}</Title>
      {isPending && (
        <Stack align="center" role="status">
          <Loader />
          <Text>{t("system.loading")}</Text>
        </Stack>
      )}
      {isError && <Alert color="red">{t("system.error")}</Alert>}
      {data && (
        <dl className={classes.info}>
          <dt>{t("system.name")}</dt>
          <dd data-testid="system-name">{data.name}</dd>
          <dt>{t("system.version")}</dt>
          <dd data-testid="system-version">{data.version}</dd>
        </dl>
      )}
    </Stack>
  );
}
