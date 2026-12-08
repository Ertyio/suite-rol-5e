// SPDX-License-Identifier: AGPL-3.0-or-later
import { Button, Group, Stack, Title } from "@mantine/core";
import type { ReactElement, ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { useEntryState } from "../app/useEntryState";
import { KindIcon, type GroupKind } from "./KindIcon";

/** A group shows its first items and "Ver todos (n)" over this many (spec 011 FR-003). */
export const GROUP_CUT = 5;

interface Props {
  /** Stable per sheet: keeps the state of the group (spec 011 plan 2.3). */
  id: string;
  title: string;
  kind: GroupKind;
  /** One element with a `key` per item, in the order it has; each is wrapped in a list item. */
  items: ReactElement[];
  /** The add actions, beside the title. */
  actions?: ReactNode;
  /** An editable group without items is one line; a read-only one is not shown (FR-004). */
  editable: boolean;
  /** Beside the title on the same line (for instance a checkbox). */
  extra?: ReactNode;
  /** Between the title and the items: loading and error marks, messages, a selector being used. */
  top?: ReactNode;
  /** Below the items, for instance "Gestionar en Relaciones". */
  footer?: ReactNode;
  /** Shows every item without the cut (the PC's tabs). */
  uncut?: boolean;
  /** Hides the title and the icon (the PC's tab names its group). */
  showTitle?: boolean;
  /** Hides the icon only (the PC's tab label carries it). */
  icon?: boolean;
  /** Test id of the list of items. */
  listTestId?: string;
  /** Test id of the section. */
  testId?: string;
}

/**
 * The group of related items of a sheet (spec 011 FR-001 to FR-004): the title with the icon of its kind, the cut to
 * 5 items with "Ver todos (n)" / "Ver menos", and the rule for a group without items. It is a section labelled by
 * its title.
 */
export function SheetGroup({
  id,
  title,
  kind,
  items,
  actions,
  editable,
  extra,
  top,
  footer,
  uncut = false,
  showTitle = true,
  icon = true,
  listTestId,
  testId,
}: Props) {
  const { t } = useTranslation();
  // Per history entry: back and forward find the group as it was left; a link opens it cut (FR-015).
  const [showAll, setShowAll] = useEntryState(`group:${id}`, false);
  if (!editable && items.length === 0 && !top) return null;
  const cut = !uncut && items.length > GROUP_CUT;
  const shown = cut && !showAll ? items.slice(0, GROUP_CUT) : items;
  return (
    <Stack gap="xs" component="section" aria-label={title} data-group={id} data-testid={testId}>
      <Group justify="space-between" gap="xs">
        <Group gap="xs" align="center">
          {showTitle && (
            <>
              <Title order={3} size="h5">
                {title}
              </Title>
              {icon && <KindIcon kind={kind} />}
            </>
          )}
          {extra}
        </Group>
        {actions && <Group gap="xs">{actions}</Group>}
      </Group>
      {top}
      {shown.length > 0 && (
        <Stack
          component="ul"
          gap={4}
          style={{ listStyle: "none", margin: 0, padding: 0 }}
          data-testid={listTestId}
        >
          {shown.map((item) => (
            <li key={item.key}>{item}</li>
          ))}
        </Stack>
      )}
      {cut && (
        <div>
          <Button size="compact-xs" variant="subtle" onClick={() => setShowAll(!showAll)}>
            {showAll ? t("groups.showLess") : t("groups.showAll", { count: items.length })}
          </Button>
        </div>
      )}
      {footer}
    </Stack>
  );
}
