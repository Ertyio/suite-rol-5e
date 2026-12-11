// SPDX-License-Identifier: AGPL-3.0-or-later
import { Badge } from "@mantine/core";
import { useTranslation } from "react-i18next";
import { refLabel } from "../../components/EntitySelect";
import { entityTypes } from "../../entityTypes";
import { EntitySheetLink } from "../../entityTypes/EntitySheetLink";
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
      {link ? (
        <EntitySheetLink campaignId={campaignId} type={entity.type} id={entity.id}>
          {name}
        </EntitySheetLink>
      ) : (
        <span>{name}</span>
      )}
      {badge && (
        <>
          {" "}
          <Badge size="xs" variant="light" component="span">
            {t(entityTypes[entity.type].labels.name)}
          </Badge>
        </>
      )}
    </>
  );
}
