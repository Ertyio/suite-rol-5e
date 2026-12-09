// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";
import { campaignId, renderWithProviders } from "../../components/imageTestUtils";
import { ExportButton } from "./ExportButton";
import { downloadName } from "./usePortability";

const costa = {
  id: campaignId,
  name: "La Costa Rota",
  description: null,
  createdAt: "2026-01-01T00:00:00Z",
  lastUsedAt: "2026-01-02T00:00:00Z",
};
const imported = {
  ...costa,
  id: "0190a000-0000-7000-8000-000000000009",
  name: "La Costa Rota (importada)",
};

type Handler = (request: Request) => Response | Promise<Response> | undefined;

function stubApi(extra: Handler) {
  const calls: Request[] = [];
  vi.stubGlobal("fetch", async (request: Request | string) => {
    const req =
      typeof request === "string" ? new Request(new URL(request, "http://localhost")) : request;
    calls.push(req.clone());
    const custom = await extra(req);
    if (custom) return custom;
    const { pathname } = new URL(req.url);
    if (pathname === "/api/system/info") return Response.json({ name: "Suite", version: "1" });
    if (pathname === "/api/campaigns" && req.method === "GET") return Response.json([costa]);
    return Response.json({ type: "about:blank", title: "x", status: 500 }, { status: 500 });
  });
  return calls;
}

function problem(slug: string, status: number, extra: object = {}) {
  return Response.json(
    { type: `urn:suite-rol-5e:problem:${slug}`, title: slug, status, ...extra },
    { status, headers: { "content-type": "application/problem+json" } },
  );
}

function startList() {
  const router = createAppRouter(createMemoryHistory({ initialEntries: ["/"] }));
  render(<AppProviders router={router} />);
  return { router };
}

async function openImport(user: ReturnType<typeof userEvent.setup>) {
  await user.click(await screen.findByRole("button", { name: "Importar campaña" }));
  return screen.findByRole("dialog", { name: "Importar campaña" });
}

function pick(dialog: HTMLElement, name = "La Costa Rota.zip") {
  fireEvent.change(within(dialog).getByTestId("import-input"), {
    target: { files: [new File(["zip"], name)] },
  });
}

afterEach(() => {
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
});

describe("ExportButton", () => {
  it("shows 'Exportar campaña', busy and disabled while the package is built, and downloads it (FR-001)", async () => {
    const user = userEvent.setup();
    let release: (response: Response) => void = () => undefined;
    stubApi((request) =>
      new URL(request.url).pathname === `/api/campaigns/${campaignId}/export`
        ? new Promise<Response>((resolve) => (release = resolve))
        : undefined,
    );
    URL.createObjectURL = vi.fn(() => "blob:x");
    URL.revokeObjectURL = vi.fn();
    const clicks: string[] = [];
    vi.spyOn(HTMLAnchorElement.prototype, "click").mockImplementation(function (
      this: HTMLAnchorElement,
    ) {
      clicks.push(this.download);
    });
    renderWithProviders(<ExportButton campaignId={campaignId} campaignName="La Costa Rota" />);

    const button = screen.getByRole("button", { name: "Exportar campaña" });
    await user.click(button);
    expect(button).toBeDisabled();
    expect(button).toHaveAttribute("data-loading", "true");

    release(
      new Response("zip", {
        headers: { "Content-Disposition": `attachment; filename="La Costa Rota.zip"` },
      }),
    );
    await waitFor(() => expect(button).toBeEnabled());
    expect(clicks).toEqual(["La Costa Rota.zip"]);
  });

  it("names the download after the campaign when the header gives no name", () => {
    expect(downloadName(null)).toBeNull();
    expect(downloadName(`attachment; filename*=UTF-8''La%20Costa%20Rota.zip`)).toBe(
      "La Costa Rota.zip",
    );
  });
});

describe("ImportDialog", () => {
  it("is opened by 'Importar campaña' with its texts and both actions disabled (FR-013)", async () => {
    stubApi(() => undefined);
    const user = userEvent.setup();
    startList();

    const dialog = await openImport(user);

    expect(within(dialog).getByRole("button", { name: "Elegir fichero" })).toBeInTheDocument();
    expect(within(dialog).getByText("o arrastra un fichero aquí")).toBeInTheDocument();
    expect(within(dialog).getByRole("button", { name: "Comprobar" })).toBeDisabled();
    expect(within(dialog).getByRole("button", { name: "Importar" })).toBeDisabled();
    pick(dialog);
    expect(within(dialog).getByTestId("import-file-name")).toHaveTextContent("La Costa Rota.zip");
    expect(within(dialog).getByRole("button", { name: "Comprobar" })).toBeEnabled();
    expect(within(dialog).getByRole("button", { name: "Importar" })).toBeEnabled();
  });

  it("takes the file dropped on the area (FR-013)", async () => {
    stubApi(() => undefined);
    const user = userEvent.setup();
    startList();
    const dialog = await openImport(user);

    fireEvent.drop(within(dialog).getByTestId("import-drop-area"), {
      dataTransfer: { files: [new File(["zip"], "Suelto.zip")] },
    });

    expect(within(dialog).getByTestId("import-file-name")).toHaveTextContent("Suelto.zip");
  });

  it("shows 'Comprobando…' with the actions disabled, then 'El fichero se puede importar' (FR-013, FR-016)", async () => {
    const user = userEvent.setup();
    let release: (response: Response) => void = () => undefined;
    stubApi((request) =>
      new URL(request.url).pathname === "/api/campaigns/import/check"
        ? new Promise<Response>((resolve) => (release = resolve))
        : undefined,
    );
    startList();
    const dialog = await openImport(user);
    pick(dialog);

    await user.click(within(dialog).getByRole("button", { name: "Comprobar" }));

    expect(await within(dialog).findByText("Comprobando…")).toBeInTheDocument();
    expect(within(dialog).getByRole("button", { name: "Comprobar" })).toBeDisabled();
    expect(within(dialog).getByRole("button", { name: "Importar" })).toBeDisabled();
    release(
      Response.json({
        importable: true,
        errors: [],
        warnings: [
          { file: "pnjs/Varo.md", line: 4, message: "no existe «x»; no se crea el vínculo" },
        ],
      }),
    );
    expect(await within(dialog).findByText("El fichero se puede importar")).toBeInTheDocument();
    expect(
      within(dialog).getByText("pnjs/Varo.md, línea 4: no existe «x»; no se crea el vínculo"),
    ).toBeInTheDocument();
  });

  it("says 'El fichero no se puede importar' with every error, with and without a line (FR-016, FR-017)", async () => {
    const user = userEvent.setup();
    stubApi((request) =>
      new URL(request.url).pathname === "/api/campaigns/import/check"
        ? Response.json({
            importable: false,
            errors: [
              { file: "pnjs/Elira.md", line: 3, message: "«estado_narrativo» no admite «perdida»" },
              { file: "Campaña.md", message: "falta el nombre" },
            ],
            warnings: [],
          })
        : undefined,
    );
    startList();
    const dialog = await openImport(user);
    pick(dialog);

    await user.click(within(dialog).getByRole("button", { name: "Comprobar" }));

    expect(await within(dialog).findByText("El fichero no se puede importar")).toBeInTheDocument();
    expect(
      within(dialog).getByText("pnjs/Elira.md, línea 3: «estado_narrativo» no admite «perdida»"),
    ).toBeInTheDocument();
    expect(within(dialog).getByText("Campaña.md: falta el nombre")).toBeInTheDocument();
  });

  it("says 'No se ha importado nada' with the errors of a rejected package (FR-017)", async () => {
    const user = userEvent.setup();
    stubApi((request) =>
      new URL(request.url).pathname === "/api/campaigns/import"
        ? problem("package-rejected", 400, {
            errors: [{ file: "pnjs/Elira.md", line: 3, message: "valor no admitido" }],
          })
        : undefined,
    );
    startList();
    const dialog = await openImport(user);
    pick(dialog);

    await user.click(within(dialog).getByRole("button", { name: "Importar" }));

    expect(await within(dialog).findByText("No se ha importado nada")).toBeInTheDocument();
    expect(
      within(dialog).getByText("pnjs/Elira.md, línea 3: valor no admitido"),
    ).toBeInTheDocument();
    expect(within(dialog).getByRole("button", { name: "Importar" })).toBeEnabled();
  });

  it("says 'No se ha importado nada' with the limit when the file is too large (FR-017)", async () => {
    const user = userEvent.setup();
    stubApi((request) =>
      new URL(request.url).pathname === "/api/campaigns/import"
        ? problem("payload-too-large", 413)
        : undefined,
    );
    startList();
    const dialog = await openImport(user);
    pick(dialog);

    await user.click(within(dialog).getByRole("button", { name: "Importar" }));

    expect(await within(dialog).findByText("No se ha importado nada")).toBeInTheDocument();
    expect(within(dialog).getByText("El fichero supera el límite de 1 GB.")).toBeInTheDocument();
  });

  it("shows 'Importando…', closes, opens the new campaign and lists the warnings with 'Entendido' (FR-013)", async () => {
    const user = userEvent.setup();
    let release: (response: Response) => void = () => undefined;
    stubApi((request) => {
      const { pathname } = new URL(request.url);
      if (pathname === "/api/campaigns/import")
        return new Promise<Response>((resolve) => (release = resolve));
      if (request.method === "POST" && pathname === `/api/campaigns/${imported.id}/open`)
        return Response.json(imported);
      if (request.method === "GET" && pathname === `/api/campaigns/${imported.id}`)
        return Response.json({ ...imported, contents: { npcs: 0, locations: 0 } });
      return undefined;
    });
    const { router } = startList();
    const dialog = await openImport(user);
    pick(dialog);

    await user.click(within(dialog).getByRole("button", { name: "Importar" }));

    expect(await within(dialog).findByText("Importando…")).toBeInTheDocument();
    expect(within(dialog).getByRole("button", { name: "Comprobar" })).toBeDisabled();
    expect(within(dialog).getByRole("button", { name: "Importar" })).toBeDisabled();
    release(
      Response.json(
        {
          campaign: imported,
          warnings: [
            {
              file: "pnjs/Varo el Joven.md",
              line: 4,
              message: "no existe «organizaciones/Gremio.md»; no se crea el vínculo",
            },
          ],
        },
        { status: 201 },
      ),
    );

    const warnings = await screen.findByRole("dialog", { name: "Campaña importada con avisos" });
    expect(router.state.location.pathname).toContain(imported.id);
    expect(screen.queryByRole("dialog", { name: "Importar campaña" })).not.toBeInTheDocument();
    expect(
      within(warnings).getByText(
        "pnjs/Varo el Joven.md, línea 4: no existe «organizaciones/Gremio.md»; no se crea el vínculo",
      ),
    ).toBeInTheDocument();
    await user.click(within(warnings).getByRole("button", { name: "Entendido" }));
    await waitFor(() =>
      expect(
        screen.queryByRole("dialog", { name: "Campaña importada con avisos" }),
      ).not.toBeInTheDocument(),
    );
  });
});
