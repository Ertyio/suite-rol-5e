// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Badge, Group, List, Stack, Text, Title } from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { refLabel } from "../../components/EntitySelect";

interface Props {
  campaignId: string;
  classId: string;
}

/** "La tienen" (FR-002): the PCs and NPCs that have the class or trade in their roles, each opening its sheet. */
export function ClassHolders({ campaignId, classId }: Props) {
  const { t } = useTranslation();
  const { data, isPending, isError } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/character-classes/{classId}/holders",
    { params: { path: { campaignId, classId } } },
  );
  return (
    <Stack gap="xs" component="section" aria-label={t("classes.holders.title")}>
      <Title order={3} size="h5">
        {t("classes.holders.title")}
      </Title>
      {isPending && <Text c="dimmed">{t("classes.holders.loading")}</Text>}
      {isError && <Alert color="red">{t("classes.holders.error")}</Alert>}
      {data && data.length === 0 && <Text c="dimmed">{t("classes.holders.empty")}</Text>}
      {data && data.length > 0 && (
        <List listStyleType="none" spacing={4} data-testid="class-holders">
          {data.map((holder) => (
            <List.Item key={holder.id}>
              <Group gap="xs" wrap="nowrap">
                <Badge size="sm" variant="light" color={holder.type === "PC" ? "grape" : "blue"}>
                  {t(`search.types.${holder.type.toLowerCase()}`)}
                </Badge>
                {holder.type === "PC" ? (
                  <Link
                    to="/campaigns/$campaignId/player-characters/{-$pcId}"
                    params={{ campaignId, pcId: holder.id }}
                  >
                    {refLabel(holder)}
                  </Link>
                ) : (
                  <Link
                    to="/campaigns/$campaignId/npcs/{-$npcId}"
                    params={{ campaignId, npcId: holder.id }}
                  >
                    {refLabel(holder)}
                  </Link>
                )}
              </Group>
            </List.Item>
          ))}
        </List>
      )}
    </Stack>
  );
}
