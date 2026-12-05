// SPDX-License-Identifier: AGPL-3.0-or-later
/* eslint-disable testing-library/no-node-access -- the editor's content is a ProseMirror document: the tests check the elements it renders (strong, br, a, script...) and have no role for them */
import { MantineProvider } from "@mantine/core";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { useState } from "react";
import { I18nextProvider } from "react-i18next";
import { beforeAll, describe, expect, it, vi } from "vitest";
import { i18n } from "../app/i18n";
import { RichTextEditor } from "./RichTextEditor";
import { toStoredMarkdown } from "./richTextExtensions";
import { selectAllText, stubEditorLayout } from "./richTextTestUtils";

function Harness({
  initial,
  onChange,
  onBlur,
}: {
  initial: string;
  onChange?: (value: string) => void;
  onBlur?: () => void;
}) {
  const [value, setValue] = useState(initial);
  return (
    <>
      <RichTextEditor
        label="Descripción"
        value={value}
        onChange={(next) => {
          setValue(next);
          onChange?.(next);
        }}
        onBlur={onBlur}
        onEscape={() => setValue(initial)}
      />
      <button type="button" onClick={() => setValue("Texto nuevo")}>
        Cambiar desde fuera
      </button>
    </>
  );
}

function renderEditor(props: Parameters<typeof Harness>[0]) {
  return render(
    <MantineProvider>
      <I18nextProvider i18n={i18n}>
        <Harness {...props} />
      </I18nextProvider>
    </MantineProvider>,
  );
}

beforeAll(stubEditorLayout);

const area = () => screen.getByRole("textbox", { name: "Descripción" });

describe("RichTextEditor", () => {
  it("shows single line breaks of an existing text and never saves on open", async () => {
    const onChange = vi.fn();
    const text =
      "Contrabandista de Puerto Gris.\nDebe dinero al Gremio.\nDesconfía de los extraños.";
    renderEditor({ initial: text, onChange });
    await waitFor(() => expect(area()).toHaveTextContent("Debe dinero al Gremio."));
    expect(area().querySelectorAll("br")).toHaveLength(2);
    expect(area().querySelectorAll("p")).toHaveLength(1);
    await userEvent.click(area());
    await userEvent.tab();
    expect(onChange).not.toHaveBeenCalled();
  });

  it("shows headings, lists, emphasis and links of a Markdown text", async () => {
    renderEditor({
      initial:
        "## Faro\n\n- Cuatro pisos\n- Linterna\n\n1. Uno\n\n**fuerte** *suave* [gremio](https://example.org/g)",
    });
    await waitFor(() =>
      expect(screen.getByRole("heading", { level: 2, name: "Faro" })).toBeVisible(),
    );
    expect(screen.getAllByRole("listitem")).toHaveLength(3);
    expect(area().querySelector("strong")).toHaveTextContent("fuerte");
    expect(area().querySelector("em")).toHaveTextContent("suave");
    const link = area().querySelector("a");
    expect(link).toHaveAttribute("href", "https://example.org/g");
    expect(link).toHaveAttribute("target", "_blank");
    expect(link).toHaveAttribute("rel", expect.stringContaining("noopener"));
  });

  it("shows raw HTML as text and creates no element from it", async () => {
    renderEditor({
      initial: "Cuidado con <script>alert('x')</script> y <img src=x onerror=alert(1)>",
    });
    await waitFor(() => expect(area()).toHaveTextContent("<script>alert('x')</script>"));
    expect(area()).toHaveTextContent("<img src=x onerror=alert(1)>");
    expect(area().querySelector("script, img")).toBeNull();
  });

  it("shows HTML blocks as text too", async () => {
    renderEditor({ initial: "<div onclick=alert(1)>hola</div>" });
    await waitFor(() => expect(area()).toHaveTextContent("<div onclick=alert(1)>hola</div>"));
    expect(area().querySelector("div")).toBeNull();
  });

  it.each(["javascript:alert(1)", "data:text/html,x", "ftp://example.org", "/relativo"])(
    "does not render a %s link as a link",
    async (href) => {
      renderEditor({ initial: `Mira [esto](${href}) ya` });
      await waitFor(() => expect(area()).toHaveTextContent("Mira esto ya"));
      expect(area().querySelector("a")).toBeNull();
    },
  );

  it("keeps http, https and mailto links", async () => {
    renderEditor({ initial: "[a](http://x.org) [b](https://x.org) [c](mailto:a@b.org)" });
    await waitFor(() => expect(area().querySelectorAll("a")).toHaveLength(3));
  });

  it("offers a toolbar of buttons reachable with the keyboard", async () => {
    renderEditor({ initial: "" });
    for (const name of [
      "Título",
      "Subtítulo",
      "Negrita",
      "Cursiva",
      "Lista con viñetas",
      "Lista numerada",
      "Enlace",
    ]) {
      expect(screen.getByRole("button", { name })).toBeInTheDocument();
    }
    const bold = screen.getByRole("button", { name: "Negrita" });
    bold.focus();
    expect(bold).toHaveFocus();
    await userEvent.keyboard("{Tab}");
    expect(screen.getByRole("button", { name: "Cursiva" })).toHaveFocus();
  });

  it("does not report a blur while the focus moves to the toolbar", async () => {
    const onBlur = vi.fn();
    renderEditor({ initial: "hola", onBlur });
    await userEvent.click(area());
    screen.getByRole("button", { name: "Negrita" }).focus();
    expect(onBlur).not.toHaveBeenCalled();
    screen.getByRole("button", { name: "Cambiar desde fuera" }).focus();
    expect(onBlur).toHaveBeenCalledTimes(1);
  });

  it("bolds the selection with the toolbar and with the shortcut", async () => {
    const onChange = vi.fn();
    renderEditor({ initial: "Contrabandista", onChange });
    await waitFor(() => expect(area()).toHaveTextContent("Contrabandista"));
    selectAllText(area());
    await userEvent.click(screen.getByRole("button", { name: "Negrita" }));
    await waitFor(() => expect(onChange).toHaveBeenLastCalledWith("**Contrabandista**"));
    fireEvent.keyDown(area(), { key: "b", code: "KeyB", ctrlKey: true });
    await waitFor(() => expect(onChange).toHaveBeenLastCalledWith("Contrabandista"));
  });

  it("makes a heading and a list with the toolbar", async () => {
    const onChange = vi.fn();
    renderEditor({ initial: "Faro", onChange });
    await waitFor(() => expect(area()).toHaveTextContent("Faro"));
    selectAllText(area());
    await userEvent.click(screen.getByRole("button", { name: "Título" }));
    await waitFor(() => expect(onChange).toHaveBeenLastCalledWith("## Faro"));
    await userEvent.click(screen.getByRole("button", { name: "Lista con viñetas" }));
    await waitFor(() => expect(onChange).toHaveBeenLastCalledWith("- Faro"));
  });

  it("asks to restore the saved value on Escape", async () => {
    const onEscape = vi.fn();
    render(
      <MantineProvider>
        <I18nextProvider i18n={i18n}>
          <RichTextEditor
            label="Descripción"
            value="x"
            onChange={() => undefined}
            onEscape={onEscape}
          />
        </I18nextProvider>
      </MantineProvider>,
    );
    fireEvent.keyDown(area(), { key: "Escape" });
    expect(onEscape).toHaveBeenCalledTimes(1);
  });

  it("shows a text set from outside without counting it as an edit", async () => {
    const onChange = vi.fn();
    renderEditor({ initial: "Primero", onChange });
    await waitFor(() => expect(area()).toHaveTextContent("Primero"));
    await userEvent.click(screen.getByRole("button", { name: "Cambiar desde fuera" }));
    await waitFor(() => expect(area()).toHaveTextContent("Texto nuevo"));
    expect(onChange).not.toHaveBeenCalled();
  });

  it("exposes the field error", () => {
    render(
      <MantineProvider>
        <I18nextProvider i18n={i18n}>
          <RichTextEditor
            label="Descripción"
            value=""
            onChange={() => undefined}
            error="Demasiado largo"
          />
        </I18nextProvider>
      </MantineProvider>,
    );
    expect(screen.getByText("Demasiado largo")).toBeInTheDocument();
  });
});

describe("toStoredMarkdown", () => {
  it("writes a hard break as a plain line feed", () => {
    expect(toStoredMarkdown("a  \nb  \nc")).toBe("a\nb\nc");
  });

  it("drops the empty paragraph kept after a last heading or list", () => {
    expect(toStoredMarkdown("## Faro\n\n")).toBe("## Faro");
  });

  it("does not escape angle brackets but keeps an autolink escaped", () => {
    expect(toStoredMarkdown("a &lt;b&gt; &lt;https://x.org&gt;")).toBe("a <b> &lt;https://x.org>");
  });
});
