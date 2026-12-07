// SPDX-License-Identifier: AGPL-3.0-or-later
import { ActionIcon, Box, Button, Group, Text } from "@mantine/core";
import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { refLabel } from "../../components/EntitySelect";
import { RichTextEditor } from "../../components/RichTextEditor";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";
import { RelationHeader } from "./RelationHeader";
import { readRelation, readingText, type Relation } from "./relationText";

interface Props {
  campaignId: string;
  relation: Relation;
  fromId?: string;
  onEdit: () => void;
  onRemove: () => void;
}

/**
 * A row of the "Relaciones" section (spec 009 FR-007, FR-013): a header with the fold toggle, the star and the
 * relation, and a body with the inverse label, the description, "Editar" and "×". Everything is a button or a
 * link, so the keyboard reaches it (NFR-006).
 */
export function RelationRow({ campaignId, relation, fromId, onEdit, onRemove }: Props) {
  const { t } = useTranslation();
  const [open, setOpen] = useState(false);
  const [starred, setStarred] = useState<boolean | null>(null);
  const [failed, setFailed] = useState(false);
  const bodyId = useId();
  const invalidate = useInvalidateWorld();
  const patch = $api.useMutation("patch", "/api/campaigns/{campaignId}/relations/{relationId}");
  const title = readingText(readRelation(relation, fromId));
  const highlighted = starred ?? relation.highlighted;

  async function toggleStar() {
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
        <ActionIcon
          variant={highlighted ? "filled" : "subtle"}
          color="yellow"
          aria-pressed={highlighted}
          aria-label={t(highlighted ? "relations.row.unstar" : "relations.row.star", { title })}
          onClick={() => void toggleStar()}
        >
          {highlighted ? "★" : "☆"}
        </ActionIcon>
        <div style={{ flex: 1, minWidth: 0 }}>
          <RelationHeader campaignId={campaignId} relation={relation} fromId={fromId} />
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
            {relation.inverseLabel && (
              <Text size="sm">
                {t("relations.row.fromInverse", {
                  name: refLabel(relation.target),
                  label: relation.inverseLabel,
                })}
              </Text>
            )}
            {relation.description && (
              <RichTextEditor
                ariaLabel={t("relations.dialog.description")}
                value={relation.description}
                onChange={() => undefined}
                readOnly
              />
            )}
            <Group gap="xs" mt="xs">
              <Button size="xs" variant="default" onClick={onEdit}>
                {t("relations.row.edit")}
              </Button>
              <Button
                size="xs"
                variant="default"
                color="red"
                title={t("relations.row.removeTitle")}
                onClick={onRemove}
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
