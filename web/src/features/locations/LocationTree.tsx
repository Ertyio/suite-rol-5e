// SPDX-License-Identifier: AGPL-3.0-or-later
import { ActionIcon, Box, Text } from "@mantine/core";
import { useRef, useState, type DragEvent, type KeyboardEvent } from "react";
import { useTranslation } from "react-i18next";
import type { components } from "../../api/schema";
import { refLabel } from "../../components/LocationSelect";

type Node = components["schemas"]["LocationNodeDto"];

interface Flat {
  node: Node;
  parentId: string | null;
}

/** The nodes that are visible (every ancestor expanded), in screen order. */
function visibleNodes(
  nodes: Node[],
  expanded: Set<string>,
  parentId: string | null = null,
): Flat[] {
  return nodes.flatMap((node) => [
    { node, parentId },
    ...(expanded.has(node.id) ? visibleNodes(node.children, expanded, node.id) : []),
  ]);
}

/** Id of the parent of every node (`null` for the root). */
export function parentIndex(
  nodes: Node[],
  parentId: string | null = null,
): Map<string, string | null> {
  const index = new Map<string, string | null>();
  for (const node of nodes) {
    index.set(node.id, parentId);
    for (const [id, parent] of parentIndex(node.children, node.id)) index.set(id, parent);
  }
  return index;
}

interface Props {
  nodes: Node[];
  selectedId?: string;
  expanded: Set<string>;
  onToggle: (id: string) => void;
  onOpen: (id: string) => void;
  /** Drop of a location on another one, or on the root area (`parentId` null). */
  onMove: (id: string, parentId: string | null) => void;
}

/**
 * Location tree (FR-020): `role="tree"` with a single tab stop. Arrow keys move, `Right`/`Left` expand and
 * collapse (or go to the first child / the parent), `Home`/`End` jump, `Enter` opens the sheet. Locations are
 * dragged with the native drag and drop onto another location or onto the root area (FR-017).
 */
export function LocationTree({ nodes, selectedId, expanded, onToggle, onOpen, onMove }: Props) {
  const { t } = useTranslation();
  const items = useRef(new Map<string, HTMLElement>());
  const dragged = useRef<string | null>(null);
  const [focusedId, setFocusedId] = useState<string | null>(null);
  const [overId, setOverId] = useState<string | null>(null);

  const visible = visibleNodes(nodes, expanded);
  const tabStop =
    visible.find((entry) => entry.node.id === focusedId)?.node.id ??
    visible.find((entry) => entry.node.id === selectedId)?.node.id ??
    visible[0]?.node.id;

  function focusItem(id: string | undefined) {
    if (id) items.current.get(id)?.focus();
  }

  function onKeyDown(event: KeyboardEvent<HTMLElement>, entry: Flat) {
    // The event of a nested item also bubbles through its ancestors' items: only the focused one handles it.
    if (event.target !== event.currentTarget) return;
    const index = visible.indexOf(entry);
    const { node } = entry;
    const isExpanded = expanded.has(node.id);
    let handled = true;
    switch (event.key) {
      case "ArrowDown":
        focusItem(visible[index + 1]?.node.id);
        break;
      case "ArrowUp":
        focusItem(visible[index - 1]?.node.id);
        break;
      case "ArrowRight":
        if (node.children.length === 0) break;
        if (!isExpanded) onToggle(node.id);
        else focusItem(node.children[0]?.id);
        break;
      case "ArrowLeft":
        if (node.children.length > 0 && isExpanded) onToggle(node.id);
        else focusItem(entry.parentId ?? undefined);
        break;
      case "Home":
        focusItem(visible[0]?.node.id);
        break;
      case "End":
        focusItem(visible[visible.length - 1]?.node.id);
        break;
      case "Enter":
      case " ":
        onOpen(node.id);
        break;
      default:
        handled = false;
    }
    if (handled) event.preventDefault();
  }

  function onDragStart(event: DragEvent, id: string) {
    dragged.current = id;
    event.dataTransfer.effectAllowed = "move";
    event.dataTransfer.setData("text/plain", id);
  }

  function allowDrop(event: DragEvent, id: string) {
    if (dragged.current === null) return;
    event.preventDefault();
    event.stopPropagation();
    setOverId(id);
  }

  function drop(event: DragEvent, parentId: string | null) {
    event.preventDefault();
    event.stopPropagation();
    const id = dragged.current;
    dragged.current = null;
    setOverId(null);
    if (id !== null) onMove(id, parentId);
  }

  function renderNodes(list: Node[], level: number, parentId: string | null) {
    return list.map((node) => {
      const entry: Flat = visible.find((candidate) => candidate.node.id === node.id) ?? {
        node,
        parentId,
      };
      const hasChildren = node.children.length > 0;
      const isExpanded = expanded.has(node.id);
      const label = refLabel(node);
      return (
        <li
          key={node.id}
          role="treeitem"
          aria-label={label}
          aria-level={level}
          aria-expanded={hasChildren ? isExpanded : undefined}
          aria-selected={node.id === selectedId}
          aria-current={node.id === selectedId ? "page" : undefined}
          tabIndex={node.id === tabStop ? 0 : -1}
          data-testid={`location-node-${node.id}`}
          ref={(element) => {
            if (element) items.current.set(node.id, element);
            else items.current.delete(node.id);
          }}
          onFocus={(event) => {
            if (event.target === event.currentTarget) setFocusedId(node.id);
          }}
          onKeyDown={(event) => onKeyDown(event, entry)}
          style={{ listStyle: "none", outline: "none" }}
        >
          <div
            role="presentation"
            data-testid={`location-row-${node.id}`}
            draggable
            onDragStart={(event) => {
              event.stopPropagation();
              onDragStart(event, node.id);
            }}
            onDragEnd={() => {
              dragged.current = null;
              setOverId(null);
            }}
            onDragOver={(event) => allowDrop(event, node.id)}
            onDragLeave={() => setOverId((current) => (current === node.id ? null : current))}
            onDrop={(event) => drop(event, node.id)}
            onClick={() => onOpen(node.id)}
            style={{
              display: "flex",
              alignItems: "center",
              gap: 4,
              paddingLeft: (level - 1) * 16,
              cursor: "pointer",
              borderRadius: 4,
              background:
                overId === node.id
                  ? "var(--mantine-color-blue-light)"
                  : node.id === selectedId
                    ? "var(--mantine-color-gray-1)"
                    : undefined,
            }}
          >
            {hasChildren ? (
              <ActionIcon
                variant="subtle"
                size="sm"
                color="gray"
                tabIndex={-1}
                aria-hidden="true"
                onClick={(event) => {
                  event.stopPropagation();
                  onToggle(node.id);
                }}
              >
                {isExpanded ? "▾" : "▸"}
              </ActionIcon>
            ) : (
              <Box w={22} />
            )}
            <Text span size="sm" py={4}>
              {label}
            </Text>
          </div>
          {hasChildren && isExpanded && (
            <ul role="group" style={{ margin: 0, padding: 0 }}>
              {renderNodes(node.children, level + 1, node.id)}
            </ul>
          )}
        </li>
      );
    });
  }

  return (
    <>
      <ul
        role="tree"
        aria-label={t("locations.tree.label")}
        style={{ margin: 0, padding: 0 }}
        data-testid="location-tree"
      >
        {renderNodes(nodes, 1, null)}
      </ul>
      <div
        role="presentation"
        data-testid="location-root-drop"
        onDragOver={(event) => allowDrop(event, "root")}
        onDragLeave={() => setOverId((current) => (current === "root" ? null : current))}
        onDrop={(event) => drop(event, null)}
        style={{
          marginTop: 8,
          padding: 8,
          border: "1px dashed var(--mantine-color-gray-5)",
          borderRadius: 4,
          background: overId === "root" ? "var(--mantine-color-blue-light)" : undefined,
        }}
      >
        <Text size="xs" c="dimmed">
          {t("locations.tree.rootArea")}
        </Text>
      </div>
    </>
  );
}
