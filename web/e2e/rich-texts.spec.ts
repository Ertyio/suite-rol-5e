// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext } from "@playwright/test";
import { randomUUID } from "node:crypto";

// @T05 @ui scenarios of tests/acceptance/features/texts/rich-texts.feature (spec 006 FR-014, FR-015, NFR-007),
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

test("formatting with the toolbar is saved as Markdown and survives a reload (FR-014)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const npcId = await create(request, campaignId, "npcs", { name: "Elira" });

  await page.goto(`/campaigns/${campaignId}/npcs/${npcId}`);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");

  const description = page.getByRole("textbox", { name: "Descripción" });
  await description.click();
  await page.keyboard.type("Contrabandista");
  await page.keyboard.press("Shift+Home");
  await page.getByRole("button", { name: "Negrita" }).click();
  await expect(description.locator("strong")).toHaveText("Contrabandista");

  await page.getByLabel("Nombre").focus();
  await expect(page.getByRole("status").filter({ hasText: "Guardado" })).toBeVisible();
  const saved = await (await request.get(`/api/campaigns/${campaignId}/npcs/${npcId}`)).json();
  expect(saved.description).toBe("**Contrabandista**");

  await page.reload();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await expect(description.locator("strong")).toHaveText("Contrabandista");
});

test("Markdown shortcuts make a heading and a list (FR-014)", async ({ page, request }) => {
  const campaignId = await createCampaign(request);
  const id = await create(request, campaignId, "locations", { name: "Puerto Gris" });

  await page.goto(`/campaigns/${campaignId}/locations/${id}`);
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");

  const description = page.getByRole("textbox", { name: "Descripción" });
  await description.click();
  await page.keyboard.type("## Faro");
  await page.keyboard.press("Enter");
  await page.keyboard.type("- Cuatro pisos");
  await expect(description.getByRole("heading", { level: 2, name: "Faro" })).toBeVisible();
  await expect(description.getByRole("listitem")).toHaveText(["Cuatro pisos"]);
});

test("a javascript: link is not followed and HTML stays text (FR-015, NFR-007)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const text = "Mira [esto](javascript:alert(1)) y <script>alert(2)</script>";
  const npcId = await create(request, campaignId, "npcs", { name: "Elira", description: text });

  const dialogs: string[] = [];
  page.on("dialog", (dialog) => {
    dialogs.push(dialog.message());
    void dialog.dismiss();
  });

  await page.goto(`/campaigns/${campaignId}/npcs/${npcId}`);
  const description = page.getByRole("textbox", { name: "Descripción" });
  await expect(description).toContainText("<script>alert(2)</script>");
  await expect(description.getByText("esto", { exact: false })).toBeVisible();
  await expect(description.locator("a")).toHaveCount(0);
  await expect(description.locator("script")).toHaveCount(0);

  // Opening the sheet never saves it: the stored text is untouched.
  await page.getByLabel("Nombre").focus();
  const saved = await (await request.get(`/api/campaigns/${campaignId}/npcs/${npcId}`)).json();
  expect(saved.description).toBe(text);
  expect(dialogs).toEqual([]);
});
