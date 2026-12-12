// SPDX-License-Identifier: AGPL-3.0-or-later
import { Badge, Group, Paper, Text } from "@mantine/core";
import { forwardRef, useEffect, useImperativeHandle, useState } from "react";
import { useTranslation } from "react-i18next";
import { entityTypes } from "../entityTypes";
import { isEntityType } from "../entityTypes/orders";
import { InformationMarks } from "./InformationMarks";

/** One entity offered by the `@` suggestion. */
export interface MentionItem {
  id: string;
  /** The API name of an entity type. */
  type: string;
  name: string;
  /** Set when the entity was found by this alias instead of by its name (spec 017 FR-006). */
  alias?: string | null;
  disambiguator?: string | null;
  draft: boolean;
  rumor: boolean;
}

export interface MentionListHandle {
  /** Handles a key of the editor while the list is open; true when the list used it. */
  onKeyDown: (event: KeyboardEvent) => boolean;
}

interface Props {
  items: MentionItem[];
  loading: boolean;
  /** What follows the `@`; with nothing typed yet the list stays hidden. */
  query: string;
  command: (item: MentionItem) => void;
}

/**
 * The list of the `@` suggestion (FR-001, FR-002): type badge, name, disambiguator and marks of each entity, and
 * "Sin resultados" when nothing matches. It never takes focus: the editor keeps it and sends the keys here.
 */
export const MentionList = forwardRef<MentionListHandle, Props>(function MentionList(
  { items, loading, query, command },
  ref,
) {
  const { t } = useTranslation();
  const [selected, setSelected] = useState(0);
  const [seenItems, setSeenItems] = useState(items);
  if (seenItems !== items) {
    setSeenItems(items);
    setSelected(0);
  }
  const current = Math.min(selected, Math.max(items.length - 1, 0));

  useImperativeHandle(
    ref,
    () => ({
      onKeyDown: (event) => {
        if (items.length === 0) return false;
        if (event.key === "ArrowDown") {
          setSelected((current + 1) % items.length);
          return true;
        }
        if (event.key === "ArrowUp") {
          setSelected((current - 1 + items.length) % items.length);
          return true;
        }
        if (event.key === "Enter" || event.key === "Tab") {
          const item = items[current];
          if (item) command(item);
          return true;
        }
        return false;
      },
    }),
    [items, current, command],
  );

  // The option under the cursor stays visible in a long list.
  useEffect(() => {
    document.getElementById(`mention-option-${current}`)?.scrollIntoView?.({ block: "nearest" });
  }, [current]);

  if (query === "") return null;
  return (
    <Paper
      shadow="md"
      withBorder
      p={4}
      // Above the modal windows (Mantine puts them at 200), since the list lives in the document body.
      style={{ zIndex: 10000, minWidth: 240, maxWidth: 420 }}
      onMouseDown={(event) => event.preventDefault()}
    >
      {items.length === 0 ? (
        <Text size="sm" c="dimmed" p={6} role="status">
          {loading ? t("mentions.suggestions.loading") : t("mentions.suggestions.empty")}
        </Text>
      ) : (
        <div role="listbox" aria-label={t("mentions.suggestions.label")}>
          {items.map((item, index) => (
            <button
              type="button"
              key={`${item.id}:${item.alias ?? ""}`}
              tabIndex={-1}
              id={`mention-option-${index}`}
              role="option"
              aria-selected={index === current}
              onClick={() => command(item)}
              style={{
                display: "block",
                width: "100%",
                border: 0,
                textAlign: "left",
                font: "inherit",
                color: "inherit",
                cursor: "pointer",
                padding: "4px 6px",
                borderRadius: 4,
                background: index === current ? "var(--mantine-color-blue-light)" : undefined,
              }}
            >
              <Group gap="xs" wrap="nowrap">
                <TypeBadge type={item.type} />
                <Text span size="sm" fw={500}>
                  {item.name}
                </Text>
                {item.disambiguator && (
                  <Text span size="sm" c="dimmed">
                    {`(${item.disambiguator})`}
                  </Text>
                )}
                {item.alias && (
                  <Text span size="sm" c="dimmed">
                    {t("richText.mentionAlias", { alias: item.alias })}
                  </Text>
                )}
                <InformationMarks draft={item.draft} rumor={item.rumor} />
              </Group>
            </button>
          ))}
        </div>
      )}
    </Paper>
  );
});

/** The type badge of a suggestion, with the colour and name of its registry entry. */
function TypeBadge({ type }: { type: string }) {
  const { t } = useTranslation();
  const entry = isEntityType(type) ? entityTypes[type] : undefined;
  return (
    <Badge size="xs" variant="light" color={entry?.color ?? "gray"}>
      {entry ? t(entry.labels.name) : type}
    </Badge>
  );
}
