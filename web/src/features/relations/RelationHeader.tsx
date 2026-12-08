// SPDX-License-Identifier: AGPL-3.0-or-later
import { Badge, Group } from "@mantine/core";
import { useTranslation } from "react-i18next";
import { EntityLink } from "./EntityLink";
import { readRelation, type Reading, type Relation, type RelationEnd } from "./relationText";
import { TypedChip } from "./TypedChip";
import type { TypedLink } from "./typedKinds";

interface Props {
  campaignId: string;
  relation: Relation;
  /** The entity the list is filtered by: the line starts with it (spec 010 "Line of a row"). */
  fromId?: string;
  /** Names as links to their sheets; plain in the deletion confirmation. */
  links?: boolean;
  /** The typed links of the pair, as chips before the categories (spec 010 FR-002). */
  typed?: TypedLink[];
}

/** A reading as a row shows it: always the whole line, both ends as links (spec 010 "Line of a row"). */
export function ReadingView({
  campaignId,
  reading,
  links = true,
}: {
  campaignId: string;
  reading: Reading;
  links?: boolean;
}) {
  const end = (entity: RelationEnd) => (
    <EntityLink campaignId={campaignId} entity={entity} link={links} />
  );
  return (
    <span>
      {end(reading.first)} {"— "}
      {reading.label} {"→ "}
      {end(reading.second)}
    </span>
  );
}

/** The relation as in a row's header: its reading, typed chips, category chips and marks (spec 009 FR-007). */
export function RelationHeader({ campaignId, relation, fromId, links = true, typed = [] }: Props) {
  const { t } = useTranslation();
  const reading = readRelation(relation, fromId);
  return (
    <Group gap="xs" wrap="wrap" component="span">
      <ReadingView campaignId={campaignId} reading={reading} links={links} />
      {typed.map((link) => (
        <TypedChip key={link.key} link={link} fromId={reading.first.id} />
      ))}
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
