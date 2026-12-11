// SPDX-License-Identifier: AGPL-3.0-or-later
import { Badge } from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useTranslation } from "react-i18next";
import { refLabel } from "../../components/EntitySelect";
import { RowPortrait } from "../../components/Portrait";
import type { RelationEnd } from "./relationText";

/** An end of a relation: its name as a link to its sheet, with its type badge (spec 009 FR-007). */
export function EntityLink({
  campaignId,
  entity,
  link = true,
  badge = true,
  portrait = false,
}: {
  campaignId: string;
  entity: RelationEnd;
  link?: boolean;
  /** Shows the type badge after the name (not in the compact rows of a sheet's group, spec 011 FR-005). */
  badge?: boolean;
  /** Shows the 20 px portrait before the name when the entity is an NPC or a PC (rows of a sheet's group). */
  portrait?: boolean;
}) {
  const { t } = useTranslation();
  const name = refLabel(entity);
  return (
    <>
      {portrait && (
        <RowPortrait campaignId={campaignId} type={entity.type} imageId={entity.portraitImageId} />
      )}
      {link ? sheetLink(campaignId, entity, name) : <span>{name}</span>}
      {badge && (
        <>
          {" "}
          <Badge size="xs" variant="light" component="span">
            {t(`entitySelect.types.${entity.type}`)}
          </Badge>
        </>
      )}
    </>
  );
}

function sheetLink(campaignId: string, entity: RelationEnd, name: string) {
  switch (entity.type) {
    case "PC":
      return (
        <Link
          to="/campaigns/$campaignId/player-characters/{-$pcId}"
          params={{ campaignId, pcId: entity.id }}
        >
          {name}
        </Link>
      );
    case "NPC":
      return (
        <Link to="/campaigns/$campaignId/npcs/{-$npcId}" params={{ campaignId, npcId: entity.id }}>
          {name}
        </Link>
      );
    case "ORGANIZATION":
      return (
        <Link
          to="/campaigns/$campaignId/organizations/{-$organizationId}"
          params={{ campaignId, organizationId: entity.id }}
        >
          {name}
        </Link>
      );
    case "INFORMATION":
      return (
        <Link
          to="/campaigns/$campaignId/information/{-$infoId}"
          params={{ campaignId, infoId: entity.id }}
        >
          {name}
        </Link>
      );
    case "CHARACTER_CLASS":
      return (
        <Link
          to="/campaigns/$campaignId/character-classes/{-$classId}"
          params={{ campaignId, classId: entity.id }}
        >
          {name}
        </Link>
      );
    case "WORLD_CONCEPT":
      return (
        <Link
          to="/campaigns/$campaignId/concepts/{-$conceptId}"
          params={{ campaignId, conceptId: entity.id }}
        >
          {name}
        </Link>
      );
    default:
      return (
        <Link
          to="/campaigns/$campaignId/locations/{-$locationId}"
          params={{ campaignId, locationId: entity.id }}
        >
          {name}
        </Link>
      );
  }
}
