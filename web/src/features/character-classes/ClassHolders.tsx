// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Badge, Group, Text } from "@mantine/core";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { refLabel } from "../../components/EntitySelect";
import { Portrait } from "../../components/Portrait";
import { SheetGroup } from "../../components/SheetGroup";
import { entityTypes } from "../../entityTypes";
import { EntitySheetLink } from "../../entityTypes/EntitySheetLink";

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
          <Badge size="sm" variant="light" color={entityTypes[holder.type].color}>
            {t(entityTypes[holder.type].labels.name)}
          </Badge>
          <EntitySheetLink campaignId={campaignId} type={holder.type} id={holder.id}>
            {refLabel(holder)}
          </EntitySheetLink>
        </Group>
      ))}
    />
  );
}
