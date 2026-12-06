// SPDX-License-Identifier: AGPL-3.0-or-later
/* eslint-disable testing-library/no-node-access -- the editor's content is a ProseMirror document: the tests check the elements it renders and have no role for them */
import { MantineProvider } from "@mantine/core";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { useState } from "react";
import { I18nextProvider } from "react-i18next";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { i18n } from "../app/i18n";
import { RichTextEditor } from "./RichTextEditor";
import { stubEditorLayout } from "./richTextTestUtils";

const open = vi.fn();
vi.mock("./useOpenEntity", () => ({ useOpenEntity: () => open }));

const campaignId = "0190a000-0000-7000-8000-000000000001";
const eliraId = "0190a000-0000-7000-8000-0000000000a1";
const sheetId = "0190a000-0000-7000-8000-0000000000b1";

function Harness({
  initial,
  onChange,
  onEscape,
}: {
  initial: string;
  onChange?: (value: string) => void;
  onEscape?: () => void;
}) {
  const [value, setValue] = useState(initial);
  return (
    <>
      <RichTextEditor
        label="Descripción"
        campaignId={campaignId}
        entityId={sheetId}
        value={value}
        onEscape={onEscape}
        onChange={(next) => {
          setValue(next);
          onChange?.(next);
        }}
      />
      <button type="button" onClick={() => setValue(`Rival de @[Elira Vance](entity:${eliraId})`)}>
        Texto canónico
      </button>
      <button type="button">Otro</button>
    </>
  );
}

function renderEditor(initial: string, onChange?: (value: string) => void, onEscape?: () => void) {
  return render(
    <MantineProvider>
      <I18nextProvider i18n={i18n}>
        <Harness initial={initial} onChange={onChange} onEscape={onEscape} />
      </I18nextProvider>
    </MantineProvider>,
  );
}

beforeAll(stubEditorLayout);
afterEach(() => {
  vi.unstubAllGlobals();
  open.mockClear();
});

const area = () => screen.getByRole("textbox", { name: "Descripción" });

describe("mentions in the rich text editor", () => {
  it("shows a mention as a link with the name as text and opens its sheet when pressed", async () => {
    renderEditor(`Rival de @[Elira](entity:${eliraId})`);
    const mention = await screen.findByRole("link", { name: "Elira" });
    expect(area()).toHaveTextContent("Rival de Elira");
    expect(mention).not.toHaveAttribute("href");
    await userEvent.setup().click(mention);
    expect(open).toHaveBeenCalledWith(eliraId);
  });

  it("shows a name with HTML as text (NFR-007)", async () => {
    renderEditor(`Ojo @[<img src=x onerror=alert(1)>](entity:${eliraId})`);
    const mention = await screen.findByRole("link");
    expect(mention).toHaveTextContent("<img src=x onerror=alert(1)>");
    expect(area().querySelector("img[src]")).toBeNull();
  });

  it("saves the mention back as its token without a save on open", async () => {
    const onChange = vi.fn();
    renderEditor(`Rival de @[Elira](entity:${eliraId})`, onChange);
    await screen.findByRole("link", { name: "Elira" });
    expect(onChange).not.toHaveBeenCalled();
  });

  it("suggests entities by name without the sheet being edited, and inserts the chosen one", async () => {
    const requests: URL[] = [];
    vi.stubGlobal("fetch", async (request: Request) => {
      requests.push(new URL(request.url));
      return Response.json({
        results: [
          {
            type: "NPC",
            id: eliraId,
            name: "Elira",
            disambiguator: "la contrabandista",
            approximate: false,
            draft: false,
            rumor: false,
          },
        ],
      });
    });
    const onChange = vi.fn();
    renderEditor("", onChange);
    const user = userEvent.setup();
    await user.click(area());
    await user.keyboard("Aquí manda @eli");

    const option = await screen.findByRole("option", { name: /Elira/ });
    expect(option).toHaveTextContent("PNJ");
    expect(option).toHaveTextContent("(la contrabandista)");
    const query = requests.at(-1)!.searchParams;
    expect(requests.at(-1)!.pathname).toBe(`/api/campaigns/${campaignId}/search`);
    expect(query.get("q")).toBe("eli");
    expect(query.get("match")).toBe("names");
    expect(query.get("exclude")).toBe(sheetId);
    expect(query.get("limit")).toBe("8");

    await user.keyboard("{Enter}");
    await waitFor(() =>
      expect(onChange).toHaveBeenLastCalledWith(`Aquí manda @[Elira](entity:${eliraId})`),
    );
    expect(screen.queryByRole("option")).not.toBeInTheDocument();
  });

  it("says Sin resultados and keeps the typed text as text on Escape", async () => {
    vi.stubGlobal("fetch", async () => Response.json({ results: [] }));
    const onChange = vi.fn();
    renderEditor("", onChange);
    const user = userEvent.setup();
    await user.click(area());
    await user.keyboard("@zzz");
    expect(await screen.findByText("Sin resultados")).toBeInTheDocument();
    await user.keyboard("{Escape}");
    await waitFor(() => expect(screen.queryByText("Sin resultados")).not.toBeInTheDocument());
    expect(area()).toHaveTextContent("@zzz");
    expect(area().querySelector("a")).toBeNull();
    expect(onChange).toHaveBeenLastCalledWith("@zzz");
  });

  it("lets the first Escape close the list and only the next one restore the field", async () => {
    vi.stubGlobal("fetch", async () => Response.json({ results: [] }));
    const onEscape = vi.fn();
    renderEditor("", undefined, onEscape);
    const user = userEvent.setup();
    await user.click(area());
    await user.keyboard("@zzz");
    await screen.findByText("Sin resultados");
    await user.keyboard("{Escape}");
    expect(onEscape).not.toHaveBeenCalled();
    await user.keyboard("{Escape}");
    expect(onEscape).toHaveBeenCalledTimes(1);
  });

  it("replaces the content with a canonical text only when the field is not focused", async () => {
    renderEditor(`Rival de @[Elira](entity:${eliraId})`);
    await screen.findByRole("link", { name: "Elira" });
    const user = userEvent.setup();

    await user.click(area());
    fireEvent.click(screen.getByRole("button", { name: "Texto canónico" }));
    await user.click(area());
    expect(screen.getByRole("link")).toHaveTextContent("Elira");

    await user.click(screen.getByRole("button", { name: "Otro" }));
    await waitFor(() => expect(screen.getByRole("link")).toHaveTextContent("Elira Vance"));
  });

  it("replaces the content at once when the field has no focus", async () => {
    renderEditor(`Rival de @[Elira](entity:${eliraId})`);
    await screen.findByRole("link", { name: "Elira" });
    await userEvent.setup().click(screen.getByRole("button", { name: "Texto canónico" }));
    await waitFor(() => expect(screen.getByRole("link")).toHaveTextContent("Elira Vance"));
  });
});
