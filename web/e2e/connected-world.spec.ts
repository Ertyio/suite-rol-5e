// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test } from "@playwright/test";
import { randomUUID } from "node:crypto";

// @ui scenario "Crear Puerto Gris, crear Elira desde allí y encontrarla buscando" of
// tests/acceptance/features/journeys/connected-world.feature (spec 004 FR-001, FR-015, FR-021,
// FR-022, FR-024, FR-027), run on the production build, driving only the UI.

test("create Puerto Gris, create Elira from there and find her by searching", async ({ page }) => {
  const name = `La Costa Rota ${randomUUID()}`;

  await page.goto("/");
  await page.getByRole("button", { name: "Nueva campaña" }).click();
  await page.getByLabel("Nombre").fill(name);
  await page.getByRole("button", { name: "Guardar" }).click();
  await page.getByRole("button", { name: `Abrir campaña ${name}` }).click();
  await expect(page.getByTestId("campaign-name")).toHaveText(name);
  await expect(page.getByTestId("search-box")).toBeVisible();

  await page.getByRole("navigation").getByRole("link", { name: "Ubicaciones" }).click();
  await page.getByRole("button", { name: "Nueva ubicación", exact: true }).click();
  await page.getByRole("dialog").getByLabel("Nombre").fill("Puerto Gris");
  await page.getByRole("dialog").getByRole("button", { name: "Crear" }).click();
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");

  await page.getByRole("button", { name: "Crear PNJ aquí" }).click();
  await page.getByRole("dialog").getByLabel("Nombre").fill("Elira");
  await page.getByRole("dialog").getByRole("button", { name: "Crear" }).click();
  await expect(page.getByTestId("location-npcs")).toContainText("Elira");

  await page.keyboard.press("Control+K");
  const dialog = page.getByRole("dialog", { name: "Buscar" });
  await dialog.getByRole("combobox").fill("elira");
  const result = dialog.getByRole("option", { name: /Elira/ });
  await expect(result).toBeVisible();

  await result.click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await expect(page.getByTestId("npc-locations")).toContainText("Puerto Gris");
});

// @ui scenario "Registrar a Kael, ver la desconfianza de Elira y encontrar al Gremio de la Marea" of the same
// feature (spec 005 FR-002, FR-010, FR-011, FR-014, FR-019, FR-024, FR-025), run on the production build,
// driving only the UI.

test("register Kael, see Elira's distrust and find the Gremio de la Marea", async ({ page }) => {
  const name = `La Costa Rota ${randomUUID()}`;

  await page.goto("/");
  await page.getByRole("button", { name: "Nueva campaña" }).click();
  await page.getByLabel("Nombre").fill(name);
  await page.getByRole("button", { name: "Guardar" }).click();
  await page.getByRole("button", { name: `Abrir campaña ${name}` }).click();
  await expect(page.getByTestId("campaign-name")).toHaveText(name);
  const sideBar = page.getByRole("navigation");
  await expect(sideBar.getByRole("link")).toHaveText([
    "PJs",
    "PNJs",
    "Ubicaciones",
    "Organizaciones",
    "Clases y oficios",
    "Conceptos del mundo",
    "Objetos",
    "Información",
    "Relaciones",
    "Imágenes",
  ]);

  await sideBar.getByRole("link", { name: "PJs", exact: true }).click();
  await page.getByRole("button", { name: "Nuevo PJ" }).click();
  await page.getByRole("dialog").getByLabel("Nombre").fill("Kael");
  await page.getByRole("dialog").getByRole("button", { name: "Crear" }).click();
  await expect(page.getByTestId("pc-heading")).toHaveText("Kael");
  await expect(page.getByRole("tab", { name: "Ficha" })).toHaveAttribute("aria-selected", "true");

  await sideBar.getByRole("link", { name: "PNJs" }).click();
  await page.getByRole("button", { name: "Nuevo PNJ" }).click();
  await page.getByRole("dialog").getByLabel("Nombre").fill("Elira");
  await page.getByRole("dialog").getByRole("button", { name: "Crear" }).click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  const block = page.getByTestId("attitude-block");
  await block.getByLabel("Actitud hacia Kael").selectOption({ label: "Desconfía" });
  const noted = page.waitForResponse(
    (response) =>
      response.request().method() === "PUT" &&
      response.url().includes("/attitudes/") &&
      (response.request().postData() ?? "").includes("Le debe dinero"),
  );
  await block.getByLabel("Nota sobre Kael").fill("Le debe dinero");
  await block.getByLabel("Nota sobre Kael").press("Enter");
  expect((await noted).status()).toBe(200);

  await sideBar.getByRole("link", { name: "Organizaciones" }).click();
  await page.getByRole("button", { name: "Nueva organización" }).click();
  await page.getByRole("dialog").getByLabel("Nombre").fill("Gremio de la Marea");
  await page.getByRole("dialog").getByRole("button", { name: "Crear" }).click();
  await expect(page.getByTestId("organization-heading")).toHaveText("Gremio de la Marea");
  await page.getByRole("button", { name: "Añadir miembro" }).click();
  await page.keyboard.type("eli");
  await page.getByRole("option", { name: "Elira" }).click();
  await expect(page.getByTestId("organization-members")).toContainText("Elira");

  await sideBar.getByRole("link", { name: "PJs", exact: true }).click();
  await page.getByTestId("pc-list-active").getByRole("link", { name: /Kael/ }).click();
  await expect(page.getByTestId("highlights-empty")).toContainText("estrella");
  await page.getByRole("tab", { name: "PNJs (1)" }).click();
  const relation = page.getByTestId("pc-attitude");
  await expect(relation).toContainText("Elira");
  await expect(relation).toContainText("Desconfía");

  await page.keyboard.press("Control+K");
  const dialog = page.getByRole("dialog", { name: "Buscar" });
  const input = dialog.getByRole("combobox", { name: "Texto a buscar" });
  await input.fill("elira gremio");
  await expect(dialog.getByRole("option", { name: /Elira/ })).toBeVisible();

  await input.fill("marea");
  // Elira also matches "marea" through her organization, so pick the result that starts with the badge.
  const result = dialog.getByRole("option", { name: /^Organización Gremio de la Marea/ });
  await expect(result).toBeVisible();
  await expect(result).toContainText("Organización");
  await result.click();
  await expect(page.getByTestId("organization-heading")).toHaveText("Gremio de la Marea");
  await expect(page.getByTestId("organization-members")).toContainText("Elira");
});

// @ui scenario "Apuntar el rumor del puerto, vincularlo a Puerto Gris y encontrarlo desde la vista" of the same
// feature (spec 006 FR-004, FR-005, FR-009, FR-011, FR-012, FR-013, FR-016), run on the production build,
// driving only the UI.

test("note the harbour rumour, link it to Puerto Gris and find it from the view", async ({
  page,
}) => {
  const name = `La Costa Rota ${randomUUID()}`;
  const text = "Dicen que el faro de Puerto Gris lleva dos noches apagado y nadie sabe por qué";
  const shown = "Dicen que el faro de Puerto Gris lleva dos noches apagado y…";

  await page.goto("/");
  await page.getByRole("button", { name: "Nueva campaña" }).click();
  await page.getByLabel("Nombre").fill(name);
  await page.getByRole("button", { name: "Guardar" }).click();
  await page.getByRole("button", { name: `Abrir campaña ${name}` }).click();
  await expect(page.getByTestId("campaign-name")).toHaveText(name);
  const sideBar = page.getByRole("navigation");

  await sideBar.getByRole("link", { name: "Ubicaciones" }).click();
  await page.getByRole("button", { name: "Nueva ubicación", exact: true }).click();
  await page.getByRole("dialog").getByLabel("Nombre").fill("Puerto Gris");
  await page.getByRole("dialog").getByRole("button", { name: "Crear" }).click();
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");

  await sideBar.getByRole("link", { name: "Información" }).click();
  await page.getByRole("button", { name: "Nueva información", exact: true }).click();
  const dialog = page.getByRole("dialog");
  await dialog.getByRole("textbox", { name: "Texto" }).click();
  await page.keyboard.type(text);
  await dialog.getByRole("button", { name: "Crear" }).click();
  await expect(page.getByTestId("information-heading")).toHaveText(shown);

  await page.getByRole("switch", { name: "Creencia o rumor" }).check();
  await page.getByRole("button", { name: "Vincular a…" }).click();
  await page.getByRole("combobox", { name: "Entidad a la que vincular" }).fill("Puerto");
  await page.getByRole("option", { name: /Puerto Gris/ }).click();
  const about = page.getByRole("region", { name: "Vinculada a" });
  await expect(about).toContainText("Puerto Gris");
  await expect(page.getByTestId("information-heading")).toBeVisible();
  await expect(
    page.getByRole("region", { name: /^Ficha de Dicen/ }).getByTestId("information-marks"),
  ).toContainText("Rumor");

  await sideBar.getByRole("link", { name: "Información" }).click();
  await page.getByRole("radiogroup", { name: "Rumor" }).getByText("Solo rumores").click();
  const row = page.getByTestId("information-list").getByRole("listitem");
  await expect(row).toHaveCount(1);
  await expect(row).toContainText(shown);
  await expect(row).toContainText("Rumor");
  await expect(row).toContainText("Puerto Gris");

  await page.keyboard.press("Control+K");
  const search = page.getByRole("dialog", { name: "Buscar" });
  await search.getByRole("combobox").fill("faro");
  const result = search.getByRole("option", { name: /Dicen que el faro/ });
  await expect(result).toContainText("Información");
  await expect(result).toContainText("Rumor");
});

// @ui scenario "Mencionar a Elira en el rumor del puerto, abrir su ficha desde la mención y verla en Mencionada en"
// of the same feature (spec 007 FR-001, FR-002, FR-003, FR-006), run on the production build, driving only the UI.

test("mention Elira in the harbour rumour, open her sheet from it and see it in Mencionada en", async ({
  page,
}) => {
  const name = `La Costa Rota ${randomUUID()}`;

  await page.goto("/");
  await page.getByRole("button", { name: "Nueva campaña" }).click();
  await page.getByLabel("Nombre").fill(name);
  await page.getByRole("button", { name: "Guardar" }).click();
  await page.getByRole("button", { name: `Abrir campaña ${name}` }).click();
  await expect(page.getByTestId("campaign-name")).toHaveText(name);
  const sideBar = page.getByRole("navigation");

  await sideBar.getByRole("link", { name: "PNJs" }).click();
  await page.getByRole("button", { name: "Nuevo PNJ" }).click();
  await page.getByRole("dialog").getByLabel("Nombre").fill("Elira");
  await page.getByRole("dialog").getByRole("button", { name: "Crear" }).click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");

  await sideBar.getByRole("link", { name: "Información" }).click();
  await page.getByRole("button", { name: "Nueva información", exact: true }).click();
  const dialog = page.getByRole("dialog");
  await dialog.getByRole("textbox", { name: "Texto" }).click();
  await page.keyboard.type("Dicen que @eli");
  await expect(page.getByRole("option", { name: /Elira/ })).toBeVisible();
  await page.keyboard.press("ArrowDown");
  await page.keyboard.press("Enter");
  await page.keyboard.type(" vigila el faro");
  await dialog.getByRole("button", { name: "Crear" }).click();

  await expect(page.getByTestId("information-heading")).toHaveText(
    "Dicen que Elira vigila el faro",
  );
  const text = page.getByRole("textbox", { name: "Texto" });
  const mention = text.getByRole("link", { name: "Elira" });
  await expect(mention).toBeVisible();

  await mention.click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  const mentioned = page.getByRole("region", { name: "Mencionada en" });
  await expect(mentioned).toContainText("Dicen que Elira vigila el faro");
  await expect(
    mentioned.getByRole("link", { name: "Dicen que Elira vigila el faro" }),
  ).toBeVisible();
});
