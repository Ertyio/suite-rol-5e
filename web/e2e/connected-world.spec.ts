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
