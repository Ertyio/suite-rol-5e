// SPDX-License-Identifier: AGPL-3.0-or-later
import { MantineProvider } from "@mantine/core";
import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import type { ReactElement, ReactNode } from "react";
import { I18nextProvider } from "react-i18next";
import { beforeEach, describe, expect, it } from "vitest";
import { i18n } from "../app/i18n";
import { KindIcon } from "./KindIcon";
import { SheetGroup } from "./SheetGroup";

function renderUi(ui: ReactNode) {
  return render(
    <MantineProvider>
      <I18nextProvider i18n={i18n}>{ui}</I18nextProvider>
    </MantineProvider>,
  );
}

function items(count: number): ReactElement[] {
  return Array.from({ length: count }, (_, index) => (
    <span key={index}>{`Item ${index + 1}`}</span>
  ));
}

// The state of a group is kept per history entry in sessionStorage (spec 011 FR-015).
beforeEach(() => sessionStorage.clear());

describe("SheetGroup (spec 011 FR-001 to FR-004)", () => {
  it("keeps 'Ver todos' when the group is drawn again in the same entry (back and forward)", async () => {
    const user = userEvent.setup();
    const view = renderUi(
      <SheetGroup id="g" title="Contiene" kind="world" editable items={items(7)} />,
    );
    await user.click(screen.getByRole("button", { name: "Ver todos (7)" }));
    view.unmount();

    renderUi(<SheetGroup id="g" title="Contiene" kind="world" editable items={items(7)} />);
    expect(screen.getAllByText(/^Item /)).toHaveLength(7);
    expect(screen.getByRole("button", { name: "Ver menos" })).toBeInTheDocument();
  });

  it("shows every item of a group of five or fewer, without 'Ver todos'", () => {
    renderUi(<SheetGroup id="g" title="Contiene" kind="world" editable items={items(5)} />);
    expect(screen.getAllByText(/^Item /)).toHaveLength(5);
    expect(screen.queryByRole("button", { name: /Ver todos/ })).not.toBeInTheDocument();
  });

  it("cuts a group of six at five, in its order, with 'Ver todos (6)'", () => {
    renderUi(<SheetGroup id="g" title="Contiene" kind="world" editable items={items(6)} />);
    expect(screen.getAllByText(/^Item /).map((node) => node.textContent)).toEqual([
      "Item 1",
      "Item 2",
      "Item 3",
      "Item 4",
      "Item 5",
    ]);
    expect(screen.getByRole("button", { name: "Ver todos (6)" })).toBeInTheDocument();
  });

  it("shows 'Ver todos (7)' with the total, then every item and 'Ver menos', and cuts again", async () => {
    const user = userEvent.setup();
    renderUi(<SheetGroup id="g" title="Contiene" kind="world" editable items={items(7)} />);
    await user.click(screen.getByRole("button", { name: "Ver todos (7)" }));
    expect(screen.getAllByText(/^Item /)).toHaveLength(7);
    expect(screen.queryByRole("button", { name: "Ver todos (7)" })).not.toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Ver menos" }));
    expect(screen.getAllByText(/^Item /)).toHaveLength(5);
    expect(screen.getByRole("button", { name: "Ver todos (7)" })).toBeInTheDocument();
  });

  it("works with the keyboard only", async () => {
    const user = userEvent.setup();
    renderUi(<SheetGroup id="g" title="Contiene" kind="world" editable items={items(6)} />);
    await user.tab();
    // The icon is reachable first, then the button.
    await user.tab();
    expect(screen.getByRole("button", { name: "Ver todos (6)" })).toHaveFocus();
    await user.keyboard("{Enter}");
    expect(screen.getAllByText(/^Item /)).toHaveLength(6);
    expect(screen.getByRole("button", { name: "Ver menos" })).toBeInTheDocument();
  });

  it("does not cut an uncut group (the PC's tabs)", () => {
    renderUi(<SheetGroup id="g" title="PNJs" kind="world" editable uncut items={items(8)} />);
    expect(screen.getAllByText(/^Item /)).toHaveLength(8);
    expect(screen.queryByRole("button", { name: /Ver todos/ })).not.toBeInTheDocument();
  });

  it("does not show a read-only group without items", () => {
    renderUi(
      <SheetGroup id="g" title="Mencionada en" kind="reference" editable={false} items={[]} />,
    );
    expect(screen.queryByRole("region", { name: "Mencionada en" })).not.toBeInTheDocument();
    expect(screen.queryByText("Mencionada en")).not.toBeInTheDocument();
  });

  it("shows an editable group without items as one line: title and add actions, no empty text", () => {
    renderUi(
      <SheetGroup
        id="g"
        title="Contiene"
        kind="world"
        editable
        items={[]}
        actions={<button type="button">Crear aquí</button>}
      />,
    );
    const group = screen.getByRole("region", { name: "Contiene" });
    expect(within(group).getByRole("heading", { name: "Contiene" })).toBeInTheDocument();
    expect(within(group).getByRole("button", { name: "Crear aquí" })).toBeInTheDocument();
    expect(within(group).queryByRole("list")).not.toBeInTheDocument();
    expect(group.textContent).toBe("Contiene" + "Crear aquí");
  });

  it("puts the icon of its kind beside the title, with its name", () => {
    renderUi(<SheetGroup id="g" title="Información" kind="reference" editable items={[]} />);
    const group = screen.getByRole("region", { name: "Información" });
    expect(within(group).getByRole("button", { name: "Referencia" })).toBeInTheDocument();
  });

  it("hides the icon and the title when the PC's tab names the group", () => {
    renderUi(
      <SheetGroup
        id="g"
        title="Información"
        kind="reference"
        editable
        showTitle={false}
        items={[]}
      />,
    );
    expect(screen.queryByRole("heading")).not.toBeInTheDocument();
    expect(screen.queryByTestId("kind-icon")).not.toBeInTheDocument();
  });
});

describe("KindIcon (spec 011 FR-002)", () => {
  it.each([
    ["world", "Relación del mundo"],
    ["free", "Relación libre"],
    ["reference", "Referencia"],
  ] as const)("names the kind %s as '%s'", (kind, name) => {
    renderUi(<KindIcon kind={kind} />);
    expect(screen.getByRole("button", { name })).toBeInTheDocument();
  });

  it("shows the name as a tooltip on hover and on focus", async () => {
    const user = userEvent.setup();
    renderUi(<KindIcon kind="free" />);
    await user.hover(screen.getByRole("button", { name: "Relación libre" }));
    expect(await screen.findByRole("tooltip")).toHaveTextContent("Relación libre");
    await user.unhover(screen.getByRole("button", { name: "Relación libre" }));
    await user.tab();
    expect(screen.getByRole("button", { name: "Relación libre" })).toHaveFocus();
  });

  it("is a plain image inside a tab label", () => {
    renderUi(<KindIcon kind="world" focusable={false} />);
    expect(screen.getByRole("img", { name: "Relación del mundo" })).toBeInTheDocument();
  });
});
