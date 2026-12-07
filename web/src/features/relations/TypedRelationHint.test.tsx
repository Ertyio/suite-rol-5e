// SPDX-License-Identifier: AGPL-3.0-or-later
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MantineProvider } from "@mantine/core";
import { I18nextProvider } from "react-i18next";
import { afterEach, describe, expect, it, vi } from "vitest";
import { i18n } from "../../app/i18n";
import { TypedRelationHint } from "./TypedRelationHint";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const base = `/api/campaigns/${campaignId}`;
const elira = { id: "n1", type: "NPC", name: "Elira" };
const lena = { id: "p1", type: "PC", name: "Lena" };
const gremio = { id: "o1", type: "ORGANIZATION", name: "Gremio" };
const puerto = { id: "l1", type: "LOCATION", name: "Puerto Gris" };

function show(source: typeof elira, label: string, target: typeof gremio, onAccepted = vi.fn()) {
  render(
    <I18nextProvider i18n={i18n}>
      <QueryClientProvider client={new QueryClient()}>
        <MantineProvider>
          <TypedRelationHint
            campaignId={campaignId}
            source={source}
            target={target}
            label={label}
            onAccepted={onAccepted}
          />
        </MantineProvider>
      </QueryClientProvider>
    </I18nextProvider>,
  );
  return onAccepted;
}

describe("TypedRelationHint", () => {
  afterEach(() => vi.restoreAllMocks());

  it("offers 'miembro de' between an NPC and an organization, ignoring case", () => {
    show(elira, "Miembro de", gremio);
    expect(
      screen.getByText(
        "Ya existe esta relación en las fichas: ¿añadir a Elira como miembro de Gremio?",
      ),
    ).toBeInTheDocument();
  });

  it("offers 'miembro de' between a PC and an organization", () => {
    show(lena, "miembro de", gremio);
    expect(screen.getByText(/¿añadir a Lena como miembro de Gremio\?/)).toBeInTheDocument();
  });

  it("offers 'frecuenta' only from an NPC to a location", () => {
    show(elira, "Frecuenta", puerto);
    expect(
      screen.getByText(
        "Ya existe esta relación en las fichas: ¿añadir Puerto Gris a las ubicaciones que frecuenta Elira?",
      ),
    ).toBeInTheDocument();
  });

  it("offers 'conoce' only from a PC to a location", () => {
    show(lena, "conoce", puerto);
    expect(
      screen.getByText(
        "Ya existe esta relación en las fichas: ¿añadir Puerto Gris a las ubicaciones que conoce Lena?",
      ),
    ).toBeInTheDocument();
  });

  it("offers 'opera en' only from an organization to a location", () => {
    show(gremio, "opera en", puerto);
    expect(
      screen.getByText(
        "Ya existe esta relación en las fichas: ¿añadir Puerto Gris a las ubicaciones donde opera Gremio?",
      ),
    ).toBeInTheDocument();
  });

  it.each([
    ["miembro de", gremio, elira],
    ["frecuenta", lena, puerto],
    ["conoce", elira, puerto],
    ["opera en", puerto, gremio],
    ["opera en", elira, puerto],
    ["dentro de", puerto, puerto],
    ["hermana de", elira, lena],
  ])("offers nothing for %s from %o to %o", (label, source, target) => {
    show(source, label, target);
    expect(screen.queryByTestId("typed-relation-hint")).not.toBeInTheDocument();
  });

  it.each([
    ["miembro de", elira, gremio, "PUT", `${base}/organizations/o1/members/n1`],
    ["frecuenta", elira, puerto, "PUT", `${base}/npcs/n1/frequented-locations/l1`],
    ["conoce", lena, puerto, "PUT", `${base}/player-characters/p1/frequented-locations/l1`],
    ["opera en", gremio, puerto, "PUT", `${base}/organizations/o1/locations/l1`],
  ])(
    "accepting '%s' creates the typed link and closes",
    async (label, source, target, method, path) => {
      const calls: string[] = [];
      vi.stubGlobal("fetch", async (request: Request) => {
        calls.push(`${request.method} ${new URL(request.url).pathname}`);
        return new Response(null, { status: 204 });
      });
      const onAccepted = show(source, label, target);
      await userEvent.setup().click(screen.getByRole("button", { name: "Añadir en la ficha" }));
      await waitFor(() => expect(onAccepted).toHaveBeenCalled());
      expect(calls).toEqual([`${method} ${path}`]);
    },
  );

  it("says so and stays open when the sheet refuses", async () => {
    vi.stubGlobal("fetch", async () => Response.json({ status: 404 }, { status: 404 }));
    const onAccepted = show(elira, "miembro de", gremio);
    await userEvent.setup().click(screen.getByRole("button", { name: "Añadir en la ficha" }));
    expect(await screen.findByText("No se pudo añadir en la ficha.")).toBeInTheDocument();
    expect(onAccepted).not.toHaveBeenCalled();
  });
});
