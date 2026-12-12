// SPDX-License-Identifier: AGPL-3.0-or-later
import { MantineProvider } from "@mantine/core";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { useState } from "react";
import { I18nextProvider } from "react-i18next";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { i18n } from "../app/i18n";
import { ClassificationFilter, NothingWithFilter, valueParam } from "./ClassificationFilter";

const campaignId = "0190a000-0000-7000-8000-000000000001";

function stub(values: { value: string; count: number }[], kind = "TYPE") {
  const urls: string[] = [];
  vi.stubGlobal("fetch", async (request: Request) => {
    urls.push(request.url);
    return Response.json({ kind, values });
  });
  return urls;
}

function Harness({
  kind = "TYPE",
  onValue,
}: {
  kind?: "TYPE" | "ROLE";
  onValue?: (value: string[]) => void;
}) {
  const [value, setValue] = useState<string[]>([]);
  const [client] = useState(() => new QueryClient());
  return (
    <I18nextProvider i18n={i18n}>
      <QueryClientProvider client={client}>
        <MantineProvider>
          <ClassificationFilter
            campaignId={campaignId}
            type="ORGANIZATION"
            kind={kind}
            value={value}
            onChange={(next) => {
              setValue(next);
              onValue?.(next);
            }}
          />
        </MantineProvider>
      </QueryClientProvider>
    </I18nextProvider>
  );
}

describe("ClassificationFilter", () => {
  beforeEach(() => {
    Element.prototype.scrollIntoView = () => undefined;
  });
  afterEach(() => vi.restoreAllMocks());

  it("is named Tipo, lists '<value> (<count>)' and narrows them ignoring case and accents", async () => {
    const urls = stub([
      { value: "gremio", count: 1 },
      { value: "Religión", count: 2 },
    ]);
    const user = userEvent.setup();
    render(<Harness />);
    // jsdom keeps the closed dropdown display:none; the real opening is covered by the Playwright test.
    const box = await screen.findByRole("combobox", { name: "Tipo" });
    await user.click(box);
    expect(
      await screen.findByRole("option", { name: "Religión (2)", hidden: true }),
    ).toBeInTheDocument();
    expect(screen.getByRole("option", { name: "gremio (1)", hidden: true })).toBeInTheDocument();
    expect(urls[0]).toContain("type=ORGANIZATION");

    await user.type(box, "relig");
    expect(
      screen.queryByRole("option", { name: "gremio (1)", hidden: true }),
    ).not.toBeInTheDocument();
    expect(screen.getByRole("option", { name: "Religión (2)", hidden: true })).toBeInTheDocument();
  });

  it("chooses one or more values with the keyboard alone", async () => {
    stub([
      { value: "gremio", count: 1 },
      { value: "Religión", count: 2 },
    ]);
    const user = userEvent.setup();
    const seen: string[][] = [];
    render(<Harness onValue={(next) => seen.push(next)} />);
    const box = await screen.findByRole("combobox", { name: "Tipo" });
    box.focus();
    await user.keyboard("{ArrowDown}{Enter}");
    await user.keyboard("{ArrowDown}{Enter}");
    expect(seen.at(-1)).toEqual(["gremio", "Religión"]);
  });

  it("is named Rol for roles, and shows a value as text, never as HTML", async () => {
    stub([{ value: "<b>Herrero</b>", count: 1 }], "ROLE");
    const user = userEvent.setup();
    render(<Harness kind="ROLE" />);
    await user.click(await screen.findByRole("combobox", { name: "Rol" }));
    expect(
      await screen.findByRole("option", { name: "<b>Herrero</b> (1)", hidden: true }),
    ).toBeInTheDocument();
    expect(screen.queryByText("Herrero", { selector: "b" })).not.toBeInTheDocument();
  });

  it("offers 'Quitar filtros' with the empty text", async () => {
    const clear = vi.fn();
    render(
      <I18nextProvider i18n={i18n}>
        <MantineProvider>
          <NothingWithFilter onClear={clear} />
        </MantineProvider>
      </I18nextProvider>,
    );
    expect(screen.getByText("Nada con ese filtro.")).toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "Quitar filtros" }));
    expect(clear).toHaveBeenCalledOnce();
  });

  it("sends no value parameter when nothing is chosen", () => {
    expect(valueParam([])).toBeUndefined();
    expect(valueParam(["a", "b"])).toEqual(["a", "b"]);
  });
});
