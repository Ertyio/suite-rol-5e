// SPDX-License-Identifier: AGPL-3.0-or-later
import { Badge, Group } from "@mantine/core";
import { useTranslation } from "react-i18next";
import { EntityLink } from "./EntityLink";
import { readRelation, type Relation } from "./relationText";

interface Props {
  campaignId: string;
  relation: Relation;
  /** The entity the list is filtered by: the relation is read from it (spec 009 FR-008). */
  fromId?: string;
  /** Names as links to their sheets; plain in the deletion confirmation. */
  links?: boolean;
}

/** The relation as in a row's header: its reading, category chips and marks (spec 009 FR-007). */
export function RelationHeader({ campaignId, relation, fromId, links = true }: Props) {
  const { t } = useTranslation();
  const reading = readRelation(relation, fromId);
  const end = (entity: (typeof relation)["source"]) => (
    <EntityLink campaignId={campaignId} entity={entity} link={links} />
  );
  return (
    <Group gap="xs" wrap="wrap" component="span">
      <span>
        {reading.form === "neutral" && (
          <>
            {end(reading.source)} {"— "}
            {reading.label} {"→ "}
            {end(reading.target)}
          </>
        )}
        {reading.form === "target" && (
          <>
            {end(reading.other)} {"→ "}
            {reading.label}
          </>
        )}
        {(reading.form === "source" || reading.form === "targetInverse") && (
          <>
            {reading.label}
            {": "}
            {end(reading.other)}
          </>
        )}
      </span>
      {relation.categories.map((category) => (
        <Badge
          key={category}
          size="sm"
          variant="outline"
          color="gray"
          data-testid="relation-category"
        >
          {category}
        </Badge>
      ))}
      {relation.validity === "PAST" && (
        <Badge size="sm" variant="light" color="gray">
          {t("relations.row.marks.past")}
        </Badge>
      )}
      {relation.validity === "FUTURE" && (
        <Badge size="sm" variant="light" color="teal">
          {t("relations.row.marks.future")}
        </Badge>
      )}
      {relation.draft && (
        <Badge size="sm" variant="light" color="yellow">
          {t("relations.row.marks.draft")}
        </Badge>
      )}
    </Group>
  );
}
