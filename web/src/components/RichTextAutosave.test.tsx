// SPDX-License-Identifier: AGPL-3.0-or-later
/* eslint-disable testing-library/no-node-access -- the editor's content is a ProseMirror document: the tests check the elements it renders (strong, br, a, script...) and have no role for them */
import { MantineProvider } from "@mantine/core";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { I18nextProvider } from "react-i18next";
import { beforeAll, describe, expect, it, vi } from "vitest";
import { i18n } from "../app/i18n";
import { RichTextEditor } from "./RichTextEditor";
import { selectAllText, stubEditorLayout } from "./richTextTestUtils";
import { useAutosaveField, useSaveQueue } from "./useAutosaveField";

function Sheet({
  saved,
  save,
}: {
  saved: string;
  save: (value: string) => Promise<string | null>;
}) {
  const queue = useSaveQueue();
  const field = useAutosaveField({ saved, save, queue, multiline: true });
  return (
    <>
      <RichTextEditor label="Descripción" {...field.editorProps} />
      <button type="button">Otro campo</button>
    </>
  );
}

function renderSheet(props: Parameters<typeof Sheet>[0]) {
  return render(
    <MantineProvider>
      <I18nextProvider i18n={i18n}>
        <Sheet {...props} />
      </I18nextProvider>
    </MantineProvider>,
  );
}

beforeAll(stubEditorLayout);

const area = () => screen.getByRole("textbox", { name: "Descripción" });

describe("RichTextEditor with autosave", () => {
  it("never saves on open or on leaving without a change", async () => {
    const save = vi.fn(async (value: string) => value);
    renderSheet({ saved: "Una línea.\nOtra línea.", save });
    await waitFor(() => expect(area()).toHaveTextContent("Otra línea."));
    area().focus();
    screen.getByRole("button", { name: "Otro campo" }).focus();
    await new Promise((resolve) => setTimeout(resolve, 50));
    expect(save).not.toHaveBeenCalled();
  });

  it("saves the Markdown on blur and adopts what the server kept", async () => {
    const save = vi.fn(async (value: string) => value);
    renderSheet({ saved: "Contrabandista", save });
    await waitFor(() => expect(area()).toHaveTextContent("Contrabandista"));
    selectAllText(area());
    await userEvent.click(screen.getByRole("button", { name: "Negrita" }));
    screen.getByRole("button", { name: "Otro campo" }).focus();
    await waitFor(() => expect(save).toHaveBeenCalledWith("**Contrabandista**"));
    await waitFor(() => expect(area().querySelector("strong")).toHaveTextContent("Contrabandista"));
  });

  it("restores the saved text on Escape without saving", async () => {
    const save = vi.fn(async (value: string) => value);
    renderSheet({ saved: "Contrabandista", save });
    await waitFor(() => expect(area()).toHaveTextContent("Contrabandista"));
    selectAllText(area());
    await userEvent.click(screen.getByRole("button", { name: "Negrita" }));
    await waitFor(() => expect(area().querySelector("strong")).not.toBeNull());
    fireEvent.keyDown(area(), { key: "Escape" });
    await waitFor(() => expect(area().querySelector("strong")).toBeNull());
    expect(save).not.toHaveBeenCalled();
  });

  it("closing the sheet while a save is pending, then reopening it, shows the saved text and saves nothing", async () => {
    let finish: (value: string) => void = () => undefined;
    const save = vi.fn(
      (value: string) => new Promise<string | null>((resolve) => (finish = () => resolve(value))),
    );
    const view = renderSheet({ saved: "Contrabandista", save });
    await waitFor(() => expect(area()).toHaveTextContent("Contrabandista"));
    selectAllText(area());
    await userEvent.click(screen.getByRole("button", { name: "Negrita" }));
    screen.getByRole("button", { name: "Otro campo" }).focus();
    await waitFor(() => expect(save).toHaveBeenCalledTimes(1));
    view.unmount(); // closed while the save is pending
    finish("**Contrabandista**");

    // Reopened with the value read after the save, as the sheets do.
    const again = vi.fn(async (value: string) => value);
    renderSheet({ saved: "**Contrabandista**", save: again });
    await waitFor(() => expect(area().querySelector("strong")).toHaveTextContent("Contrabandista"));
    screen.getByRole("button", { name: "Otro campo" }).focus();
    await new Promise((resolve) => setTimeout(resolve, 50));
    expect(again).not.toHaveBeenCalled();
  });
});
