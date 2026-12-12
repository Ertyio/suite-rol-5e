// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { runPendingTimers } from "./keyboard";

// @T07 @ui scenarios of spec 005, run on the production build:
// - player-characters/player-characters.feature "El grupo de inactivos aparece plegado" (FR-002, FR-003),
//   "Las relaciones del PJ se agrupan en pestañas plegables" (FR-024), "La ficha del PJ se abre en Destacadas"
//   and "Tras crear un PJ la ficha se abre en Ficha" (FR-025)
// - links/memberships.feature "Añadir un miembro con el selector buscable" (FR-016)
// - campaigns/campaigns.feature "El diálogo de eliminar muestra los cuatro recuentos" (FR-026)
// Keyboard-driven where it applies (NFR-006). Every test creates its own campaign with a unique name.

async function createCampaign(request: APIRequestContext) {
  const name = `La Costa Rota ${randomUUID()}`;
  const created = await request.post("/api/campaigns", { data: { name } });
  expect(created.status()).toBe(201);
  return { id: (await created.json()).id as string, name };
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

async function setAttitude(
  request: APIRequestContext,
  campaignId: string,
  npcId: string,
  pcId: string,
  data: Record<string, unknown>,
) {
  const put = await request.put(`/api/campaigns/${campaignId}/npcs/${npcId}/attitudes/${pcId}`, {
    data,
  });
  expect(put.status()).toBe(200);
}

async function addMember(
  request: APIRequestContext,
  campaignId: string,
  organizationId: string,
  memberId: string,
) {
  const put = await request.put(
    `/api/campaigns/${campaignId}/organizations/${organizationId}/members/${memberId}`,
  );
  expect(put.status()).toBe(204);
}

test("the inactive group is folded, opens with the keyboard and a PC moves back when checked active (FR-002, FR-003)", async ({
  page,
  request,
}) => {
  const { id: campaignId } = await createCampaign(request);
  await create(request, campaignId, "player-characters", { name: "Kael" });
  const lyra = await create(request, campaignId, "player-characters", { name: "Lyra" });
  const patched = await request.patch(`/api/campaigns/${campaignId}/player-characters/${lyra}`, {
    data: { active: false },
  });
  expect(patched.status()).toBe(200);

  await page.goto(`/campaigns/${campaignId}/player-characters`);
  const active = page.getByTestId("pc-list-active");
  await expect(active.getByText("Kael")).toBeVisible();
  const group = page.getByRole("button", { name: /Inactivos/ });
  await expect(group).toHaveAttribute("aria-expanded", "false");
  await expect(page.getByText("Lyra")).toHaveCount(0);

  await group.focus();
  await page.keyboard.press("Enter");
  await expect(group).toHaveAttribute("aria-expanded", "true");
  const lyraLink = page.getByTestId("pc-inactive-group").getByRole("link", { name: /Lyra/ });
  await expect(lyraLink).toBeVisible();

  await lyraLink.click();
  const activeBox = page.getByRole("checkbox", { name: "Activo" });
  await expect(activeBox).not.toBeChecked();
  await activeBox.check();
  await expect(active.getByRole("link", { name: /Lyra/ })).toBeVisible();
});

test("the PC sheet keeps its header and groups the relations in tabs with folded items (FR-024)", async ({
  page,
  request,
}) => {
  const { id: campaignId } = await createCampaign(request);
  const kael = await create(request, campaignId, "player-characters", { name: "Kael" });
  const elira = await create(request, campaignId, "npcs", { name: "Elira" });
  const gremio = await create(request, campaignId, "organizations", {
    name: "Gremio de la Marea",
    types: ["gremio"],
    description: "Comerciantes del puerto",
    secret: "Contrabando",
  });
  await setAttitude(request, campaignId, elira, kael, {
    value: "DISTRUSTS",
    note: "Le debe dinero",
  });
  await addMember(request, campaignId, gremio, kael);

  await page.goto(`/campaigns/${campaignId}/player-characters/${kael}`);
  const header = page.getByTestId("pc-header");
  await expect(header.getByTestId("pc-heading")).toHaveText("Kael");
  await expect(header.getByRole("checkbox", { name: "Activo" })).toBeChecked();
  await expect(header.getByTestId("portrait-slot")).toBeVisible();
  const tabs = page.getByRole("tablist", { name: "Secciones de la ficha del PJ" });
  await expect(tabs.getByRole("tab")).toHaveText([
    "Destacadas",
    "Ficha",
    "PNJs (1)",
    "Relaciones (0)",
    "Organizaciones (1)",
    "Ubicaciones conocidas (0)",
    "Inventario (0)",
    "Información (0)",
    "Mencionada en (0)",
  ]);

  await tabs.getByRole("tab", { name: "PNJs (1)" }).click();
  await expect(header).toBeVisible();
  const attitude = page.getByTestId("pc-attitude");
  const attitudeToggle = attitude.getByRole("button", { name: /^Elira/ });
  await expect(attitudeToggle).toHaveAttribute("aria-expanded", "false");
  await expect(attitudeToggle).toContainText("Desconfía");
  await expect(attitude.getByText("Le debe dinero")).toHaveCount(0);
  await attitudeToggle.focus();
  await page.keyboard.press("Enter");
  await expect(attitude.getByText("Le debe dinero")).toBeVisible();
  await expect(attitude.getByRole("link", { name: "Abrir la ficha de Elira" })).toBeVisible();

  await tabs.getByRole("tab", { name: "Organizaciones (1)" }).click();
  const membership = page.getByTestId("pc-membership");
  const membershipToggle = membership.getByRole("button", { name: /^Gremio de la Marea/ });
  await expect(membershipToggle).toHaveAttribute("aria-expanded", "false");
  await expect(membershipToggle).toContainText("gremio");
  await membershipToggle.focus();
  await page.keyboard.press("Enter");
  await expect(membership.getByText("Comerciantes del puerto")).toBeVisible();
  await expect(
    membership.getByRole("link", { name: "Abrir la ficha de Gremio de la Marea" }),
  ).toBeVisible();
  await expect(page.getByText("Contrabando")).toHaveCount(0);
  await expect(page.getByTestId("secret-part")).toHaveCount(0);
});

test("the PC sheet opens on Destacadas and a star highlights and unhighlights a relation (FR-025)", async ({
  page,
  request,
}) => {
  const { id: campaignId } = await createCampaign(request);
  const kael = await create(request, campaignId, "player-characters", { name: "Kael" });
  const elira = await create(request, campaignId, "npcs", { name: "Elira" });
  await setAttitude(request, campaignId, elira, kael, {
    value: "DISTRUSTS",
    note: "Le debe dinero",
  });

  await page.goto(`/campaigns/${campaignId}/player-characters/${kael}`);
  const tabs = page.getByRole("tablist", { name: "Secciones de la ficha del PJ" });
  await expect(tabs.getByRole("tab", { name: "Destacadas" })).toHaveAttribute(
    "aria-selected",
    "true",
  );
  await expect(page.getByTestId("highlights-empty")).toContainText("estrella");

  await tabs.getByRole("tab", { name: "PNJs (1)" }).click();
  const star = page.getByRole("button", { name: "Destacar la relación con Elira" });
  await star.focus();
  await page.keyboard.press("Enter");
  await expect(
    page.getByRole("button", { name: "Quitar el destacado de la relación con Elira" }),
  ).toHaveAttribute("aria-pressed", "true");

  await tabs.getByRole("tab", { name: "Destacadas" }).click();
  const highlighted = page.getByTestId("pc-attitude");
  await expect(highlighted.getByRole("button", { name: /^Elira/ })).toHaveAttribute(
    "aria-expanded",
    "true",
  );
  await expect(highlighted.getByText("Le debe dinero")).toBeVisible();

  await highlighted
    .getByRole("button", { name: "Quitar el destacado de la relación con Elira" })
    .click();
  await expect(page.getByTestId("highlights-empty")).toContainText("estrella");
});

test("after creating a PC its sheet opens on Ficha (FR-025)", async ({ page, request }) => {
  const { id: campaignId } = await createCampaign(request);

  await page.goto(`/campaigns/${campaignId}/player-characters`);
  await page.getByRole("button", { name: "Nuevo PJ" }).click();
  await page.getByRole("dialog").getByLabel("Nombre").fill("Kael");
  await page.keyboard.press("Enter");

  await expect(page.getByTestId("pc-heading")).toHaveText("Kael");
  await expect(page.getByRole("tab", { name: "Ficha" })).toHaveAttribute("aria-selected", "true");
  await expect(page.getByLabel("Jugador")).toBeVisible();

  // Opening it again later starts on Destacadas.
  await page.getByRole("navigation").getByRole("link", { name: "PNJs" }).click();
  await page.getByRole("navigation").getByRole("link", { name: "PJs", exact: true }).click();
  await page.getByTestId("pc-list-active").getByRole("link", { name: /Kael/ }).click();
  await expect(page.getByRole("tab", { name: "Destacadas" })).toHaveAttribute(
    "aria-selected",
    "true",
  );
});

test("a member is added with the searchable selector, inactive PCs are marked and × removes (FR-016)", async ({
  page,
  request,
}) => {
  const { id: campaignId } = await createCampaign(request);
  const gremio = await create(request, campaignId, "organizations", { name: "Gremio de la Marea" });
  await create(request, campaignId, "npcs", { name: "Elira" });
  await create(request, campaignId, "player-characters", { name: "Kael" });
  const lyra = await create(request, campaignId, "player-characters", { name: "Lyra" });
  const patched = await request.patch(`/api/campaigns/${campaignId}/player-characters/${lyra}`, {
    data: { active: false },
  });
  expect(patched.status()).toBe(200);

  await page.goto(`/campaigns/${campaignId}/organizations/${gremio}`);
  const add = page.getByRole("button", { name: "Añadir miembro" });
  await add.focus();
  await page.keyboard.press("Enter");
  await page.keyboard.type("eli");
  const options = page.getByRole("option");
  // The create entries (FR-027) follow the matching entities.
  await expect(options).toHaveText(["Elira", /^Crear PNJ/, /^Crear PJ/]);
  await runPendingTimers(page);
  await page.keyboard.press("ArrowDown");
  await expect(page.getByRole("listbox").locator("[data-combobox-selected]")).toHaveText("Elira");
  await page.keyboard.press("Enter");
  const members = page.getByTestId("organization-members");
  await expect(members.getByRole("link", { name: "Elira" })).toBeVisible();

  await add.focus();
  await page.keyboard.press("Enter");
  await page.keyboard.type("l");
  await expect(options).toHaveText(["Kael", "LyraInactivo", /^Crear PNJ/, /^Crear PJ/]);
  await expect(options.nth(1).getByTestId("inactive-mark")).toHaveText("Inactivo");
  await page.keyboard.press("Escape");

  await page.getByRole("button", { name: "Quitar a Elira" }).click();
  await expect(members.getByText("Elira")).toHaveCount(0);
});

test("the delete dialog shows the four counts: PCs, NPCs, locations, organizations (FR-026)", async ({
  page,
  request,
}) => {
  const { id: campaignId, name } = await createCampaign(request);
  await create(request, campaignId, "player-characters", { name: "Kael" });
  await create(request, campaignId, "npcs", { name: "Elira" });
  await create(request, campaignId, "npcs", { name: "Brunilda" });
  await create(request, campaignId, "locations", { name: "Puerto Gris" });
  await create(request, campaignId, "organizations", { name: "Gremio de la Marea" });

  await page.goto("/");
  await page.getByRole("button", { name: `Eliminar campaña ${name}` }).click();

  await expect(page.getByRole("dialog").getByTestId("delete-contents")).toHaveText(
    "Contiene 1 PJ, 2 PNJs, 1 ubicación, 1 organización, 0 clases u oficios, 0 conceptos del mundo, 0 objetos y 0 informaciones.",
  );
});
