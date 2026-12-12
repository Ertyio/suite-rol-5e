// SPDX-License-Identifier: AGPL-3.0-or-later
import { NavLink } from "@mantine/core";
import type { components } from "../../api/schema";
import { refLabel } from "../../components/EntitySelect";

type Node = components["schemas"]["LocationNodeDto"];

/** The path of every location of the tree, from its root down to itself: "La Costa Rota › Puerto Gris" (FR-022). */
export function locationPaths(nodes: Node[], above: string[] = []): Map<string, string> {
  const paths = new Map<string, string>();
  for (const node of nodes) {
    const chain = [...above, refLabel(node)];
    paths.set(node.id, chain.join(" › "));
    for (const [id, path] of locationPaths(node.children, chain)) paths.set(id, path);
  }
  return paths;
}

interface Props {
  /** The matching locations, already alphabetical. */
  nodes: Node[];
  /** Path of each location, read from the unfiltered tree. */
  paths: Map<string, string>;
  selectedId?: string;
  onOpen: (id: string) => void;
}

/** The locations that pass a filter as a flat list, each with its path (FR-022). */
export function LocationFlatList({ nodes, paths, selectedId, onOpen }: Props) {
  return (
    <ul style={{ listStyle: "none", margin: 0, padding: 0 }} data-testid="location-filtered-list">
      {nodes.map((node) => (
        <li key={node.id}>
          <NavLink
            component="button"
            type="button"
            label={refLabel(node)}
            description={paths.get(node.id) ?? refLabel(node)}
            active={node.id === selectedId}
            aria-current={node.id === selectedId ? "page" : undefined}
            onClick={() => onOpen(node.id)}
          />
        </li>
      ))}
    </ul>
  );
}
