// SPDX-License-Identifier: AGPL-3.0-or-later
import { Button, Text } from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useRef, useState, type ReactElement } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../api/client";
import { EntityLink } from "../features/relations/EntityLink";
import { RelationDialog } from "../features/relations/RelationDialog";
import { readRelation, type Relation } from "../features/relations/relationText";
import { SheetGroup } from "./SheetGroup";

/**
 * The free relations of one entity, in the order of the section (spec 011 FR-005). The query is shared by the
 * group, the PC's tab counter and the PC's "Destacadas".
 */
export function useFreeRelations(campaignId: string, entityId: string) {
  const query = $api.useQuery("get", "/api/campaigns/{campaignId}/relations", {
    params: { path: { campaignId }, query: { entityId, kind: "FREE" } },
  });
  const relations = (query.data ?? []).flatMap((row) =>
    row.relation ? [row.relation as Relation] : [],
  );
  return { query, relations };
}

/**
 * One free relation read from `entityId` (spec 011 FR-005): "hermana de → Varo" from the source, "hermano de → Elira"
 * from the target with an inverse label, "Elira → hermana de" from the target without one; then the marks, and a
 * filled star before a highlighted one. Read-only: no categories, description, star button or typed chips.
 */
export function FreeRelationText({
  campaignId,
  entityId,
  relation,
}: {
  campaignId: string;
  entityId: string;
  relation: Relation;
}) {
  const { t } = useTranslation();
  const reading = readRelation(relation, entityId);
  const fromEntity = reading.first.id === entityId;
  const marks: string[] = [];
  if (relation.validity === "PAST") marks.push(t("relations.row.marks.past"));
  if (relation.validity === "FUTURE") marks.push(t("relations.row.marks.future"));
  if (relation.draft) marks.push(t("relations.row.marks.draft"));
  return (
    <span data-testid="free-relation" data-highlighted={relation.highlighted}>
      {relation.highlighted && (
        <>
          <span role="img" aria-label={t("groups.free.highlighted")}>
            {"★"}
          </span>{" "}
        </>
      )}
      {fromEntity ? (
        <>
          {reading.label} {"→ "}
          <EntityLink campaignId={campaignId} entity={reading.second} badge={false} portrait />
        </>
      ) : (
        <>
          <EntityLink campaignId={campaignId} entity={reading.first} badge={false} portrait />{" "}
          {"→ "}
          {reading.label}
        </>
      )}
      {marks.map((mark) => (
        <Text span c="dimmed" size="sm" key={mark}>
          {" · "}
          {mark}
        </Text>
      ))}
    </span>
  );
}

interface Props {
  campaignId: string;
  entityId: string;
  /** The PC's tab: the whole group, no title and no icon (the tab names it). */
  tab?: boolean;
}

/**
 * The group "Relaciones" of a sheet (spec 011 FR-005 to FR-007, spec 017 FR-027 to FR-029): the free relations of the
 * entity, read-only, with "Gestionar en Relaciones" below (it opens the section filtered by the entity). "Añadir
 * relación" is always there: it opens the dialog "Nueva relación" over the sheet, from this entity; the sheet stays
 * open and the focus comes back to the button when the dialog closes.
 */
export function FreeRelationsGroup({ campaignId, entityId, tab = false }: Props) {
  const { t } = useTranslation();
  const [adding, setAdding] = useState(false);
  const addButton = useRef<HTMLButtonElement>(null);
  const { query, relations } = useFreeRelations(campaignId, entityId);
  if (query.isPending) return null;
  const items: ReactElement[] = relations.map((relation) => (
    <FreeRelationText
      key={relation.id}
      campaignId={campaignId}
      entityId={entityId}
      relation={relation}
    />
  ));
  return (
    <>
      <SheetGroup
        id={`${entityId}:free`}
        title={t("groups.free.title")}
        kind="free"
        editable
        uncut={tab}
        showTitle={!tab}
        items={items}
        listTestId="free-relations"
        top={
          query.isError ? (
            <Text c="red" size="sm">
              {t("groups.free.error")}
            </Text>
          ) : undefined
        }
        actions={
          <Button
            ref={addButton}
            size="compact-xs"
            variant="subtle"
            onClick={() => setAdding(true)}
          >
            {t("groups.free.add")}
          </Button>
        }
        footer={
          items.length > 0 ? (
            <div>
              <Link
                to="/campaigns/$campaignId/relations"
                params={{ campaignId }}
                search={{ entity: entityId }}
              >
                {t("groups.free.manage")}
              </Link>
            </div>
          ) : undefined
        }
      />
      {adding && (
        <RelationDialog
          campaignId={campaignId}
          initialSourceId={entityId}
          onClose={() => {
            setAdding(false);
            window.setTimeout(() => addButton.current?.focus(), 0);
          }}
        />
      )}
    </>
  );
}
