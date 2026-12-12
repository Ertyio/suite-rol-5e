// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

// @T05 @ui scenarios of tests/acceptance/features/filters/filters.feature (spec 017 FR-019 to FR-024, walkthrough 3),
// run on the production build: "Filtrar organizaciones por tipo", "Filtrar PNJs por rol en la lista", "Si nada pasa
// el filtro se puede quitar", "Filtrar ubicaciones muestra la ruta". The search scenario "Buscar con tipo de entidad
// y rol" lives in search.spec.ts. Every test creates its own campaign; the preconditions go through the API.

async function createCampaign(request: APIRequestContext) {
  const created = await request.post("/api/campaigns", {
    data: { name: `La Costa Rota ${randomUUID()}` },
  });
  expect(created.status()).toBe(201);
  return (await created.json()).id as string;
}

async function create(
  request: APIRequestContext,
  campaignId: string,
  resource: string,
  data: Record<string, unknown>,
) {
  const created = await request.post(`/api/campaigns/${campaignId}/${resource}`, { data });
  expect(created.status()).toBe(201);
  return (await created.json()).id as string;
}

async function put(request: APIRequestContext, campaignId: string, path: string) {
  const written = await request.put(`/api/campaigns/${campaignId}/${path}`);
  expect(written.ok()).toBe(true);
}

/** Opens a filter with the keyboard and picks the option whose text is `option`. */
async function choose(page: Page, filter: "Tipo" | "Rol", option: string) {
  const box = page.getByRole("combobox", { name: filter });
  await box.focus();
  await page.keyboard.press("ArrowDown");
  await page.getByRole("option", { name: option }).click();
}

test("filters organizations by type, narrowing the values, and does not remember it (FR-019, FR-023, FR-025)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  await create(request, campaignId, "organizations", {
    name: "Iglesia del Faro",
    types: ["Religión"],
  });
  await create(request, campaignId, "organizations", {
    name: "Templo de la Marea",
    types: ["religión", "culto"],
  });
  await create(request, campaignId, "organizations", {
    name: "Gremio de Mercaderes",
    types: ["gremio"],
  });

  await page.goto(`/campaigns/${campaignId}/organizations`);
  const list = page.getByTestId("organization-list");
  await expect(list.getByRole("link", { name: "Gremio de Mercaderes" })).toBeVisible();

  const filter = page.getByRole("combobox", { name: "Tipo" });
  await filter.click();
  await filter.fill("rel");
  await expect(page.getByRole("option", { name: "Religión (2)" })).toBeVisible();
  await expect(page.getByRole("option", { name: "gremio (1)" })).toHaveCount(0);
  await page.getByRole("option", { name: "Religión (2)" }).click();

  await expect(list.getByRole("link", { name: "Iglesia del Faro" })).toBeVisible();
  await expect(list.getByRole("link", { name: "Templo de la Marea" })).toBeVisible();
  await expect(list.getByRole("link", { name: "Gremio de Mercaderes" })).toHaveCount(0);

  // Leave the section and come back: the filter starts empty.
  const sections = page.getByRole("navigation", { name: "Secciones de la campaña" });
  await sections.getByRole("link", { name: "PNJs" }).click();
  await expect(page.getByTestId("section-npcs")).toBeVisible();
  await sections.getByRole("link", { name: "Organizaciones" }).click();
  await expect(
    page.getByTestId("organization-list").getByRole("link", { name: "Gremio de Mercaderes" }),
  ).toBeVisible();
  await expect(page.getByRole("combobox", { name: "Tipo" })).toHaveValue("");
  await expect(page.getByRole("button", { name: /Religión/ })).toHaveCount(0);
});

/** The campaign of "La Costa Rota" with the classes Herrero and Forjador de ecos (a specialization of Herrero). */
async function smithsCampaign(request: APIRequestContext) {
  const campaignId = await createCampaign(request);
  const herrero = await create(request, campaignId, "character-classes", { name: "Herrero" });
  const forjador = await create(request, campaignId, "character-classes", {
    name: "Forjador de ecos",
  });
  await put(request, campaignId, `character-classes/${forjador}/parents/${herrero}`);
  const elira = await create(request, campaignId, "npcs", { name: "Elira" });
  await put(request, campaignId, `npcs/${elira}/classes/${herrero}`);
  const aldren = await create(request, campaignId, "npcs", { name: "Duque Aldren" });
  await put(request, campaignId, `npcs/${aldren}/classes/${forjador}`);
  return campaignId;
}

test("filters NPCs by role in the list (FR-020, FR-021)", async ({ page, request }) => {
  const campaignId = await smithsCampaign(request);

  await page.goto(`/campaigns/${campaignId}/npcs`);
  const list = page.getByTestId("npc-list");
  await expect(list.getByRole("link", { name: /Duque Aldren/ })).toBeVisible();

  await page.getByRole("combobox", { name: "Rol" }).click();
  await expect(page.getByRole("option", { name: "Herrero (1)" })).toBeVisible();
  await page.getByRole("option", { name: "Herrero (1)" }).click();

  await expect(list.getByRole("link", { name: /Elira/ })).toBeVisible();
  await expect(list.getByRole("link", { name: /Duque Aldren/ })).toHaveCount(0);
});

test("when nothing passes the filters, 'Quitar filtros' brings the list back (FR-023)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const elira = await create(request, campaignId, "npcs", {
    name: "Elira",
    roles: ["Herrero"],
  });
  const patched = await request.patch(`/api/campaigns/${campaignId}/npcs/${elira}`, {
    data: { partyStance: "ALLY" },
  });
  expect(patched.ok()).toBe(true);

  await page.goto(`/campaigns/${campaignId}/npcs`);
  const list = page.getByTestId("npc-list");
  await expect(list.getByRole("link", { name: /Elira/ })).toBeVisible();
  await page.getByLabel("Relación con la party").selectOption({ label: "Enemigo" });
  await choose(page, "Rol", "Herrero (1)");

  await expect(page.getByText("Nada con ese filtro.")).toBeVisible();
  await page.getByRole("button", { name: "Quitar filtros" }).click();
  await expect(list.getByRole("link", { name: /Elira/ })).toBeVisible();
  await expect(page.getByLabel("Relación con la party")).toHaveValue("");
});

test("filtering locations shows them flat with their path, and the tree comes back without the filter (FR-022)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const costa = await create(request, campaignId, "locations", {
    name: "La Costa Rota",
    types: ["región"],
  });
  const puerto = await create(request, campaignId, "locations", {
    name: "Puerto Gris",
    types: ["puerto"],
    parentId: costa,
  });
  await create(request, campaignId, "locations", {
    name: "Faro Viejo",
    types: ["faro"],
    parentId: puerto,
  });

  await page.goto(`/campaigns/${campaignId}/locations`);
  await expect(page.getByRole("tree")).toBeVisible();
  await choose(page, "Tipo", "puerto (1)");

  const flat = page.getByTestId("location-filtered-list");
  await expect(flat.getByText("Puerto Gris", { exact: true })).toBeVisible();
  await expect(flat.getByText("La Costa Rota › Puerto Gris")).toBeVisible();
  await expect(page.getByRole("tree")).toHaveCount(0);

  // Backspace in the empty search box removes the chosen value.
  await page.getByRole("combobox", { name: "Tipo" }).focus();
  await page.keyboard.press("Backspace");
  await expect(page.getByRole("tree")).toBeVisible();
  await expect(page.getByTestId("location-filtered-list")).toHaveCount(0);
});
