// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test } from "@playwright/test";
import { randomUUID } from "node:crypto";

// @ui scenario "El botón de eliminar se activa al escribir el nombre" of
// tests/acceptance/features/campaigns/campaigns.feature (spec 004 FR-008), run on the production
// build. Every test creates its own campaign with a unique name (plan 004 §4, E2E isolation).
//
// The scenario's precondition ("con 2 PNJs y 1 ubicación") is created through the API; since spec 005 FR-026 the
// dialog also shows the zero counts of PCs and organizations.

test("the delete button enables only when the exact name is typed (FR-008)", async ({
  page,
  request,
}) => {
  const name = `La Costa Rota ${randomUUID()}`;
  const created = await request.post("/api/campaigns", { data: { name } });
  expect(created.status()).toBe(201);
  const { id } = await created.json();
  for (const npcName of ["Elira", "Brunilda"]) {
    const npc = await request.post(`/api/campaigns/${id}/npcs`, { data: { name: npcName } });
    expect(npc.status()).toBe(201);
  }
  const location = await request.post(`/api/campaigns/${id}/locations`, {
    data: { name: "Puerto Gris" },
  });
  expect(location.status()).toBe(201);

  await page.goto("/");
  await page.getByRole("button", { name: `Eliminar campaña ${name}` }).click();

  const dialog = page.getByRole("dialog");
  await expect(dialog.getByTestId("delete-contents")).toHaveText(
    "Contiene 0 PJs, 2 PNJs, 1 ubicación, 0 organizaciones, 0 clases u oficios, 0 conceptos del mundo, 0 objetos y 0 informaciones.",
  );
  const submit = dialog.getByRole("button", { name: "Eliminar definitivamente" });
  await expect(submit).toBeDisabled();

  const confirm = dialog.getByLabel("Escribe el nombre de la campaña para confirmar");
  await confirm.fill(name.toLowerCase());
  await expect(submit).toBeDisabled();

  await confirm.fill(name);
  await expect(submit).toBeEnabled();
});

test("a campaign is created, opened into its shell and deleted from the list", async ({ page }) => {
  const name = `Tumbas de Sal ${randomUUID()}`;

  await page.goto("/");
  await page.getByRole("button", { name: "Nueva campaña" }).click();
  await page.getByLabel("Nombre").fill(name);
  await page.getByRole("button", { name: "Guardar" }).click();
  await expect(page.getByRole("heading", { name })).toBeVisible();

  await page.getByRole("button", { name: `Abrir campaña ${name}` }).click();
  await expect(page).toHaveURL(/\/campaigns\/[^/]+\/npcs$/);
  await expect(page.getByTestId("campaign-name")).toHaveText(name);
  await expect(page.getByTestId("search-box")).toBeVisible();
  await expect(page.getByTestId("ai-menu-slot")).toBeEmpty();

  await page.getByRole("link", { name: "Campañas" }).click();
  await page.getByRole("button", { name: `Eliminar campaña ${name}` }).click();
  await page.getByLabel("Escribe el nombre de la campaña para confirmar").fill(name);
  await page.getByRole("button", { name: "Eliminar definitivamente" }).click();
  await expect(page.getByRole("heading", { name })).toBeHidden();
});
