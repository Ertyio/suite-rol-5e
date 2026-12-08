// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";
import { boceto, campaignId, elira, image } from "../../components/imageTestUtils";
import type { Image } from "../../components/useImages";

const kaelId = "0190a000-0000-7000-8000-0000000000c1";
const eliraId = "0190a000-0000-7000-8000-0000000000a1";
const base = `/api/campaigns/${campaignId}`;

interface Stub {
  images: Image[];
  patched: { id: string; name: string }[];
  deleted: string[];
}

/** A small server with an in-use image ("elira", used by an NPC and a PC) and an unused one. */
function stubApi(options: { empty?: boolean } = {}): Stub {
  const state: Stub = {
    images: options.empty
      ? []
      : [
          {
            ...image(boceto, "boceto-taberna"),
            usedBy: [],
          },
          {
            ...image(elira, "elira"),
            usedBy: [
              { id: eliraId, type: "NPC", name: "Elira", disambiguator: null },
              { id: kaelId, type: "PC", name: "Kael", disambiguator: null },
            ],
          },
        ],
    patched: [],
    deleted: [],
  };
  vi.stubGlobal("fetch", async (request: Request) => {
    const path = new URL(request.url).pathname;
    if (path === base)
      return Response.json({ id: campaignId, name: "x", createdAt: "x", lastUsedAt: "x" });
    if (path === `${base}/images`) return Response.json(state.images);
    const id = path.match(/\/images\/([^/]+)$/)?.[1] ?? "";
    if (id && request.method === "PATCH") {
      const { name } = (await request.json()) as { name: string };
      state.patched.push({ id, name });
      state.images = state.images.map((item) => (item.id === id ? { ...item, name } : item));
      return Response.json(state.images.find((item) => item.id === id));
    }
    if (id && request.method === "DELETE") {
      state.deleted.push(id);
      state.images = state.images.filter((item) => item.id !== id);
      return new Response(null, { status: 204 });
    }
    return Response.json([]);
  });
  return state;
}

function open() {
  const router = createAppRouter(
    createMemoryHistory({ initialEntries: [`/campaigns/${campaignId}/images`] }),
  );
  render(<AppProviders router={router} />);
  return router;
}

async function chooseFromMenu(
  user: ReturnType<typeof userEvent.setup>,
  name: string,
  item: string,
) {
  const label = `Acciones de ${name}`;
  // A menu closed a moment ago stays in the page while it fades out: wait until it is gone, so the only menu is the
  // one opened here. Mantine marks a menu hidden in jsdom while it opens, hence `hidden: true`.
  await waitFor(() => expect(screen.queryAllByRole("menu", { hidden: true })).toHaveLength(0));
  // A first click can land while the page is still drawing its queries, and the menu closes again: click again, only
  // while its button says it is collapsed (a second click on an opening menu would close it).
  const menu = await waitFor(async () => {
    const closed = screen.queryByRole("button", { name: label, expanded: false });
    if (closed) await user.click(closed);
    return screen.getByRole("menu", { hidden: true });
  });
  await user.click(await within(menu).findByRole("menuitem", { name: item, hidden: true }));
}

afterEach(() => vi.unstubAllGlobals());

describe("ImagesPage", () => {
  it("has 'Imágenes' after 'Relaciones' in the navigation", async () => {
    stubApi();
    open();
    const nav = await screen.findByRole("navigation", { name: "Secciones de la campaña" });
    const links = within(nav)
      .getAllByRole("link")
      .map((link) => link.textContent);
    expect(links.indexOf("Imágenes")).toBe(links.indexOf("Relaciones") + 1);
  });

  it("says 'Aún no hay imágenes en la campaña' under 'Subir imagen' when it is empty", async () => {
    stubApi({ empty: true });
    open();
    expect(await screen.findByText("Aún no hay imágenes en la campaña")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Subir imagen" })).toBeInTheDocument();
    expect(screen.queryByLabelText("Filtrar por nombre")).not.toBeInTheDocument();
  });

  it("shows who uses each image as links, or 'Sin usar'", async () => {
    stubApi();
    open();
    const items = await screen.findAllByTestId("gallery-item");
    expect(items).toHaveLength(2);
    const unused = items[0]!;
    const used = items[1]!;
    expect(within(unused).getByText("Sin usar")).toBeInTheDocument();
    expect(within(used).getByTestId("gallery-item-users")).toHaveTextContent(
      "Usada por: Elira, Kael",
    );
    expect(within(used).getByRole("link", { name: "Elira" })).toHaveAttribute(
      "href",
      `/campaigns/${campaignId}/npcs/${eliraId}`,
    );
    expect(within(used).getByRole("link", { name: "Kael" })).toHaveAttribute(
      "href",
      `/campaigns/${campaignId}/player-characters/${kaelId}`,
    );
  });

  it("filters by name ignoring case and accents", async () => {
    stubApi();
    open();
    await userEvent.type(await screen.findByLabelText("Filtrar por nombre"), "ÉLI");
    expect(screen.getAllByTestId("gallery-item")).toHaveLength(1);
    expect(screen.getByText("elira")).toBeInTheDocument();
  });

  it("opens the enlarged view without 'Cambiar' and closes it with 'Cerrar'", async () => {
    stubApi();
    open();
    const user = userEvent.setup();
    await user.click(await screen.findByRole("button", { name: "Ver elira en grande" }));
    const dialog = await screen.findByRole("dialog");
    expect(within(dialog).getByRole("button", { name: "Cerrar" })).toBeInTheDocument();
    expect(within(dialog).queryByRole("button", { name: "Cambiar" })).not.toBeInTheDocument();
    await user.keyboard("{Escape}");
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
  });

  it("renames in place: Enter saves, an empty name shows the required message and stays open", async () => {
    const server = stubApi();
    open();
    const user = userEvent.setup();
    await chooseFromMenu(user, "elira", "Renombrar");
    const field = await screen.findByRole("textbox", { name: "Nombre de la imagen" });
    await waitFor(() => expect(field).toHaveFocus());
    await user.clear(field);
    await user.keyboard("{Enter}");
    expect(await screen.findByText("Este campo es obligatorio.")).toBeInTheDocument();
    expect(server.patched).toEqual([]);
    await user.type(field, "  Retrato de Elira {Enter}");
    expect(await screen.findByText("Retrato de Elira")).toBeInTheDocument();
    expect(server.patched).toEqual([{ id: elira, name: "Retrato de Elira" }]);
  });

  it("Esc cancels the rename without saving", async () => {
    const server = stubApi();
    open();
    const user = userEvent.setup();
    await chooseFromMenu(user, "elira", "Renombrar");
    const field = await screen.findByRole("textbox", { name: "Nombre de la imagen" });
    await user.clear(field);
    await user.type(field, "otro{Escape}");
    expect(await screen.findByText("elira")).toBeInTheDocument();
    expect(screen.queryByText("otro")).not.toBeInTheDocument();
    expect(server.patched).toEqual([]);
  });

  it("asks before deleting an unused image and names the users of one in use", async () => {
    const server = stubApi();
    open();
    const user = userEvent.setup();
    await chooseFromMenu(user, "boceto-taberna", "Eliminar");
    let dialog = await screen.findByRole("dialog");
    expect(within(dialog).getByText("¿Eliminar la imagen «boceto-taberna»?")).toBeInTheDocument();
    expect(within(dialog).queryByText(/Es el retrato de/)).not.toBeInTheDocument();
    await user.click(within(dialog).getByRole("button", { name: "Cancelar" }));
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(server.deleted).toEqual([]);

    await chooseFromMenu(user, "elira", "Eliminar");
    // Under load the first dialog may still be closing: wait for the one named after this image.
    dialog = await screen.findByRole("dialog", { name: "¿Eliminar la imagen «elira»?" });
    expect(
      await within(dialog).findByText("Es el retrato de: Elira, Kael. Se quedarán sin retrato."),
    ).toBeInTheDocument();
    await user.click(within(dialog).getByRole("button", { name: "Eliminar" }));
    await waitFor(() => expect(server.deleted).toEqual([elira]));
    await waitFor(() =>
      expect(screen.queryByRole("link", { name: "Kael" })).not.toBeInTheDocument(),
    );
  });
});
