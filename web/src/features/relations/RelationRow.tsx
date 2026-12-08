// SPDX-License-Identifier: AGPL-3.0-or-later
import { ActionIcon, Box, Button, Group, Text } from "@mantine/core";
import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { refLabel } from "../../components/EntitySelect";
import { RichTextEditor } from "../../components/RichTextEditor";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";
import { ReadingView, RelationHeader } from "./RelationHeader";
import { readRelation, readingText, type Reading, type Relation } from "./relationText";
import { TypedChip } from "./TypedChip";
import type { SectionRow } from "./typedKinds";
import { typedReading } from "./typedReading";

interface Props {
  campaignId: string;
  row: SectionRow;
  fromId?: string;
  /** "Editar": the free relation of the row, or the ends of a row with only typed links. */
  onEdit: (target: { relation?: Relation; row: SectionRow }) => void;
  /** "×": the free relation, or the typed links of a row without one (spec 010 FR-008). */
  onRemove: (target: { relation?: Relation; row: SectionRow; reading: Reading }) => void;
}

/**
 * A row of the "Relaciones" section (spec 009 FR-007, FR-013; spec 010 FR-002, FR-003): a header with the fold
 * toggle, the star and the relation, and a body with the inverse label, the description and the buttons. A row
 * with no free relation holds typed links only: no star, validity or draft mark. Everything is a button or a link,
 * so the keyboard reaches it (NFR-005).
 */
export function RelationRow({ campaignId, row, fromId, onEdit, onRemove }: Props) {
  const { t } = useTranslation();
  const [open, setOpen] = useState(false);
  const [starred, setStarred] = useState<boolean | null>(null);
  const [failed, setFailed] = useState(false);
  const bodyId = useId();
  const invalidate = useInvalidateWorld();
  const patch = $api.useMutation("patch", "/api/campaigns/{campaignId}/relations/{relationId}");
  // The generated client names the non-null free relation `FreeRelationDto2`.
  const relation = (row.relation ?? null) as Relation | null;
  const first = row.typed[0];
  const reading: Reading | null = relation
    ? readRelation(relation, fromId)
    : first
      ? typedReading(t, first, fromId)
      : null;
  const title = reading ? readingText(reading) : "";
  const highlighted = starred ?? relation?.highlighted ?? false;

  async function toggleStar() {
    if (!relation) return;
    const next = !highlighted;
    setStarred(next);
    setFailed(false);
    try {
      await patch.mutateAsync({
        params: { path: { campaignId, relationId: relation.id } },
        body: { highlighted: next } as never,
      });
      await invalidate();
    } catch {
      setFailed(true);
    }
    setStarred(null);
  }

  return (
    <Box
      component="li"
      p="xs"
      style={{ border: "1px solid var(--mantine-color-gray-3)", borderRadius: 4 }}
      data-testid="relation-row"
      data-title={title}
      data-highlighted={highlighted}
      data-typed-only={relation ? undefined : "true"}
    >
      <Group gap="xs" wrap="nowrap" align="flex-start">
        <ActionIcon
          variant="subtle"
          color="gray"
          aria-expanded={open}
          aria-controls={bodyId}
          aria-label={t(open ? "relations.row.fold" : "relations.row.unfold", { title })}
          onClick={() => setOpen((value) => !value)}
        >
          <span aria-hidden="true">{open ? "▾" : "▸"}</span>
        </ActionIcon>
        {relation && (
          <ActionIcon
            variant={highlighted ? "filled" : "subtle"}
            color="yellow"
            aria-pressed={highlighted}
            aria-label={t(highlighted ? "relations.row.unstar" : "relations.row.star", { title })}
            onClick={() => void toggleStar()}
          >
            {highlighted ? "★" : "☆"}
          </ActionIcon>
        )}
        <div style={{ flex: 1, minWidth: 0 }}>
          {relation ? (
            <RelationHeader
              campaignId={campaignId}
              relation={relation}
              fromId={fromId}
              typed={row.typed}
            />
          ) : (
            reading && (
              <Group gap="xs" wrap="wrap" component="span">
                <ReadingView campaignId={campaignId} reading={reading} />
                {row.typed.map((link) => (
                  <TypedChip key={link.key} link={link} fromId={reading.first.id} />
                ))}
              </Group>
            )
          )}
          {failed && (
            <Text size="sm" c="red" role="alert">
              {t("relations.row.starError")}
            </Text>
          )}
        </div>
      </Group>
      <div id={bodyId} hidden={!open}>
        {open && (
          <Box mt="xs" pl="xl">
            {relation?.inverseLabel && (
              <Text size="sm">
                {t("relations.row.fromInverse", {
                  name: refLabel(relation.target),
                  label: relation.inverseLabel,
                })}
              </Text>
            )}
            {relation?.description && (
              <RichTextEditor
                ariaLabel={t("relations.dialog.description")}
                value={relation.description}
                onChange={() => undefined}
                readOnly
              />
            )}
            {row.typed.map(
              (link) =>
                link.note && (
                  <Text size="sm" key={link.key} data-testid="typed-note">
                    {link.note}
                  </Text>
                ),
            )}
            <Group gap="xs" mt="xs">
              <Button
                size="xs"
                variant="default"
                onClick={() => onEdit({ relation: relation ?? undefined, row })}
              >
                {t("relations.row.edit")}
              </Button>
              <Button
                size="xs"
                variant="default"
                color="red"
                title={t(relation ? "relations.row.removeTitle" : "relations.row.removeTypedTitle")}
                onClick={() =>
                  reading && onRemove({ relation: relation ?? undefined, row, reading })
                }
              >
                {t("relations.row.remove")}
              </Button>
            </Group>
          </Box>
        )}
      </div>
    </Box>
  );
}
