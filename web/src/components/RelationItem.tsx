// SPDX-License-Identifier: AGPL-3.0-or-later
import { ActionIcon, Box, Group, UnstyledButton } from "@mantine/core";
import { useId, type ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { useEntryState } from "../app/useEntryState";

interface Props {
  /** Accessible name of the relation, for instance the name of the NPC. */
  name: string;
  /** Always visible part: who or what is related, and the value. */
  header: ReactNode;
  /** Shown only while unfolded. */
  children: ReactNode;
  /** Folded by default (FR-024); the "Destacadas" tab opens them (FR-025). */
  defaultOpen?: boolean;
  /** Present when the relation can be highlighted (a star in the header). */
  starred?: boolean;
  onToggleStar?: () => void;
  /** Present when the relation can be removed ("×"). */
  onRemove?: () => void;
  /** Extra controls beside the header, outside the toggle (for instance a row button). */
  actions?: ReactNode;
  testId?: string;
  /** Stable and unique within a page: keeps the row unfolded on back and forward (spec 011 FR-015). */
  stateId?: string;
}

/** A collapsible relation: a header with a star toggle (and "×"), and a body that unfolds (FR-024, FR-025). */
export function RelationItem({
  name,
  header,
  children,
  defaultOpen = false,
  starred,
  onToggleStar,
  onRemove,
  actions,
  testId = "relation-item",
  stateId = `${testId}:${name}`,
}: Props) {
  const { t } = useTranslation();
  const [open, setOpen] = useEntryState(`row:${stateId}`, defaultOpen);
  const bodyId = useId();
  return (
    <Box
      component="li"
      p="xs"
      style={{ border: "1px solid var(--mantine-color-gray-3)", borderRadius: 4 }}
      data-testid={testId}
    >
      <Group gap="xs" wrap="nowrap" justify="space-between">
        <UnstyledButton
          onClick={() => setOpen(!open)}
          aria-expanded={open}
          aria-controls={bodyId}
          style={{ flex: 1 }}
        >
          <Group gap="xs" wrap="wrap">
            <span aria-hidden="true">{open ? "▾" : "▸"}</span>
            {header}
          </Group>
        </UnstyledButton>
        {actions}
        {onToggleStar && (
          <ActionIcon
            variant={starred ? "filled" : "subtle"}
            color="yellow"
            aria-pressed={Boolean(starred)}
            aria-label={t(starred ? "relation.unstar" : "relation.star", { name })}
            onClick={onToggleStar}
          >
            {starred ? "★" : "☆"}
          </ActionIcon>
        )}
        {onRemove && (
          <ActionIcon
            variant="subtle"
            color="red"
            aria-label={t("relation.remove", { name })}
            onClick={onRemove}
          >
            {"×"}
          </ActionIcon>
        )}
      </Group>
      <div id={bodyId} role="region" aria-label={name} hidden={!open}>
        {open && (
          <Box mt="xs" pl="md">
            {children}
          </Box>
        )}
      </div>
    </Box>
  );
}
