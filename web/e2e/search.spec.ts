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

// Spec 010 FR-011 removes the "relaciones" field of spec 009 FR-018: a relation is a result of its own. The entity
// is no longer found by the labels of its relations; the relation is.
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

  const results = dialog.getByTestId("search-result");
  await expect(results).toHaveCount(1);
  await expect(results.first().getByTestId("relation-result-title")).toHaveAttribute(
    "data-title",
    "Elira — rival de → Varo",
  );
  await expect(results.first().getByText("PNJ", { exact: true })).toHaveCount(0);
});

test("the result of a relation shows its badge and marks (spec 010 FR-011)", async ({
  page,
  request,
}) => {
  // @ui "El resultado de una relación muestra su insignia y sus marcas"
  const campaign = await request.post("/api/campaigns", {
    data: { name: `La Costa Rota ${randomUUID()}` },
  });
  const campaignId = (await campaign.json()).id as string;
  const create = async (resource: string, name: string) => {
    const created = await request.post(`/api/campaigns/${campaignId}/${resource}`, {
      data: { name },
    });
    return (await created.json()).id as string;
  };
  const elira = await create("npcs", "Elira");
  const gremio = await create("organizations", "Gremio");
  const member = await request.put(
    `/api/campaigns/${campaignId}/organizations/${gremio}/members/${elira}`,
  );
  expect(member.ok()).toBe(true);
  const free = await request.post(`/api/campaigns/${campaignId}/relations`, {
    data: { sourceId: elira, targetId: gremio, label: "maestra en", draft: true },
  });
  expect(free.status()).toBe(201);

  await page.goto(`/campaigns/${campaignId}/npcs`);
  await page.getByTestId("search-box").click();
  const dialog = page.getByRole("dialog", { name: "Buscar" });
  await dialog.getByRole("combobox").fill("maestra");

  const result = dialog.getByTestId("search-result").filter({
    has: page.locator('[data-title="Elira — maestra en → Gremio"]'),
  });
  await expect(result).toBeVisible();
  await expect(result.getByText("Relación", { exact: true })).toBeVisible();
  await expect(result.getByTestId("typed-chip")).toHaveText("miembro de");
  await expect(result.getByText("Borrador", { exact: true })).toBeVisible();
  // No entity result names the field "relaciones" any more.
  await expect(dialog.getByTestId("search-fragment")).toHaveCount(0);
  await expect(dialog.getByText("relaciones:")).toHaveCount(0);
});

test("opening a relation from the search filters the section (spec 010 FR-011)", async ({
  page,
  request,
}) => {
  // @ui "Abrir una relación desde la búsqueda filtra la sección"
  const campaign = await request.post("/api/campaigns", {
    data: { name: `La Costa Rota ${randomUUID()}` },
  });
  const campaignId = (await campaign.json()).id as string;
  const ids: Record<string, string> = {};
  for (const name of ["Elira", "Varo", "Mira"]) {
    const created = await request.post(`/api/campaigns/${campaignId}/npcs`, { data: { name } });
    ids[name] = (await created.json()).id as string;
  }
  const relate = async (source: string, target: string, label: string, inverseLabel?: string) => {
    const created = await request.post(`/api/campaigns/${campaignId}/relations`, {
      data: { sourceId: ids[source], targetId: ids[target], label, inverseLabel },
    });
    expect(created.status()).toBe(201);
  };
  await relate("Elira", "Varo", "hermana de", "hermano de");
  await relate("Varo", "Mira", "teme a");

  await page.goto(`/campaigns/${campaignId}/npcs`);
  await expect(page.getByTestId("campaign-name")).toBeVisible();
  await page.keyboard.press("Control+K");
  const dialog = page.getByRole("dialog", { name: "Buscar" });
  await dialog.getByRole("button", { name: "Relaciones" }).click();
  await dialog.getByRole("combobox").fill("hermano de");

  const results = dialog.getByTestId("search-result");
  await expect(results).toHaveCount(1);
  await expect(results.first().getByTestId("relation-result-title")).toHaveAttribute(
    "data-title",
    "Varo — hermano de → Elira",
  );
  await expect(results.first().getByText("Relación", { exact: true })).toBeVisible();
  await expect(dialog.getByRole("option", { name: /^Elira|^Varo/ })).toHaveCount(0);

  await page.keyboard.press("Enter");
  await expect(dialog).toHaveCount(0);
  const url = new URL(page.url());
  expect(url.pathname).toBe(`/campaigns/${campaignId}/relations`);
  expect(url.searchParams.get("entity")).toBe(ids.Varo);
  expect(url.searchParams.get("other")).toBe(ids.Elira);
  await expect(page.getByTestId("relation-row")).toHaveCount(1);
  await expect(
    page.locator('[data-testid="relation-row"][data-title="Varo — hermano de → Elira"]'),
  ).toBeVisible();
});
