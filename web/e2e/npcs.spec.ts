// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test } from "@playwright/test";
import { randomUUID } from "node:crypto";

// @ui scenarios "Se sugieren roles al escribir" and "Un cambio en la ficha del PNJ se guarda al salir del campo" of tests/acceptance/features/npcs/npcs.feature
// (spec 004 FR-012), run on the production build. Every test creates its own campaign with a unique
// name (plan 004 §4, E2E isolation).

async function createCampaign(request: import("@playwright/test").APIRequestContext) {
  const created = await request.post("/api/campaigns", {
    data: { name: `La Costa Rota ${randomUUID()}` },
  });
  expect(created.status()).toBe(201);
  return (await created.json()).id as string;
}

async function createNpc(
  request: import("@playwright/test").APIRequestContext,
  campaignId: string,
  data: Record<string, unknown>,
) {
  const created = await request.post(`/api/campaigns/${campaignId}/npcs`, { data });
  expect(created.status()).toBe(201);
  return (await created.json()).id as string;
}

test("roles are suggested while typing and a new role is accepted (FR-012)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const npcId = await createNpc(request, campaignId, {
    name: "Elira",
    roles: ["mercader", "informante"],
  });

  await page.goto(`/campaigns/${campaignId}/npcs/${npcId}`);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");

  const roles = page.getByLabel("Roles", { exact: true });
  await roles.fill("mer");
  await expect(page.getByRole("option", { name: "mercader" })).toBeVisible();

  await roles.fill("cartógrafa");
  await roles.press("Enter");
  // The pill, not the dropdown option that may still be open with the same text.
  await expect(
    page.locator(".mantine-Pill-label").getByText("cartógrafa", { exact: true }),
  ).toBeVisible();

  await expect(page.getByRole("status").filter({ hasText: "Guardado" })).toBeVisible();
  const saved = await (await request.get(`/api/campaigns/${campaignId}/npcs/${npcId}`)).json();
  expect(saved.roles).toEqual(["mercader", "informante", "cartógrafa"]);
});

test("a repeated name warns, offers to open the match and asks for a disambiguator (FR-013, FR-014)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  await createNpc(request, campaignId, { name: "Elira" });

  await page.goto(`/campaigns/${campaignId}/npcs`);
  await page.getByRole("button", { name: "Nuevo PNJ" }).click();
  await page.getByLabel("Nombre").fill("elira");
  await page.getByRole("button", { name: "Crear" }).click();

  const dialog = page.getByRole("dialog");
  await expect(dialog.getByTestId("duplicate-matches")).toContainText("Elira");
  await expect(dialog.getByRole("button", { name: "Abrir Elira" })).toBeVisible();

  await dialog.getByLabel("Distintivo del nuevo PNJ").fill("del puerto");
  await dialog.getByRole("button", { name: "Continuar con este distintivo" }).click();

  await expect(page.getByTestId("npc-heading")).toHaveText("elira (del puerto)");
  const list = page.getByTestId("npc-list");
  await expect(list.getByText("Elira", { exact: true })).toBeVisible();
  await expect(list.getByText("elira (del puerto)")).toBeVisible();
});

test("a change in the NPC sheet is saved when leaving the field, without a button (FR-027)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const npcId = await createNpc(request, campaignId, { name: "Elira" });

  await page.goto(`/campaigns/${campaignId}/npcs/${npcId}`);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await expect(page.getByRole("button", { name: "Guardar" })).toHaveCount(0);

  await page.getByRole("textbox", { name: "Descripción" }).fill("Vende mapas falsos");
  await page.getByLabel("Motivaciones").focus();
  await expect(page.getByRole("status").filter({ hasText: "Guardado" })).toBeVisible();

  await page.reload();
  await expect(page.getByRole("textbox", { name: "Descripción" })).toHaveText("Vende mapas falsos");
});
