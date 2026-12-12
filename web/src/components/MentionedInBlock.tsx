// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Badge, Button, Group, Text } from "@mantine/core";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../api/client";
import { parseProblem, problemMessageKey } from "../api/problems";
import { entityTypes } from "../entityTypes";
import { EntitySheetLink } from "../entityTypes/EntitySheetLink";
import { InformationMarks } from "./InformationMarks";
import { RowPortrait } from "./Portrait";
import { SheetGroup } from "./SheetGroup";
import { useInvalidateWorld } from "./useInvalidateWorld";
import { useMentionedIn } from "./useMentionedIn";
import { refLabel } from "./EntitySelect";

interface Props {
  campaignId: string;
  /** The NPC, location, organization or PC whose sheet shows the block. */
  entityId: string;
  /** Shows the "Mencionada en" title (the PC tab has its own). */
  titled?: boolean;
  /** Shows the block also when no text mentions the entity (the PC tab). */
  showEmpty?: boolean;
}

/**
 * "Mencionada en" (FR-006, FR-007): one row per long text that mentions the entity, newest change first, with the
 * type badge, the name and the field. An information row offers "Vincular", which links the item to the entity
 * (it then moves to "Información"). Hidden when there are no rows, unless `showEmpty`.
 */
export function MentionedInBlock({
  campaignId,
  entityId,
  titled = true,
  showEmpty = false,
}: Props) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const { data, isPending, isError } = useMentionedIn(campaignId, entityId);
  const link = $api.useMutation(
    "put",
    "/api/campaigns/{campaignId}/information/{infoId}/about/{entityId}",
  );
  const [message, setMessage] = useState<string | null>(null);

  async function bind(infoId: string) {
    setMessage(null);
    try {
      await link.mutateAsync({ params: { path: { campaignId, infoId, entityId } } });
      await invalidate();
    } catch (error) {
      setMessage(t(problemMessageKey(parseProblem(error).slug)));
    }
  }

  const rows = data ?? [];
  if (!showEmpty && rows.length === 0 && !isError) return null;
  if (isPending) return null;

  return (
    <SheetGroup
      id={`${entityId}:mentioned`}
      title={t("mentions.block.title")}
      kind="reference"
      editable={showEmpty}
      uncut={!titled}
      showTitle={titled}
      listTestId="mentioned-in-list"
      top={
        <>
          {message && <Alert color="red">{message}</Alert>}
          {isError && (
            <Text c="red" size="sm">
              {t("mentions.block.error")}
            </Text>
          )}
          {!isError && rows.length === 0 && <Text c="dimmed">{t("mentions.block.empty")}</Text>}
        </>
      }
      items={rows.map((row) => (
        <Group gap="xs" wrap="nowrap" key={`${row.source.id}:${row.field}`}>
          <Badge size="sm" variant="light">
            {t(entityTypes[row.source.type].labels.name)}
          </Badge>
          <RowPortrait
            campaignId={campaignId}
            type={row.source.type}
            imageId={row.source.portraitImageId}
          />
          <EntitySheetLink campaignId={campaignId} type={row.source.type} id={row.source.id}>
            {refLabel(row.source)}
          </EntitySheetLink>
          {entityTypes[row.source.type].showsMentionField && (
            <Text span size="sm" c="dimmed">
              {t(`mentions.fields.${row.field}`, { defaultValue: row.field })}
            </Text>
          )}
          <InformationMarks draft={row.source.draft} rumor={row.source.rumor} />
          {/* Exempt (FR-004): the information end of the about link, one of the ends of each typed link. */}
          {row.source.type === "INFORMATION" && (
            <Button
              size="compact-xs"
              variant="default"
              aria-label={t("mentions.block.bindLabel", { name: refLabel(row.source) })}
              onClick={() => void bind(row.source.id)}
            >
              {t("mentions.block.bind")}
            </Button>
          )}
        </Group>
      ))}
    />
  );
}
