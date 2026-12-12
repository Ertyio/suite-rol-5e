// SPDX-License-Identifier: AGPL-3.0-or-later
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MantineProvider } from "@mantine/core";
import { I18nextProvider } from "react-i18next";
import { afterEach, describe, expect, it, vi } from "vitest";
import { i18n } from "../../app/i18n";
import { TypedRelationHint } from "./TypedRelationHint";
import type { TypedKind } from "./typedKinds";
import type { IndexedEntity } from "./useEntityIndex";

const elira: IndexedEntity = { id: "n1", type: "NPC", name: "Elira" };
const lena: IndexedEntity = { id: "p1", type: "PC", name: "Lena" };
const gremio: IndexedEntity = { id: "o1", type: "ORGANIZATION", name: "Gremio" };
const puerto: IndexedEntity = { id: "l1", type: "LOCATION", name: "Puerto Gris" };

function show(
  source: IndexedEntity,
  label: string,
  target: IndexedEntity,
  available: TypedKind[] = ["MEMBER_OF", "FREQUENTS", "KNOWS", "OPERATES_IN"],
  onMark = vi.fn(),
) {
  render(
    <I18nextProvider i18n={i18n}>
      <MantineProvider>
        <TypedRelationHint
          source={source}
          target={target}
          label={label}
          available={available}
          onMark={onMark}
        />
      </MantineProvider>
    </I18nextProvider>,
  );
  return onMark;
}

describe("TypedRelationHint", () => {
  afterEach(() => vi.unstubAllGlobals());

  it("offers 'miembro de' between an NPC and an organization, ignoring case", () => {
    show(elira, "Miembro de", gremio);
    expect(
      screen.getByText("También es una relación de ficha: ¿marcar que Elira es miembro de Gremio?"),
    ).toBeInTheDocument();
  });

  it("offers 'miembro de' between a PC and an organization", () => {
    show(lena, "miembro de", gremio);
    expect(screen.getByText(/¿marcar que Lena es miembro de Gremio\?/)).toBeInTheDocument();
  });

  it("offers 'frecuenta' only from an NPC to a location", () => {
    show(elira, "Frecuenta", puerto);
    expect(screen.getByText(/¿marcar que Elira frecuenta Puerto Gris\?/)).toBeInTheDocument();
  });

  it("offers 'conoce' only from a PC to a location", () => {
    show(lena, "conoce", puerto);
    expect(screen.getByText(/¿marcar que Lena conoce Puerto Gris\?/)).toBeInTheDocument();
  });

  it("offers 'opera en' only from an organization to a location", () => {
    show(gremio, "opera en", puerto);
    expect(screen.getByText(/¿marcar que Gremio opera en Puerto Gris\?/)).toBeInTheDocument();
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

  it("offers nothing when the basic category is not available, because it is marked or not allowed", () => {
    show(elira, "miembro de", gremio, []);
    expect(screen.queryByTestId("typed-relation-hint")).not.toBeInTheDocument();
  });

  it.each([
    ["miembro de", elira, gremio, "MEMBER_OF"],
    ["frecuenta", elira, puerto, "FREQUENTS"],
    ["conoce", lena, puerto, "KNOWS"],
    ["opera en", gremio, puerto, "OPERATES_IN"],
  ])(
    "accepting '%s' marks its basic category and creates nothing",
    async (label, source, target, kind) => {
      const fetch = vi.fn();
      vi.stubGlobal("fetch", fetch);
      const onMark = show(source, label, target);
      await userEvent.setup().click(screen.getByRole("button", { name: "Marcar la categoría" }));
      expect(onMark).toHaveBeenCalledWith(kind);
      expect(fetch).not.toHaveBeenCalled();
    },
  );
});
