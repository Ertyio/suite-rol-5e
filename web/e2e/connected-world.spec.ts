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
