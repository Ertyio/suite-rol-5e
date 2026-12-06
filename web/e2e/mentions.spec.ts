// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

// @T05 @ui scenarios of tests/acceptance/features/mentions/mentions.feature (spec 007 FR-001, FR-002, FR-003),
// run on the production build. Every test creates its own campaign with a unique name.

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

/** A campaign with the location "Puerto Gris" and the NPC "Elira". */
async function createWorld(request: APIRequestContext) {
  const campaignId = await createCampaign(request);
  const locationId = await create(request, campaignId, "locations", { name: "Puerto Gris" });
  const npcId = await create(request, campaignId, "npcs", { name: "Elira" });
  return { campaignId, locationId, npcId };
}

const description = (page: Page) => page.getByRole("textbox", { name: "Descripción" });

test("typing @El suggests entities with their type and says Sin resultados (FR-001)", async ({
  page,
  request,
}) => {
  const { campaignId, locationId } = await createWorld(request);
  await create(request, campaignId, "information", {
    title: "El faro vigilado",
    text: "Elira vigila el faro de Puerto Gris",
  });

  await page.goto(`/campaigns/${campaignId}/locations/${locationId}`);
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");
  await description(page).click();
  await page.keyboard.type("@El");

  const list = page.getByRole("listbox", { name: "Menciones sugeridas" });
  await expect(list.getByRole("option", { name: /Elira/ })).toContainText("PNJ");
  await expect(list.getByRole("option", { name: /El faro vigilado/ })).toContainText("Información");
  await expect(list.getByRole("option", { name: /Puerto Gris/ })).toHaveCount(0);

  await page.keyboard.type("zz");
  await expect(page.getByText("Sin resultados")).toBeVisible();
});

test("choosing a suggestion inserts the mention and it survives a reload (FR-002)", async ({
  page,
  request,
}) => {
  const { campaignId, locationId } = await createWorld(request);

  await page.goto(`/campaigns/${campaignId}/locations/${locationId}`);
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");
  await description(page).click();
  await page.keyboard.type("Aquí manda @eli");
  const elira = page.getByRole("option", { name: /Elira/ });
  await expect(elira).toBeVisible();
  await page.keyboard.press("ArrowDown");
  await expect(elira).toHaveAttribute("aria-selected", "true");
  await page.keyboard.press("Enter");

  await expect(description(page).getByRole("link", { name: "Elira" })).toBeVisible();
  await expect(page.getByRole("listbox")).toHaveCount(0);

  await page.getByLabel("Nombre").first().focus();
  await expect(page.getByRole("status").filter({ hasText: "Guardado" })).toBeVisible();
  await page.reload();
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");
  await expect(description(page).getByRole("link", { name: "Elira" })).toBeVisible();
  await expect(description(page)).toContainText("Aquí manda Elira");
});

test("Escape closes the list and leaves the typed text as plain text (FR-002)", async ({
  page,
  request,
}) => {
  const { campaignId, locationId } = await createWorld(request);

  await page.goto(`/campaigns/${campaignId}/locations/${locationId}`);
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");
  await description(page).click();
  await page.keyboard.type("Aquí manda @eli");
  await expect(page.getByRole("option", { name: /Elira/ })).toBeVisible();
  await page.keyboard.press("Escape");

  await expect(page.getByRole("listbox")).toHaveCount(0);
  await expect(description(page)).toHaveText("Aquí manda @eli");
  await expect(description(page).getByRole("link")).toHaveCount(0);
});

test("pressing a mention opens its sheet (FR-003)", async ({ page, request }) => {
  const { campaignId, locationId, npcId } = await createWorld(request);
  const saved = await request.patch(`/api/campaigns/${campaignId}/locations/${locationId}`, {
    data: { description: `Aquí manda @[Elira](entity:${npcId})` },
  });
  expect(saved.status()).toBe(200);

  await page.goto(`/campaigns/${campaignId}/locations/${locationId}`);
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");
  await description(page).getByRole("link", { name: "Elira" }).click();

  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await expect(page).toHaveURL(new RegExp(`/npcs/${npcId}$`));
});
