// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext } from "@playwright/test";
import { randomUUID } from "node:crypto";

// @T06 @ui scenarios of spec 005, run on the production build:
// - npcs/npc-dimensions.feature "Los distintivos de relación y estado se ven en el listado" (FR-008, FR-009)
// - links/attitudes.feature "El bloque de actitud tiene una fila por PJ" (FR-011)
// - secrets/secret-part.feature "La parte secreta se abre plegada cada vez" (FR-018)
// - search/search.feature "El filtro de tipo se mantiene mientras la búsqueda está abierta" (FR-021)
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

async function patch(
  request: APIRequestContext,
  campaignId: string,
  path: string,
  data: Record<string, unknown>,
) {
  const updated = await request.patch(`/api/campaigns/${campaignId}/${path}`, { data });
  expect(updated.status()).toBe(200);
}

test("the NPC list shows stance and status badges and two combinable filters that are not remembered (FR-008, FR-009)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const elira = await create(request, campaignId, "npcs", { name: "Elira" });
  await create(request, campaignId, "npcs", { name: "Brunilda" });
  await patch(request, campaignId, `npcs/${elira}`, {
    partyStance: "ALLY",
    narrativeStatus: "WOUNDED",
  });

  await page.goto(`/campaigns/${campaignId}/npcs`);
  const list = page.getByTestId("npc-list");
  const eliraRow = list.getByRole("listitem").filter({ hasText: "Elira" });
  const brunildaRow = list.getByRole("listitem").filter({ hasText: "Brunilda" });
  await expect(eliraRow).toContainText("Aliado");
  await expect(eliraRow).toContainText("Herido");
  await expect(brunildaRow.getByTestId("npc-stance-badge")).toHaveCount(0);
  await expect(brunildaRow.getByTestId("npc-status-badge")).toHaveCount(0);

  const stance = page.getByLabel("Relación con la party");
  await stance.focus();
  await stance.selectOption({ label: "Aliado" });
  await expect(eliraRow).toBeVisible();
  await expect(brunildaRow).toHaveCount(0);

  await page.getByLabel("Estado", { exact: true }).selectOption({ label: "Muerto" });
  await expect(list).toHaveCount(0);
  await expect(page.getByText("Ningún PNJ coincide con los filtros.")).toBeVisible();

  await page.getByRole("link", { name: "Ubicaciones" }).click();
  await page.getByRole("link", { name: "PNJs" }).click();
  await expect(page.getByLabel("Relación con la party")).toHaveValue("");
  await expect(page.getByLabel("Estado", { exact: true })).toHaveValue("");
});

test("the attitude block has one row per PC, active ones first, and saves a value with its note (FR-011)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const elira = await create(request, campaignId, "npcs", { name: "Elira" });
  const kael = await create(request, campaignId, "player-characters", { name: "Kael" });
  const lyra = await create(request, campaignId, "player-characters", { name: "Lyra" });
  await patch(request, campaignId, `player-characters/${lyra}`, { active: false });
  const set = await request.put(`/api/campaigns/${campaignId}/npcs/${elira}/attitudes/${kael}`, {
    data: { value: "DISTRUSTS" },
  });
  expect(set.status()).toBe(200);

  await page.goto(`/campaigns/${campaignId}/npcs/${elira}`);
  const block = page.getByTestId("attitude-block");
  await expect(block.getByRole("heading", { name: "Actitud hacia los PJs" })).toBeVisible();
  const rows = block.getByTestId("attitude-row");
  await expect(rows).toHaveCount(2);
  await expect(rows.nth(0)).toContainText("Kael");
  await expect(rows.nth(0).getByLabel("Actitud hacia Kael")).toHaveValue("DISTRUSTS");
  await expect(rows.nth(1)).toContainText("Lyra");
  await expect(rows.nth(1).getByTestId("inactive-mark")).toHaveText("Inactivo");
  await expect(rows.nth(1).getByLabel("Actitud hacia Lyra")).toHaveValue("");

  await rows.nth(1).getByLabel("Actitud hacia Lyra").selectOption({ label: "Hostil" });
  const note = rows.nth(1).getByLabel("Nota sobre Lyra");
  await note.fill("Lo ha traicionado");
  await note.press("Enter");
  await expect
    .poll(async () => {
      const saved = await (
        await request.get(`/api/campaigns/${campaignId}/npcs/${elira}/attitudes`)
      ).json();
      return saved.find((a: { pc: { id: string } }) => a.pc.id === lyra)?.note;
    })
    .toBe("Lo ha traicionado");

  await page.reload();
  const lyraRow = page.getByTestId("attitude-row").nth(1);
  await expect(lyraRow.getByLabel("Actitud hacia Lyra")).toHaveValue("HOSTILE");
  await expect(lyraRow.getByLabel("Nota sobre Lyra")).toHaveValue("Lo ha traicionado");
});

test("the secret part is the last block, opens folded every time and unfolds with the keyboard (FR-018)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const elira = await create(request, campaignId, "npcs", {
    name: "Elira",
    description: "Mercader del puerto",
  });
  await patch(request, campaignId, `npcs/${elira}`, { secret: "Es la espía del Culto del Abismo" });

  await page.goto(`/campaigns/${campaignId}/npcs/${elira}`);
  const secret = page.getByTestId("secret-part");
  const toggle = secret.getByRole("button", { name: /Parte secreta/ });
  await expect(toggle).toHaveAttribute("aria-expanded", "false");
  await expect(secret.getByTestId("lock-icon")).toBeVisible();
  await expect(secret.getByRole("textbox")).toHaveCount(0);
  expect(await secret.evaluate((element) => element.nextElementSibling === null)).toBe(true);
  await expect(secret).not.toContainText(/conoce|Solo el DM/i);

  await toggle.focus();
  await page.keyboard.press("Enter");
  await expect(toggle).toHaveAttribute("aria-expanded", "true");
  await expect(secret.getByRole("textbox", { name: "Parte secreta" })).toHaveText(
    "Es la espía del Culto del Abismo",
  );

  await page.reload();
  await expect(page.getByTestId("secret-part").getByRole("button")).toHaveAttribute(
    "aria-expanded",
    "false",
  );
});

test("the search type filter stays chosen while the overlay is open (FR-021)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  await create(request, campaignId, "locations", { name: "Puerto Gris" });
  await create(request, campaignId, "npcs", { name: "Gris Brunilda" });
  await create(request, campaignId, "organizations", { name: "Gris Gremio" });

  await page.goto(`/campaigns/${campaignId}/npcs`);
  await expect(page.getByTestId("campaign-name")).toBeVisible();
  await page.keyboard.press("Control+K");
  const dialog = page.getByRole("dialog", { name: "Buscar" });
  const input = dialog.getByRole("combobox", { name: "Texto a buscar" });
  await expect(input).toBeFocused();

  // Tab order: "Todos", "PNJ", "PJ", "Ubicación", "Organización".
  await page.keyboard.press("Tab");
  await page.keyboard.press("Tab");
  await page.keyboard.press("Tab");
  await page.keyboard.press("Tab");
  await page.keyboard.press("Enter");
  const location = dialog.getByRole("button", { name: "Ubicación" });
  await expect(location).toHaveAttribute("aria-pressed", "true");

  await input.fill("gris");
  const results = dialog.getByRole("listbox", { name: "Resultados de la búsqueda" });
  await expect(results.getByRole("option")).toHaveCount(1);
  await expect(results.getByRole("option", { name: /Puerto Gris/ })).toContainText("Ubicación");

  await input.fill("gremio");
  await expect(location).toHaveAttribute("aria-pressed", "true");
  await expect(dialog.getByTestId("search-empty")).toBeVisible();

  await dialog.getByRole("button", { name: "Todos" }).focus();
  await page.keyboard.press("Enter");
  const organization = results.getByRole("option", { name: /Gris Gremio/ });
  await expect(organization).toBeVisible();
  await expect(organization).toContainText("Organización");
});
