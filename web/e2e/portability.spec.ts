// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type Download, type Page } from "@playwright/test";
import { readFileSync } from "node:fs";
import { tabTo } from "./keyboard";
import {
  editedPackage,
  exampleWorld,
  exportedPackage,
  zipFile,
  type ExampleWorld,
} from "./portabilityFixtures";
import { readZip } from "./zip";

// @T05 @ui scenarios of spec 013, run on the production build:
// - portability/export.feature: "Exportar campaña descarga un .zip"
// - portability/import.feature: "Comprobar sin importar", "Comprobar separa los errores de los avisos",
//   "Importar abre la campaña nueva", "Avisos tras importar", "Un fichero con errores no se importa",
//   "Exportar e importar solo con el teclado"
// - journeys/portability.feature: walkthrough cases 1-3 ("Copia de seguridad de La Costa Rota", "La restauro en otro
//   ordenador", "La edito a mano y me equivoco")
// Every test builds its own example world (a campaign "La Costa Rota <uuid>") through the API; the packages are
// exported by the app and edited or built in the test, and the download is read from the `download` event. The
// imported copy is named "<name> (importada)".

const importButton = (page: Page) => page.getByRole("button", { name: "Importar campaña" });
const importDialog = (page: Page) => page.getByRole("dialog", { name: "Importar campaña" });
const warningsDialog = (page: Page) =>
  page.getByRole("dialog", { name: "Campaña importada con avisos" });
const exportButton = (page: Page) => page.getByRole("button", { name: "Exportar campaña" });
const heading = (page: Page, name: string) => page.getByRole("heading", { name, exact: true });

async function openCampaign(page: Page, world: ExampleWorld) {
  await page.goto(`/campaigns/${world.campaignId}/npcs`);
  await expect(page.getByTestId("campaign-name")).toHaveText(world.name);
}

async function openImportDialog(page: Page) {
  await page.goto("/");
  await importButton(page).click();
  await expect(importDialog(page)).toBeVisible();
}

async function chooseFile(page: Page, name: string, buffer: Buffer) {
  const chooser = page.waitForEvent("filechooser");
  await importDialog(page).getByRole("button", { name: "Elegir fichero" }).click();
  await (await chooser).setFiles(zipFile(name, buffer));
  await expect(importDialog(page).getByTestId("import-file-name")).toHaveText(name);
}

async function downloaded(download: Download) {
  return readZip(readFileSync(await download.path()));
}

/** Holds the answers of `pattern` until `release()`, so a busy state can be looked at. */
async function hold(page: Page, pattern: string) {
  let release: () => void = () => undefined;
  const gate = new Promise<void>((resolve) => (release = resolve));
  await page.route(pattern, async (route) => {
    await gate;
    await route.continue();
  });
  return release;
}

function hasLink(text: string, label: string, path: string) {
  return [path, encodeURI(path), `<${path}>`].some((target) =>
    text.includes(`[${label}](${target})`),
  );
}

async function openNpc(page: Page, name: string) {
  await page
    .getByRole("navigation", { name: "Secciones de la campaña" })
    .getByRole("link", { name: "PNJs", exact: true })
    .click();
  await page
    .getByRole("link")
    .filter({ has: page.getByText(name, { exact: true }) })
    .click();
  await expect(page.getByTestId("npc-heading")).toHaveText(name);
}

async function openPc(page: Page, name: string) {
  await page
    .getByRole("navigation", { name: "Secciones de la campaña" })
    .getByRole("link", { name: "PJs", exact: true })
    .click();
  await page
    .getByRole("link")
    .filter({ has: page.getByText(name, { exact: true }) })
    .click();
  await expect(page.getByTestId("pc-heading")).toHaveText(name);
}

test("Exportar campaña downloads a .zip (FR-001)", async ({ page, request }) => {
  // @T05 export.feature "Exportar campaña descarga un .zip"
  const world = await exampleWorld(request);
  await openCampaign(page, world);
  await expect(exportButton(page)).toBeVisible();
  const release = await hold(page, "**/export");

  const download = page.waitForEvent("download");
  await exportButton(page).click();
  await expect(exportButton(page)).toBeDisabled();
  await expect(exportButton(page)).toHaveAttribute("data-loading", "true");
  release();

  const file = await download;
  expect(file.suggestedFilename()).toBe(`${world.name}.zip`);
  const files = await downloaded(file);
  expect(files.has("Campaña.md")).toBe(true);
  expect([...files.keys()].some((path) => path.startsWith("pnjs/"))).toBe(true);
  await expect(exportButton(page)).toBeEnabled();
});

test("Comprobar checks a package without importing it (FR-013, FR-016)", async ({
  page,
  request,
}) => {
  // @T05 import.feature "Comprobar sin importar"
  const world = await exampleWorld(request);
  const bytes = await exportedPackage(request, world.campaignId);

  await openImportDialog(page);
  const dialog = importDialog(page);
  await expect(dialog.getByRole("button", { name: "Elegir fichero" })).toBeVisible();
  await expect(dialog.getByText("o arrastra un fichero aquí")).toBeVisible();
  await expect(dialog.getByRole("button", { name: "Comprobar" })).toBeDisabled();
  await expect(dialog.getByRole("button", { name: "Importar", exact: true })).toBeDisabled();

  await chooseFile(page, `${world.name}.zip`, bytes);
  await expect(dialog.getByRole("button", { name: "Comprobar" })).toBeEnabled();
  await expect(dialog.getByRole("button", { name: "Importar", exact: true })).toBeEnabled();
  await dialog.getByRole("button", { name: "Comprobar" }).click();

  await expect(dialog.getByText("El fichero se puede importar")).toBeVisible();
  await page.goto("/");
  await expect(heading(page, world.name)).toBeVisible();
  await expect(heading(page, world.importedName)).toHaveCount(0);
});

test("Comprobar keeps the warnings apart from the errors (FR-016)", async ({ page, request }) => {
  // @T05 import.feature "Comprobar separa los errores de los avisos"
  const world = await exampleWorld(request);
  const bytes = editedPackage(await exportedPackage(request, world.campaignId), (files) => {
    const elira = files.get("pnjs/Elira.md") ?? "";
    expect(elira).toContain("estado_narrativo: vivo");
    files.set(
      "pnjs/Elira.md",
      elira.replace("estado_narrativo: vivo", "estado_narrativo: perdida"),
    );
    files.set(
      "pnjs/Varo el Joven.md",
      "---\ntipo: pnj\nnombre: Varo el Joven\nmiembro_de: [organizaciones/Gremio.md]\n---\n",
    );
  });

  await openImportDialog(page);
  const dialog = importDialog(page);
  await chooseFile(page, "Con error y aviso.zip", bytes);
  await dialog.getByRole("button", { name: "Comprobar" }).click();

  await expect(dialog.getByText("El fichero no se puede importar")).toBeVisible();
  const errors = dialog.getByRole("list", { name: "Errores" });
  await expect(errors).toContainText(
    "«estado_narrativo» no admite «perdida». Valores: vivo, herido, desaparecido, muerto",
  );
  await expect(errors).not.toContainText("Varo el Joven");
  await expect(dialog.getByRole("heading", { name: "Avisos" })).toBeVisible();
  await expect(dialog.getByRole("list", { name: "Avisos" })).toHaveText(
    "pnjs/Varo el Joven.md, línea 4: no existe «organizaciones/Gremio.md»; no se crea el vínculo",
  );
});

test("Importar opens the new campaign (FR-013, FR-014, FR-015)", async ({ page, request }) => {
  // @T05 import.feature "Importar abre la campaña nueva"
  const world = await exampleWorld(request);
  const bytes = await exportedPackage(request, world.campaignId);

  await openImportDialog(page);
  await chooseFile(page, `${world.name}.zip`, bytes);
  const release = await hold(page, "**/api/campaigns/import");
  await importDialog(page).getByRole("button", { name: "Importar", exact: true }).click();

  await expect(importDialog(page).getByText("Importando…")).toBeVisible();
  await expect(importDialog(page).getByRole("button", { name: "Comprobar" })).toBeDisabled();
  await expect(
    importDialog(page).getByRole("button", { name: "Importar", exact: true }),
  ).toBeDisabled();
  release();

  await expect(importDialog(page)).toHaveCount(0);
  await expect(page.getByTestId("campaign-name")).toHaveText(world.importedName);
  await page.getByRole("link", { name: "Campañas", exact: true }).click();
  await expect(heading(page, world.name)).toBeVisible();
  await expect(heading(page, world.importedName)).toBeVisible();
});

test("Avisos tras importar lists the warnings in the opened campaign (FR-013, FR-019)", async ({
  page,
  request,
}) => {
  // @T05 import.feature "Avisos tras importar"
  const world = await exampleWorld(request);
  const bytes = editedPackage(await exportedPackage(request, world.campaignId), (files) => {
    files.set(
      "pnjs/Varo el Joven.md",
      "---\ntipo: pnj\nnombre: Varo el Joven\nmiembro_de: [organizaciones/Gremio.md]\n---\n",
    );
  });

  await openImportDialog(page);
  await chooseFile(page, "Con aviso.zip", bytes);
  await importDialog(page).getByRole("button", { name: "Importar", exact: true }).click();

  await expect(page.getByTestId("campaign-name")).toHaveText(world.importedName);
  const warnings = warningsDialog(page);
  await expect(warnings).toBeVisible();
  await expect(warnings).toContainText(
    "pnjs/Varo el Joven.md, línea 4: no existe «organizaciones/Gremio.md»; no se crea el vínculo",
  );
  await warnings.getByRole("button", { name: "Entendido" }).click();
  await expect(warnings).toHaveCount(0);
  await expect(page.getByTestId("campaign-name")).toHaveText(world.importedName);
});

test("Un fichero con errores no se importa (FR-013, FR-017)", async ({ page, request }) => {
  // @T05 import.feature "Un fichero con errores no se importa"
  const world = await exampleWorld(request);
  const bytes = editedPackage(await exportedPackage(request, world.campaignId), (files) => {
    const elira = files.get("pnjs/Elira.md") ?? "";
    expect(elira).toContain("estado_narrativo: vivo");
    files.set(
      "pnjs/Elira.md",
      elira.replace("estado_narrativo: vivo", "estado_narrativo: perdida"),
    );
  });

  await openImportDialog(page);
  await chooseFile(page, "Con error.zip", bytes);
  await importDialog(page).getByRole("button", { name: "Importar", exact: true }).click();

  const dialog = importDialog(page);
  await expect(dialog.getByText("No se ha importado nada")).toBeVisible();
  await expect(dialog).toContainText("pnjs/Elira.md, línea");
  await expect(dialog).toContainText(
    "«estado_narrativo» no admite «perdida». Valores: vivo, herido, desaparecido, muerto",
  );
  await page.keyboard.press("Escape");
  await expect(dialog).toHaveCount(0);
  await expect(heading(page, world.name)).toBeVisible();
  await expect(heading(page, world.importedName)).toHaveCount(0);
});

test("Exportar e importar solo con el teclado (NFR-006)", async ({ page, request }) => {
  // @T05 import.feature "Exportar e importar solo con el teclado"
  const world = await exampleWorld(request);
  const bytes = await exportedPackage(request, world.campaignId);

  await openCampaign(page, world);
  await tabTo(page, exportButton(page));
  const download = page.waitForEvent("download");
  await page.keyboard.press("Enter");
  expect((await download).suggestedFilename()).toBe(`${world.name}.zip`);

  await page.goto("/");
  await expect(heading(page, world.name)).toBeVisible();
  await tabTo(page, importButton(page));
  await page.keyboard.press("Enter");
  const dialog = importDialog(page);
  await expect(dialog).toBeVisible();
  // Waiting for the chooser turns on its interception asynchronously; a key press (unlike a click, which first checks
  // its target) can reach the page before that, and the chooser is then lost. Start waiting well before Enter.
  const chooser = page.waitForEvent("filechooser");
  await expect
    .poll(() => page.evaluate(() => document.activeElement?.closest("[role=dialog]") !== null))
    .toBe(true);

  await tabTo(page, dialog.getByRole("button", { name: "Elegir fichero" }));
  await page.keyboard.press("Enter");
  await (await chooser).setFiles(zipFile(`${world.name}.zip`, bytes));
  await expect(dialog.getByTestId("import-file-name")).toHaveText(`${world.name}.zip`);

  await tabTo(page, dialog.getByRole("button", { name: "Comprobar" }));
  await page.keyboard.press("Enter");
  await expect(dialog.getByText("El fichero se puede importar")).toBeVisible();

  await tabTo(page, dialog.getByRole("button", { name: "Importar", exact: true }));
  await page.keyboard.press("Enter");
  await expect(page.getByTestId("campaign-name")).toHaveText(world.importedName);
});

test("walkthrough 1: backup of La Costa Rota (FR-001-FR-010)", async ({ page, request }) => {
  // @T05 journeys/portability.feature "Copia de seguridad de La Costa Rota"
  const world = await exampleWorld(request);
  await openCampaign(page, world);

  const download = page.waitForEvent("download");
  await exportButton(page).click();
  const file = await download;
  expect(file.suggestedFilename()).toBe(`${world.name}.zip`);
  const files = await downloaded(file);
  const text = (path: string) => {
    const bytes = files.get(path);
    expect(bytes, `${path} is in the package`).toBeDefined();
    return (bytes as Buffer).toString("utf8");
  };

  const campaign = text("Campaña.md");
  expect(campaign).toContain("Una costa de naufragios y gremios.");
  for (const section of ["PJs", "PNJs", "Ubicaciones"]) expect(campaign).toContain(section);
  expect(hasLink(campaign, "Elira", "pnjs/Elira.md")).toBe(true);

  const elira = text("pnjs/Elira.md");
  expect(elira).toContain("![Retrato](../imagenes/elira.png)");
  const header = elira.split("---")[1] ?? "";
  expect(header).toContain("tipo: pnj");
  expect(header).toContain("nombre: Elira");
  expect(header).toMatch(
    /frecuenta:\s*\n\s*- id: \S+\s*\n\s*destino: ubicaciones\/Puerto Gris\.md/,
  );
  expect(header).toMatch(/\bid: [0-9a-f-]{36}/);
  expect(elira).toMatch(/## Descripción[\s\S]*\[Puerto Gris\]\(.*Puerto(%20| )Gris\.md>?\)/);
  expect(files.has("ubicaciones/Puerto Gris.md")).toBe(true);
  expect(elira).toContain("## Secreto (solo DM)");
  expect(elira).toContain("Debe dinero al Gremio.");
  const lastSection = [...elira.matchAll(/^## .*$/gm)].pop()?.[0];
  expect(lastSection).toBe("## Vínculos (generado: se ignora al importar)");

  const kael = text("pjs/Kael.md");
  expect(kael).toContain("## Lo que sabe");
  expect(kael).toContain("Gremio de Mercaderes");
  expect(kael).toContain("Comercian con sal y especias.");
});

test("walkthrough 2: restoring it elsewhere (FR-013-FR-015, FR-020)", async ({ page, request }) => {
  // @T05 journeys/portability.feature "La restauro en otro ordenador"
  const world = await exampleWorld(request);
  const bytes = await exportedPackage(request, world.campaignId);

  await openImportDialog(page);
  await chooseFile(page, `${world.name}.zip`, bytes);
  await importDialog(page).getByRole("button", { name: "Importar", exact: true }).click();
  await expect(importDialog(page)).toHaveCount(0);
  await expect(page.getByTestId("campaign-name")).toHaveText(world.importedName);

  await openNpc(page, "Elira");
  await expect(page.getByTestId("sheet-portrait").getByTestId("portrait-image")).toBeVisible();
  const description = page.getByRole("textbox", { name: "Descripción" });
  await expect(description).toContainText("Puerto Gris");
  await expect(description.locator("[data-mention-id]", { hasText: "Puerto Gris" })).toBeVisible();

  await page
    .getByRole("navigation", { name: "Secciones de la campaña" })
    .getByRole("link", { name: "Relaciones" })
    .click();
  await expect(
    page.locator('[data-testid="relation-row"][data-title="Elira — hermana de → Varo"]'),
  ).toBeVisible();

  await openPc(page, "Kael");
  await page.getByRole("tab", { name: "Ficha" }).click();
  await page.getByRole("button", { name: /^Conocimiento común \(/ }).click();
  const panel = page.getByRole("tabpanel", { name: /Gremio de Mercaderes/ });
  await expect(panel).toContainText("Comercian con sal y especias.");
  await expect(panel).not.toContainText("Desactualizado");

  await page.getByRole("link", { name: "Campañas", exact: true }).click();
  await expect(heading(page, world.name)).toBeVisible();
  await expect(heading(page, world.importedName)).toBeVisible();
});

test("walkthrough 3: editing it by hand and getting it wrong (FR-013, FR-016-FR-019)", async ({
  page,
  request,
}) => {
  // @T05 journeys/portability.feature "La edito a mano y me equivoco"
  const world = await exampleWorld(request);
  const original = await exportedPackage(request, world.campaignId);
  let stateLine = 0;
  const edit = (state: string) =>
    editedPackage(original, (files) => {
      const elira = files.get("pnjs/Elira.md") ?? "";
      expect(elira).toContain("estado_narrativo: vivo");
      stateLine = elira.split("\n").indexOf("estado_narrativo: vivo") + 1;
      files.set(
        "pnjs/Elira.md",
        elira
          .replace(
            /## Descripción\n[\s\S]*?(?=\n## )/,
            "## Descripción\n\nAhora vive en el faro.\n",
          )
          .replace("estado_narrativo: vivo", `estado_narrativo: ${state}`),
      );
      files.set(
        "pnjs/Varo el Joven.md",
        "---\ntipo: pnj\nnombre: Varo el Joven\nmiembro_de: [organizaciones/Gremio.md]\n---\n",
      );
    });
  const warning =
    "pnjs/Varo el Joven.md, línea 4: no existe «organizaciones/Gremio.md»; no se crea el vínculo";

  await openImportDialog(page);
  const dialog = importDialog(page);
  await chooseFile(page, "Editada.zip", edit("perdida"));
  await dialog.getByRole("button", { name: "Comprobar" }).click();
  await expect(dialog).toContainText(`pnjs/Elira.md, línea ${stateLine}:`);
  await expect(dialog).toContainText(
    "«estado_narrativo» no admite «perdida». Valores: vivo, herido, desaparecido, muerto",
  );

  await chooseFile(page, "Editada.zip", edit("desaparecido"));
  await dialog.getByRole("button", { name: "Comprobar" }).click();
  await expect(dialog.getByText("El fichero se puede importar")).toBeVisible();
  await expect(dialog).toContainText(warning);
  await dialog.getByRole("button", { name: "Importar", exact: true }).click();

  await expect(page.getByTestId("campaign-name")).toHaveText(world.importedName);
  const warnings = warningsDialog(page);
  await expect(warnings).toContainText(warning);
  await warnings.getByRole("button", { name: "Entendido" }).click();
  await expect(warnings).toHaveCount(0);

  await openNpc(page, "Elira");
  await expect(page.getByRole("textbox", { name: "Descripción" })).toHaveText(
    "Ahora vive en el faro.",
  );
  await expect(page.getByLabel("Estado narrativo")).toHaveValue("MISSING");

  await openNpc(page, "Varo el Joven");
  await expect(page.getByTestId("npc-organizations").getByRole("link")).toHaveCount(0);
});
