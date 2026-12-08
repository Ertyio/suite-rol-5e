// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext } from "@playwright/test";
import { randomUUID } from "node:crypto";

// @T05 @ui scenarios of spec 008, run on the production build:
// - character-classes/character-classes.feature "La sección lista las clases y oficios" (FR-001)
// - player-characters/roles-and-known-locations.feature "Crear una clase u oficio desde los roles" (FR-006)
// Keyboard-driven where it applies (NFR-006). Every test creates its own campaign with a unique name.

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

test("the section lists the classes and trades alphabetically and creating one opens its sheet (FR-001)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  await create(request, campaignId, "character-classes", { name: "Pícaro" });
  await create(request, campaignId, "character-classes", { name: "Bardo" });

  await page.goto(`/campaigns/${campaignId}/npcs`);
  await page.getByRole("link", { name: "Clases y oficios" }).click();
  const list = page.getByTestId("class-list");
  await expect(list.getByRole("link")).toHaveText(["Bardo", "Pícaro"]);

  await page.getByRole("button", { name: "Nueva clase u oficio" }).click();
  await page.getByRole("textbox", { name: "Nombre" }).fill("Alquimista");
  await page.keyboard.press("Enter");
  await expect(page.getByTestId("class-heading")).toHaveText("Alquimista");
  await expect(list.getByRole("link")).toHaveText(["Alquimista", "Bardo", "Pícaro"]);
  await expect(page.getByTestId("class-holders")).toHaveCount(0);
  // A read-only group without items is not shown (spec 011 FR-004): no empty-state text either.
  await expect(page.getByRole("region", { name: "La tienen" })).toHaveCount(0);
  await expect(page.getByText("Nadie la tiene todavía.")).toHaveCount(0);
});

test("a class created from the roles field is a chip with its badge before the free roles and opens its sheet (FR-006)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const pcId = await create(request, campaignId, "player-characters", {
    name: "Borin",
    roles: ["mercenario"],
  });

  await page.goto(`/campaigns/${campaignId}/player-characters/${pcId}`);
  await page.getByRole("tab", { name: "Ficha" }).click();
  const roles = page.getByRole("textbox", { name: "Roles" });
  await roles.fill("Pícaro");
  const create_ = page.getByRole("option", { name: "Crear clase u oficio «Pícaro»" });
  await expect(create_).toBeVisible();
  // Keyboard only: arrows to the option, Enter to choose it.
  await page.keyboard.press("ArrowDown");
  await page.keyboard.press("Enter");

  const chip = page.getByTestId("class-chip");
  await expect(chip).toContainText("Clase u oficio");
  await expect(chip).toContainText("Pícaro");
  const pills = page.locator(".mantine-Pill-root");
  await expect(pills.first()).toContainText("Pícaro");
  await expect(pills.nth(1)).toContainText("mercenario");

  await chip.getByRole("link", { name: "Abrir la ficha de Pícaro" }).click();
  await expect(page.getByTestId("class-heading")).toHaveText("Pícaro");
  await expect(
    page.getByTestId("class-holders").getByRole("link", { name: "Borin" }),
  ).toBeVisible();
});
