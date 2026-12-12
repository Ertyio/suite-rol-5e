// SPDX-License-Identifier: AGPL-3.0-or-later
/* eslint-disable testing-library/no-node-access -- the editor's content is a ProseMirror document: the tests check the elements it renders and have no role for them */
import { MantineProvider } from "@mantine/core";
import { act, render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { useState } from "react";
import { I18nextProvider } from "react-i18next";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { i18n } from "../app/i18n";
import { RichTextEditor } from "./RichTextEditor";
import { stubEditorLayout } from "./richTextTestUtils";

vi.mock("./useOpenEntity", () => ({ useOpenEntity: () => vi.fn() }));

const campaignId = "0190a000-0000-7000-8000-000000000001";
const gremioId = "0190a000-0000-7000-8000-0000000000a1";
const eliraId = "0190a000-0000-7000-8000-0000000000a2";
const sheetId = "0190a000-0000-7000-8000-0000000000b1";

function Harness({
  initial,
  aliases = true,
  onChange,
}: {
  initial: string;
  aliases?: boolean;
  onChange?: (value: string) => void;
}) {
  const [value, setValue] = useState(initial);
  return (
    <RichTextEditor
      label="Descripción"
      campaignId={campaignId}
      entityId={sheetId}
      aliases={aliases}
      value={value}
      onChange={(next) => {
        setValue(next);
        onChange?.(next);
      }}
    />
  );
}

function renderEditor(
  initial: string,
  options: { aliases?: boolean; onChange?: (v: string) => void } = {},
) {
  return render(
    <MantineProvider>
      <I18nextProvider i18n={i18n}>
        <Harness initial={initial} aliases={options.aliases} onChange={options.onChange} />
      </I18nextProvider>
    </MantineProvider>,
  );
}

/** The entity endpoint of the campaign: a name for each id. */
function stubEntities(names: Record<string, string>) {
  vi.stubGlobal("fetch", async (request: Request) => {
    const url = new URL(request.url);
    const id = url.pathname.split("/").at(-1) ?? "";
    if (url.pathname.includes("/entities/") && names[id])
      return Response.json({ id, type: "ORGANIZATION", name: names[id] });
    return new Response(null, { status: 404 });
  });
}

beforeAll(stubEditorLayout);
afterEach(() => vi.unstubAllGlobals());

const area = () => screen.getByRole("textbox", { name: "Descripción" });
const toolbar = () => screen.getByRole("toolbar", { name: "Barra de Descripción" });

/** Selects `text` inside the editor's content, as a drag over it would. */
function select(text: string) {
  const walker = document.createTreeWalker(area(), NodeFilter.SHOW_TEXT);
  for (let node = walker.nextNode(); node; node = walker.nextNode()) {
    const at = node.textContent?.indexOf(text) ?? -1;
    if (at < 0) continue;
    area().focus();
    const range = document.createRange();
    range.setStart(node, at);
    range.setEnd(node, at + text.length);
    const selection = window.getSelection()!;
    selection.removeAllRanges();
    selection.addRange(range);
    act(() => {
      document.dispatchEvent(new Event("selectionchange"));
    });
    return;
  }
  throw new Error(`no text ${text}`);
}

/** Puts the cursor just before the mention, then selects it with the right arrow, as a keyboard user does. */
async function selectMention(label: string) {
  const mention = within(area()).getByRole("link", { name: label });
  const before = mention.previousSibling;
  area().focus();
  const range = document.createRange();
  range.setStart(before!, before!.textContent!.length);
  range.collapse(true);
  const selection = window.getSelection()!;
  selection.removeAllRanges();
  selection.addRange(range);
  act(() => {
    document.dispatchEvent(new Event("selectionchange"));
  });
  await userEvent.setup().keyboard("{ArrowRight}");
}

describe("the Alias action (spec 017 FR-001 to FR-003)", () => {
  it("is in the toolbar only when the field takes aliases", async () => {
    const { unmount } = renderEditor("Texto", { aliases: true });
    expect(await within(toolbar()).findByRole("button", { name: "Alias" })).toBeInTheDocument();
    unmount();
    renderEditor("Texto", { aliases: false });
    await screen.findByRole("toolbar", { name: "Barra de Descripción" });
    expect(within(toolbar()).queryByRole("button", { name: "Alias" })).not.toBeInTheDocument();
  });

  it("is disabled with nothing selected and enabled over a selection inside one paragraph", async () => {
    renderEditor("Le llaman la Sal hoy");
    const alias = await within(toolbar()).findByRole("button", { name: "Alias" });
    expect(alias).toBeDisabled();
    select("la Sal");
    await waitFor(() => expect(alias).toBeEnabled());
  });

  it("is disabled over a selection that covers a mention", async () => {
    renderEditor(`Lo dirige @[Elira](entity:${eliraId}) hoy`);
    const alias = await within(toolbar()).findByRole("button", { name: "Alias" });
    select("Lo dirige");
    await waitFor(() => expect(alias).toBeEnabled());
    const range = document.createRange();
    range.setStart(area().querySelector("p")!.firstChild!, 0);
    range.setEnd(area().querySelector("p")!.lastChild!, 4);
    const selection = window.getSelection()!;
    selection.removeAllRanges();
    selection.addRange(range);
    act(() => {
      document.dispatchEvent(new Event("selectionchange"));
    });
    await waitFor(() => expect(alias).toBeDisabled());
  });

  it("is disabled over a selection that spans two paragraphs", async () => {
    renderEditor("Primero\n\nSegundo");
    const alias = await within(toolbar()).findByRole("button", { name: "Alias" });
    const paragraphs = area().querySelectorAll("p");
    const range = document.createRange();
    range.setStart(paragraphs[0]!.firstChild!, 2);
    range.setEnd(paragraphs[1]!.firstChild!, 3);
    const selection = window.getSelection()!;
    selection.removeAllRanges();
    selection.addRange(range);
    act(() => {
      document.dispatchEvent(new Event("selectionchange"));
    });
    await waitFor(() => expect(alias).toBeDisabled());
  });

  it("is disabled over a selection that holds a link (review F1)", async () => {
    renderEditor("Ver [el mapa](https://example.com) hoy");
    const alias = await within(toolbar()).findByRole("button", { name: "Alias" });
    select("Ver");
    await waitFor(() => expect(alias).toBeEnabled());
    select("el mapa");
    await waitFor(() => expect(alias).toBeDisabled());
  });

  it("is disabled over a blank selection", async () => {
    renderEditor("uno   dos");
    const alias = await within(toolbar()).findByRole("button", { name: "Alias" });
    select("   ");
    await waitFor(() => expect(alias).toBeDisabled());
  });

  it("marks the selection, saves the stored span and takes the mark off with a second press", async () => {
    const onChange = vi.fn();
    renderEditor("Le llaman la Sal hoy", { onChange });
    const user = userEvent.setup();
    const alias = await within(toolbar()).findByRole("button", { name: "Alias" });
    select("la Sal");
    await waitFor(() => expect(alias).toBeEnabled());
    await user.click(alias);
    await waitFor(() =>
      expect(onChange).toHaveBeenLastCalledWith("Le llaman [la Sal]{.alias} hoy"),
    );
    select("la Sal");
    await waitFor(() => expect(alias).toHaveAttribute("aria-pressed", "true"));
    await user.click(alias);
    await waitFor(() => expect(onChange).toHaveBeenLastCalledWith("Le llaman la Sal hoy"));
  });
});

describe("how an alias looks (FR-002, NFR-003)", () => {
  it("is underlined with a dotted line, with the tooltip and description 'Alias', and bold keeps its bold", async () => {
    renderEditor("Los llaman [la Sal]{.alias}. Controlan la **Lonja**.");
    await screen.findByRole("textbox", { name: "Descripción" });
    const alias = area().querySelector("[data-alias]") as HTMLElement;
    expect(alias).toHaveTextContent("la Sal");
    expect(alias).toHaveAttribute("title", "Alias");
    expect(alias).toHaveAttribute("aria-description", "Alias");
    expect(alias).toHaveStyle({ textDecorationStyle: "dotted", textDecorationLine: "underline" });
    const bold = area().querySelector("strong") as HTMLElement;
    expect(bold).toHaveTextContent("Lonja");
    expect(bold.closest("[data-alias]")).toBeNull();
  });

  it("keeps bold inside an alias", async () => {
    renderEditor("[**la Sal**]{.alias}");
    await screen.findByRole("textbox", { name: "Descripción" });
    expect(area().querySelector("[data-alias] strong")).toHaveTextContent("la Sal");
  });

  it("shows the alias text as text, never as HTML", async () => {
    renderEditor("[<img src=x onerror=alert(1)>]{.alias}");
    await screen.findByRole("textbox", { name: "Descripción" });
    expect(area().querySelector("img")).toBeNull();
    expect(area().querySelector("[data-alias]")).toHaveTextContent("<img src=x onerror=alert(1)>");
  });
});

describe("a mention with its own text (FR-009, FR-011, FR-014)", () => {
  const ownText = `Compra a @[los Mercaderes](entity:${gremioId}?own)`;

  it("looks like any mention and names the entity as tooltip and description", async () => {
    stubEntities({ [gremioId]: "Gremio de Mercaderes" });
    renderEditor(ownText);
    const mention = await within(area()).findByRole("link", { name: "los Mercaderes" });
    await waitFor(() => expect(mention).toHaveAttribute("title", "Gremio de Mercaderes"));
    expect(mention).toHaveAttribute("aria-description", "Gremio de Mercaderes");
    expect(mention).toHaveAttribute("data-mention-id", gremioId);
  });

  it("gives no tooltip to a mention that follows the name", async () => {
    stubEntities({ [gremioId]: "Gremio de Mercaderes" });
    renderEditor(`Compra a @[Gremio de Mercaderes](entity:${gremioId})`);
    const mention = await within(area()).findByRole("link", { name: "Gremio de Mercaderes" });
    expect(mention).not.toHaveAttribute("title");
  });

  it("has 'Texto de la mención' disabled until a mention is selected or the cursor is next to one", async () => {
    stubEntities({ [gremioId]: "Gremio de Mercaderes" });
    renderEditor(ownText);
    const action = await within(toolbar()).findByRole("button", { name: "Texto de la mención" });
    expect(action).toBeDisabled();
    await selectMention("los Mercaderes");
    await waitFor(() => expect(action).toBeEnabled());
  });

  it("shows the text and the name, and saves an own text with ?own", async () => {
    stubEntities({ [gremioId]: "Gremio de Mercaderes" });
    const onChange = vi.fn();
    renderEditor(`Compra a @[Gremio de Mercaderes](entity:${gremioId})`, { onChange });
    const user = userEvent.setup();
    const action = await within(toolbar()).findByRole("button", { name: "Texto de la mención" });
    await selectMention("Gremio de Mercaderes");
    await waitFor(() => expect(action).toBeEnabled());
    await user.click(action);
    const dialog = await screen.findByRole("dialog", { name: "Texto de la mención" });
    const text = within(dialog).getByRole("textbox", { name: "Texto mostrado" });
    expect(text).toHaveValue("Gremio de Mercaderes");
    await waitFor(() =>
      expect(within(dialog).getByTestId("mention-entity-name")).toHaveTextContent(
        "Gremio de Mercaderes",
      ),
    );
    await user.clear(text);
    expect(within(dialog).getByRole("button", { name: "Guardar" })).toBeDisabled();
    await user.type(text, "los Mercaderes");
    await user.click(within(dialog).getByRole("button", { name: "Guardar" }));
    await waitFor(() =>
      expect(onChange).toHaveBeenLastCalledWith(
        `Compra a @[los Mercaderes](entity:${gremioId}?own)`,
      ),
    );
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
  });

  it("cannot save before the entity's name is known (review F5)", async () => {
    vi.stubGlobal("fetch", () => new Promise<Response>(() => undefined));
    renderEditor(ownText);
    const user = userEvent.setup();
    const action = await within(toolbar()).findByRole("button", { name: "Texto de la mención" });
    await selectMention("los Mercaderes");
    await waitFor(() => expect(action).toBeEnabled());
    await user.click(action);
    const dialog = await screen.findByRole("dialog", { name: "Texto de la mención" });
    expect(within(dialog).getByRole("textbox", { name: "Texto mostrado" })).toHaveValue(
      "los Mercaderes",
    );
    expect(within(dialog).getByRole("button", { name: "Guardar" })).toBeDisabled();
  });

  it("makes a text equal to the name, ignoring case and accents, follow the name", async () => {
    stubEntities({ [gremioId]: "Gremio de Mercaderes" });
    const onChange = vi.fn();
    renderEditor(ownText, { onChange });
    const user = userEvent.setup();
    const action = await within(toolbar()).findByRole("button", { name: "Texto de la mención" });
    await selectMention("los Mercaderes");
    await waitFor(() => expect(action).toBeEnabled());
    await user.click(action);
    const dialog = await screen.findByRole("dialog", { name: "Texto de la mención" });
    await waitFor(() =>
      expect(within(dialog).getByTestId("mention-entity-name")).toHaveTextContent(
        "Gremio de Mercaderes",
      ),
    );
    const text = within(dialog).getByRole("textbox", { name: "Texto mostrado" });
    await user.clear(text);
    await user.type(text, "GRÉMIO de mercaderes");
    await user.click(within(dialog).getByRole("button", { name: "Guardar" }));
    await waitFor(() =>
      expect(onChange).toHaveBeenLastCalledWith(
        `Compra a @[Gremio de Mercaderes](entity:${gremioId})`,
      ),
    );
  });

  it("returns an own text to the name with 'Mostrar el nombre'", async () => {
    stubEntities({ [gremioId]: "Gremio de Mercaderes" });
    const onChange = vi.fn();
    renderEditor(ownText, { onChange });
    const user = userEvent.setup();
    const action = await within(toolbar()).findByRole("button", { name: "Texto de la mención" });
    await selectMention("los Mercaderes");
    await waitFor(() => expect(action).toBeEnabled());
    await user.click(action);
    const dialog = await screen.findByRole("dialog", { name: "Texto de la mención" });
    const show = within(dialog).getByRole("button", { name: "Mostrar el nombre" });
    await waitFor(() => expect(show).toBeEnabled());
    await user.click(show);
    await waitFor(() =>
      expect(onChange).toHaveBeenLastCalledWith(
        `Compra a @[Gremio de Mercaderes](entity:${gremioId})`,
      ),
    );
  });

  it("changes nothing with 'Cancelar' or Escape", async () => {
    stubEntities({ [gremioId]: "Gremio de Mercaderes" });
    const onChange = vi.fn();
    renderEditor(ownText, { onChange });
    const user = userEvent.setup();
    const action = await within(toolbar()).findByRole("button", { name: "Texto de la mención" });
    for (const close of ["cancel", "escape"]) {
      await selectMention("los Mercaderes");
      await waitFor(() => expect(action).toBeEnabled());
      await user.click(action);
      const dialog = await screen.findByRole("dialog", { name: "Texto de la mención" });
      await user.type(within(dialog).getByRole("textbox", { name: "Texto mostrado" }), " x");
      if (close === "cancel")
        await user.click(within(dialog).getByRole("button", { name: "Cancelar" }));
      else await user.keyboard("{Escape}");
      await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
      expect(within(area()).getByRole("link", { name: "los Mercaderes" })).toBeInTheDocument();
    }
    expect(onChange).not.toHaveBeenCalled();
  });
});

describe("the @ suggestion by alias (FR-006, FR-010)", () => {
  it("reads '<name> · alias: <alias>' and inserts the alias as the own text of the mention", async () => {
    vi.stubGlobal("fetch", async () => {
      return Response.json({
        results: [
          {
            type: "ORGANIZATION",
            id: gremioId,
            name: "Gremio de Mercaderes",
            alias: "la Hermandad de la Sal",
            approximate: false,
            draft: false,
            rumor: false,
          },
        ],
      });
    });
    const onChange = vi.fn();
    renderEditor("", { onChange });
    const user = userEvent.setup();
    await user.click(area());
    await user.keyboard("Le debe a @Herm");
    expect(await screen.findByRole("option")).toHaveTextContent(
      "Gremio de Mercaderes · alias: la Hermandad de la Sal",
    );
    await user.keyboard("{Enter}");
    await waitFor(() =>
      expect(onChange).toHaveBeenLastCalledWith(
        `Le debe a @[la Hermandad de la Sal](entity:${gremioId}?own)`,
      ),
    );
  });
});
