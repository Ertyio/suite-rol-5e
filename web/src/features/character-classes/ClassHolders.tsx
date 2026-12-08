// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Badge, Group, Text } from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { refLabel } from "../../components/EntitySelect";
import { Portrait } from "../../components/Portrait";
import { SheetGroup } from "../../components/SheetGroup";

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
    <SheetGroup
      id={`${classId}:holders`}
      title={t("classes.holders.title")}
      kind="world"
      editable={false}
      listTestId="class-holders"
      top={
        isPending ? (
          <Text c="dimmed">{t("classes.holders.loading")}</Text>
        ) : isError ? (
          <Alert color="red">{t("classes.holders.error")}</Alert>
        ) : undefined
      }
      items={(data ?? []).map((holder) => (
        <Group gap="xs" wrap="nowrap" key={holder.id}>
          <Portrait campaignId={campaignId} imageId={holder.portraitImageId} size={20} />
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
      ))}
    />
  );
}
