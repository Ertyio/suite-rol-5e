// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext, type Locator, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { pickWithKeys } from "./keyboard";

// @T03 @ui scenarios of spec 011, run on the production build:
// - navigation/contextual-navigation.feature: the groups, "Relaciones" group and tab, "Destacadas", links,
//   "Mencionada en" and the keyboard scenario (FR-001 to FR-012, NFR-005)
// - locations/locations.feature "El selector no ofrece los ya vinculados" (FR-011)
// - journeys/contextual-navigation.feature: walkthrough cases 2, 3 and 4
// Every test creates its own campaign. The preconditions go through the API.

async function createCampaign(request: APIRequestContext) {
  const created = await request.post("/api/campaigns", {
    data: { name: `La Costa Rota ${randomUUID()}` },
  });
  expect(created.status()).toBe(201);
  return (await created.json()).id as string;
}

async function post(
  request: APIRequestContext,
  campaignId: string,
  resource: string,
  data: Record<string, unknown>,
) {
  const created = await request.post(`/api/campaigns/${campaignId}/${resource}`, { data });
  expect(created.status()).toBe(201);
  return (await created.json()).id as string;
}

async function put(request: APIRequestContext, campaignId: string, path: string, data?: object) {
  const response = await request.put(`/api/campaigns/${campaignId}/${path}`, data ? { data } : {});
  expect(response.ok()).toBe(true);
}

const npc = (r: APIRequestContext, c: string, name: string) => post(r, c, "npcs", { name });
const pc = (r: APIRequestContext, c: string, name: string, roles: string[] = []) =>
  post(r, c, "player-characters", { name, roles });
const place = (r: APIRequestContext, c: string, name: string, parentId?: string) =>
  post(r, c, "locations", parentId ? { name, parentId } : { name });
const organization = (r: APIRequestContext, c: string, name: string) =>
  post(r, c, "organizations", { name });

const frequents = (r: APIRequestContext, c: string, npcId: string, locationId: string) =>
  put(r, c, `npcs/${npcId}/frequented-locations/${locationId}`);
const knows = (r: APIRequestContext, c: string, pcId: string, locationId: string) =>
  put(r, c, `player-characters/${pcId}/frequented-locations/${locationId}`);
const member = (r: APIRequestContext, c: string, orgId: string, memberId: string) =>
  put(r, c, `organizations/${orgId}/members/${memberId}`);
const operates = (r: APIRequestContext, c: string, orgId: string, locationId: string) =>
  put(r, c, `organizations/${orgId}/locations/${locationId}`);
const attitude = (r: APIRequestContext, c: string, npcId: string, pcId: string) =>
  put(r, c, `npcs/${npcId}/attitudes/${pcId}`, { value: "TRUSTS" });

async function information(
  request: APIRequestContext,
  campaignId: string,
  title: string,
  about: string[] = [],
  text = "Texto",
) {
  const id = await post(request, campaignId, "information", { title, text });
  for (const entityId of about)
    await put(request, campaignId, `information/${id}/about/${entityId}`);
  return id;
}

async function relate(
  request: APIRequestContext,
  campaignId: string,
  sourceId: string,
  targetId: string,
  label: string,
  extra: Record<string, unknown> = {},
) {
  const { highlighted, ...rest } = extra;
  const id = await post(request, campaignId, "relations", { sourceId, targetId, label, ...rest });
  if (highlighted) {
    const patched = await request.patch(`/api/campaigns/${campaignId}/relations/${id}`, {
      data: { highlighted: true },
    });
    expect(patched.ok()).toBe(true);
  }
  return id;
}

/** Highlights the attitude of an NPC towards a PC on the PC's sheet. */
async function highlightAttitude(
  request: APIRequestContext,
  campaignId: string,
  pcId: string,
  npcId: string,
) {
  const list = await request.get(
    `/api/campaigns/${campaignId}/player-characters/${pcId}/attitudes`,
  );
  const row = (await list.json()).find((entry: { npc: { id: string } }) => entry.npc.id === npcId);
  await put(request, campaignId, `player-characters/${pcId}/highlights/${row.linkId}`);
}

const sheet = (campaignId: string, kind: string, id: string) =>
  `/campaigns/${campaignId}/${kind}/${id}`;

/**
 * Moves the focus to `target` with Tab presses only (Shift+Tab if it lies before the focus), checking after each press;
 * bounded, so an unreachable control fails the test.
 */
async function tabTo(page: Page, target: Locator, max = 80) {
  const focused = () => target.evaluate((node) => node === document.activeElement);
  for (const key of ["Tab", "Shift+Tab"]) {
    for (let i = 0; i < max; i++) {
      if (await focused()) return expect(target).toBeFocused();
      await page.keyboard.press(key);
    }
  }
  await expect(target).toBeFocused();
}

/** The tooltip of the focused control: the ones of the controls left behind have faded out by then. */
async function expectOnlyTooltip(page: Page, text: string) {
  // One polled check: a tooltip left behind may still be fading in or out between two separate assertions.
  await expect.poll(() => page.getByRole("tooltip").allInnerTexts()).toEqual([text]);
}

const group = (page: Page, title: string): Locator =>
  page.getByRole("region", { name: title, exact: true });

async function groupTitles(page: Page): Promise<string[]> {
  return page
    .locator("section[data-group]")
    .evaluateAll((nodes) => nodes.map((node) => node.getAttribute("aria-label") ?? ""));
}

async function expectKinds(page: Page, expected: [string, string][]) {
  // The groups that read their own data appear when it arrives.
  await expect.poll(() => groupTitles(page)).toEqual(expected.map(([title]) => title));
  for (const [title, kind] of expected)
    await expect(group(page, title).getByTestId("kind-icon")).toHaveAttribute("aria-label", kind);
}

const rows = (scope: Locator) => scope.getByTestId("free-relation");

const option = (page: Page, name: string, type: string) =>
  page.getByRole("option", { name: new RegExp(`^${name}\\s*${type}$`) });

async function expectSectionFilteredBy(page: Page, name: string) {
  await expect(page.getByRole("heading", { name: "Relaciones", level: 2 })).toBeVisible();
  // A location shows its whole path ("Puerto Gris › Faro").
  await expect(page.getByRole("combobox", { name: "Entidad", exact: true })).toHaveValue(
    new RegExp(`(^| › )${name}$`),
  );
}

test("Cada grupo indica su tipo de vínculo (FR-001, FR-002, FR-010)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const puerto = await place(request, c, "Puerto Gris");
  const faro = await place(request, c, "Faro", puerto);
  const elira = await npc(request, c, "Elira");
  const kael = await pc(request, c, "Kael");
  const gremio = await organization(request, c, "Gremio");
  await frequents(request, c, elira, puerto);
  await knows(request, c, kael, puerto);
  await operates(request, c, gremio, puerto);
  await member(request, c, gremio, elira);
  await member(request, c, gremio, kael);
  await attitude(request, c, elira, kael);
  await relate(request, c, puerto, faro, "rival de");
  await relate(request, c, elira, kael, "maestra de");
  await information(request, c, "Rumores del puerto", [puerto, elira, kael]);

  await page.goto(sheet(c, "locations", puerto));
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");
  await expectKinds(page, [
    ["Contiene", "Relación del mundo"],
    ["PNJs que la frecuentan", "Relación del mundo"],
    ["PJs que la conocen", "Relación del mundo"],
    ["Organizaciones que operan aquí", "Relación del mundo"],
    ["Relaciones", "Relación libre"],
    ["Información", "Referencia"],
  ]);
  await group(page, "Relaciones").getByTestId("kind-icon").hover();
  await expect(page.getByRole("tooltip")).toHaveText("Relación libre");

  await page.goto(sheet(c, "npcs", elira));
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await expectKinds(page, [
    ["Ubicaciones que frecuenta", "Relación del mundo"],
    ["Organizaciones", "Relación del mundo"],
    ["Actitud hacia los PJs", "Relación del mundo"],
    ["Relaciones", "Relación libre"],
    ["Información", "Referencia"],
  ]);

  await page.goto(sheet(c, "player-characters", kael));
  const tabs = page.getByRole("tablist", { name: "Secciones de la ficha del PJ" });
  const expected: [string, string][] = [
    ["PNJs (1)", "world"],
    ["Relaciones (1)", "free"],
    ["Organizaciones (1)", "world"],
    ["Ubicaciones conocidas (1)", "world"],
    ["Información (1)", "reference"],
    ["Mencionada en (0)", "reference"],
  ];
  await expect(tabs.getByRole("tab")).toHaveText([
    "Destacadas",
    "Ficha",
    ...expected.map(([name]) => name),
  ]);
  const kindNames: Record<string, string> = {
    world: "Relación del mundo",
    free: "Relación libre",
    reference: "Referencia",
  };
  for (const [name, kind] of expected) {
    const tab = tabs.getByRole("tab", { name });
    await expect(tab.getByTestId("kind-icon")).toHaveAttribute("data-kind", kind);
    // The kind reaches assistive tech as the tab's description, and the tooltip shows on keyboard focus.
    await expect(tab).toHaveAccessibleDescription(kindNames[kind]!);
  }
  // Only the selected tab is in the Tab order; the arrows reach the others.
  await tabTo(page, tabs.getByRole("tab", { name: "Destacadas" }));
  for (let i = 0; i < 3; i++) await page.keyboard.press("ArrowRight");
  await expect(tabs.getByRole("tab", { name: "Relaciones (1)" })).toBeFocused();
  await expectOnlyTooltip(page, "Relación libre");
  await expect(tabs.getByRole("tab", { name: "Destacadas" }).getByTestId("kind-icon")).toHaveCount(
    0,
  );
  await expect(tabs.getByRole("tab", { name: "Ficha" }).getByTestId("kind-icon")).toHaveCount(0);
});

test("Roles y Dentro de no llevan icono (FR-001)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const puerto = await place(request, c, "Puerto Gris");
  const faro = await place(request, c, "Faro", puerto);
  const kael = await pc(request, c, "Kael", ["mercenario"]);
  const put1 = await request.put(`/api/campaigns/${c}/common-knowledge/blocks/${puerto}`, {
    data: { text: "Todos saben que el faro lleva años apagado" },
  });
  expect(put1.ok()).toBe(true);

  await page.goto(sheet(c, "player-characters", kael));
  await page.getByRole("tab", { name: "Ficha" }).click();
  await expect(page.getByText("Roles", { exact: true }).first()).toBeVisible();
  await expect(page.getByRole("tabpanel").getByTestId("kind-icon")).toHaveCount(0);

  await page.goto(sheet(c, "locations", faro));
  await expect(page.getByRole("combobox", { name: "Dentro de" })).toBeVisible();
  // Every icon of the sheet sits in a group: the field "Dentro de" has none. Groups draw as their data arrives, so the
  // check waits for the last group ("Relaciones") and then looks for an icon outside every group.
  await expect(
    page.locator('section[data-group][aria-label="Relaciones"]').getByTestId("kind-icon"),
  ).toBeVisible();
  await expect(
    page.locator("[data-testid=kind-icon]:not(section[data-group] [data-testid=kind-icon])"),
  ).toHaveCount(0);

  await page.goto(sheet(c, "locations", puerto));
  const block = page.getByRole("region", { name: "Conocimiento común" });
  await expect(block).toBeVisible();
  await expect(block.getByTestId("kind-icon")).toHaveCount(0);
});

const SEVEN = ["Ansel", "Brunilda", "Cora", "Dora", "Edgar", "Elira", "Tomás"];

test("Un grupo largo muestra los cinco primeros (FR-003)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const puerto = await place(request, c, "Puerto Gris");
  for (const name of ["Astillero", "Bodega", "Faro", "Mercado", "Muelle"])
    await place(request, c, name, puerto);
  for (const name of SEVEN) await frequents(request, c, await npc(request, c, name), puerto);

  await page.goto(sheet(c, "locations", puerto));
  const people = group(page, "PNJs que la frecuentan");
  await expect(people.locator("li")).toHaveText(SEVEN.slice(0, 5).map((n) => new RegExp(`^${n}`)));
  await expect(people.getByRole("button", { name: "Ver todos (7)" })).toBeVisible();
  await expect(people.getByText("Elira")).toHaveCount(0);
  await expect(people.getByText("Tomás")).toHaveCount(0);
  await expect(group(page, "Contiene").locator("li")).toHaveCount(5);
  await expect(group(page, "Contiene").getByRole("button", { name: /Ver todos/ })).toHaveCount(0);

  await people.getByRole("button", { name: "Ver todos (7)" }).click();
  await expect(people.locator("li")).toHaveText(SEVEN.map((n) => new RegExp(`^${n}`)));
  await expect(people.getByRole("button", { name: "Ver menos" })).toBeVisible();
  await expect(people.getByRole("button", { name: "Ver todos (7)" })).toHaveCount(0);
  await people.getByRole("button", { name: "Ver menos" }).click();
  await expect(people.locator("li")).toHaveCount(5);
  await expect(people.getByRole("button", { name: "Ver todos (7)" })).toBeVisible();
});

test("Las pestañas del PJ no se recortan (FR-003)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const kael = await pc(request, c, "Kael");
  const npcs: Record<string, string> = {};
  for (const name of SEVEN) {
    npcs[name] = await npc(request, c, name);
    await attitude(request, c, npcs[name]!, kael);
  }
  for (const name of ["Ansel", "Brunilda", "Cora", "Dora"])
    await highlightAttitude(request, c, kael, npcs[name]!);
  const labels: [string, string, boolean][] = [
    ["Ansel", "hermano de", true],
    ["Brunilda", "primo de", true],
    ["Cora", "socio de", false],
    ["Dora", "vecino de", false],
    ["Edgar", "mentor de", false],
    ["Elira", "deudor de", false],
  ];
  for (const [name, label, highlighted] of labels)
    await relate(request, c, kael, npcs[name]!, label, { highlighted });

  await page.goto(sheet(c, "player-characters", kael));
  await page.getByRole("tab", { name: "PNJs (7)" }).click();
  await expect(page.getByTestId("pc-attitude")).toHaveCount(7);
  await expect(page.getByRole("button", { name: /Ver todos/ })).toHaveCount(0);
  await page.getByRole("tab", { name: "Relaciones (6)" }).click();
  await expect(page.getByTestId("free-relation")).toHaveCount(6);
  await expect(page.getByRole("button", { name: /Ver todos/ })).toHaveCount(0);
  await page.getByRole("tab", { name: "Destacadas" }).click();
  await expect(
    page.getByTestId("pc-attitude").or(page.getByTestId("pc-free-relation")),
  ).toHaveCount(6);
  await expect(page.getByRole("button", { name: /Ver todos/ })).toHaveCount(0);
});

test("Un grupo de solo lectura vacío no se muestra (FR-004)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const elira = await npc(request, c, "Elira");
  const varo = await npc(request, c, "Varo");
  const herrero = await post(request, c, "character-classes", { name: "Herrero" });
  const carpintero = await post(request, c, "character-classes", { name: "Carpintero" });
  const kaelPc = await pc(request, c, "Kael");
  await put(request, c, `player-characters/${kaelPc}/classes/${carpintero}`);
  await information(request, c, "Aviso", [], `Ojo con @[Varo](entity:${varo}) de noche`);

  await page.goto(sheet(c, "npcs", elira));
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await expect(group(page, "Relaciones")).toBeVisible();
  await expect(group(page, "Mencionada en")).toHaveCount(0);
  await page.goto(sheet(c, "npcs", varo));
  await expect(group(page, "Mencionada en").getByRole("link", { name: "Aviso" })).toBeVisible();
  await page.goto(sheet(c, "character-classes", herrero));
  await expect(page.getByRole("heading", { name: "Herrero", level: 2 })).toBeVisible();
  await expect(group(page, "La tienen")).toHaveCount(0);
  await page.goto(sheet(c, "character-classes", carpintero));
  await expect(group(page, "La tienen").getByRole("link", { name: "Kael" })).toBeVisible();
});

test("Un grupo editable vacío queda en una línea (FR-004)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const faro = await place(request, c, "Faro");
  const mira = await pc(request, c, "Mira");

  await page.goto(sheet(c, "locations", faro));
  const people = group(page, "PNJs que la frecuentan");
  await expect(people.getByRole("heading", { name: "PNJs que la frecuentan" })).toBeVisible();
  await expect(people.getByRole("button", { name: "Añadir…" })).toBeVisible();
  await expect(people.getByRole("button", { name: "Crear PNJ aquí" })).toBeVisible();
  await expect(people.getByRole("list")).toHaveCount(0);
  await expect(people.getByText("Ningún PNJ frecuenta esta ubicación.")).toHaveCount(0);
  const free = group(page, "Relaciones");
  await expect(free.getByRole("button", { name: "Añadir en Relaciones" })).toBeVisible();
  await expect(free.getByRole("list")).toHaveCount(0);

  await page.goto(sheet(c, "player-characters", mira));
  await expect(page.getByRole("tablist").getByRole("tab")).toHaveText([
    "Destacadas",
    "Ficha",
    "PNJs (0)",
    "Relaciones (0)",
    "Organizaciones (0)",
    "Ubicaciones conocidas (0)",
    "Información (0)",
    "Mencionada en (0)",
  ]);
  await page.getByRole("tab", { name: "Relaciones (0)" }).click();
  const panel = page.getByRole("tabpanel");
  await expect(panel.getByRole("button")).toHaveCount(1);
  await expect(panel.getByRole("button", { name: "Añadir en Relaciones" })).toBeVisible();
});

test("La fila se lee desde la ficha (FR-005)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const elira = await npc(request, c, "Elira");
  const varo = await npc(request, c, "Varo");
  const kael = await pc(request, c, "Kael");
  const gremio = await organization(request, c, "Gremio");
  const faro = await place(request, c, "Faro");
  await member(request, c, gremio, elira);
  await relate(request, c, elira, kael, "rival de", {
    validity: "PAST",
    categories: ["rivalidad"],
    description: "Se enfrentaron en el torneo",
  });
  await relate(request, c, elira, gremio, "aliada de", { validity: "FUTURE" });
  await relate(request, c, elira, faro, "amiga de", { draft: true });
  await relate(request, c, elira, gremio, "maestra de");
  await relate(request, c, elira, varo, "hermana de", {
    inverseLabel: "hermano de",
    highlighted: true,
  });

  await page.goto(sheet(c, "npcs", elira));
  const g = group(page, "Relaciones");
  await expect(rows(g)).toHaveText([
    "★ hermana de → Varo",
    "maestra de → Gremio",
    "amiga de → Faro · Borrador",
    "aliada de → Gremio · Futura",
    "rival de → Kael · Pasada",
  ]);
  await expect(g.getByText("rivalidad")).toHaveCount(0);
  await expect(g.getByText("Se enfrentaron en el torneo")).toHaveCount(0);
  await expect(g.getByRole("button", { name: /estrella|destac/i })).toHaveCount(0);
  await expect(g.getByText("miembro de")).toHaveCount(0);
  await expect(g.getByRole("link", { name: "Gestionar en Relaciones" })).toBeVisible();

  await page.goto(sheet(c, "npcs", varo));
  await expect(rows(group(page, "Relaciones"))).toHaveText(["★ hermano de → Elira"]);

  await page.goto(sheet(c, "player-characters", kael));
  await page.getByRole("tab", { name: "Relaciones (1)" }).click();
  await expect(rows(page.getByRole("tabpanel"))).toHaveText(["Elira → rival de · Pasada"]);
});

test("Las destacadas van primero en la ficha (FR-005)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const elira = await npc(request, c, "Elira");
  const varo = await npc(request, c, "Varo");
  const kael = await pc(request, c, "Kael");
  const gremio = await organization(request, c, "Gremio");
  const faro = await place(request, c, "Faro");
  await relate(request, c, elira, faro, "maestra de", { validity: "PAST" });
  await relate(request, c, elira, gremio, "aliada de", { validity: "FUTURE" });
  await relate(request, c, elira, varo, "hermana de");
  await relate(request, c, elira, kael, "rival de", { validity: "PAST", highlighted: true });

  await page.goto(sheet(c, "npcs", elira));
  await expect(rows(group(page, "Relaciones"))).toHaveText([
    "★ rival de → Kael · Pasada",
    "hermana de → Varo",
    "aliada de → Gremio · Futura",
    "maestra de → Faro · Pasada",
  ]);
});

test("Gestionar en Relaciones filtra la sección (FR-005)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const elira = await npc(request, c, "Elira");
  const varo = await npc(request, c, "Varo");
  const gremio = await organization(request, c, "Gremio");
  await relate(request, c, elira, varo, "hermana de");
  await relate(request, c, varo, gremio, "socio de");

  await page.goto(sheet(c, "npcs", elira));
  await group(page, "Relaciones").getByRole("link", { name: "Gestionar en Relaciones" }).click();
  await expectSectionFilteredBy(page, "Elira");
  await expect(
    page.locator('[data-testid="relation-row"][data-title="Elira — hermana de → Varo"]'),
  ).toBeVisible();
  await expect(
    page.locator('[data-testid="relation-row"][data-title="Varo — socio de → Gremio"]'),
  ).toHaveCount(0);
});

test("Añadir en Relaciones abre el diálogo con Desde puesto (FR-006)", async ({
  page,
  request,
}) => {
  const c = await createCampaign(request);
  const mira = await pc(request, c, "Mira");

  await page.goto(sheet(c, "player-characters", mira));
  await page.getByRole("tab", { name: "Relaciones (0)" }).click();
  await page.getByRole("button", { name: "Añadir en Relaciones" }).click();
  await expectSectionFilteredBy(page, "Mira");
  const dialog = page.getByRole("dialog", { name: "Nueva relación" });
  await expect(dialog).toBeVisible();
  await expect(dialog.getByRole("combobox", { name: "Desde" })).toHaveValue("Mira");
  await page.keyboard.press("Escape");
  await expect(dialog).toHaveCount(0);
  await expectSectionFilteredBy(page, "Mira");
  expect(page.url()).not.toContain("new=");
  await page.reload();
  await expectSectionFilteredBy(page, "Mira");
  await expect(page.getByRole("dialog")).toHaveCount(0);
});

test("La pestaña Relaciones del PJ (FR-007)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const elira = await npc(request, c, "Elira");
  const kael = await pc(request, c, "Kael");
  await put(request, c, `npcs/${elira}/attitudes/${kael}`, { value: "DISTRUSTS" });
  await relate(request, c, elira, kael, "rival de", { validity: "PAST" });

  await page.goto(sheet(c, "player-characters", kael));
  await expect(page.getByRole("tablist").getByRole("tab")).toHaveText([
    "Destacadas",
    "Ficha",
    "PNJs (1)",
    "Relaciones (1)",
    "Organizaciones (0)",
    "Ubicaciones conocidas (0)",
    "Información (0)",
    "Mencionada en (0)",
  ]);
  await page.getByRole("tab", { name: "Relaciones (1)" }).click();
  const panel = page.getByRole("tabpanel");
  await expect(rows(panel)).toHaveText(["Elira → rival de · Pasada"]);
  await panel.getByRole("link", { name: "Gestionar en Relaciones" }).click();
  await expectSectionFilteredBy(page, "Kael");
});

test("Una relación libre destacada sale en Destacadas del PJ (FR-008)", async ({
  page,
  request,
}) => {
  const c = await createCampaign(request);
  const elira = await npc(request, c, "Elira");
  const kael = await pc(request, c, "Kael");
  const gremio = await organization(request, c, "Gremio");
  await attitude(request, c, elira, kael);
  await member(request, c, gremio, kael);
  await highlightAttitude(request, c, kael, elira);
  const memberships = await request.get(
    `/api/campaigns/${c}/player-characters/${kael}/organizations`,
  );
  const linkId = (await memberships.json())[0].linkId;
  await put(request, c, `player-characters/${kael}/highlights/${linkId}`);
  await relate(request, c, kael, elira, "primo de");
  await relate(request, c, elira, kael, "rival de", { validity: "PAST", highlighted: true });

  await page.goto(sheet(c, "player-characters", kael));
  const highlights = page.getByTestId("pc-highlights");
  await expect(highlights.getByTestId("pc-attitude")).toHaveCount(1);
  const items = highlights.locator("li");
  await expect(items).toHaveCount(3);
  await expect(items.nth(0)).toHaveAttribute("data-testid", "pc-attitude");
  await expect(items.nth(1)).toHaveAttribute("data-testid", "pc-membership");
  await expect(items.nth(2)).toHaveText("★ Elira → rival de · Pasada");
  await expect(highlights.getByText("primo de")).toHaveCount(0);
  await expect(items.nth(2).getByRole("button")).toHaveCount(0);
});

test("Pulsar un relacionado abre su ficha (FR-009)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const puerto = await place(request, c, "Puerto Gris");
  const faro = await place(request, c, "Faro", puerto);
  const elira = await npc(request, c, "Elira");
  const kael = await pc(request, c, "Kael");
  await frequents(request, c, elira, puerto);
  await knows(request, c, kael, puerto);
  await relate(request, c, puerto, faro, "rival de");
  await information(request, c, "Rumores del puerto", [puerto]);

  await page.goto(sheet(c, "locations", puerto));
  await group(page, "PNJs que la frecuentan").getByRole("link", { name: "Elira" }).click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await expect(group(page, "Ubicaciones que frecuenta")).toContainText("Puerto Gris");
  await group(page, "Ubicaciones que frecuenta").getByRole("link", { name: "Puerto Gris" }).click();
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");
  await group(page, "PJs que la conocen").getByRole("link", { name: "Kael" }).click();
  await expect(page.getByTestId("pc-heading")).toHaveText("Kael");
  await page.getByRole("tab", { name: "Ubicaciones conocidas (1)" }).click();
  await expect(page.getByRole("tabpanel")).toContainText("Puerto Gris");

  await page.goto(sheet(c, "locations", puerto));
  await group(page, "Relaciones").getByRole("link", { name: "Faro" }).click();
  await expect(page.getByTestId("location-heading")).toHaveText("Faro");
  await expect(rows(group(page, "Relaciones"))).toHaveText(["Puerto Gris → rival de"]);

  await page.goto(sheet(c, "locations", puerto));
  await group(page, "Información").getByRole("link", { name: "Rumores del puerto" }).click();
  await expect(page.getByTestId("information-heading")).toHaveText("Rumores del puerto");
  await expect(group(page, "Vinculada a")).toContainText("Puerto Gris");
});

test("La información muestra dónde se menciona (FR-012)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const puerto = await place(request, c, "Puerto Gris");
  const rumores = await information(request, c, "Rumores del puerto", [puerto]);
  const plan = await information(request, c, "Plan del muelle");
  await information(
    request,
    c,
    "Aviso del muelle",
    [],
    `Revisa @[Rumores del puerto](entity:${rumores}) antes de zarpar`,
  );

  await page.goto(sheet(c, "information", rumores));
  await expect(page.getByTestId("information-heading")).toHaveText("Rumores del puerto");
  await expect(group(page, "Mencionada en")).toBeVisible();
  const titles = await groupTitles(page);
  expect(titles.indexOf("Vinculada a")).toBeGreaterThanOrEqual(0);
  expect(titles.indexOf("Mencionada en")).toBeGreaterThan(titles.indexOf("Vinculada a"));
  await expect(group(page, "Vinculada a")).toContainText("Puerto Gris");
  const mentioned = group(page, "Mencionada en");
  await expect(mentioned.getByRole("link", { name: "Aviso del muelle" })).toBeVisible();
  await expect(mentioned.getByTestId("kind-icon")).toHaveAttribute("aria-label", "Referencia");
  await mentioned.getByRole("link", { name: "Aviso del muelle" }).click();
  await expect(page.getByTestId("information-heading")).toHaveText("Aviso del muelle");

  await page.goto(sheet(c, "information", plan));
  await expect(page.getByTestId("information-heading")).toHaveText("Plan del muelle");
  await expect(group(page, "Mencionada en")).toHaveCount(0);
});

test("El selector no ofrece los ya vinculados (FR-011)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const puerto = await place(request, c, "Puerto Gris");
  await organization(request, c, "Gremio");
  const elira = await npc(request, c, "Elira");
  await npc(request, c, "Varo");
  const kael = await pc(request, c, "Kael");
  await pc(request, c, "Mira");
  await frequents(request, c, elira, puerto);
  await knows(request, c, kael, puerto);

  await page.goto(sheet(c, "locations", puerto));
  const people = group(page, "PNJs que la frecuentan");
  await expect(people.getByRole("link", { name: "Elira" })).toBeVisible();
  await expect(people.getByRole("button", { name: "Añadir…" })).toBeVisible();
  await expect(people.getByRole("button", { name: "Crear PNJ aquí" })).toBeVisible();
  await people.getByRole("button", { name: "Añadir…" }).click();
  await expect(option(page, "Varo", "PNJ")).toBeVisible();
  await expect(option(page, "Mira", "PJ")).toBeVisible();
  await expect(option(page, "Elira", "PNJ")).toHaveCount(0);
  await expect(option(page, "Kael", "PJ")).toHaveCount(0);
  await expect(page.getByRole("option", { name: /Gremio/ })).toHaveCount(0);
  await option(page, "Mira", "PJ").click();
  const pcs = group(page, "PJs que la conocen");
  await expect(pcs.getByRole("link")).toHaveText(["Kael", "Mira"]);
  await expect(pcs.locator("li", { hasText: "Mira" }).getByRole("button")).toHaveCount(1);

  await people.getByRole("button", { name: "Añadir…" }).click();
  await expect(option(page, "Varo", "PNJ")).toBeVisible();
  await expect(option(page, "Mira", "PJ")).toHaveCount(0);
});

test("Las relaciones de Elira (walkthrough 2)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const elira = await npc(request, c, "Elira");
  const varo = await npc(request, c, "Varo");
  const kael = await pc(request, c, "Kael");
  const gremio = await organization(request, c, "Gremio");
  await relate(request, c, elira, kael, "rival de", { validity: "PAST" });
  await relate(request, c, elira, gremio, "maestra de");
  await relate(request, c, elira, varo, "hermana de", {
    inverseLabel: "hermano de",
    highlighted: true,
  });

  await page.goto(sheet(c, "npcs", elira));
  const g = group(page, "Relaciones");
  await expect(rows(g)).toHaveText([
    "★ hermana de → Varo",
    "maestra de → Gremio",
    "rival de → Kael · Pasada",
  ]);
  await expect(g.getByRole("link", { name: "Gestionar en Relaciones" })).toBeVisible();
  await g.getByRole("link", { name: "Varo" }).click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Varo");
  await expect(rows(group(page, "Relaciones"))).toHaveText(["★ hermano de → Elira"]);
  await headerBack(page).click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await group(page, "Relaciones").getByRole("link", { name: "Gestionar en Relaciones" }).click();
  await expectSectionFilteredBy(page, "Elira");

  await page.goto(sheet(c, "player-characters", kael));
  await page.getByRole("tab", { name: "Relaciones (1)" }).click();
  await expect(rows(page.getByRole("tabpanel"))).toHaveText(["Elira → rival de · Pasada"]);
  await page.getByRole("tab", { name: "Destacadas" }).click();
  await expect(page.getByTestId("pc-highlights")).toBeVisible();
  await expect(page.getByTestId("pc-free-relation")).toHaveCount(0);
});

test("Varo y Kael pasan a frecuentar Puerto Gris (walkthrough 3)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const puerto = await place(request, c, "Puerto Gris");
  const elira = await npc(request, c, "Elira");
  await npc(request, c, "Varo");
  const kael = await pc(request, c, "Kael");
  await frequents(request, c, elira, puerto);

  await page.goto(sheet(c, "locations", puerto));
  const people = group(page, "PNJs que la frecuentan");
  await people.getByRole("button", { name: "Añadir…" }).click();
  await page.getByRole("combobox", { name: "PNJ o PJ" }).fill("Va");
  await expect(option(page, "Varo", "PNJ")).toBeVisible();
  await option(page, "Varo", "PNJ").click();
  await expect(people.getByRole("link")).toHaveText(["Elira", "Varo"]);
  await people.getByRole("button", { name: "Añadir…" }).click();
  await option(page, "Kael", "PJ").click();
  const pcs = group(page, "PJs que la conocen");
  await expect(pcs.getByRole("link", { name: "Kael" })).toBeVisible();
  await expect(pcs.locator("li", { hasText: "Kael" }).getByRole("button")).toHaveCount(1);

  await page.goto(
    sheet(
      c,
      "npcs",
      (await (await request.get(`/api/campaigns/${c}/npcs`)).json()).find(
        (n: { name: string }) => n.name === "Varo",
      ).id,
    ),
  );
  await expect(group(page, "Ubicaciones que frecuenta")).toContainText("Puerto Gris");
  await page.goto(sheet(c, "player-characters", kael));
  await page.getByRole("tab", { name: "Ubicaciones conocidas (1)" }).click();
  await expect(page.getByRole("tabpanel")).toContainText("Puerto Gris");

  await page.goto(sheet(c, "locations", puerto));
  await group(page, "PNJs que la frecuentan").getByRole("button", { name: "Quitar Varo" }).click();
  const dialog = page.getByRole("dialog", { name: "¿Quitar a Varo de Puerto Gris?" });
  await expect(dialog.getByRole("button", { name: "Quitar", exact: true })).toBeVisible();
  await expect(dialog.getByRole("button", { name: "Cancelar" })).toBeVisible();
  await dialog.getByRole("button", { name: "Quitar", exact: true }).click();
  await expect(group(page, "PNJs que la frecuentan").getByRole("link")).toHaveText(["Elira"]);
  await expect(group(page, "PJs que la conocen").getByRole("link", { name: "Kael" })).toBeVisible();
});

test("Faro no tiene relaciones todavía (walkthrough 4)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const puerto = await place(request, c, "Puerto Gris");
  const faro = await place(request, c, "Faro", puerto);

  await page.goto(sheet(c, "locations", faro));
  const people = group(page, "PNJs que la frecuentan");
  await expect(people.getByRole("button", { name: "Añadir…" })).toBeVisible();
  await expect(people.getByRole("button", { name: "Crear PNJ aquí" })).toBeVisible();
  await expect(people.getByRole("list")).toHaveCount(0);
  await expect(group(page, "Mencionada en")).toHaveCount(0);
  const free = group(page, "Relaciones");
  await expect(free.getByRole("button", { name: "Añadir en Relaciones" })).toBeVisible();
  await expect(free.getByRole("list")).toHaveCount(0);
  await free.getByRole("button", { name: "Añadir en Relaciones" }).click();
  await expectSectionFilteredBy(page, "Faro");
  await expect(
    page.getByRole("dialog", { name: "Nueva relación" }).getByRole("combobox", { name: "Desde" }),
  ).toHaveValue("Puerto Gris › Faro");
});

test("Las fichas se manejan solo con el teclado (NFR-005)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const puerto = await place(request, c, "Puerto Gris");
  const ids: Record<string, string> = {};
  for (const name of [...SEVEN, "Varo"]) ids[name] = await npc(request, c, name);
  for (const name of SEVEN) await frequents(request, c, ids[name]!, puerto);
  const kael = await pc(request, c, "Kael");
  await relate(request, c, ids.Elira!, kael, "rival de");

  /** Moves the focus to `target` with Tab presses (no mouse, no `focus()`) and presses Enter. */
  async function activate(target: Locator) {
    await tabTo(page, target);
    await page.keyboard.press("Enter");
  }

  await page.goto(sheet(c, "locations", puerto));
  const people = group(page, "PNJs que la frecuentan");
  await expect(people.getByTestId("kind-icon")).toHaveAttribute("aria-label", "Relación del mundo");
  await expect(group(page, "Relaciones").getByTestId("kind-icon")).toHaveAttribute(
    "aria-label",
    "Relación libre",
  );
  await tabTo(page, people.getByTestId("kind-icon"));
  await expectOnlyTooltip(page, "Relación del mundo");
  await activate(people.getByRole("button", { name: "Ver todos (7)" }));
  await expect(people.locator("li")).toHaveCount(7);
  await expect(people.getByRole("button", { name: "Ver menos" })).toBeVisible();

  await activate(people.getByRole("button", { name: "Añadir…" }));
  await pickWithKeys(page, page.getByRole("combobox", { name: "PNJ o PJ" }), "Va", {
    alreadyOpen: true,
    keepsValue: false,
  });
  await expect(people.getByRole("link", { name: "Varo" })).toBeVisible();
  await activate(people.getByRole("button", { name: "Añadir…" }));
  await pickWithKeys(page, page.getByRole("combobox", { name: "PNJ o PJ" }), "Ka", {
    alreadyOpen: true,
    keepsValue: false,
  });
  await expect(group(page, "PJs que la conocen").getByRole("link", { name: "Kael" })).toBeVisible();

  await activate(people.getByRole("button", { name: "Quitar Varo" }));
  const dialog = page.getByRole("dialog", { name: "¿Quitar a Varo de Puerto Gris?" });
  await expect(dialog.getByRole("button", { name: "Cancelar" })).toBeVisible();
  await activate(dialog.getByRole("button", { name: "Quitar", exact: true }));
  await expect(people.getByRole("link", { name: "Varo" })).toHaveCount(0);

  await activate(people.getByRole("link", { name: "Elira" }));
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await activate(group(page, "Relaciones").getByRole("link", { name: "Gestionar en Relaciones" }));
  await expectSectionFilteredBy(page, "Elira");

  await activate(page.getByRole("link", { name: "PJs", exact: true }));
  await activate(page.getByRole("link", { name: "Kael" }));
  await expect(page.getByTestId("pc-heading")).toHaveText("Kael");
  await tabTo(page, page.getByRole("tab", { name: "Destacadas" }));
  for (let i = 0; i < 3; i++) await page.keyboard.press("ArrowRight");
  await expect(page.getByRole("tab", { name: "Relaciones (1)" })).toBeFocused();
  await expect(page.getByRole("tab", { name: "Relaciones (1)" })).toHaveAccessibleDescription(
    "Relación libre",
  );
  await expectOnlyTooltip(page, "Relación libre");
  await page.keyboard.press("Enter");
  await expect(rows(page.getByRole("tabpanel"))).toHaveText(["Elira → rival de"]);
});

// --- @T04: history and state (FR-013 to FR-015, NFR-005) ---

const headerBack = (page: Page) => page.getByRole("button", { name: "Atrás", exact: true });
const headerForward = (page: Page) => page.getByRole("button", { name: "Adelante", exact: true });
const scrollY = (page: Page) => page.evaluate(() => Math.round(window.scrollY));

/** Opens Puerto Gris with seven NPCs and a reference below, in a window 600 px high. */
async function puertoGrisWithSevenNpcs(page: Page, request: APIRequestContext) {
  const c = await createCampaign(request);
  const puerto = await place(request, c, "Puerto Gris");
  const ids: Record<string, string> = {};
  for (const name of SEVEN) {
    ids[name] = await npc(request, c, name);
    await frequents(request, c, ids[name]!, puerto);
  }
  await information(request, c, "Rumores del puerto", [puerto]);
  await page.setViewportSize({ width: 1280, height: 600 });
  await page.goto(sheet(c, "locations", puerto));
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");
  return { c, puerto, ids };
}

/** "Ver todos (7)", then scrolls down to "Rumores del puerto"; returns the position. */
async function openAllAndScroll(page: Page, scrollTo?: Locator): Promise<number> {
  const people = group(page, "PNJs que la frecuentan");
  await people.getByRole("button", { name: "Ver todos (7)" }).click();
  await expect(people.locator("li")).toHaveCount(7);
  await (
    scrollTo ?? group(page, "Información").getByRole("link", { name: "Rumores del puerto" })
  ).scrollIntoViewIfNeeded();
  await expect.poll(() => scrollY(page)).toBeGreaterThan(0);
  // The scroll event of the router's restoration is read on the next frame.
  await page.evaluate(() => new Promise((resolve) => requestAnimationFrame(() => resolve(null))));
  return scrollY(page);
}

/**
 * Follows a link without Playwright scrolling it into view first: the position noted before is the one left, as with
 * a real click on a link that is already visible or reached by the mouse wheel.
 */
async function openFromLink(link: Locator) {
  await link.dispatchEvent("click");
}

async function expectSevenShown(page: Page) {
  const people = group(page, "PNJs que la frecuentan");
  await expect(people.locator("li")).toHaveCount(7);
  await expect(people.getByRole("button", { name: "Ver menos" })).toBeVisible();
}

test("Atrás conserva la pestaña del PJ (FR-013, FR-015)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const elira = await npc(request, c, "Elira");
  const kael = await pc(request, c, "Kael");
  await put(request, c, `npcs/${elira}/attitudes/${kael}`, {
    value: "DISTRUSTS",
    note: "Le debe dinero",
  });
  await relate(request, c, elira, kael, "rival de");

  await page.goto(`/campaigns/${c}`);
  await page.getByRole("link", { name: "PJs", exact: true }).click();
  await page.getByRole("link", { name: "Kael" }).click();
  await page.getByRole("tab", { name: "PNJs (1)" }).click();
  await page
    .getByTestId("pc-attitude")
    .getByRole("button", { name: /^Elira/ })
    .click();
  await expect(page.getByText("Le debe dinero")).toBeVisible();
  await expect(page).toHaveURL(/[?&]tab=npcs/);

  await page.getByRole("tab", { name: "Relaciones (1)" }).click();
  await expect(page).toHaveURL(/[?&]tab=relations/);
  await page.getByRole("tabpanel").getByRole("link", { name: "Elira" }).click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");

  await headerBack(page).click();
  await expect(page.getByTestId("pc-heading")).toHaveText("Kael");
  await expect(page.getByRole("tab", { name: "Relaciones (1)" })).toHaveAttribute(
    "aria-selected",
    "true",
  );
  await page.getByRole("tab", { name: "PNJs (1)" }).click();
  await expect(
    page.getByTestId("pc-attitude").getByRole("button", { name: /^Elira/ }),
  ).toHaveAttribute("aria-expanded", "true");
  await expect(page.getByText("Le debe dinero")).toBeVisible();

  await headerBack(page).click();
  await expect(page.getByRole("heading", { name: "PJs", level: 2 })).toBeVisible();
});

test("La pestaña del PJ viene de la dirección y una desconocida se ignora (FR-013)", async ({
  page,
  request,
}) => {
  const c = await createCampaign(request);
  const kael = await pc(request, c, "Kael");
  await page.goto(`${sheet(c, "player-characters", kael)}?tab=mentioned`);
  await expect(page.getByRole("tab", { name: "Mencionada en (0)" })).toHaveAttribute(
    "aria-selected",
    "true",
  );
  await page.goto(`${sheet(c, "player-characters", kael)}?tab=nada`);
  await expect(page.getByRole("tab", { name: "Destacadas" })).toHaveAttribute(
    "aria-selected",
    "true",
  );
});

test("Atrás conserva Ver todos y la posición (FR-015)", async ({ page, request }) => {
  await puertoGrisWithSevenNpcs(page, request);
  const saved = await openAllAndScroll(page);
  await openFromLink(group(page, "PNJs que la frecuentan").getByRole("link", { name: "Elira" }));
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");

  await headerBack(page).click();
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");
  await expectSevenShown(page);
  await expect.poll(() => scrollY(page)).toBe(saved);

  await headerForward(page).click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await headerBack(page).click();
  await expectSevenShown(page);
  await expect.poll(() => scrollY(page)).toBe(saved);
});

test("Atrás conserva los filtros de la sección Relaciones (FR-015)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const elira = await npc(request, c, "Elira");
  const varo = await npc(request, c, "Varo");
  const gremio = await organization(request, c, "Gremio");
  await relate(request, c, elira, varo, "hermana de");
  await relate(request, c, varo, gremio, "socio de");

  await page.goto(sheet(c, "npcs", elira));
  await group(page, "Relaciones").getByRole("link", { name: "Gestionar en Relaciones" }).click();
  await expectSectionFilteredBy(page, "Elira");
  const first = page.locator(
    '[data-testid="relation-row"][data-title="Elira — hermana de → Varo"]',
  );
  await first.getByRole("link", { name: "Varo" }).click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Varo");

  await headerBack(page).click();
  await expectSectionFilteredBy(page, "Elira");
  await expect(first).toBeVisible();
  await expect(
    page.locator('[data-testid="relation-row"][data-title="Varo — socio de → Gremio"]'),
  ).toHaveCount(0);
});

test("Los botones de la cabecera (FR-014)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const elira = await npc(request, c, "Elira");
  const varo = await npc(request, c, "Varo");

  await page.goto(`/campaigns/${c}`);
  await expect(page.getByTestId("campaign-name")).toBeVisible();
  await expect(headerBack(page)).toBeDisabled();
  await expect(headerForward(page)).toBeDisabled();

  await page.getByRole("link", { name: "PJs", exact: true }).click();
  await expect(page.getByRole("heading", { name: "PJs", level: 2 })).toBeVisible();
  await page.getByRole("link", { name: "PNJs", exact: true }).click();
  await page.getByRole("link", { name: "Elira" }).click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await expect(headerBack(page)).toBeEnabled();
  await expect(headerForward(page)).toBeDisabled();

  await headerBack(page).click();
  await expect(page.getByRole("heading", { name: "PNJs", level: 2 })).toBeVisible();
  await expect(page.getByTestId("npc-heading")).toHaveCount(0);
  await expect(headerBack(page)).toBeEnabled();
  await expect(headerForward(page)).toBeEnabled();
  await headerForward(page).click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");

  await page.goBack(); // the browser's back button; Alt+← stays in the owner's manual test
  await expect(page.getByTestId("npc-heading")).toHaveCount(0);
  await page.goForward(); // the browser's forward button; Alt+→ stays in the owner's manual test
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");

  await page.goBack();
  await expect(page.getByTestId("npc-heading")).toHaveCount(0);
  await expect(page.getByRole("heading", { name: "PNJs", level: 2 })).toBeVisible();
  await headerBack(page).click();
  await expect(page.getByRole("heading", { name: "PJs", level: 2 })).toBeVisible();
  await headerBack(page).click();
  // The campaign's page forwards to the NPC section: that list is the first page of the tab.
  await expect(page.getByRole("heading", { name: "PNJs", level: 2 })).toBeVisible();
  await expect(headerBack(page)).toBeDisabled();
  await expect(headerForward(page)).toBeEnabled();

  await page.getByRole("link", { name: "PNJs", exact: true }).click();
  await page.getByRole("link", { name: "Varo" }).click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Varo");
  await expect(headerBack(page)).toBeEnabled();
  await expect(headerForward(page)).toBeDisabled();
  expect(elira).not.toBe(varo);
});

test("Una ficha abierta desde un enlace empieza arriba (FR-015)", async ({ page, request }) => {
  const { c, ids } = await puertoGrisWithSevenNpcs(page, request);
  const kael = await pc(request, c, "Kael");
  await put(request, c, `npcs/${ids.Elira}/attitudes/${kael}`, {
    value: "DISTRUSTS",
    note: "Le debe dinero",
  });
  await page.reload();
  await openAllAndScroll(page);

  await group(page, "PNJs que la frecuentan").getByRole("link", { name: "Elira" }).click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await expect.poll(() => scrollY(page)).toBe(0);

  await group(page, "Actitud hacia los PJs").getByRole("link", { name: "Kael" }).click();
  await page.getByRole("tab", { name: "PNJs (1)" }).click();
  const row = page.getByTestId("pc-attitude").getByRole("button", { name: /^Elira/ });
  await row.click();
  await expect(row).toHaveAttribute("aria-expanded", "true");
  await page.getByRole("link", { name: "Abrir la ficha de Elira" }).click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await group(page, "Ubicaciones que frecuenta").getByRole("link", { name: "Puerto Gris" }).click();
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");
  await expect.poll(() => scrollY(page)).toBe(0);
  const people = group(page, "PNJs que la frecuentan");
  await expect(people.locator("li")).toHaveText(
    SEVEN.slice(0, 5).map((name) => new RegExp(`^${name}`)),
  );
  await expect(people.getByRole("button", { name: "Ver todos (7)" })).toBeVisible();

  await people.getByRole("link", { name: "Ansel" }).click();
  await page.getByRole("link", { name: "PJs", exact: true }).click();
  await page.getByRole("link", { name: "Kael" }).click();
  await page.getByRole("tab", { name: "PNJs (1)" }).click();
  await expect(
    page.getByTestId("pc-attitude").getByRole("button", { name: /^Elira/ }),
  ).toHaveAttribute("aria-expanded", "false");
});

test("Los botones de la cabecera se manejan con el teclado (NFR-005, FR-014)", async ({
  page,
  request,
}) => {
  const c = await createCampaign(request);
  await npc(request, c, "Elira");
  await npc(request, c, "Varo");

  await page.goto(`/campaigns/${c}`);
  await page.getByRole("link", { name: "PNJs", exact: true }).click();
  await page.getByRole("link", { name: "Elira" }).click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");

  await tabTo(page, headerBack(page));
  await page.keyboard.press("Enter");
  await expect(page.getByTestId("npc-heading")).toHaveCount(0);
  await expect(page.getByRole("heading", { name: "PNJs", level: 2 })).toBeVisible();
  await expect(headerBack(page)).toHaveAccessibleName("Atrás");
  await expect(headerForward(page)).toHaveAccessibleName("Adelante");

  await tabTo(page, headerForward(page));
  await page.keyboard.press("Enter");
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await page.goBack(); // the browser's back button; Alt+← stays in the owner's manual test
  await expect(page.getByTestId("npc-heading")).toHaveCount(0);
  await page.goForward(); // the browser's forward button; Alt+→ stays in the owner's manual test
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
});

test("Desde Puerto Gris llego a Elira y vuelvo (walkthrough 1)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const puerto = await place(request, c, "Puerto Gris");
  const faro = await place(request, c, "Faro", puerto);
  const ids: Record<string, string> = {};
  for (const name of SEVEN) {
    ids[name] = await npc(request, c, name);
    await frequents(request, c, ids[name]!, puerto);
  }
  const kael = await pc(request, c, "Kael");
  await knows(request, c, kael, puerto);
  const gremio = await organization(request, c, "Gremio");
  await operates(request, c, gremio, puerto);
  await relate(request, c, puerto, faro, "rival de");
  await information(request, c, "Rumores del puerto", [puerto]);

  await page.setViewportSize({ width: 1280, height: 600 });
  await page.goto(`/campaigns/${c}`);
  await page.getByRole("link", { name: "Ubicaciones", exact: true }).click();
  await page.getByRole("treeitem", { name: "Puerto Gris", exact: true }).click();
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");
  await expect(group(page, "Contiene")).toContainText("Faro");
  await expect(group(page, "PNJs que la frecuentan").locator("li")).toHaveText(
    SEVEN.slice(0, 5).map((name) => new RegExp(`^${name}`)),
  );
  await expect(group(page, "PJs que la conocen")).toContainText("Kael");
  await expect(group(page, "Organizaciones que operan aquí")).toContainText("Gremio");
  await expect(rows(group(page, "Relaciones"))).toHaveText(["rival de → Faro"]);
  await expect(group(page, "Información")).toContainText("Rumores del puerto");

  await expectKinds(page, [
    ["Contiene", "Relación del mundo"],
    ["PNJs que la frecuentan", "Relación del mundo"],
    ["PJs que la conocen", "Relación del mundo"],
    ["Organizaciones que operan aquí", "Relación del mundo"],
    ["Relaciones", "Relación libre"],
    ["Información", "Referencia"],
  ]);
  for (const [title, tip] of [
    ["PNJs que la frecuentan", "Relación del mundo"],
    ["Relaciones", "Relación libre"],
    ["Información", "Referencia"],
  ] as const) {
    await group(page, title).getByTestId("kind-icon").hover();
    await expect(page.getByRole("tooltip")).toHaveText(tip);
  }

  const saved = await openAllAndScroll(
    page,
    group(page, "PNJs que la frecuentan").getByRole("link", { name: "Elira" }),
  );
  await openFromLink(group(page, "PNJs que la frecuentan").getByRole("link", { name: "Elira" }));
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await expect(group(page, "Ubicaciones que frecuenta")).toContainText("Puerto Gris");

  await headerBack(page).click();
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");
  await expectSevenShown(page);
  await expect.poll(() => scrollY(page)).toBe(saved);

  await headerForward(page).click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
});
