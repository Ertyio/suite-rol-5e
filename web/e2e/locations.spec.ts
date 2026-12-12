// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext } from "@playwright/test";
import { randomUUID } from "node:crypto";

// @ui scenarios of tests/acceptance/features/locations/locations.feature (spec 004 FR-017, FR-020,
// FR-027) run on the production build, plus the frequented locations of the NPC sheet (FR-021, spec §8
// "Adding frequented locations"). Every test creates its own campaign with a unique name (plan 004 §4,
// E2E isolation).

async function createCampaign(request: APIRequestContext) {
  const created = await request.post("/api/campaigns", {
    data: { name: `La Costa Rota ${randomUUID()}` },
  });
  expect(created.status()).toBe(201);
  return (await created.json()).id as string;
}

async function createLocation(
  request: APIRequestContext,
  campaignId: string,
  name: string,
  parentId?: string,
) {
  const created = await request.post(`/api/campaigns/${campaignId}/locations`, {
    data: { name, ...(parentId ? { parentId } : {}) },
  });
  expect(created.status()).toBe(201);
  return (await created.json()).id as string;
}

test("the tree unfolds and folds with the keyboard (FR-020)", async ({ page, request }) => {
  const campaignId = await createCampaign(request);
  const puerto = await createLocation(request, campaignId, "Puerto Gris");
  await createLocation(request, campaignId, "La Sirena Varada", puerto);

  await page.goto(`/campaigns/${campaignId}/locations`);
  const node = page.getByRole("treeitem", { name: "Puerto Gris", exact: true });
  await expect(node).toHaveAttribute("aria-expanded", "false");
  await expect(page.getByRole("treeitem", { name: "La Sirena Varada" })).toHaveCount(0);

  await node.focus();
  await page.keyboard.press("ArrowRight");
  await expect(node).toHaveAttribute("aria-expanded", "true");
  await expect(node.getByRole("treeitem", { name: "La Sirena Varada" })).toBeVisible();

  await page.keyboard.press("ArrowLeft");
  await expect(node).toHaveAttribute("aria-expanded", "false");
  await expect(page.getByRole("treeitem", { name: "La Sirena Varada" })).toHaveCount(0);
});

test("a location is moved by dragging it in the tree, and back to the root (FR-017)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const puerto = await createLocation(request, campaignId, "Puerto Gris");
  await createLocation(request, campaignId, "Reino de Marea");
  await createLocation(request, campaignId, "La Sirena Varada", puerto);

  await page.goto(`/campaigns/${campaignId}/locations`);
  const row = (name: string) =>
    page.getByRole("treeitem", { name, exact: true }).locator("> div").first();

  await row("Puerto Gris").dragTo(row("Reino de Marea"));

  const reino = page.getByRole("treeitem", { name: "Reino de Marea", exact: true });
  await expect(reino.getByRole("treeitem", { name: "Puerto Gris", exact: true })).toBeVisible();
  await expect(page.getByTestId("location-path")).toContainText("Reino de Marea › Puerto Gris");

  await row("Puerto Gris").dragTo(page.getByTestId("location-root-drop"));

  await expect(page.getByTestId("location-path")).toHaveText(/Ruta:\s*Puerto Gris$/);
  await expect(
    page.getByTestId("location-tree").locator('> [aria-label="Puerto Gris"]'),
  ).toHaveCount(1);
  await expect(reino.getByRole("treeitem", { name: "Puerto Gris", exact: true })).toHaveCount(0);

  const moved = await (
    await request.get(`/api/campaigns/${campaignId}/locations/${puerto}`)
  ).json();
  expect(moved.parentId ?? null).toBeNull();
});

test("a location dropped inside its own contents shows the cycle message (FR-019)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const puerto = await createLocation(request, campaignId, "Puerto Gris");
  await createLocation(request, campaignId, "La Sirena Varada", puerto);

  await page.goto(`/campaigns/${campaignId}/locations/${puerto}`);
  const puertoNode = page.getByRole("treeitem", { name: "Puerto Gris", exact: true });
  await expect(puertoNode).toHaveAttribute("aria-expanded", "false");
  await puertoNode.focus();
  await page.keyboard.press("ArrowRight");
  await puertoNode
    .locator("> div")
    .first()
    .dragTo(
      puertoNode.getByRole("treeitem", { name: "La Sirena Varada" }).locator("> div").first(),
    );

  await expect(page.getByRole("alert")).toContainText(
    "Una ubicación no puede estar dentro de sí misma ni de una de las ubicaciones que contiene.",
  );
});

test("a change in the location sheet is saved when leaving the field, without a button (FR-027)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const id = await createLocation(request, campaignId, "Puerto Gris");

  await page.goto(`/campaigns/${campaignId}/locations/${id}`);
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");
  await expect(page.getByRole("button", { name: "Guardar" })).toHaveCount(0);

  await page.getByRole("textbox", { name: "Descripción" }).fill("Puerto pesquero");
  await page.getByLabel("Nombre").focus();
  await expect(page.getByRole("status").filter({ hasText: "Guardado" })).toBeVisible();

  await page.reload();
  await expect(page.getByRole("textbox", { name: "Descripción" })).toHaveText("Puerto pesquero");
});

test("an NPC adds and removes frequented locations with one searchable selector (FR-021)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const puerto = await createLocation(request, campaignId, "Puerto Gris");
  await createLocation(request, campaignId, "La Sirena Varada", puerto);
  await createLocation(request, campaignId, "Bahía, del Faro");
  const npc = await request.post(`/api/campaigns/${campaignId}/npcs`, { data: { name: "Elira" } });
  const npcId = (await npc.json()).id as string;

  await page.goto(`/campaigns/${campaignId}/npcs/${npcId}`);
  await page.getByRole("button", { name: "Añadir ubicación" }).click();
  const selector = page.getByRole("combobox", { name: "Ubicación" });
  await selector.fill("sirena");
  await page.getByRole("option", { name: "Puerto Gris › La Sirena Varada" }).click();

  const list = page.getByTestId("npc-locations");
  await expect(list.getByText("Puerto Gris › La Sirena Varada")).toBeVisible();
  await expect(selector).toHaveCount(0);
  const saved = await (
    await request.get(`/api/campaigns/${campaignId}/npcs/${npcId}/frequented-locations`)
  ).json();
  expect(saved).toHaveLength(1);

  await page.getByRole("button", { name: "Añadir ubicación" }).click();
  await selector.fill("faro");
  await page.getByRole("option", { name: "Bahía, del Faro" }).click();
  await expect(list.getByText("Bahía, del Faro")).toBeVisible();

  await page.getByRole("button", { name: "Quitar La Sirena Varada" }).click();
  await expect(list.getByText("Puerto Gris › La Sirena Varada")).toHaveCount(0);
  await expect(list.getByText("Bahía, del Faro")).toBeVisible();
});

test("a location sheet lists its NPCs, with the contained ones on request, and creates one here (FR-022, FR-023)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const puerto = await createLocation(request, campaignId, "Puerto Gris");
  const sirena = await createLocation(request, campaignId, "La Sirena Varada", puerto);
  const npc = await request.post(`/api/campaigns/${campaignId}/locations/${sirena}/npcs`, {
    data: { name: "Elira" },
  });
  expect(npc.status()).toBe(201);

  await page.goto(`/campaigns/${campaignId}/locations/${puerto}`);
  // An editable group without items is one line, with no empty-state text (spec 011 FR-004).
  await expect(page.getByRole("heading", { name: "PNJs que la frecuentan" })).toBeVisible();
  await expect(page.getByTestId("location-npcs")).toHaveCount(0);
  await expect(page.getByText("Ningún PNJ frecuenta esta ubicación.")).toHaveCount(0);
  // The organizations block has a control with the same name (spec 005 FR-015): pick the people's one, which sits
  // above "PNJs que la frecuentan" and "PJs que la conocen" (spec 011 FR-010), outside the organizations' group.
  await page
    .getByLabel("Incluir las ubicaciones contenidas")
    .and(page.locator(':not([aria-label="Organizaciones que operan aquí"] *)'))
    .check();
  await expect(page.getByTestId("location-npcs")).toContainText("Elira");
  await expect(page.getByTestId("location-npcs")).toContainText("en La Sirena Varada");

  await page.getByRole("button", { name: "Crear PNJ aquí" }).click();
  await page.getByRole("dialog").getByLabel("Nombre").fill("Brunilda");
  await page.getByRole("dialog").getByRole("button", { name: "Crear" }).click();
  await expect(page.getByTestId("location-npcs")).toContainText("Brunilda");
});
