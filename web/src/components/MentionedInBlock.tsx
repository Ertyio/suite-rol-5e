// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Badge, Button, Group, Text } from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../api/client";
import { parseProblem, problemMessageKey } from "../api/problems";
import type { components } from "../api/schema";
import { InformationMarks } from "./InformationMarks";
import { RowPortrait } from "./Portrait";
import { SheetGroup } from "./SheetGroup";
import { useInvalidateWorld } from "./useInvalidateWorld";
import { useMentionedIn } from "./useMentionedIn";
import { refLabel } from "./EntitySelect";

type Row = components["schemas"]["MentionedInDto"];

interface Props {
  campaignId: string;
  /** The NPC, location, organization or PC whose sheet shows the block. */
  entityId: string;
  /** Shows the "Mencionada en" title (the PC tab has its own). */
  titled?: boolean;
  /** Shows the block also when no text mentions the entity (the PC tab). */
  showEmpty?: boolean;
}

/** The link that opens the sheet of one source, typed by its resource. */
function SourceLink({ campaignId, source }: { campaignId: string; source: Row["source"] }) {
  const label = refLabel(source);
  switch (source.type) {
    case "NPC":
      return (
        <Link to="/campaigns/$campaignId/npcs/{-$npcId}" params={{ campaignId, npcId: source.id }}>
          {label}
        </Link>
      );
    case "PC":
      return (
        <Link
          to="/campaigns/$campaignId/player-characters/{-$pcId}"
          params={{ campaignId, pcId: source.id }}
        >
          {label}
        </Link>
      );
    case "ORGANIZATION":
      return (
        <Link
          to="/campaigns/$campaignId/organizations/{-$organizationId}"
          params={{ campaignId, organizationId: source.id }}
        >
          {label}
        </Link>
      );
    case "INFORMATION":
      return (
        <Link
          to="/campaigns/$campaignId/information/{-$infoId}"
          params={{ campaignId, infoId: source.id }}
        >
          {label}
        </Link>
      );
    case "CHARACTER_CLASS":
      return (
        <Link
          to="/campaigns/$campaignId/character-classes/{-$classId}"
          params={{ campaignId, classId: source.id }}
        >
          {label}
        </Link>
      );
    case "WORLD_CONCEPT":
      return (
        <Link
          to="/campaigns/$campaignId/concepts/{-$conceptId}"
          params={{ campaignId, conceptId: source.id }}
        >
          {label}
        </Link>
      );
    default:
      return (
        <Link
          to="/campaigns/$campaignId/locations/{-$locationId}"
          params={{ campaignId, locationId: source.id }}
        >
          {label}
        </Link>
      );
  }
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
            {t(`search.types.${row.source.type.toLowerCase()}`)}
          </Badge>
          <RowPortrait
            campaignId={campaignId}
            type={row.source.type}
            imageId={row.source.portraitImageId}
          />
          <SourceLink campaignId={campaignId} source={row.source} />
          {row.source.type !== "INFORMATION" && (
            <Text span size="sm" c="dimmed">
              {t(`mentions.fields.${row.field}`, { defaultValue: row.field })}
            </Text>
          )}
          <InformationMarks draft={row.source.draft} rumor={row.source.rumor} />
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
