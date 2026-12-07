// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test } from "@playwright/test";
import { randomUUID } from "node:crypto";

// @ui scenario "Abrir la búsqueda con el atajo de teclado sin perder la pantalla" of
// tests/acceptance/features/search/search.feature (spec 004 FR-027, FR-028, NFR-006) and the @ui
// scenario of tests/acceptance/features/journeys/connected-world.feature, run on the production build.
// Every test creates its own campaign with a unique name (plan 004 §4, E2E isolation).

test("the search opens with Ctrl+K, opens a result with the keyboard and closes without losing the screen (FR-027)", async ({
  page,
  request,
}) => {
  const campaign = await request.post("/api/campaigns", {
    data: { name: `La Costa Rota ${randomUUID()}` },
  });
  const campaignId = (await campaign.json()).id as string;
  const npc = await request.post(`/api/campaigns/${campaignId}/npcs`, { data: { name: "Elira" } });
  const npcId = (await npc.json()).id as string;
  const location = await request.post(`/api/campaigns/${campaignId}/locations`, {
    data: { name: "Puerto Gris" },
  });
  const locationId = (await location.json()).id as string;

  await page.goto(`/campaigns/${campaignId}/npcs/${npcId}`);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");

  await page.keyboard.press("Control+K");
  const dialog = page.getByRole("dialog", { name: "Buscar" });
  await expect(dialog).toBeVisible();
  const input = dialog.getByRole("combobox", { name: "Texto a buscar" });
  await expect(input).toBeFocused();

  await input.fill("puerto");
  await expect(dialog.getByRole("option", { name: /Puerto Gris/ })).toBeVisible();
  await page.keyboard.press("Enter");

  await expect(page).toHaveURL(new RegExp(`/locations/${locationId}$`));
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");
  await expect(dialog).toBeHidden();

  await page.keyboard.press("Control+K");
  await expect(dialog).toBeVisible();
  await page.keyboard.press("Escape");
  await expect(dialog).toBeHidden();
  await expect(page).toHaveURL(new RegExp(`/locations/${locationId}$`));
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");
});

test("an NPC found by a frequented location shows the field 'Ubicaciones' and a highlight (FR-025, FR-031)", async ({
  page,
  request,
}) => {
  const campaign = await request.post("/api/campaigns", {
    data: { name: `La Costa Rota ${randomUUID()}` },
  });
  const campaignId = (await campaign.json()).id as string;
  const location = await request.post(`/api/campaigns/${campaignId}/locations`, {
    data: { name: "Puerto Gris" },
  });
  const locationId = (await location.json()).id as string;
  const npc = await request.post(`/api/campaigns/${campaignId}/locations/${locationId}/npcs`, {
    data: { name: "Elira" },
  });
  expect(npc.status()).toBe(201);

  await page.goto(`/campaigns/${campaignId}/npcs`);
  await page.getByTestId("search-box").click();
  const dialog = page.getByRole("dialog", { name: "Buscar" });
  await dialog.getByRole("combobox").fill("elira puerto");

  const result = dialog.getByRole("option", { name: /Elira/ });
  await expect(result).toContainText("PNJ");
  await expect(result).toContainText("Ubicaciones");
  await expect(result.locator("mark").first()).toBeVisible();
});

// Spec 010 FR-011 removes the "relaciones" field of spec 009 FR-018, which this test checked ("El resultado separa las
// etiquetas", now rewritten as the @T04 scenario "El resultado de una relación muestra su insignia y sus marcas").
// Until T04 renders relation results, it checks the new behaviour: an entity is no longer found by its labels.
test("an entity is no longer found by the labels of its relations (spec 010 FR-011)", async ({
  page,
  request,
}) => {
  const campaign = await request.post("/api/campaigns", {
    data: { name: `La Costa Rota ${randomUUID()}` },
  });
  const campaignId = (await campaign.json()).id as string;
  const ids: string[] = [];
  for (const name of ["Elira", "Varo"]) {
    const created = await request.post(`/api/campaigns/${campaignId}/npcs`, { data: { name } });
    ids.push((await created.json()).id as string);
  }
  const relation = await request.post(`/api/campaigns/${campaignId}/relations`, {
    data: { sourceId: ids[0], targetId: ids[1], label: "rival de" },
  });
  expect(relation.status()).toBe(201);

  await page.goto(`/campaigns/${campaignId}/npcs`);
  await page.getByTestId("search-box").click();
  const dialog = page.getByRole("dialog", { name: "Buscar" });
  await dialog.getByRole("combobox").fill("rival");

  await expect(dialog.getByText("Sin resultados")).toBeVisible();
  await expect(dialog.getByRole("option", { name: /Elira/ })).toHaveCount(0);
});
