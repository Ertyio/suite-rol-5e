// SPDX-License-Identifier: AGPL-3.0-or-later
import { MantineProvider } from "@mantine/core";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { I18nextProvider } from "react-i18next";
import { i18n } from "../app/i18n";
import { SecretPart } from "./SecretPart";

function renderSecret() {
  render(
    <MantineProvider>
      <I18nextProvider i18n={i18n}>
        <SecretPart>
          <p>Es la espía</p>
        </SecretPart>
      </I18nextProvider>
    </MantineProvider>,
  );
}

describe("SecretPart", () => {
  it("starts folded, with a lock and without saying who knows it", () => {
    renderSecret();
    const toggle = screen.getByRole("button", { name: /Parte secreta/ });
    expect(toggle).toHaveAttribute("aria-expanded", "false");
    expect(screen.getByTestId("lock-icon")).toBeInTheDocument();
    expect(screen.queryByText("Es la espía")).not.toBeInTheDocument();
    expect(screen.getByTestId("secret-part")).not.toHaveTextContent(/conoce|Solo el DM/i);
  });

  it("unfolds and folds again with the keyboard", async () => {
    const user = userEvent.setup();
    renderSecret();
    await user.tab();
    await user.keyboard("{Enter}");
    expect(screen.getByText("Es la espía")).toBeInTheDocument();
    await user.keyboard("{Enter}");
    expect(screen.queryByText("Es la espía")).not.toBeInTheDocument();
  });
});
