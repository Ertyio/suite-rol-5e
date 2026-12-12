// SPDX-License-Identifier: AGPL-3.0-or-later
import { MantineProvider } from "@mantine/core";
import { act, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { createRef } from "react";
import { I18nextProvider } from "react-i18next";
import { describe, expect, it, vi } from "vitest";
import { i18n } from "../app/i18n";
import { MentionList, type MentionItem, type MentionListHandle } from "./MentionList";

const items: MentionItem[] = [
  {
    id: "1",
    type: "NPC",
    name: "Elira",
    disambiguator: "la contrabandista",
    draft: false,
    rumor: false,
  },
  { id: "2", type: "INFORMATION", name: "El faro vigilado", draft: true, rumor: true },
  { id: "3", type: "LOCATION", name: "Eldoria", draft: false, rumor: false },
];

function show(props: { items: MentionItem[]; loading?: boolean; query?: string }) {
  const command = vi.fn();
  const handle = createRef<MentionListHandle>();
  const view = render(
    <MantineProvider>
      <I18nextProvider i18n={i18n}>
        <MentionList
          ref={handle}
          items={props.items}
          loading={props.loading ?? false}
          query={props.query ?? "el"}
          command={command}
        />
      </I18nextProvider>
    </MantineProvider>,
  );
  const key = (name: string) => {
    let used = false;
    act(() => {
      used = handle.current!.onKeyDown(new KeyboardEvent("keydown", { key: name }));
    });
    return used;
  };
  return { command, key, view };
}

describe("MentionList", () => {
  it("shows the type badge, name, disambiguator and marks of each entity", () => {
    show({ items });
    const options = screen.getAllByRole("option");
    expect(options).toHaveLength(3);
    expect(options[0]).toHaveTextContent("PNJ");
    expect(options[0]).toHaveTextContent("Elira");
    expect(options[0]).toHaveTextContent("(la contrabandista)");
    expect(options[1]).toHaveTextContent("Información");
    expect(options[1]).toHaveTextContent("Borrador");
    expect(options[1]).toHaveTextContent("Rumor");
    expect(options[2]).toHaveTextContent("Ubicación");
  });

  it("reads '<name> · alias: <alias>' for an entity found by alias, keeping the distinguishing mark (spec 017 FR-006, FR-008)", () => {
    show({
      items: [
        {
          id: "9",
          type: "ORGANIZATION",
          name: "Gremio de Mercaderes",
          alias: "la Hermandad de la Sal",
          disambiguator: "del puerto",
          draft: false,
          rumor: false,
        },
        { id: "9", type: "ORGANIZATION", name: "Gremio de Mercaderes", draft: false, rumor: false },
      ],
    });
    const [byAlias, byName] = screen.getAllByRole("option");
    expect(byAlias).toHaveTextContent(
      "Gremio de Mercaderes(del puerto) · alias: la Hermandad de la Sal",
    );
    expect(byName).not.toHaveTextContent("alias");
  });

  it("says Sin resultados when nothing matches, and Buscando while it loads", () => {
    const empty = show({ items: [] });
    expect(screen.getByRole("status")).toHaveTextContent("Sin resultados");
    empty.view.unmount();
    show({ items: [], loading: true });
    expect(screen.getByRole("status")).toHaveTextContent("Buscando");
  });

  it("stays hidden until something is typed after the @", () => {
    show({ items, query: "" });
    expect(screen.queryByRole("option")).not.toBeInTheDocument();
    expect(screen.queryByRole("status")).not.toBeInTheDocument();
  });

  it("moves with the arrow keys, wraps around, and chooses with Enter", () => {
    const { command, key } = show({ items });
    expect(screen.getAllByRole("option")[0]).toHaveAttribute("aria-selected", "true");
    expect(key("ArrowDown")).toBe(true);
    expect(screen.getAllByRole("option")[1]).toHaveAttribute("aria-selected", "true");
    key("ArrowUp");
    key("ArrowUp");
    expect(screen.getAllByRole("option")[2]).toHaveAttribute("aria-selected", "true");
    expect(key("Enter")).toBe(true);
    expect(command).toHaveBeenCalledWith(items[2]);
  });

  it("chooses with a click and leaves other keys, Escape included, to the editor", async () => {
    const { command, key } = show({ items });
    await userEvent.setup().click(screen.getByRole("option", { name: /El faro vigilado/ }));
    expect(command).toHaveBeenCalledWith(items[1]);
    expect(key("Escape")).toBe(false);
    expect(key("a")).toBe(false);
  });

  it("uses no key when there is nothing to choose", () => {
    const { command, key } = show({ items: [] });
    expect(key("Enter")).toBe(false);
    expect(key("ArrowDown")).toBe(false);
    expect(command).not.toHaveBeenCalled();
  });
});
