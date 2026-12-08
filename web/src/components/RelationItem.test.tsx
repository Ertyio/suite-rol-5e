// SPDX-License-Identifier: AGPL-3.0-or-later
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { MantineProvider } from "@mantine/core";
import type { ReactNode } from "react";
import { I18nextProvider } from "react-i18next";
import { i18n } from "../app/i18n";
import { RelationItem } from "./RelationItem";

function renderItem(ui: ReactNode) {
  render(
    <MantineProvider>
      <I18nextProvider i18n={i18n}>{ui}</I18nextProvider>
    </MantineProvider>,
  );
}

beforeEach(() => sessionStorage.clear());

describe("RelationItem", () => {
  it("stays unfolded when drawn again in the same entry, and each stateId is its own row", async () => {
    const user = userEvent.setup();
    const item = (stateId: string) => (
      <ul>
        <RelationItem name="Elira" stateId={stateId} header={<span>Elira Desconfía</span>}>
          <p>Le debe dinero</p>
        </RelationItem>
      </ul>
    );
    const view = render(
      <MantineProvider>
        <I18nextProvider i18n={i18n}>{item("a")}</I18nextProvider>
      </MantineProvider>,
    );
    await user.click(screen.getByRole("button", { name: /Elira Desconfía/ }));
    view.unmount();

    const utils = render(
      <MantineProvider>
        <I18nextProvider i18n={i18n}>{item("a")}</I18nextProvider>
      </MantineProvider>,
    );
    expect(screen.getByText("Le debe dinero")).toBeVisible();
    utils.unmount();
    renderItem(item("b"));
    expect(screen.queryByText("Le debe dinero")).not.toBeInTheDocument();
  });

  it("is folded by default, unfolds with the keyboard and never hides its header", async () => {
    const user = userEvent.setup();
    renderItem(
      <ul>
        <RelationItem name="Elira" stateId="elira" header={<span>Elira Desconfía</span>}>
          <p>Le debe dinero</p>
        </RelationItem>
      </ul>,
    );

    const toggle = screen.getByRole("button", { name: /Elira Desconfía/ });
    expect(toggle).toHaveAttribute("aria-expanded", "false");
    expect(screen.queryByText("Le debe dinero")).not.toBeInTheDocument();

    toggle.focus();
    await user.keyboard("{Enter}");
    expect(toggle).toHaveAttribute("aria-expanded", "true");
    expect(screen.getByText("Le debe dinero")).toBeVisible();

    await user.keyboard("{Enter}");
    expect(screen.queryByText("Le debe dinero")).not.toBeInTheDocument();
  });

  it("starts unfolded on request and toggles the star and the removal from the header", async () => {
    const user = userEvent.setup();
    const onToggleStar = vi.fn();
    const onRemove = vi.fn();
    renderItem(
      <ul>
        <RelationItem
          name="Elira"
          stateId="elira"
          header={<span>Elira</span>}
          defaultOpen
          starred
          onToggleStar={onToggleStar}
          onRemove={onRemove}
        >
          <p>Cuerpo</p>
        </RelationItem>
      </ul>,
    );

    expect(screen.getByText("Cuerpo")).toBeVisible();
    const star = screen.getByRole("button", {
      name: "Quitar el destacado de la relación con Elira",
    });
    expect(star).toHaveAttribute("aria-pressed", "true");
    await user.click(star);
    expect(onToggleStar).toHaveBeenCalledOnce();
    await user.click(screen.getByRole("button", { name: "Quitar Elira" }));
    expect(onRemove).toHaveBeenCalledOnce();
  });
});
