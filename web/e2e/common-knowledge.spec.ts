// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

// @T06 @ui scenarios of spec 008, run on the production build:
// - knowledge/common-knowledge.feature "La fila muestra Añadir, Actualizar o al día" (FR-011, FR-012),
//   "El diálogo ofrece Todos y Los activos" (FR-014) and
//   "El conocimiento común del PJ está plegado y tiene una pestaña por fuente" (FR-016, FR-017)
// - journeys/common-knowledge.feature "Escribir el conocimiento común del gremio, dárselo a Kael desde su
//   ficha y verlo en su conocimiento común" (FR-008, FR-011, FR-012, FR-017)
// Keyboard-driven where it applies (NFR-006). Every test creates its own campaign with a unique name.

const GUILD_TEXT = "Los miembros se saludan con tres golpes";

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

async function writeBlock(
  request: APIRequestContext,
  campaignId: string,
  sourceId: string,
  text: string,
) {
  const put = await request.put(
    `/api/campaigns/${campaignId}/common-knowledge/blocks/${sourceId}`,
    {
      data: { text },
    },
  );
  expect(put.status()).toBe(200);
}

async function addMember(
  request: APIRequestContext,
  campaignId: string,
  organizationId: string,
  pcId: string,
) {
  const put = await request.put(
    `/api/campaigns/${campaignId}/organizations/${organizationId}/members/${pcId}`,
  );
  expect(put.status()).toBe(204);
}

async function giveCopy(
  request: APIRequestContext,
  campaignId: string,
  sourceId: string,
  pcIds: string[],
) {
  const post = await request.post(`/api/campaigns/${campaignId}/common-knowledge/copies`, {
    data: { sourceId, pcIds },
  });
  expect(post.status()).toBe(200);
}

async function typeInBlock(page: Page, text: string) {
  const block = page.getByRole("region", { name: "Conocimiento común" });
  const editor = block.getByRole("textbox", { name: "Conocimiento común" });
  await editor.click();
  await page.keyboard.type(text);
  // Leaving the editor saves it.
  await page.getByRole("textbox", { name: "Nombre" }).focus();
  await expect(block.getByRole("button", { name: "Actualizar conocimiento común" })).toBeEnabled();
  return block;
}

test("the PC's row shows Añadir, Actualizar or the up-to-date text (FR-011, FR-012)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const kael = await create(request, campaignId, "player-characters", { name: "Kael" });
  const gremio = await create(request, campaignId, "organizations", { name: "Gremio de la Marea" });
  await addMember(request, campaignId, gremio, kael);
  await writeBlock(request, campaignId, gremio, GUILD_TEXT);

  await page.goto(`/campaigns/${campaignId}/player-characters/${kael}`);
  await page.getByRole("tab", { name: /Organizaciones/ }).click();
  const row = page.getByTestId("pc-membership").filter({ hasText: "Gremio de la Marea" });
  const add = row.getByRole("button", { name: "Añadir conocimiento común" });
  await expect(add).toBeVisible();
  // Keyboard only: focus the button and press Enter.
  await add.focus();
  await page.keyboard.press("Enter");
  await expect(row.getByText("Conocimiento común al día")).toBeVisible();
  await expect(row.getByRole("button", { name: /conocimiento común/i })).toHaveCount(0);

  await writeBlock(request, campaignId, gremio, "Los miembros se saludan con un silbido");
  await page.goto(`/campaigns/${campaignId}/player-characters/${kael}`);
  await page.getByRole("tab", { name: /Organizaciones/ }).click();
  await expect(
    page
      .getByTestId("pc-membership")
      .filter({ hasText: "Gremio de la Marea" })
      .getByRole("button", { name: "Actualizar conocimiento común" }),
  ).toBeVisible();
});

test("the dialog offers Todos and Los activos (FR-014)", async ({ page, request }) => {
  const campaignId = await createCampaign(request);
  await create(request, campaignId, "player-characters", { name: "Kael" });
  await create(request, campaignId, "player-characters", { name: "Mira" });
  const lyra = await create(request, campaignId, "player-characters", { name: "Lyra" });
  const patched = await request.patch(`/api/campaigns/${campaignId}/player-characters/${lyra}`, {
    data: { active: false },
  });
  expect(patched.status()).toBe(200);
  const gremio = await create(request, campaignId, "organizations", { name: "Gremio de la Marea" });
  await writeBlock(request, campaignId, gremio, GUILD_TEXT);

  await page.goto(`/campaigns/${campaignId}/organizations/${gremio}`);
  const block = page.getByRole("region", { name: "Conocimiento común" });
  await expect(block.getByText("Sin asignar")).toBeVisible();
  await block.getByRole("button", { name: "Actualizar conocimiento común" }).click();

  const dialog = page.getByRole("dialog");
  const rows = dialog.getByTestId("common-knowledge-pc");
  await expect(rows).toHaveCount(3);
  for (const name of ["Kael", "Mira", "Lyra"]) {
    await expect(dialog.getByRole("checkbox", { name })).not.toBeChecked();
  }
  await expect(rows.filter({ hasText: "Lyra" }).getByTestId("inactive-mark")).toBeVisible();
  await expect(rows.nth(2)).toContainText("Lyra");

  await dialog.getByRole("button", { name: "Los activos" }).click();
  await expect(dialog.getByRole("checkbox", { name: "Kael" })).toBeChecked();
  await expect(dialog.getByRole("checkbox", { name: "Mira" })).toBeChecked();
  await expect(dialog.getByRole("checkbox", { name: "Lyra" })).not.toBeChecked();

  await dialog.getByRole("button", { name: "Todos" }).click();
  await expect(dialog.getByRole("checkbox", { name: "Lyra" })).toBeChecked();

  await dialog.getByRole("button", { name: "Actualizar", exact: true }).click();
  await expect(dialog).toBeHidden();
  await expect(block.getByRole("button", { name: /Asignado a 3 PJs/ })).toBeVisible();
});

test("the PC's common knowledge is folded and has one tab per source (FR-016, FR-017)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const kael = await create(request, campaignId, "player-characters", { name: "Kael" });
  const gremio = await create(request, campaignId, "organizations", { name: "Gremio de la Marea" });
  const puerto = await create(request, campaignId, "locations", { name: "Puerto Gris" });
  await writeBlock(request, campaignId, gremio, GUILD_TEXT);
  await writeBlock(request, campaignId, puerto, "Todos saben que el faro lleva años apagado");
  await giveCopy(request, campaignId, gremio, [kael]);
  await giveCopy(request, campaignId, puerto, [kael]);

  await page.goto(`/campaigns/${campaignId}/player-characters/${kael}`);
  await page.getByRole("tab", { name: "Ficha" }).click();
  const toggle = page.getByRole("button", { name: "Conocimiento común (2)" });
  await expect(toggle).toHaveAttribute("aria-expanded", "false");
  await expect(page.getByRole("tab", { name: /Gremio de la Marea/ })).toHaveCount(0);

  await toggle.focus();
  await page.keyboard.press("Enter");
  const tabs = page.getByRole("tab", { name: /Gremio de la Marea|Puerto Gris/ });
  await expect(tabs).toHaveCount(2);
  await expect(tabs.nth(0)).toContainText("Gremio de la Marea");
  await expect(tabs.nth(1)).toContainText("Puerto Gris");
  const panel = page.getByRole("tabpanel", { name: /Gremio de la Marea/ });
  await expect(panel).toContainText(GUILD_TEXT);
  await expect(panel.getByRole("button", { name: "Quitar" })).toBeVisible();

  await panel.getByRole("button", { name: "Quitar" }).click();
  await page.getByRole("dialog").getByRole("button", { name: "Quitar" }).click();
  await expect(page.getByRole("button", { name: "Conocimiento común (1)" })).toBeVisible();
});

test("write the guild's common knowledge, give it to Kael from his sheet and see it in his common knowledge (FR-008, FR-011, FR-012, FR-017)", async ({
  page,
}) => {
  const name = `La Costa Rota ${randomUUID()}`;

  await page.goto("/");
  await page.getByRole("button", { name: "Nueva campaña" }).click();
  await page.getByLabel("Nombre").fill(name);
  await page.getByRole("button", { name: "Guardar" }).click();
  await page.getByRole("button", { name: `Abrir campaña ${name}` }).click();
  await expect(page.getByTestId("campaign-name")).toHaveText(name);
  const sideBar = page.getByRole("navigation");

  await sideBar.getByRole("link", { name: "Organizaciones" }).click();
  await page.getByRole("button", { name: "Nueva organización" }).click();
  await page.getByRole("dialog").getByLabel("Nombre").fill("Gremio de la Marea");
  await page.getByRole("dialog").getByRole("button", { name: "Crear" }).click();
  await expect(page.getByTestId("organization-heading")).toHaveText("Gremio de la Marea");
  const block = await typeInBlock(page, GUILD_TEXT);
  await expect(block.getByText("Sin asignar")).toBeVisible();

  await sideBar.getByRole("link", { name: "PJs", exact: true }).click();
  await page.getByRole("button", { name: "Nuevo PJ" }).click();
  await page.getByRole("dialog").getByLabel("Nombre").fill("Kael");
  await page.getByRole("dialog").getByRole("button", { name: "Crear" }).click();
  await expect(page.getByTestId("pc-heading")).toHaveText("Kael");

  await page.getByRole("tab", { name: /Organizaciones/ }).click();
  await page.getByRole("button", { name: "Añadir organización" }).click();
  await page.keyboard.type("Gremio");
  await page.getByRole("option", { name: "Gremio de la Marea" }).click();
  const row = page.getByTestId("pc-membership").filter({ hasText: "Gremio de la Marea" });
  await row.getByRole("button", { name: "Añadir conocimiento común" }).click();
  await expect(row.getByText("Conocimiento común al día")).toBeVisible();

  await page.getByRole("tab", { name: "Ficha" }).click();
  await page.getByRole("button", { name: "Conocimiento común (1)" }).click();
  const tab = page.getByRole("tab", { name: /Gremio de la Marea/ });
  await expect(tab).toBeVisible();
  await expect(page.getByRole("tabpanel", { name: /Gremio de la Marea/ })).toContainText(
    GUILD_TEXT,
  );

  await page.goto(page.url().replace(/player-characters\/.*/, "organizations"));
  await page.getByRole("link", { name: "Gremio de la Marea" }).click();
  await expect(page.getByTestId("organization-heading")).toHaveText("Gremio de la Marea");
  await expect(
    page
      .getByRole("region", { name: "Conocimiento común" })
      .getByRole("button", { name: /Asignado a 1 PJ$/ }),
  ).toBeVisible();
});
